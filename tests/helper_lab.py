"""Run the helper prototype on the disposable hosted emulator, then write a small receipt.

LabRun, inside the lab app, decides the steps. This script does the part outside the
app: it starts the helper through ADB, plays the wrong callers and checks processes.
"""
import argparse
import json
import os
from pathlib import Path
import queue
import re
import subprocess
import sys
import threading
import time

from host_transport import SERIAL, Refused, Session, platform_tools, require

LAB = "com.goreecloud.androidaccess.helperlab"
OTHER = "com.goreecloud.androidaccess.helperlabother"
HELPER = "com.goreecloud.androidaccess.helper.HelperMain"
CASES = {
    "other_app_refused", "nothing_before_allow", "helper_accepted_and_answers", "used_value_refused",
    "cancel_stops_command_on_device", "revoke_stops_command_and_helper",
    "expired_value_refused", "wrong_value_ends_the_offer", "lost_helper_closes_the_session",
}


class Reader:
    """Turn `am instrument -r` output into steps and final results."""

    def __init__(self):
        self.fields = {}
        self.results = {}

    def feed(self, line):
        """Return a step's fields once it is complete, otherwise None."""
        line = line.rstrip("\r\n")
        for prefix, target in (("INSTRUMENTATION_STATUS: ", self.fields), ("INSTRUMENTATION_RESULT: ", self.results)):
            if line.startswith(prefix):
                name, separator, value = line[len(prefix):].partition("=")
                require(bool(separator), "unreadable-status")
                target[name] = value
                return None
        if line.startswith("INSTRUMENTATION_STATUS_CODE: "):
            step, self.fields = self.fields, {}
            return step
        return None


def checked_step(step):
    require(set(step) == {"step", "number", "value"}, "unexpected-step")
    require(re.fullmatch(r"[0-9]{1,3}", step["number"]) is not None, "unexpected-step")
    require(re.fullmatch(r"none|[A-HJKMNP-Z2-9]{8}", step["value"]) is not None, "unexpected-step")
    return step["step"], step["number"], step["value"]


