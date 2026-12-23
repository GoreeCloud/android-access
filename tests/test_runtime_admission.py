import copy
import hashlib
import pathlib
import tempfile
import unittest
from runtime_admission import check

class RuntimeAdmissionTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.apk = pathlib.Path(temp.name, "app-debug.apk")
        self.apk.write_bytes(b"synthetic apk")
        self.report = {
            "schema":"android-access-runtime-evidence/1",
            "configuration":"debugRuntimeClasspath",
            "apk":{"file":self.apk.name,"bytes":self.apk.stat().st_size,"sha256":hashlib.sha256(self.apk.read_bytes()).hexdigest()},
            "artifacts":[{"group":"example","artifact":"a","version":"1.0","file":"a.aar","bytes":1,"sha256":"a"*64}]
        }
        self.baseline = {"schema":"android-access-runtime-input-baseline/1","configuration":"debugRuntimeClasspath","artifacts":copy.deepcopy(self.report["artifacts"])}
    def test_exact_match(self):
        self.assertEqual(1, check(self.report,self.apk,self.baseline))
    def test_unreviewed_addition(self):
        self.report["artifacts"].append({"group":"example","artifact":"b","version":"1.0","file":"b.aar","bytes":1,"sha256":"b"*64})
        with self.assertRaisesRegex(ValueError,"added="):
            check(self.report,self.apk,self.baseline)
    def test_missing_artifact(self):
        self.baseline["artifacts"].append({"group":"example","artifact":"b","version":"1.0","file":"b.aar","bytes":1,"sha256":"b"*64})
        with self.assertRaisesRegex(ValueError,"removed="):
            check(self.report,self.apk,self.baseline)
    def test_same_version_changed_bytes(self):
        self.report["artifacts"][0]["sha256"]="b"*64
        with self.assertRaisesRegex(ValueError,"bytes changed="):
            check(self.report,self.apk,self.baseline)
    def test_duplicate_baseline(self):
        self.baseline["artifacts"].append(copy.deepcopy(self.baseline["artifacts"][0]))
        with self.assertRaisesRegex(ValueError,"duplicate"):
            check(self.report,self.apk,self.baseline)
    def test_corrupted_apk(self):
        self.apk.write_bytes(b"synthetic bad")
        with self.assertRaises(ValueError):
            check(self.report,self.apk,self.baseline)
    def test_wrong_schema(self):
        self.baseline["schema"]="unknown"
        with self.assertRaisesRegex(ValueError,"schema"):
            check(self.report,self.apk,self.baseline)
if __name__ == "__main__":
    unittest.main()
