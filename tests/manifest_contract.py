"""Reject accidental addition of privileged or externally callable components to the lab."""
from pathlib import Path
import xml.etree.ElementTree as ET
root=ET.parse(Path("app/src/main/AndroidManifest.xml")).getroot()
a="{http://schemas.android.com/apk/res/android}"
assert not any(x.tag.startswith("uses-permission") for x in root), "Lab requests permissions"
app=root.find("application")
assert app is not None and app.attrib[a+"allowBackup"]=="false"
assert app.attrib[a+"usesCleartextTraffic"]=="false"
assert not any(app.findall(tag) for tag in ("service","provider","receiver","activity-alias"))
activities=app.findall("activity")
assert len(activities)==1 and activities[0].attrib[a+"name"]==".MainActivity"
assert activities[0].attrib[a+"exported"]=="true"
print("Lab manifest contract passed")
