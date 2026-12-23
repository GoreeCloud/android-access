"""Pin the packaged launcher icon to the approved artwork in GoreeCloud/brand-assets."""
import hashlib
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

MAIN = Path(__file__).resolve().parents[1] / "app/src/main"
ANDROID = "{http://schemas.android.com/apk/res/android}"
APPROVED = {
    "mipmap-anydpi/ic_launcher.xml": "00d6177e44febb5a7085743cf5432b84e941cf5dbd87082bc701f8e5d313ce77",
    "drawable/access_launcher_foreground.xml": "940b49f655bcc32b9bbaf10b7e978ddb468a894941f9817c614d2a47e9a39c8c",
    "drawable/access_launcher_monochrome.xml": "112fe5853b6193e82fb478615a9c02e4b1aa5e9ccd164b31343c476d53a4a767",
    "values/access_launcher_colors.xml": "8033d8d9719439466c320acec0194a565295d59ab6ca2ab8d96050bee8a3e78f",
}


class LauncherIconTest(unittest.TestCase):
    def test_icon_files_match_approved_artwork(self):
        for name, digest in APPROVED.items():
            with self.subTest(name):
                self.assertEqual(digest, hashlib.sha256((MAIN / "res" / name).read_bytes()).hexdigest())

    def test_manifest_uses_only_the_official_icon(self):
        app = ET.parse(MAIN / "AndroidManifest.xml").getroot().find("application")
        self.assertEqual("@mipmap/ic_launcher", app.get(ANDROID + "icon"))
        self.assertIsNone(app.get(ANDROID + "roundIcon"))
        for activity in app.findall("activity"):
            self.assertIsNone(activity.get(ANDROID + "icon"))

    def test_adaptive_icon_has_every_layer(self):
        icon = ET.parse(MAIN / "res/mipmap-anydpi/ic_launcher.xml").getroot()
        self.assertEqual(["background", "foreground", "monochrome"], [layer.tag for layer in icon])

    def test_unapproved_icon_is_gone(self):
        self.assertFalse((MAIN / "res/drawable/ic_access.xml").exists())


if __name__ == "__main__":
    unittest.main()
