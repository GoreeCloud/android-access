import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest import mock

import helper_app
import helper_lab
from helper_lab import CASES, Helper, Reader, checked_step
from host_transport import Refused

VALUE = "K7M29QXD"


class HelperLabTest(unittest.TestCase):
    def fake_adb(self, script):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        adb = Path(folder.name) / "adb"
        adb.write_text(f"#!{sys.executable} -I\nimport sys\n" + script)
        adb.chmod(0o700)
        return adb

    def helper(self, script):
        helper = Helper(self.fake_adb(script), "/data/app/x/base.apk", VALUE)
        self.addCleanup(helper.child.stdout.close)
        self.addCleanup(helper.child.stdin.close)
        self.addCleanup(helper.stop)
        return helper

    def test_reader_returns_complete_steps_and_results(self):
        reader = Reader()
        lines = ["INSTRUMENTATION_STATUS: number=1", "INSTRUMENTATION_STATUS: step=join",
                 f"INSTRUMENTATION_STATUS: value={VALUE}"]
        self.assertEqual([None] * 3, [reader.feed(line) for line in lines])
        step = reader.feed("INSTRUMENTATION_STATUS_CODE: 1\r\n")
        self.assertEqual(("join", "1", VALUE), checked_step(step))
        reader.feed("INSTRUMENTATION_RESULT: outcome=complete")
        reader.feed("INSTRUMENTATION_CODE: -1")
        self.assertEqual({"outcome": "complete"}, reader.results)

    def test_malformed_steps_are_refused(self):
        good = {"step": "join", "number": "1", "value": VALUE}
        checked_step(good)
        for change in ({"number": "1; id"}, {"number": "../1"}, {"value": "x"}, {"value": "K7M29QX0"}, {"value": VALUE + "\n"}, {"extra": "1"}):
            with self.subTest(change=change), self.assertRaises(Refused):
                checked_step({**good, **change})

    def test_value_goes_to_input_not_the_command_line(self):
        helper = self.helper("print('HELPER joined' if sys.stdin.readline().strip() == 'K7M29QXD' "
                             "and not any('K7M2' in x for x in sys.argv) else 'bad', flush=True)\n")
        helper.expect("HELPER joined")

    def test_helper_that_ends_or_stays_silent_is_a_failure(self):
        with self.assertRaisesRegex(Refused, "ended without"):
            self.helper("print('other')\n").expect("HELPER joined")
        with self.assertRaisesRegex(Refused, "did not report"):
            self.helper("import time; time.sleep(30)\n").expect("HELPER joined", seconds=0.3)

    def test_unknown_step_is_refused(self):
        with self.assertRaises(Refused):
            helper_lab.Host("adb", None).step("shell", "none")

    def test_missing_case_fails_the_run(self):
        script = ("for name in {!r}: print('INSTRUMENTATION_RESULT: ' + name + '=pass')\n"
                  "print('INSTRUMENTATION_RESULT: outcome=complete')\n").format(sorted(CASES)[1:])
        with self.assertRaisesRegex(Refused, "cases missing"):
            helper_lab.acceptance(helper_lab.Host(self.fake_adb(script), None))

    def test_failed_run_fails(self):
        with self.assertRaisesRegex(Refused, "failed: x"):
            helper_lab.acceptance(helper_lab.Host(
                self.fake_adb("print('INSTRUMENTATION_RESULT: outcome=failed: x')\n"), None))

    def test_other_machines_are_refused(self):
        arguments = ["lab", "--lab", "a", "--other", "b", "--receipt", "c"]
        with mock.patch.object(sys, "argv", arguments), mock.patch.dict(os.environ, {"GITHUB_ACTIONS": "false"}):
            with self.assertRaises(Refused):
                helper_lab.main()

    def test_code_is_read_as_spoken(self):
        self.assertEqual("K7M29QXD", helper_app.read_code("Code K 7 M 2 9 Q X D"))
        for bad in ("Code K7M29QXD", "Code K 7 M 2 9 Q X", "Code K 7 M 2 9 Q X 0", "Code k 7 m 2 9 q x d", "The code no longer works"):
            with self.subTest(bad=bad), self.assertRaises(Refused):
                helper_app.read_code(bad)

    def test_app_check_refuses_other_machines(self):
        with mock.patch.object(sys, "argv", ["app", "--other", "b", "--receipt", "c", "--pictures", "d"]), mock.patch.dict(os.environ, {"GITHUB_ACTIONS": "false"}):
            with self.assertRaises(Refused):
                helper_app.main()


if __name__ == "__main__":
    unittest.main()
