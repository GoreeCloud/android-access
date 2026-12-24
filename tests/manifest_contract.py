"""Reject accidental addition of privileged or externally callable components. Every one allowed is listed exactly."""
from pathlib import Path
import xml.etree.ElementTree as ET
root=ET.parse(Path("app/src/main/AndroidManifest.xml")).getroot()
a="{http://schemas.android.com/apk/res/android}"
uses=[x.attrib for x in root if x.tag.startswith("uses-permission")]
assert uses==[{a+"name":"android.permission.POST_NOTIFICATIONS"}], uses
app=root.find("application")
assert app is not None and app.attrib[a+"allowBackup"]=="false"
assert app.attrib[a+"usesCleartextTraffic"]=="false"
assert not app.findall("activity-alias")
providers=app.findall("provider")
assert len(providers)==1 and len(providers[0])==0 and providers[0].attrib=={a+"name":".helper.HelperProvider",
    a+"authorities":"com.goreecloud.androidaccess.helper",a+"exported":"true",a+"permission":"android.permission.DUMP"}
services=app.findall("service")
assert len(services)==1 and services[0].attrib=={a+"name":".InspectionService",a+"exported":"false"}
assert len(services[0])==0
receivers=app.findall("receiver")
assert len(receivers)==3 and len(receivers[1])==0 and receivers[1].attrib=={a+"name":".helper.StopReceiver",a+"exported":"false"}
widget=receivers[2]
assert widget.attrib=={a+"name":".helper.AccessWidget",a+"exported":"false",a+"label":"@string/widget_name"}
assert [(x.tag,[y.attrib for y in x] or x.attrib) for x in widget]==[("intent-filter",[{a+"name":"android.appwidget.action.APPWIDGET_UPDATE"}]),
    ("meta-data",{a+"name":"android.appwidget.provider",a+"resource":"@xml/access_widget"})]
assert receivers[0].attrib[a+"name"]=="androidx.profileinstaller.ProfileInstallReceiver"
assert receivers[0].attrib["{http://schemas.android.com/tools}node"]=="remove"
activities=app.findall("activity")
assert len(activities)==1 and activities[0].attrib[a+"name"]==".MainActivity"
assert activities[0].attrib[a+"exported"]=="true"
print("Lab manifest contract passed")

for attr, filename in (("fullBackupContent","backup_rules"),("dataExtractionRules","data_extraction_rules")):
    assert app.attrib[a+attr]=="@xml/"+filename
    rules=ET.parse(Path("app/src/main/res/xml")/(filename+".xml")).getroot()
    groups=[rules] if filename=="backup_rules" else [rules.find("cloud-backup"),rules.find("device-transfer")]
    domains={"root","file","database","sharedpref","external","device_root","device_file","device_database","device_sharedpref"}
    for group in groups:
        assert group is not None
        assert {x.attrib["domain"] for x in group.findall("exclude") if x.attrib["path"]=="."}==domains
print("Backup exclusion contracts passed")
