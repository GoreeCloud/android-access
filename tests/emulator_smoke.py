"""Local read-only QA AVD smoke test. Never target a physical device."""
import argparse
import pathlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET

from host_transport import HIDES_DEBUGGING
from ui_hierarchy import ancestry, blank_capture, dark_status_icons, effectively_enabled, labelled_choice, system_dialog_wait

PKG = "com.goreecloud.androidaccess"

def main():
    p = argparse.ArgumentParser()
    p.add_argument("--adb", required=True)
    p.add_argument("--serial", required=True)
    p.add_argument("--apk", type=pathlib.Path, required=True)
    p.add_argument("--evidence", type=pathlib.Path, required=True)
    args = p.parse_args()
    if not re.fullmatch(r"emulator-[0-9]+", args.serial):
        raise SystemExit("Only a disposable, authorized local emulator is permitted.")
    if not args.apk.is_file():
        raise SystemExit("APK missing")
    def adb(*cmd):
        return subprocess.check_output([args.adb, "-s", args.serial, *cmd], timeout=30)
    if adb("shell", "getprop", "ro.boot.qemu").strip() != b"1" and adb("shell", "getprop", "ro.kernel.qemu").strip() != b"1":
        raise SystemExit("Emulator identity not verified")
    args.evidence.mkdir(parents=True, exist_ok=False)
    latest = {}
    def nodes():
        output = adb("shell", "uiautomator", "dump", "/data/local/tmp/android-access-smoke.xml")
        if b"dumped to" not in output.lower():
            raise subprocess.SubprocessError("UI hierarchy not available")
        raw = adb("exec-out", "cat", "/data/local/tmp/android-access-smoke.xml")
        (args.evidence / "last-ui.xml").write_bytes(raw)
        latest["root"] = ET.fromstring(raw)
        return list(latest["root"].iter("node"))
    def label(n):
        return " ".join(filter(None, [n.get("text"), n.get("content-desc")]))
    def wait(s, tries=6, exact=False, scroll=False):
        last = []
        for _ in range(tries):
            try:
                last = nodes()
                for n in last:
                    if n.get("package") == PKG and (label(n) == s if exact else s in label(n)):
                        return n
            except (subprocess.SubprocessError, ET.ParseError):
                last = []
            if scroll and any(n.get("package") == PKG for n in last):
                size = adb("shell", "wm", "size").decode()
                dimensions = re.findall(r"(\d+)x(\d+)", size)
                if dimensions:
                    w, h = map(int, dimensions[-1])
                    adb("shell", "input", "swipe", str(w//2), str(h*3//5), str(w//2), str(h//4), "350")  # Above the buttons that stay in place.
            time.sleep(0.5)
        # Do not print other apps' UI text.
        print("Packages observed:", sorted({n.get("package", "") for n in last}), flush=True)
        print("System dialog text:", [label(n) for n in last if n.get("package")=="android" and label(n)], flush=True)
        print("Android Access labels:", [label(n) for n in last if n.get("package")==PKG and label(n)], flush=True)
        raise AssertionError("Missing expected UI: " + s)
    def control_enabled(s):
        # A Compose label reports enabled even when its button is not; include its containers.
        node = wait(s, exact=True, scroll=True)
        states = [(n.get("class", "").rsplit(".", 1)[-1], n.get("enabled")) for n in ancestry(latest["root"], node)[:3]]
        print("Control state, label first:", s, states, flush=True)
        return effectively_enabled(latest["root"], node)
    def settle(when):
        """Startup only: let the emulator's own system recover. Never dismisses a dialog about this app."""
        for _ in range(12):
            try:
                current = nodes()
            except (subprocess.SubprocessError, ET.ParseError):
                time.sleep(1)
                continue
            button = system_dialog_wait(current, "Android Access")
            if button is None:
                return
            print("System dialog", when + ":", [label(n) for n in current if n.get("package") == "android" and label(n)], flush=True)
            left, top, right, bottom = map(int, re.findall(r"\d+", button.get("bounds")))
            adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))
            time.sleep(3)
        raise AssertionError("The emulator did not settle " + when)
    def check_choice(s):
        node = wait(s, exact=True, scroll=True)
        assert labelled_choice(latest["root"], node), "Choice is not joined to its label: " + s
    def chosen(s):
        node = wait(s, exact=True, scroll=True)
        return any(n.get("checkable") == "true" and n.get("checked") == "true" for n in ancestry(latest["root"], node))
    def check_status_icons(dark, when):
        for _ in range(4):
            dump = adb("shell", "dumpsys", "window", "windows").decode(errors="replace")
            actual = dark_status_icons(dump, PKG + "/" + PKG + ".MainActivity")
            if actual == dark:
                print("Status bar icons", "dark" if dark else "light", "with app", when, flush=True)
                return
            time.sleep(0.5)
        raise AssertionError("Status bar icons do not suit the app when " + when)
    def check_capture(blocked, when):
        if HIDES_DEBUGGING:
            print("Screen capture", when, "not checked: this image cannot draw it", flush=True)
            return
        for _ in range(6):
            try:
                right = blank_capture(adb("exec-out", "screencap")) == blocked
            except ValueError:
                right = False  # An incomplete picture proves nothing either way. Take another.
            if right:
                print("Screen capture", "blank" if blocked else "visible", when, flush=True)
                return
            time.sleep(0.5)
        raise AssertionError("Screen capture is not " + ("blank " if blocked else "visible ") + when)
    def tap(s, scroll=False):
        n=wait(s, exact=True, scroll=scroll)
        bounds=list(map(int,re.findall(r"\d+",n.get("bounds",""))))
        if len(bounds)!=4 or bounds[0]>=bounds[2] or bounds[1]>=bounds[3]:
            raise AssertionError("Invalid target bounds: "+s)
        adb("shell","input","tap",str((bounds[0]+bounds[2])//2),str((bounds[1]+bounds[3])//2))
        time.sleep(.5)
    def launch():
        result=adb("shell","am","start","-W","-n",PKG+"/.MainActivity").decode(errors="replace")
        print(result,flush=True)
        if "Status: ok" not in result:
            raise AssertionError("Activity launch not confirmed")
    try:
        print("API",adb("shell","getprop","ro.build.version.sdk").decode().strip(),flush=True)
        adb("shell","input","keyevent","KEYCODE_WAKEUP")
        # Dismiss only the ordinary keyguard on the disposable QA emulator; no credential bypass.
        adb("shell","wm","dismiss-keyguard")
        # A light phone and a dark app is the case where bar icons can become unreadable.
        if b"night mode: no" not in adb("shell","cmd","uimode","night").lower():
            adb("shell","cmd","uimode","night","no")
        settle("before install")
        print(adb("install","-r",str(args.apk)).decode(),flush=True)
        launch()
        settle("after first launch")
        wait("Step 1 of 3", tries=20); tap("Continue"); wait("You say yes. You pull the plug.")
        tap("Continue"); wait("Step 3 of 3"); tap("Skip")
        wait("Start here", exact=True)
        assert not any("Nothing has access" in label(n) for n in nodes()), "A screen reader can leave the tip"
        tap("Got it"); wait("Nothing has access")
        check_status_icons(False, "dark")
        check_capture(True, "on first use")
        (args.evidence / "home.png").write_bytes(adb("exec-out","screencap","-p"))
        for destination in ("Home", "Apps", "Activity", "Tools", "Settings"):
            wait(destination, exact=True)
        tap("Home"); wait("Nothing has access")
        print("PASS setup guide, five labeled primary destinations and repeated Home selection", flush=True)
        tap("Tools"); wait("All good")
        wait("0.1.0-alpha.30", exact=True); wait("2", exact=True); wait("Never asked for", exact=True)
        tap("Check again"); wait("All good"); print("PASS own-app check and visible build version",flush=True)
        tap("Start without a computer", scroll=True); wait("Not possible yet")
        wait("Debugging is allowed here", scroll=True); wait("Wireless start in the app", scroll=True)
        tap("Back"); wait("All good")
        print("PASS starting without a computer remains impossible",flush=True)
        # Nonexported inspection service must reject an ordinary shell caller.
        result = subprocess.run([args.adb, "-s", args.serial, "shell", "am", "startservice",
                                 "-n", PKG + "/.InspectionService"],
                                capture_output=True, text=True, timeout=20)
        message = (result.stdout + result.stderr).lower()
        assert "not exported" in message or "permission denial" in message, "External service start was not explicitly denied"
        print("PASS nonexported inspection service rejects external start",flush=True)
        # A new process is locked, and nothing starts by itself.
        tap("Activity"); wait("Nothing has happened yet")
        tap("Apps"); tap("Start practice"); wait("Made-up shop", exact=True)
        ask = "Ask: Made-up shop, Phone details"; read = "Read: Made-up shop, Phone details"
        assert not any(label(n) == read for n in nodes()), "Nothing may be readable before a yes"
        tap(ask); wait("Let Made-up shop read phone details?")
        node = wait("5 minutes", exact=True)
        assert node.get("checkable") == "true", "The time is not announced as a choice"
        tap("Allow"); wait("One read", exact=True)
        tap(read); wait("That was its one read"); wait(ask, exact=True)
        print("PASS consent and single-use read",flush=True)
        tap(ask); tap("Don't allow"); wait(ask, exact=True)
        tap(ask); tap("15 minutes"); tap("Allow")
        wait("You hold the plug", exact=True); tap("Got it")
        wait(read, exact=True); wait("14:")
        tap("Unplug: Made-up shop, Phone details"); wait(ask, exact=True)
        print("PASS refusing, a longer time and unplugging", flush=True)
        tap("Activity"); wait("You said no to Made-up shop", scroll=True)
        tap("Home"); tap("Activity"); wait("You unplugged Made-up shop")
        tap("Refused"); wait("You said no to Made-up shop")
        assert not any("You gave" in label(n) for n in nodes()), "The filter shows something else"
        tap("Allowed"); wait("Made-up shop read phone details", scroll=True)
        tap("Home"); tap("Activity"); wait("You unplugged Made-up shop")
        tap("Search activity"); adb("shell","input","text","NoMatchQA")
        adb("shell","input","keyevent","KEYCODE_BACK")
        wait("Nothing here matches.")
        print("PASS activity filters and search", flush=True)
        tap("Home"); wait("Practice is running"); tap("Apps"); tap("Lock"); wait("Locked", exact=True)
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch()
        wait("Locked", exact=True); tap("Unlock"); wait("Start practice")
        print("PASS lock holds across background",flush=True)
        tap("Start practice"); tap(ask); tap("Allow"); wait(read, exact=True)
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch()
        wait("Start practice")
        print("PASS leaving the app ends every practice access",flush=True)
        adb("shell","am","force-stop",PKG); launch()
        wait("Nothing has access"); tap("Activity"); wait("Nothing has happened yet")
        tap("Tools"); wait("All good")
        print("PASS a new process starts empty, and its own check connects again",flush=True)
        tap("Settings")
        if HIDES_DEBUGGING:
            wait("Hold an empty spot on your home screen to add it")
        else:
            wait("See it at a glance", exact=True); tap("Got it"); wait("Home screen widget", exact=True)
        print("PASS tips point at real controls and show once", flush=True)
        wait("Look", exact=True); wait("0.1.0-alpha.30, still in development", scroll=True); wait("This app uses no AI yet")
        tap("Support", scroll=True); wait("Report a security problem"); tap("Report a bug"); wait("In a few words")
        print("PASS support discovery and report editor",flush=True)
        tap("In a few words")
        adb("shell","input","text","KeepDraftQA")
        adb("shell","input","keyevent","KEYCODE_BACK")
        wait("KeepDraftQA")
        tap("Back"); wait("Throw this report away?")
        tap("Keep"); wait("KeepDraftQA")
        tap("Back"); wait("Throw this report away?")
        tap("Throw away"); wait("Report a security problem")
        tap("Report a bug"); wait("In a few words")
        assert not any("KeepDraftQA" in label(n) for n in nodes() if n.get("package") == PKG)
        print("PASS explicit report discard confirmation and fresh draft",flush=True)
        assert not control_enabled("Read it over"), "An empty report must not go on"
        # Only synthetic text, never share to a destination.
        for field, value in (("In a few words","SyntheticQA"),("What did you do?","OpenPractice"),("What happened?","PracticeOnly")):
            tap(field, scroll=True)
            adb("shell","input","text",value)
            adb("shell","input","keyevent","KEYCODE_BACK")
            wait(value, scroll=True)
        check_choice("Add app and Android version")
        print("PASS choices are joined to their labels", flush=True)
        tap("Read it over")
        wait("Nothing has been sent."); wait("SyntheticQA")
        print("PASS local support preview",flush=True)
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch()
        wait("Settings", exact=True)
        tap("Support", scroll=True); tap("Report a bug"); wait("In a few words")
        assert not any("SyntheticQA" in label(n) for n in nodes() if n.get("package") == PKG)
        print("PASS support draft discarded after background",flush=True)
        # Check the local, non-sensitive appearance setting across a fresh app process.
        tap("Back"); wait("Report a security problem"); tap("Back"); wait("Look", exact=True)
        assert chosen("Moss") and not chosen("Lagoon")
        tap("Lagoon"); assert chosen("Lagoon") and not chosen("Moss")
        tap("Dark"); check_status_icons(True, "light")
        adb("shell","am","force-stop",PKG); launch(); wait("Nothing has access")
        check_status_icons(True, "light in a new process")
        tap("Settings"); wait("Look", exact=True); assert chosen("Lagoon")
        tap("Moss"); tap("Dark"); check_status_icons(False, "dark again")
        adb("shell","am","force-stop",PKG); launch(); wait("Nothing has access")
        tap("Settings"); wait("Look", exact=True); assert chosen("Moss")
        print("PASS appearance and color persist across fresh processes",flush=True)
        # Fresh process with nothing chosen yet: still blocked. Each choice must work at once.
        check_capture(True, "before any choice")
        for choice in ("Block", "Allow until I leave", "Always allow"):
            check_choice(choice)
        tap("Allow until I leave", scroll=True); check_capture(False, "after allowing until leaving")
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1)
        # Shows whether Android had already stopped the app. The choice must have ended either way.
        print("Left the app:", sorted(set(re.findall(r"mState=[A-Z]+", adb("shell","dumpsys","activity","activities").decode(errors="replace").split(PKG+"/.MainActivity",1)[-1][:6000])))[:4], flush=True)
        launch(); wait("Always allow", exact=True, scroll=True)
        check_capture(True, "after leaving and returning")
        tap("Always allow", scroll=True); check_capture(False, "after always allowing")
        wait("Hide in recent apps", scroll=True)
        adb("shell","am","force-stop",PKG); launch(); wait("Nothing has access")
        check_capture(False, "in a new process after always allowing")
        tap("Settings"); wait("Look", exact=True)
        tap("Block", scroll=True); check_capture(True, "after blocking again")
        adb("shell","am","force-stop",PKG); launch(); wait("Nothing has access")
        check_capture(True, "in a new process after blocking")
        print("PASS screenshot choices work at once and only a lasting choice is remembered", flush=True)
        tap("Practice first"); tap("Start practice"); wait("Made-up shop", exact=True)
        tap("Activity"); wait("2 of 50"); wait("Stop practice to clear this list", scroll=True)
        assert not any(label(n) == "Clear this list" for n in nodes()), "The list must not be clearable while practice runs"
        tap("Home"); tap("Stop"); wait("Practice first")
        tap("Activity"); wait("3 of 50")
        tap("Clear this list", scroll=True); wait("Clear this list?"); tap("Keep"); wait("3 of 50")
        tap("Clear this list", scroll=True); wait("Clear this list?"); tap("Clear"); wait("1 of 50")
        wait("You cleared 3 earlier entries")
        print("PASS confirmed stopped-only history clearing", flush=True)
        (args.evidence / "final.png").write_bytes(adb("exec-out","screencap","-p"))
        # Again from Settings: the first one uses the real button, and "No more tips" ends the rest for good.
        tap("Settings"); tap("Show the tips again", scroll=True); wait("Start here", exact=True)
        tap("Connect your computer"); wait("Step 1 of 3"); tap("Not now"); wait("Nothing has access")
        tap("Settings")
        # Reset cleared every tip, not only Home. A launcher that offers the widget
        # must show its tip again before the rest of Settings can be used.
        if HIDES_DEBUGGING:
            wait("Hold an empty spot on your home screen to add it")
        else:
            wait("See it at a glance", exact=True)
            assert not any(label(n) == "Show the tips again" for n in nodes()), "A screen reader can leave the widget tip"
            tap("Got it"); wait("Home screen widget", exact=True)
        tap("Show the tips again", scroll=True); wait("Start here", exact=True); tap("No more tips")
        adb("shell","am","force-stop",PKG); launch(); wait("Nothing has access"); tap("Settings"); wait("Look", exact=True)
        tap("Apps"); tap("Start practice"); tap(ask); tap("15 minutes"); tap("Allow"); wait(read, exact=True)
        print("PASS tips can be shown again, used and ended for good", flush=True)
        print("EMULATOR SMOKE PASSED",flush=True)
    except Exception:
        # Evidence is retained privately. Capture only the target app if it remains foreground.
        try:
            out=adb("shell","dumpsys","activity","activities").decode(errors="replace")
            relevant=[line.strip() for line in out.splitlines() if ("ResumedActivity" in line or "topResumedActivity" in line)]
            print("Foreground evidence:",relevant,flush=True)
            # Only a synthetic emulator is permitted above. Keep diagnostics local.
            (args.evidence / "failure-foreground.txt").write_text("\n".join(relevant))
            current = nodes()
            if current and all(n.get("package") == PKG for n in current):
                (args.evidence / "failure.png").write_bytes(adb("exec-out","screencap","-p"))
            pid=adb("shell","pidof",PKG).decode().strip()
            if pid.isdigit():
                print(adb("logcat","-d","--pid="+pid,"-s","AndroidRuntime:E").decode(errors="replace")[-3000:],flush=True)
        except (subprocess.SubprocessError, ET.ParseError, OSError):
            # Diagnostic failures must not mask the original smoke-test assertion.
            pass
        raise
if __name__=="__main__":
    main()
