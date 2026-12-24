"""Verify the actual APK manifest decoded by SDK apkanalyzer; fail on new surfaces."""
import sys
import xml.etree.ElementTree as ET

root = ET.parse(sys.stdin).getroot()
a = "{http://schemas.android.com/apk/res/android}"
pkg = "com.goreecloud.androidaccess"
assert root.get("package") == pkg
own = pkg + ".DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
uses = [x.get(a+"name") for x in root if x.tag.startswith("uses-permission")]
assert sorted(uses) == sorted(["android.permission.POST_NOTIFICATIONS", own]), uses
declared = root.findall("permission")
assert len(declared)==1 and declared[0].get(a+"name")==own
assert declared[0].get(a+"protectionLevel") in ("0x2","signature")
assert root.find("queries") is None
app = root.find("application")
assert app is not None
assert app.get(a+"allowBackup") == "false" and app.get(a+"usesCleartextTraffic") == "false"
assert app.get(a+"fullBackupContent") and app.get(a+"dataExtractionRules")
assert not any(app.findall(tag) for tag in ("activity-alias",))
receivers=app.findall("receiver")
assert len(receivers)==2 and receivers[0].attrib=={a+"name":pkg+".helper.StopReceiver",a+"exported":"false"}, [x.attrib for x in receivers]
assert len(receivers[0])==0
widget=receivers[1]
assert widget.get(a+"name")==pkg+".helper.AccessWidget" and widget.get(a+"exported")=="false" and widget.get(a+"permission") is None, widget.attrib
assert [y.get(a+"name") for x in widget.findall("intent-filter") for y in x]==["android.appwidget.action.APPWIDGET_UPDATE"]
assert [x.get(a+"name") for x in widget.findall("meta-data")]==["android.appwidget.provider"] and len(widget)==2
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
assert len(providers)==2
named={x.get(a+"name"):x for x in providers}
startup=named["androidx.startup.InitializationProvider"]
assert startup.get(a+"exported")=="false" and startup.get(a+"authorities")==pkg+".androidx-startup"
helper=named[pkg+".helper.HelperProvider"]
assert helper.attrib=={a+"name":pkg+".helper.HelperProvider",a+"authorities":pkg+".helper",a+"exported":"true",a+"permission":"android.permission.DUMP"}, helper.attrib
assert len(helper)==0
print("Packaged APK contract passed: launcher and DUMP-protected helper provider exported, everything else internal, notification permission only")
