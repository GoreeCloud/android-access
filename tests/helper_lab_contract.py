"""Keep the helper prototype apart from the app, and its entry points few."""
from pathlib import Path
import xml.etree.ElementTree as ET

A = "{http://schemas.android.com/apk/res/android}"
LAB = "com.goreecloud.androidaccess.helperlab"


def manifest(module):
    return ET.parse(Path(module) / "src/main/AndroidManifest.xml").getroot()


for path in [Path("app/build.gradle.kts"), *Path("app/src").rglob("*")]:
    if path.is_file():
        assert b"helperlab" not in path.read_bytes(), f"{path} refers to the prototype"

for module in ("helperlab", "helperlabother"):
    assert 'withBuildType("release")) { it.enable = false }' in (Path(module) / "build.gradle.kts").read_text()

lab = manifest("helperlab")
assert not [x for x in lab if x.tag.startswith("uses-permission")], "the lab app needs no permission"
parts = list(lab.find("application"))
assert [x.tag for x in parts] == ["provider"], "the provider must be the only component"
assert parts[0].attrib == {A + "name": ".HelperProvider", A + "authorities": LAB, A + "exported": "true",
                           A + "permission": "android.permission.DUMP"}

other = manifest("helperlabother")
assert [x.attrib[A + "name"] for x in other.findall("uses-permission")] == ["android.permission.DUMP"]
assert not list(other.find("application")), "the other app has no components"

sources = "".join(p.read_text() for p in Path("helperlab/src/main").rglob("*.kt"))
for word in ("getDeclaredMethod", "Class.forName", "setAccessible", "Runtime.getRuntime", "/system/bin/sh"):
    assert word not in sources, f"prototype uses {word}"
print("Helper lab contract passed")
