"""Keep the test lab apart from the app, its entry points few, and both on the same helper code."""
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
assert parts[0].attrib == {A + "name": "com.goreecloud.androidaccess.helper.HelperProvider", A + "authorities": LAB, A + "exported": "true",
                           A + "permission": "android.permission.DUMP"}

other = manifest("helperlabother")
assert [x.attrib[A + "name"] for x in other.findall("uses-permission")] == ["android.permission.DUMP"]
parts = list(other.find("application"))
assert [(x.tag, x.attrib[A + "name"], len(x)) for x in parts] == [("activity", ".WidgetWall", 0)], "the other app has only its widget wall"

sources = "".join(p.read_text() for root in ("helperlab/src/main", "helper-shared/src", "app/src/main/java/com/goreecloud/androidaccess")
                  for p in sorted(Path(root).rglob("*.kt")))
for word in ("getDeclaredMethod", "Class.forName", "setAccessible", "Runtime.getRuntime().exec", "/system/bin/sh"):
    assert word not in sources, f"helper code uses {word}"
# The app and the lab run the same helper code. Only the list of operations may differ, and only by the lab's wait.
app_operations = Path("app/src/main/java/com/goreecloud/androidaccess/helper/HelperOperation.kt").read_text()
lab_operations = Path("helperlab/src/main/java/com/goreecloud/androidaccess/helper/HelperOperation.kt").read_text()
wait = lab_operations[lab_operations.index(",\n\n    /** Only waits"):lab_operations.index(";\n")]
assert lab_operations.replace(wait, "").replace(" in the test lab", "") == app_operations, "operation lists differ"
assert "sleep" not in app_operations
for module in ("app", "helperlab"):
    assert 'kotlin.srcDir("../helper-shared/src")' in (Path(module) / "build.gradle.kts").read_text()
print("Helper contract passed")
