"""Verify the actual APK manifest decoded by SDK apkanalyzer; fail on new surfaces."""
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.stdin).getroot()
a = "{http://schemas.android.com/apk/res/android}"
pkg = "com.goreecloud.androidaccess"
assert root.get("package") == pkg
own = pkg + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
uses = [x.get(a+"name") for x in root if x.tag.startswith("uses-permission")]
assert uses == [own], uses
declared = root.findall("permission")
assert len(declared)==1 and declared[0].get(a+"name")==own
assert declared[0].get(a+"protectionLevel") in ("0x2","signature")
assert root.find("queries") is None
app = root.find("application")
assert app is not None
assert app.get(a+"allowBackup") == "false" and app.get(a+"usesCleartextTraffic") == "false"
assert app.get(a+"fullBackupContent") and app.get(a+"dataExtractionRules")
assert not any(app.findall(tag) for tag in ("receiver","activity-alias"))
services=app.findall("service")
assert len(services)==1 and services[0].attrib=={a+"name":pkg+".InspectionService",a+"exported":"false"}, [x.attrib for x in services]
assert len(services[0])==0
activities=app.findall("activity")
assert len(activities)==1 and activities[0].get(a+"name")==pkg+".MainActivity"
assert activities[0].get(a+"exported")=="true"
filters=activities[0].findall("intent-filter")
assert len(filters)==1
assert [x.get(a+"name") for x in filters[0].findall("action")]==["android.intent.action.MAIN"]
assert [x.get(a+"name") for x in filters[0].findall("category")]==["android.intent.category.LAUNCHER"]
providers=app.findall("provider")
assert len(providers)==1 and providers[0].get(a+"name")=="androidx.startup.InitializationProvider"
assert providers[0].get(a+"exported")=="false"
assert providers[0].get(a+"authorities")==pkg+".androidx-startup"
print("Packaged APK contract passed: launcher only exported, one internal inspection service, internal startup provider, signature-scoped permission")
