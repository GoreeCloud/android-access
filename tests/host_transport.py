"""A typed, time-limited, read-only session over the official Android platform tools.

Test code for one disposable emulator. It is not part of the app, not a privilege
broker and not a way to enroll a real device.
"""
import enum
import os
import re
import selectors
import subprocess
import threading
import time

SERIAL = "emulator-5580"
# The workflow names the Android version it starts. Anything else is refused.
API = {"36": 36, "37": 37}[os.environ.get("ANDROID_ACCESS_API", "36")]
# One Android 17 image hides from apps whether USB debugging is on, but cannot take pictures. Every other image is the opposite.
HIDES_DEBUGGING = {"pictures": False, "hidden-debugging": True}[os.environ.get("ANDROID_ACCESS_IMAGE", "pictures")]
AVD = "android_access_ci"
PACKAGE = "com.goreecloud.androidaccess"
MAX_BYTES = 4096


class Refused(Exception):
    """Carries a short fixed reason, never device output."""

    def __init__(self, reason):
        super().__init__(reason)
        self.reason = reason


def require(condition, reason):
    if not condition:
        raise Refused(reason)


class Operation(enum.Enum):
    """Everything a session can do: fixed command, exact answer, time limit in seconds."""

    API_LEVEL = (("shell", "getprop", "ro.build.version.sdk"), r"([0-9]{2})", 10)
    CURRENT_USER = (("shell", "am", "get-current-user"), r"([0-9]+)", 15)
    SHELL_IDENTITY = (("shell", "id", "-u"), r"([0-9]+)", 10)
    APP_IDENTITY = (
        ("shell", "cmd", "package", "list", "packages", "-U", PACKAGE),
        r"package:" + re.escape(PACKAGE) + r" uid:([0-9]+)", 15)
    # Does nothing for longer than its limit, so stopping can be proved.
    WAIT = (("shell", "sleep", "20"), r"()", 5)

    @property
    def command(self):
        return self.value[0]

    @property
    def answer(self):
        return self.value[1]

    @property
    def seconds(self):
        return self.value[2]


def platform_tools(adb):
    """Return a runner that executes one platform-tools command within strict bounds."""

    def run(command, seconds, stop=lambda: None, limit=MAX_BYTES):
        deadline = time.monotonic() + seconds
        output = bytearray()
        reason = stop()
        require(reason is None, reason)
        child = subprocess.Popen([str(adb), *command], stdin=subprocess.DEVNULL,
                                 stdout=subprocess.PIPE, stderr=subprocess.DEVNULL)
        try:
            with selectors.DefaultSelector() as ready:
                ready.register(child.stdout, selectors.EVENT_READ)
                while True:
                    reason = stop()
                    require(reason is None, reason)
                    left = deadline - time.monotonic()
                    require(left > 0, "timeout")
                    if ready.select(min(left, 0.05)):
                        chunk = os.read(child.stdout.fileno(), 1024)
                        if not chunk:
                            break
                        output += chunk
                        require(len(output) <= limit, "output-too-large")
            try:
                code = child.wait(timeout=max(deadline - time.monotonic(), 0.01))
            except subprocess.TimeoutExpired:
                raise Refused("timeout") from None
            require(code == 0, "transport-failed")
            try:
                return output.decode("utf-8").replace("\r\n", "\n")
            except UnicodeDecodeError:
                raise Refused("malformed-output") from None
        finally:
            if child.poll() is None:
                child.kill()  # Only the process started above.
            child.wait()
            child.stdout.close()

    return run


class Session:
    """One approved connection. Any doubt ends it for good; a new one must be opened."""

    def __init__(self, run, lifetime=120, clock=time.monotonic):
        self._run = run
        self._clock = clock
        self._ends = clock() + lifetime
        self._revoked = threading.Event()
        self._closed = None
        self._busy = threading.Lock()
        self._transport, self._boot = self._connection()
        self._check_scope()

    @property
    def closed_reason(self):
        return self._closed

    def revoke(self):
        """End the session now, including an operation that is still running."""
        self._revoked.set()

    def perform(self, operation, cancel=None):
        # Checked first, so free-form text never reaches the runner.
        require(type(operation) is Operation, "unknown-operation")
        require(self._busy.acquire(blocking=False), "busy")
        try:
            self._still_allowed()
            self._same_connection(cancel)
            result = self._ask(operation, cancel)
            # An answer counts only if the connection and permission outlived it.
            self._same_connection()
            self._still_allowed()
            return result
        except Refused as refusal:
            if refusal.reason != "cancelled" and self._closed is None:
                self._closed = refusal.reason
            raise
        except BaseException:
            self._closed = self._closed or "unexpected-failure"
            raise
        finally:
            self._busy.release()

    def _still_allowed(self):
        require(self._closed is None, "session-closed")
        reason = self._stop()
        require(reason is None, reason)

    def _stop(self, cancel=None):
        if self._revoked.is_set():
            return "revoked"
        if self._clock() >= self._ends:
            return "expired"
        if cancel is not None and cancel.is_set():
            return "cancelled"
        return None

    def _ask(self, operation, cancel=None):
        text = self._target(operation.command, operation.seconds, cancel)
        match = re.fullmatch(operation.answer, text)
        require(match is not None, "malformed-output")
        return int(match.group(1)) if match.group(1) else None

    def _target(self, command, seconds=10, cancel=None):
        # The transport number names this connection, not just a device with this name.
        return self._run(("-t", self._transport, *command), seconds, lambda: self._stop(cancel)).strip()

    def _connection(self, cancel=None):
        lines = self._run(("devices", "-l"), 10, lambda: self._stop(cancel)).splitlines()
        require(lines and lines[0].strip() == "List of devices attached", "devices-unavailable")
        entries = [line.split() for line in lines[1:] if line.strip()]
        require(len(entries) == 1 and entries[0][:2] == [SERIAL, "device"], "not-the-only-emulator")
        numbers = [re.fullmatch(r"transport_id:([0-9]+)", field) for field in entries[0][2:]]
        numbers = [number.group(1) for number in numbers if number]
        require(len(numbers) == 1, "connection-unidentified")
        self._transport = numbers[0]
        boot = self._target(("shell", "cat", "/proc/sys/kernel/random/boot_id"), cancel=cancel)
        require(re.fullmatch(r"[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}", boot), "connection-unidentified")
        return numbers[0], boot

    def _same_connection(self, cancel=None):
        opened = (self._transport, self._boot)
        try:
            require(self._connection(cancel) == opened, "connection-changed")
        finally:
            self._transport = opened[0]

    def _check_scope(self):
        name = self._run(("-s", SERIAL, "emu", "avd", "name"), 10, self._stop).strip().splitlines()
        require([line.strip() for line in name] == [AVD, "OK"], "unexpected-emulator")
        emulated = [self._target(("shell", "getprop", key)) for key in ("ro.boot.qemu", "ro.kernel.qemu")]
        require("1" in emulated, "not-an-emulator")
        require(self._target(("shell", "getprop", "sys.boot_completed")) == "1", "not-booted")
        require(self._ask(Operation.API_LEVEL) == API, "unexpected-android-version")
        require(self._ask(Operation.CURRENT_USER) == 0, "unexpected-user")
        require(self._ask(Operation.SHELL_IDENTITY) == 2000, "unexpected-shell-identity")
        require(10000 <= self._ask(Operation.APP_IDENTITY) < 20000, "unexpected-app-identity")
