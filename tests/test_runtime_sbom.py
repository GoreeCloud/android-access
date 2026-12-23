import copy
import hashlib
import pathlib
import tempfile
import unittest

from runtime_sbom import build_bom

class RuntimeSbomTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.apk = pathlib.Path(temp.name, "app-debug.apk")
        self.apk.write_bytes(b"synthetic")
        self.report = {
            "schema": "android-access-runtime-evidence/1",
            "configuration": "debugRuntimeClasspath",
            "apk": {"file": self.apk.name, "bytes": self.apk.stat().st_size,
                    "sha256": hashlib.sha256(self.apk.read_bytes()).hexdigest()},
            "artifacts": [
                {"group": "example", "artifact": "sample", "version": "1.0+build",
                 "file": "sample-1.0.aar", "bytes": 42, "sha256": "a" * 64}
            ]
        }
    def test_partial_scope_and_hashes(self):
        bom = build_bom(self.report, self.apk, "0.1.0-alpha.11")
        self.assertEqual("incomplete", bom["compositions"][0]["aggregate"])
        self.assertEqual(self.report["apk"]["sha256"], bom["metadata"]["component"]["hashes"][0]["content"])
        self.assertEqual("pkg:maven/example/sample@1.0%2Bbuild?type=aar", bom["components"][0]["purl"])
        self.assertEqual("a" * 64, bom["components"][0]["hashes"][0]["content"])
        self.assertNotIn("dependencies", bom)
        self.assertNotIn(str(self.apk.parent), str(bom))
    def test_reproducible_output(self):
        self.assertEqual(build_bom(self.report, self.apk, "0.1.0-alpha.11"),
                         build_bom(copy.deepcopy(self.report), self.apk, "0.1.0-alpha.11"))
    def test_mismatched_apk_fails(self):
        self.apk.write_bytes(b"modified!")
        with self.assertRaises(ValueError):
            build_bom(self.report, self.apk, "0.1.0-alpha.11")
    def test_wrong_release_label_rejected(self):
        with self.assertRaises(ValueError):
            build_bom(self.report, self.apk, "stable")
    def test_duplicate_input_rejected(self):
        self.report["artifacts"].append(copy.deepcopy(self.report["artifacts"][0]))
        with self.assertRaises(ValueError):
            build_bom(self.report, self.apk, "0.1.0-alpha.11")
if __name__ == "__main__":
    unittest.main()