class Helper:
    """One helper started through ADB. It gets the one-time code on its input, not its command line."""

    def __init__(self, adb, apk, value):
        self.child = subprocess.Popen(
            [str(adb), "-s", SERIAL, "shell", "-T", f"CLASSPATH={apk} exec app_process /system/bin {HELPER}"],
            stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
        self.lines = queue.Queue()
        self.seen = []
        threading.Thread(target=self._read, daemon=True).start()
        self.child.stdin.write(value + "\n")
        self.child.stdin.flush()

    def _read(self):
        for line in self.child.stdout:
            self.lines.put(line.strip())
        self.lines.put(None)

    def expect(self, *wanted, seconds=40):
        deadline = time.monotonic() + seconds
        while True:
            try:
                line = self.lines.get(timeout=max(deadline - time.monotonic(), 0.01))
            except queue.Empty:
                raise Refused(f"helper did not report: {wanted[0]}") from None
            if line is not None:
                self.seen.append(line)
            if line in wanted:
                return
            require(line is not None, f"helper ended without: {wanted[0]}; last: {' | '.join(self.seen[-3:])[:300]}")

    def stop(self):
        if self.child.poll() is None:
            self.child.kill()
        self.child.wait()


class Host:
    def __init__(self, adb, run):
        self.adb = adb
        self.run = run
        self.helper = None
        self.helpers = []
        self.apk = None

    def shell(self, *command, seconds=30):
        return self.run(("-s", SERIAL, "shell", *command), seconds).strip()

    def running(self, pattern):
        """True if a process whose command line starts this way exists on the device."""
        # CMDLINE, not ARGS: Android leaves the program's folder out of ARGS.
        listing = self.run(("-s", SERIAL, "shell", "ps", "-A", "-w", "-o", "CMDLINE="), 20, limit=262144)
        return any(line.strip().startswith(pattern) for line in listing.splitlines())

    def until(self, wanted, pattern, seconds=20):
        deadline = time.monotonic() + seconds
        while self.running(pattern) is not wanted:
            require(time.monotonic() < deadline, f"process still {'missing' if wanted else 'running'}: {pattern[:40]}")
            time.sleep(0.5)

    def start(self, value):
        helper = Helper(self.adb, self.apk, value)
        self.helpers.append(helper)
        return helper

    def add(self, apk):
        require("Success" in self.run(("-s", SERIAL, "install", "-r", str(apk)), 90), "install-failed")

    def install(self, lab, other):
        self.add(lab)
        self.add(other)
        self.apk = self.path_of(LAB)

    def path_of(self, package):
        path = re.fullmatch(r"package:(/data/app/[A-Za-z0-9_=~/.-]+/base\.apk)", self.shell("pm", "path", package))
        require(path is not None, "unexpected-apk-path")
        return path.group(1)

    def other_app(self, value, expected, target=LAB):
        self.ask_other(expected, "-e", "value", value, "-e", "target", target)

    def ask_other(self, expected, *arguments):
        text = self.shell("am", "instrument", "-r", "-w", *arguments, OTHER + "/.OtherRun", seconds=60)
        reader = Reader()
        for line in text.splitlines():
            reader.feed(line)
        require(reader.results.get("reply") == expected, f"other app got: {reader.results.get('reply')}")

    def step(self, name, value):
        if name == "other-app":
            self.other_app(value, "blocked by permission")
            # Give it the permission, so the app's own check is what refuses it.
            self.shell("pm", "grant", OTHER, "android.permission.DUMP")
            self.other_app(value, "refused not-shell-user")
        elif name == "join":
            self.helper = self.start(value)
            self.helper.expect("HELPER joined")
            # Proves this check can see the helper, so a later "not running" means something.
            self.until(True, "app_process /system/bin " + HELPER)
        elif name in ("refused-wrong-code", "refused-no-offer"):
            self.start(value).expect("HELPER ended refused " + name.removeprefix("refused-"))
        elif name == "command-running":
            self.until(True, "/system/bin/sleep 47")
        elif name == "nothing-running":
            self.until(False, "/system/bin/sleep 47")
        elif name == "helper-ended":
            self.helper.expect("HELPER ended refused revoked")
            self.until(False, "/system/bin/sleep 47")
            self.until(False, "app_process /system/bin " + HELPER)
        elif name == "kill-helper":
            self.shell("pkill", "-f", "HelperMai[n]")
            self.until(False, "app_process /system/bin " + HELPER)
        else:
            raise Refused("unexpected-step")

    def close(self):
        for helper in self.helpers:
            helper.stop()


def acceptance(host, seconds=300):
    """Follow the lab app's steps to the end and return what passed."""
    child = subprocess.Popen(
        [str(host.adb), "-s", SERIAL, "shell", "am", "instrument", "-r", "-w", LAB + "/.LabRun"],
        stdin=subprocess.DEVNULL, stdout=subprocess.PIPE, stderr=subprocess.STDOUT, text=True)
    timer = threading.Timer(seconds, child.kill)
    timer.start()
    reader = Reader()
    try:
        for line in child.stdout:
            step = reader.feed(line)
            if step is None:
                continue
            name, number, value = checked_step(step)
            print("step", number, name, flush=True)
            host.step(name, value)
            if value == "none":
                host.shell("run-as", LAB, "touch", "files/done-" + number)
        child.wait(timeout=10)
    finally:
        timer.cancel()
        if child.poll() is None:
            child.kill()
        child.wait()
        child.stdout.close()
    require(reader.results.get("outcome") == "complete", f"lab run ended: {reader.results.get('outcome')}")
    passed = {name for name, value in reader.results.items() if value == "pass"}
    require(passed == CASES, f"cases missing: {sorted(CASES - passed)}")
    # The lab app has stopped, so the last session is gone. Its helper must notice and end.
    # It either loses the app in the middle of a question or is refused by the new process.
    host.helper.expect("HELPER ended app-unreachable", "HELPER ended refused no-session", seconds=60)
    host.until(False, "app_process /system/bin " + HELPER)
    return {**{name: True for name in sorted(CASES)}, "old_helper_ends_after_app_restart": True}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--lab", required=True, type=Path)
    parser.add_argument("--other", required=True, type=Path)
    parser.add_argument("--receipt", required=True, type=Path)
    args = parser.parse_args()
    require(os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted",
            "this check runs only on a disposable GitHub-hosted runner")
    tools = Path(os.environ["ANDROID_HOME"]).resolve(strict=True) / "platform-tools"
    adb = (tools / "adb").resolve(strict=True)
    require(adb.parent == tools, "unexpected platform tools")
    run = platform_tools(adb)
    Session(run)  # Refuses anything except the one expected emulator.
    host = Host(adb, run)
    try:
        host.install(args.lab, args.other)
        results = acceptance(host)
        host.close()
        for package in (LAB, OTHER):
            require("Success" in run(("-s", SERIAL, "uninstall", package), 60), "uninstall-failed")
    except Refused:
        for helper in host.helpers[-2:]:
            print("helper said:", helper.seen[-5:], file=sys.stderr)
        raise
    finally:
        host.close()
    receipt = {
        "schema": "android-access-helper-lab/1",
        "scope": "test-only apps on a disposable hosted emulator",
        "in_android_access_app": False,
        "results": results,
    }
    args.receipt.parent.mkdir(parents=True, exist_ok=True)
    with args.receipt.open("x", encoding="utf-8") as output:
        json.dump(receipt, output, indent=2)
        output.write("\n")
    print(json.dumps(receipt, indent=2), flush=True)
    print("PASS helper lab", flush=True)


if __name__ == "__main__":
    main()
