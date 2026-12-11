import copy
import hashlib
import pathlib
import tempfile
import unittest
from runtime_evidence import validate

class RuntimeEvidenceTest(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.apk = pathlib.Path(self.temp.name, "app-debug.apk")
        self.apk.write_bytes(b"synthetic APK fixture")
        self.report = {
            "schema": "android-access-runtime-evidence/1",
            "configuration": "debugRuntimeClasspath",
            "apk": {"file": self.apk.name, "bytes": self.apk.stat().st_size,
                    "sha256": hashlib.sha256(self.apk.read_bytes()).hexdigest()},
            "artifacts": [{"group": "example", "artifact": "demo", "version": "1.0",
                           "file": "demo-1.0.aar", "bytes": 42, "sha256": "0" * 64}]
        }

    def test_valid(self):
        self.assertEqual(1, validate(self.report, self.apk))

    def test_apk_corruption(self):
        self.apk.write_bytes(b"x" * self.apk.stat().st_size)
        with self.assertRaisesRegex(ValueError, "APK hash mismatch"):
            validate(self.report, self.apk)

    def test_duplicate(self):
        self.report["artifacts"].append(copy.deepcopy(self.report["artifacts"][0]))
        with self.assertRaisesRegex(ValueError, "duplicate artifact"):
            validate(self.report, self.apk)

    def test_absolute_path_rejected(self):
        self.report["artifacts"][0]["file"] = "/private/demo.aar"
        with self.assertRaisesRegex(ValueError, "invalid file"):
            validate(self.report, self.apk)

    def test_empty_inventory_rejected(self):
        self.report["artifacts"] = []
        with self.assertRaisesRegex(ValueError, "empty inventory"):
            validate(self.report, self.apk)

    def test_unexpected_fields_rejected(self):
        self.report["artifacts"][0]["path"] = "private"
        with self.assertRaisesRegex(ValueError, "artifact fields"):
            validate(self.report, self.apk)

if __name__ == "__main__":
    unittest.main()
