import pathlib
import tempfile
import unittest
import warnings
import zipfile
from unittest.mock import patch
from runtime_apk_comparison import compare, inventory


class PayloadComparisonTests(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = pathlib.Path(self.tmp.name)
        self.a = self.root / "a.apk"
        self.b = self.root / "b.apk"
        self.entries = [("AndroidManifest.xml", b"fixture manifest"),
                        ("classes.dex", b"fixture dex"), ("res/demo", b"fixture resource")]

    def write(self, path, entries, compression=zipfile.ZIP_STORED):
        with zipfile.ZipFile(path, "w", compression=compression) as z:
            for name, data in entries:
                z.writestr(name, data)

    def test_payload_equality_is_not_whole_file_equality(self):
        self.write(self.a, self.entries)
        self.write(self.b, list(reversed(self.entries)), zipfile.ZIP_DEFLATED)
        report = compare(self.a, self.b)
        self.assertTrue(report["payload_equal"])
        self.assertTrue(report["dex_equal"])
        self.assertNotEqual(report["first"]["apk_sha256"], report["second"]["apk_sha256"])

    def test_changed_dex(self):
        self.write(self.a, self.entries)
        self.write(self.b, [(n, b"new" if n == "classes.dex" else v) for n,v in self.entries])
        r = compare(self.a,self.b)
        self.assertEqual(["classes.dex"], r["changed"])
        self.assertFalse(r["dex_equal"])

    def test_added_removed_entries(self):
        self.write(self.a,self.entries)
        self.write(self.b,self.entries[:2]+[("assets/new",b"new")])
        r = compare(self.a,self.b)
        self.assertEqual(["assets/new"],r["added"])
        self.assertEqual(["res/demo"],r["removed"])
        self.assertFalse(r["payload_equal"])
        self.assertTrue(r["dex_equal"])

    def test_duplicate_rejected(self):
        with warnings.catch_warnings():
            warnings.simplefilter("ignore",UserWarning)
            self.write(self.a,self.entries+[self.entries[-1]])
        with self.assertRaisesRegex(ValueError,"duplicate"):
            inventory(self.a)

    def test_unsafe_names_rejected(self):
        for name in ("../escape","/absolute","res//empty","res/./file","res\\file"):
            with self.subTest(name=name):
                self.write(self.a,self.entries+[(name,b"x")])
                with self.assertRaisesRegex(ValueError,"unsafe"):
                    inventory(self.a)

    def test_missing_apk_entries(self):
        self.write(self.a,self.entries[1:])
        with self.assertRaisesRegex(ValueError,"required APK"):
            inventory(self.a)

    def test_entry_count_bound(self):
        self.write(self.a,self.entries)
        with patch("runtime_apk_comparison.MAX_ENTRIES",2):
            with self.assertRaisesRegex(ValueError,"entry count"):
                inventory(self.a)

    def test_uncompressed_bound(self):
        self.write(self.a,self.entries,zipfile.ZIP_DEFLATED)
        with patch("runtime_apk_comparison.MAX_PAYLOAD_BYTES",10):
            with self.assertRaisesRegex(ValueError,"uncompressed size"):
                inventory(self.a)

    def test_input_size_bound(self):
        self.write(self.a,self.entries)
        with patch("runtime_apk_comparison.MAX_APK_BYTES",10):
            with self.assertRaisesRegex(ValueError,"APK size"):
                inventory(self.a)

    def test_symlink_input_rejected(self):
        self.write(self.a,self.entries)
        self.b.symlink_to(self.a)
        with self.assertRaisesRegex(ValueError,"symbolic link"):
            inventory(self.b)

    def test_directory_rejected(self):
        with self.assertRaisesRegex(ValueError, "regular file"):
            inventory(self.root)

    def test_fifo_rejected_without_blocking(self):
        import os
        os.mkfifo(self.a)
        with self.assertRaisesRegex(ValueError, "regular file"):
            inventory(self.a)

    def test_invalid_zip(self):
        self.a.write_bytes(b"not an archive")
        with self.assertRaises(zipfile.BadZipFile):
            inventory(self.a)


if __name__ == "__main__":
    unittest.main()
