"""Verify the exact reviewed shared theme source, including the MIT notice."""
import hashlib
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
EXPECTED_REVISION = "3e7b713f0dd8d0308dfaaae91b724f976db319d3"
EXPECTED = {
    "GoreeFloatingNavigationBar.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeFloatingNavigationBar.kt", "65f0bea5bf0be300f82534577a2893858ec3aac3c54ffd8e57cc55ce77b082b5"),
    "LICENSE": ("app/src/main/assets/licenses/gc-ui-MIT.txt", "cf6d03d1d5b1a0bf28ce369c3df4a9386ca5fe1449014a2f540a8d21181a10f6"),
    "GeneratedGoreePalettes.kt": ("app/src/main/java/com/goreecloud/ui/material3/GeneratedGoreePalettes.kt", "597796d5d63c2ec423bafe68a1dc7a2e9c6fdc2e139b327be8f57ee136be4a86"),
    "GoreeCloudExpressiveTheme.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeCloudExpressiveTheme.kt", "37296da1d7e5a5ae44ced25bf26c1fec006fe1d39db30729f8b0e39063053d9a"),
    "GeneratedGoreePalettesTest.kt": ("app/src/test/java/com/goreecloud/ui/material3/GeneratedGoreePalettesTest.kt", "e2644ea0f870aecac7a68b32d141ead89ea43297dd1f76003d3dab8affe0dc6f"),
}


class SharedUiProvenanceTest(unittest.TestCase):
    def test_exact_source_and_license(self):
        receipt = json.loads((ROOT / "docs/GC-UI-SOURCE-PROVENANCE.json").read_text())
        self.assertEqual("GoreeCloud/gc-ui", receipt["repository"])
        self.assertEqual(EXPECTED_REVISION, receipt["revision"])
        self.assertEqual({name: value[0] for name, value in EXPECTED.items()}, receipt["consumer_mapping"])
        rows = {Path(row["source"]).name: row for row in receipt["files"]}
        self.assertEqual(set(EXPECTED), set(rows))
        self.assertEqual(len(EXPECTED), len(receipt["files"]))
        for name, (path, digest) in EXPECTED.items():
            with self.subTest(name=name):
                f = ROOT / path
                self.assertFalse(f.is_symlink())
                data = f.read_bytes()
                self.assertEqual(digest, hashlib.sha256(data).hexdigest())
                self.assertEqual(digest, rows[name]["sha256"])
                self.assertEqual(len(data), rows[name]["bytes"])
                git_blob = hashlib.sha1(b"blob " + str(len(data)).encode() + b"\0" + data).hexdigest()
                self.assertEqual(git_blob, rows[name]["git_blob"])


class PackagedNoticeTest(unittest.TestCase):
    def setUp(self):
        import tempfile
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.apk = Path(self.tmp.name) / "fixture.apk"

    def write(self, entries):
        import zipfile
        with zipfile.ZipFile(self.apk, "w") as archive:
            for name, data in entries:
                archive.writestr(name, data)

    def test_exact_notice(self):
        from runtime_gc_ui_notice import NOTICE, verify
        self.write([(NOTICE, (ROOT / EXPECTED["LICENSE"][0]).read_bytes())])
        verify(self.apk)

    def test_missing_notice(self):
        from runtime_gc_ui_notice import verify
        self.write([("other", b"fixture")])
        with self.assertRaises(ValueError):
            verify(self.apk)

    def test_changed_notice(self):
        from runtime_gc_ui_notice import NOTICE, verify, BYTES
        self.write([(NOTICE, b"x" * BYTES)])
        with self.assertRaisesRegex(ValueError, "digest"):
            verify(self.apk)

    def test_duplicate_notice(self):
        import warnings
        from runtime_gc_ui_notice import NOTICE, verify
        data = (ROOT / EXPECTED["LICENSE"][0]).read_bytes()
        with warnings.catch_warnings():
            warnings.simplefilter("ignore", UserWarning)
            self.write([(NOTICE, data), (NOTICE, data)])
        with self.assertRaises(ValueError):
            verify(self.apk)


if __name__ == "__main__":
    unittest.main()
