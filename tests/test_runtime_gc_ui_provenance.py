"""Verify the exact reviewed shared theme source, including the MIT notice."""
import hashlib
import json
from pathlib import Path
import unittest

ROOT = Path(__file__).resolve().parents[1]
EXPECTED_REVISION = "d6ca09c855f31fb0e71d7dcd8c445db5740a9b3c"
EXPECTED = {
    "LICENSE": ("app/src/main/assets/licenses/gc-ui-MIT.txt", "cf6d03d1d5b1a0bf28ce369c3df4a9386ca5fe1449014a2f540a8d21181a10f6"),
    "GeneratedGoreePalettes.kt": ("app/src/main/java/com/goreecloud/ui/material3/GeneratedGoreePalettes.kt", "37a80c8c96a26d495a404e368f91a98f12411fd88034570404c542324d25d5bf"),
    "GoreeCloudExpressiveTheme.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeCloudExpressiveTheme.kt", "13400db878d0cc92aa8886d5508f58b95235385212bccdb02701cae07ac80833"),
    "GoreeCustomColors.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeCustomColors.kt", "d74fb5feb05a40d02a7c6479065bd0737e8ebf37988f96c9e34fe22606ed2a5b"),
    "GoreeExpressiveTypography.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeExpressiveTypography.kt", "20f1258da7331f67655dd965a5865b4740eaec803e1ba266a7337081114d5e9e"),
    "GoreeFloatingNavigationBar.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeFloatingNavigationBar.kt", "2337e07cafb64e5beed7ea3bea25081097eb2734555f9edc383b73c909715419"),
    "GoreeFrostedGlass.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeFrostedGlass.kt", "388c24ec085b596f2c0044878fdaa7869202f385b9e8fd8a209341d73731d879"),
    "GoreeMotion.kt": ("app/src/main/java/com/goreecloud/ui/material3/GoreeMotion.kt", "320acde3b295713835ffd9dcbee9da4b991f71153888fcb965f16b05aca90028"),
    "CanonicalColorSchemeTest.kt": ("app/src/test/java/com/goreecloud/ui/material3/CanonicalColorSchemeTest.kt", "e205df624da7e67ee0d135f21ac374667d0a010e80a02d27a6ff8b06df83419a"),
    "GeneratedGoreePalettesTest.kt": ("app/src/test/java/com/goreecloud/ui/material3/GeneratedGoreePalettesTest.kt", "e2644ea0f870aecac7a68b32d141ead89ea43297dd1f76003d3dab8affe0dc6f"),
    "GoreeCustomColorsTest.kt": ("app/src/test/java/com/goreecloud/ui/material3/GoreeCustomColorsTest.kt", "18a3855fb250e68ea3717cf82fc94b63fe1f2ed43badc6d3c545f0cde4821ebd"),
    "GoreeFrostedGlassTest.kt": ("app/src/test/java/com/goreecloud/ui/material3/GoreeFrostedGlassTest.kt", "d46eb14a8195ee6eeb25839c95006798a17b9fd921b8f7dd293b2658da8042ec"),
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
