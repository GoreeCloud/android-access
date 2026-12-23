import json
import os
from pathlib import Path
import sys
import tempfile
import threading
import time
import unittest
from unittest import mock

import host_transport
import host_transport_probe
from host_transport import AVD, PACKAGE, SERIAL, Operation, Refused, Session, platform_tools

BOOT = "11111111-2222-3333-4444-555555555555"

# Stands in for adb as a real program, so stopping and limits act on a real process.
FAKE = """#!{python} -I
import json, os, sys, time
folder = {folder!r}
state = json.load(open(folder + "/state.json"))
with open(folder + "/calls", "a") as calls:
    calls.write(json.dumps(sys.argv[1:]) + "\\n")
command = sys.argv[1:]
if command[-1] == "reconnect":
    state["transport"] += 1
    state["epoch"] += 1
    open(folder + "/next", "w").write(json.dumps(state))
    os.replace(folder + "/next", folder + "/state.json")
    sys.exit(0)
if command[0] == "-t" and command[1] != str(state["transport"]):
    sys.exit(1)
if command[0] in ("-t", "-s"):
    command = command[2:]
if command == ["shell", "sleep", "20"]:
    open(folder + "/waiting", "w").write(str(os.getpid()))
    for _ in range(400):
        if json.load(open(folder + "/state.json"))["epoch"] != state["epoch"]:
            sys.exit(1)
        time.sleep(0.05)
    sys.exit(0)
answer = state["answers"].get(" ".join(command))
if answer is None:
    sys.exit(1)
sys.stdout.write(answer.replace("TRANSPORT", str(state["transport"])))
"""


class HostTransportTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.folder = Path(folder.name)
        self.app = "shell cmd package list packages -U " + PACKAGE
        self.boot = "shell cat /proc/sys/kernel/random/boot_id"
        self.state = {"transport": 1, "epoch": 0, "answers": {
            "devices -l": f"List of devices attached\n{SERIAL} device product:p model:m device:d transport_id:TRANSPORT\n\n",
            self.boot: BOOT + "\n",
            "emu avd name": AVD + "\r\nOK\r\n",
            "shell getprop ro.boot.qemu": "1\n",
            "shell getprop ro.kernel.qemu": "\n",
            "shell getprop sys.boot_completed": "1\n",
            "shell getprop ro.build.version.sdk": "36\n",
            "shell am get-current-user": "0\n",
            "shell id -u": "2000\n",
            self.app: f"package:{PACKAGE} uid:10123\n",
        }}
        self.save()
        adb = self.folder / "adb"
        adb.write_text(FAKE.format(python=sys.executable, folder=str(self.folder)))
        adb.chmod(0o700)
        self.run_tool = platform_tools(adb)

    def save(self):
        (self.folder / "next").write_text(json.dumps(self.state))
        os.replace(self.folder / "next", self.folder / "state.json")

    def answer(self, command, text):
        self.state["answers"][command] = text
        self.save()

    def calls(self):
        return [json.loads(line) for line in (self.folder / "calls").read_text().splitlines()]

    def assertRefused(self, reason, action, *args):
        with self.assertRaises(Refused) as caught:
            action(*args)
        self.assertEqual(reason, caught.exception.reason)

    def assertStopped(self):
        """The waiting program must be gone, not left running."""
        pid = int((self.folder / "waiting").read_text())
        with self.assertRaises(ProcessLookupError):
            os.kill(pid, 0)

    def when_waiting(self, action):
        def watch():
            while not (self.folder / "waiting").exists() or not (self.folder / "waiting").read_text():
                time.sleep(0.01)
            action()
        thread = threading.Thread(target=watch, daemon=True)
        thread.start()
        self.addCleanup(thread.join, 5)

    def test_every_typed_operation(self):
        session = Session(self.run_tool)
        self.assertEqual(36, session.perform(Operation.API_LEVEL))
        self.assertEqual(0, session.perform(Operation.CURRENT_USER))
        self.assertEqual(2000, session.perform(Operation.SHELL_IDENTITY))
        self.assertEqual(10123, session.perform(Operation.APP_IDENTITY))
        self.assertIsNone(session.closed_reason)

    def test_free_form_input_never_reaches_the_tools(self):
        session = Session(self.run_tool)
        before = self.calls()
        for text in ("shell id", ("shell", "id"), "API_LEVEL", None, Operation.API_LEVEL.value):
            self.assertRefused("unknown-operation", session.perform, text)
        self.assertEqual(before, self.calls())

    def test_only_listed_commands_run(self):
        session = Session(self.run_tool)
        for operation in Operation:
            if operation is not Operation.WAIT:
                session.perform(operation)
        allowed = {command for command in self.state["answers"]}
        for call in self.calls():
            command = call[2:] if call[0] in ("-t", "-s") else call
            self.assertIn(" ".join(command), allowed)

    def test_timeout_stops_the_program_and_closes(self):
        session = Session(self.run_tool)
        with mock.patch.object(Operation, "seconds", new=1):
            started = time.monotonic()
            self.assertRefused("timeout", session.perform, Operation.WAIT)
        self.assertLess(time.monotonic() - started, 5)
        self.assertStopped()
        self.assertRefused("session-closed", session.perform, Operation.API_LEVEL)

    def test_cancel_stops_only_that_operation(self):
        session = Session(self.run_tool)
        cancel = threading.Event()
        self.when_waiting(cancel.set)
        self.assertRefused("cancelled", session.perform, Operation.WAIT, cancel)
        self.assertStopped()
        self.assertEqual(36, session.perform(Operation.API_LEVEL))

    def test_cancelled_before_start_runs_nothing(self):
        session = Session(self.run_tool)
        before = self.calls()
        cancel = threading.Event()
        cancel.set()
        self.assertRefused("cancelled", session.perform, Operation.API_LEVEL, cancel)
        self.assertEqual(before, self.calls())

    def test_revoke_stops_a_running_operation(self):
        session = Session(self.run_tool)
        self.when_waiting(session.revoke)
        self.assertRefused("revoked", session.perform, Operation.WAIT)
        self.assertStopped()
        self.assertEqual("revoked", session.closed_reason)
        self.assertRefused("session-closed", session.perform, Operation.API_LEVEL)

    def test_revoke_while_idle_runs_nothing(self):
        session = Session(self.run_tool)
        before = self.calls()
        session.revoke()
        self.assertRefused("revoked", session.perform, Operation.API_LEVEL)
        self.assertEqual(before, self.calls())

    def test_expiry_is_final(self):
        now = [0.0]
        session = Session(self.run_tool, lifetime=60, clock=lambda: now[0])
        now[0] = 60.0
        self.assertRefused("expired", session.perform, Operation.API_LEVEL)
        now[0] = 0.0
        self.assertRefused("session-closed", session.perform, Operation.API_LEVEL)

    def test_one_operation_at_a_time(self):
        session = Session(self.run_tool)
        seen = []

        def second():
            try:
                session.perform(Operation.API_LEVEL)
            except Refused as refusal:
                seen.append(refusal.reason)
            session.revoke()
        self.when_waiting(second)
        self.assertRefused("revoked", session.perform, Operation.WAIT)
        self.assertEqual(["busy"], seen)

    def test_disconnect_closes(self):
        session = Session(self.run_tool)
        self.when_waiting(lambda: self.run_tool(("-s", SERIAL, "reconnect"), 5))
        self.assertRefused("transport-failed", session.perform, Operation.WAIT)
        self.assertRefused("session-closed", session.perform, Operation.API_LEVEL)
        self.assertEqual(36, Session(self.run_tool).perform(Operation.API_LEVEL))

    def test_new_connection_with_the_same_name_is_refused(self):
        session = Session(self.run_tool)
        self.state["transport"] = 2
        self.save()
        self.assertRefused("connection-changed", session.perform, Operation.API_LEVEL)
        self.assertRefused("session-closed", session.perform, Operation.API_LEVEL)

    def test_restarted_or_different_device_is_refused(self):
        session = Session(self.run_tool)
        self.answer(self.boot, BOOT.replace("1", "9") + "\n")
        self.assertRefused("connection-changed", session.perform, Operation.API_LEVEL)

    def test_answer_is_dropped_if_the_connection_changes_meanwhile(self):
        session = Session(self.run_tool)
        real = session._ask

        def swap(*args):
            result = real(*args)
            self.answer(self.boot, BOOT.replace("1", "9") + "\n")
            return result
        with mock.patch.object(session, "_ask", swap):
            self.assertRefused("connection-changed", session.perform, Operation.API_LEVEL)

    def test_other_devices_are_refused_before_any_is_used(self):
        head = "List of devices attached\n"
        line = f"{SERIAL} device transport_id:1\n"
        for text in (head, head + line + "phone device transport_id:2\n", head + "phone device transport_id:1\n",
                     head + f"{SERIAL} unauthorized transport_id:1\n", head + f"{SERIAL} offline transport_id:1\n"):
            with self.subTest(text=text):
                (self.folder / "calls").write_text("")
                self.answer("devices -l", text)
                self.assertRefused("not-the-only-emulator", Session, self.run_tool)
                self.assertEqual([["devices", "-l"]], self.calls())

    def test_unexpected_scope_is_refused(self):
        for command, text, reason in (
                ("emu avd name", "other\nOK\n", "unexpected-emulator"),
                ("shell getprop ro.boot.qemu", "\n", "not-an-emulator"),
                ("shell getprop sys.boot_completed", "\n", "not-booted"),
                ("shell getprop ro.build.version.sdk", "35\n", "unexpected-android-version"),
                ("shell am get-current-user", "10\n", "unexpected-user"),
                ("shell id -u", "0\n", "unexpected-shell-identity"),
                (self.app, f"package:{PACKAGE} uid:2000\n", "unexpected-app-identity"),
                (self.app, f"package:{PACKAGE}.other uid:10123\n", "malformed-output"),
                (self.app, f"package:{PACKAGE} uid:10123\npackage:other uid:1\n", "malformed-output"),
                (self.boot, "\n", "connection-unidentified")):
            with self.subTest(command=command, text=text):
                good = self.state["answers"][command]
                self.answer(command, text)
                self.assertRefused(reason, Session, self.run_tool)
                self.answer(command, good)

    def test_missing_tools_close_the_session(self):
        session = Session(self.run_tool)
        (self.folder / "adb").rename(self.folder / "moved")
        with self.assertRaises(FileNotFoundError):
            session.perform(Operation.API_LEVEL)
        (self.folder / "moved").rename(self.folder / "adb")
        self.assertRefused("session-closed", session.perform, Operation.API_LEVEL)

    def test_oversized_output_is_refused(self):
        session = Session(self.run_tool)
        self.answer("shell getprop ro.build.version.sdk", "3" * (host_transport.MAX_BYTES + 1))
        self.assertRefused("output-too-large", session.perform, Operation.API_LEVEL)
        self.assertEqual("output-too-large", session.closed_reason)

    def test_the_hosted_check_end_to_end(self):
        results = host_transport_probe.acceptance(self.run_tool)
        self.assertEqual({True}, set(results.values()))
        self.assertEqual(12, len(results))

    def test_the_hosted_check_refuses_other_machines(self):
        arguments = ["probe", "--apk", "app-debug.apk", "--receipt", str(self.folder / "receipt.json")]
        with mock.patch.object(sys, "argv", arguments), mock.patch.dict(os.environ, {"GITHUB_ACTIONS": "false"}):
            with self.assertRaises(Refused):
                host_transport_probe.main()
        self.assertFalse((self.folder / "receipt.json").exists())


if __name__ == "__main__":
    unittest.main()
