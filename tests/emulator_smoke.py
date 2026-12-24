"""Local read-only QA AVD smoke test. Never target a physical device."""
import argparse
import pathlib
import re
import subprocess
import time
import xml.etree.ElementTree as ET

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
                    adb("shell", "input", "swipe", str(w//2), str(h*3//4), str(w//2), str(h//3), "350")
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
        for _ in range(6):
            if blank_capture(adb("exec-out", "screencap")) == blocked:
                print("Screen capture", "blank" if blocked else "visible", when, flush=True)
                return
            time.sleep(0.5)
        raise AssertionError("Screen capture is not " + ("blank " if blocked else "visible ") + when)
    def tap(s, scroll=False):
        n=wait(s, exact=True, scroll=scroll or s in ("Refresh diagnostics", "Review", "Test read", "Dismiss result", "Close inspection"))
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
        wait("Continue setup", tries=20); tap("Continue setup"); wait("Explore safely"); tap("Finish setup")
        wait("The demo uses made-up apps")
        wait("LOCAL POLICY LAB · 0.1.0-alpha.25", exact=True)
        check_status_icons(False, "dark")
        check_capture(True, "on first use")
        print("PASS visible build version matches expected package version", flush=True)
        (args.evidence / "home.png").write_bytes(adb("exec-out","screencap","-p"))
        wait("Recovery required"); tap("Confirm recovery"); wait("Ready to explore")
        for destination in ("Home", "Apps", "Activity", "Tools", "Settings"):
            wait(destination, exact=True)
        tap("Home"); wait("Ready to explore")
        print("PASS five labeled primary destinations and repeated Home selection", flush=True)
        tap("Tools"); wait("Access Doctor")
        tap("Refresh diagnostics"); wait("Installed build: 0.1.0-alpha.25 (25)")
        wait("Runtime API: 36"); wait("Declared permissions: 2"); tap("Close inspection"); wait("Local inspection service: connected", scroll=True); print("PASS own-app diagnostics",flush=True)
        tap("Home"); tap("Tools"); wait("Access Doctor")
        tap("Activation readiness", scroll=True)
        wait("Read-only check for starting without a computer"); wait("Android API: 36")
        wait("Debugging enabled and pairing status: not verified", scroll=True)
        wait("Blocked:", scroll=True)
        tap("Close readiness", scroll=True)
        print("PASS read-only activation readiness remains blocked",flush=True)
        # Nonexported inspection service must reject an ordinary shell caller.
        result = subprocess.run([args.adb, "-s", args.serial, "shell", "am", "startservice",
                                 "-n", PKG + "/.InspectionService"],
                                capture_output=True, text=True, timeout=20)
        message = (result.stdout + result.stderr).lower()
        assert "not exported" in message or "permission denial" in message, "External service start was not explicitly denied"
        print("PASS nonexported inspection service rejects external start",flush=True)
        tap("Home")
        tap("Start simulation"); wait("Simulation active")
        tap("Apps"); wait("Fictional clients"); tap("Review"); wait("Review expires in")
        check_choice("5 minutes")
        tap("Approve demo"); wait("One operation")
        tap("Test read"); wait("Fictional result"); wait("One-use grant consumed")
        tap("Dismiss result")
        tap("Test read"); wait("Demo read denied"); wait("No valid demo grant")
        tap("Dismiss result")
        # A second one-operation grant is still active here, so the overview must show it.
        tap("Review"); wait("Review expires in"); tap("Approve demo"); wait("One operation")
        tap("Home"); tap("View demo sessions", scroll=True); wait("Access Sessions")
        wait("Active demo sessions: 1"); wait("One operation remaining"); wait("Expires in 0m")
        tap("Close sessions")
        print("PASS active session overview shows the granted operation", flush=True)
        tap("Activity"); wait("Access Timeline")
        wait("Filter: All events", scroll=True); tap("Filter: All events"); wait("Event category")
        tap("Allowed (1)"); wait("Showing 1 of", scroll=True); wait("Allowed fictional read", scroll=True)
        tap("Home"); tap("Activity"); wait("Access Timeline")
        tap("Search demo events", scroll=True); adb("shell","input","text","NoMatchQA")
        adb("shell","input","keyevent","KEYCODE_BACK")
        wait("Filter: All events", scroll=True); wait("No matching demo events.", scroll=True)
        tap("Reset timeline filters", scroll=True); wait("Allowed fictional read", scroll=True)
        print("PASS timeline category selection, empty search and filter reset", flush=True)
        print("PASS consent and single-use read",flush=True)
        tap("Home"); tap("Lockdown"); wait("Lockdown enabled")
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch()
        wait("Lockdown enabled"); tap("Clear lockdown"); wait("Ready to explore")
        print("PASS lockdown across background",flush=True)
        tap("Start simulation")
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch()
        wait("Ready to explore")
        print("PASS foreground revocation",flush=True)
        tap("Lockdown"); wait("Lockdown enabled")
        adb("shell","am","force-stop",PKG); launch()
        wait("Recovery required"); tap("Confirm recovery"); wait("Ready to explore")
        print("PASS process restart recovery gate",flush=True)
        tap("Tools"); wait("Access Doctor")
        tap("Refresh diagnostics"); wait("Installed build: 0.1.0-alpha.25 (25)")
        tap("Close inspection"); wait("Local inspection service: connected", scroll=True)
        print("PASS inspection reconnect after process restart",flush=True)
        tap("Settings"); wait("Preferences"); tap("Support"); wait("Help and troubleshooting")
        wait("Report a vulnerability privately"); tap("Report a bug"); wait("Summary")
        wait("Steps to reproduce")
        print("PASS support discovery and report editor",flush=True)
        tap("Summary")
        adb("shell","input","text","KeepDraftQA")
        adb("shell","input","keyevent","KEYCODE_BACK")
        wait("KeepDraftQA")
        tap("Back")
        wait("Discard unfinished report?")
        tap("Keep editing"); wait("KeepDraftQA")
        tap("Back"); wait("Discard unfinished report?")
        tap("Discard report"); wait("Help and troubleshooting")
        tap("Report a bug"); wait("Summary")
        assert not any("KeepDraftQA" in label(n) for n in nodes() if n.get("package") == PKG)
        print("PASS explicit report discard confirmation and fresh draft",flush=True)
        # Only synthetic text, never share to a destination.
        for field, value in (("Summary","SyntheticQA"),("Steps to reproduce","OpenLab"),("Actual behavior","DemoOnly")):
            tap(field, scroll=True)
            adb("shell","input","text",value)
            adb("shell","input","keyevent","KEYCODE_BACK")
            wait(value, scroll=True)
        check_choice("Include optional own-app build details")
        print("PASS choices are joined to their labels", flush=True)
        tap("Preview report",scroll=True)
        wait("Review report"); wait("SyntheticQA")
        print("PASS local support preview",flush=True)
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch()
        wait("Preferences")
        tap("Support"); tap("Report a bug"); wait("Summary")
        visible = nodes()
        assert not any("SyntheticQA" in label(n) for n in visible if n.get("package") == PKG)
        print("PASS support draft discarded after background",flush=True)
        # Check the local, non-sensitive appearance setting across a fresh app process.
        tap("Back"); wait("Help and troubleshooting"); tap("Back"); wait("Preferences")
        wait("Current appearance: Dark")
        wait("Current accent: Moss")
        tap("Choose accent", scroll=True); wait("Shared accent")
        tap("Lagoon"); wait("Current accent: Lagoon", scroll=True)
        tap("Dark appearance", scroll=True); wait("Current appearance: Light", scroll=True)
        check_status_icons(True, "light")
        adb("shell","am","force-stop",PKG); launch()
        wait("Recovery required")
        tap("Settings"); wait("Preferences"); wait("Current appearance: Light",scroll=True)
        wait("Current accent: Lagoon", scroll=True)
        tap("Choose accent", scroll=True); wait("Shared accent")
        tap("Moss"); wait("Current accent: Moss", scroll=True)
        tap("Dark appearance",scroll=True); wait("Current appearance: Dark",scroll=True)
        adb("shell","am","force-stop",PKG); launch()
        wait("Recovery required"); tap("Settings"); wait("Current appearance: Dark",scroll=True)
        wait("Current accent: Moss", scroll=True)
        print("PASS local appearance persists across fresh processes without clearing recovery",flush=True)
        print("PASS local shared accent selection persists with recovery gate",flush=True)
        # Fresh process with nothing chosen yet: still blocked. Each choice must work at once.
        check_capture(True, "before any choice")
        tap("Home"); tap("Settings"); wait("Screenshots", exact=True, scroll=True)
        for choice in ("Block screenshots", "Allow until I leave", "Always allow"):
            check_choice(choice)
        tap("Allow until I leave", scroll=True); check_capture(False, "after allowing until leaving")
        adb("shell","input","keyevent","KEYCODE_HOME"); time.sleep(1); launch(); wait("Always allow", exact=True, scroll=True)
        check_capture(True, "after leaving and returning")
        tap("Always allow", scroll=True); check_capture(False, "after always allowing")
        wait("Hide in recent apps", scroll=True)
        adb("shell","am","force-stop",PKG); launch(); wait("Recovery required")
        check_capture(False, "in a new process after always allowing")
        tap("Settings"); wait("Preferences")
        tap("Block screenshots", scroll=True); check_capture(True, "after blocking again")
        adb("shell","am","force-stop",PKG); launch(); wait("Recovery required")
        check_capture(True, "in a new process after blocking")
        print("PASS screenshot choices work at once and only a lasting choice is remembered", flush=True)
        tap("Home"); wait("Recovery required"); tap("Confirm recovery"); wait("Ready to explore")
        tap("Start simulation"); wait("Simulation active")
        tap("Activity"); wait("History capacity: 2 of 50")
        assert not control_enabled("Clear demo history"), "Active history clear must be disabled"
        tap("Clear demo history", scroll=True)
        assert not any("Clear fictional history?" in label(n) for n in nodes()), "Active history clear must not open"
        tap("Home"); tap("Stop and revoke all"); wait("Ready to explore")
        tap("Activity"); wait("History capacity: 3 of 50")
        assert control_enabled("Clear demo history"), "Stopped history clear must be enabled"
        tap("Clear demo history", scroll=True); wait("Clear fictional history?")
        tap("Keep history"); wait("History capacity: 3 of 50")
        tap("Clear demo history", scroll=True); wait("Clear fictional history?")
        tap("Clear history"); wait("Demo history cleared.")
        wait("Showing 1 of 1 demo events", scroll=True)
        wait("Demo history cleared (3 prior events)", scroll=True)
        tap("Home"); wait("Ready to explore")
        print("PASS confirmed stopped-only fictional history clearing", flush=True)
        tap("View demo sessions", scroll=True); wait("Access Sessions")
        wait("Active demo sessions: 0"); wait("No active demo sessions.")
        tap("Close sessions")
        print("PASS read-only stopped session overview", flush=True)
        (args.evidence / "final.png").write_bytes(adb("exec-out","screencap","-p"))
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
