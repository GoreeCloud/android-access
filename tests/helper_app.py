"""Use the computer helper in the real app, on the disposable hosted emulator.

This script plays the person, who taps what the screen shows, and the computer, which
starts the helper through ADB. Another app tries to get in with the right code.
"""
import argparse
import json
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import time
import traceback
import xml.etree.ElementTree as ET

from helper_lab import HELPER, OTHER, Host
from host_transport import API, HIDES_DEBUGGING, SERIAL, Refused, Session, platform_tools, require
from ui_hierarchy import system_dialog_wait

APP = "com.goreecloud.androidaccess"
DUMP = "/data/local/tmp/android-access-helper.xml"
PREFERENCES = """<?xml version='1.0' encoding='utf-8' standalone='yes' ?>
<map>
    <boolean name="setup_complete" value="true" />
    <boolean name="dark_appearance" value="%s" />
    <string name="screenshot_mode">ALWAYS</string>
</map>
"""
# In dp, the middle of Stop everything on the wide widget. WidgetWall puts that widget at 24, 60.
WIDGET_STOP = (239, 185)
RUNNING = "app_process /system/bin " + HELPER


def read_code(description):
    """The code as a screen reader hears it."""
    match = re.fullmatch(r"Code ([A-HJKMNP-Z2-9](?: [A-HJKMNP-Z2-9]){7})", description)
    require(match is not None, "unreadable-code")
    return match.group(1).replace(" ", "")


class Person:
    def __init__(self, host):
        self.host = host

    def nodes(self):
        for _ in range(8):
            try:
                self.host.shell("rm", "-f", DUMP)
                self.host.shell("uiautomator", "dump", DUMP)
                found = list(ET.fromstring(self.host.run(("-s", SERIAL, "exec-out", "cat", DUMP), 20, limit=1 << 21)).iter("node"))
            except (Refused, ET.ParseError):
                time.sleep(1)
                continue
            wait = system_dialog_wait(found, "Android Access")
            if wait is None:
                return found
            print("Pressing Wait on an emulator dialog", flush=True)
            self.touch(wait)
            time.sleep(3)
        raise Refused("the emulator's screen could not be read")

    @staticmethod
    def words(node):
        return [text for text in (node.get("text"), node.get("content-desc")) if text]

    def look(self, text, nodes=None):
        """The node with exactly this text, or None."""
        return next((n for n in (nodes or self.nodes()) if text in self.words(n)), None)

    def see(self, text, seconds=30):
        deadline = time.monotonic() + seconds
        while True:
            nodes = self.nodes()
            node = self.look(text, nodes)
            if node is not None:
                return node
            if time.monotonic() >= deadline:
                shown = [w for n in nodes if n.get("package") == APP for w in self.words(n)]
                raise Refused(f"not on screen: {text}; shown: {[w for w in shown if not w.startswith('Code ')][:30]}")
            time.sleep(0.4)

    @staticmethod
    def middle(node):
        left, top, right, bottom = map(int, re.findall(r"-?\d+", node.get("bounds")))
        require(left < right and top < bottom, "nothing to touch")
        return (left + right) // 2, (top + bottom) // 2

    def touch(self, node):
        self.host.shell("input", "tap", *map(str, self.middle(node)))

    def tap(self, text, seconds=30):
        self.touch(self.see(text, seconds))
        time.sleep(0.6)

    def open_notices(self):
        """Leave the app and pull down the notifications."""
        self.host.shell("input", "keyevent", "KEYCODE_HOME")
        time.sleep(2)
        self.host.shell("cmd", "statusbar", "expand-notifications")
        for _ in range(20):
            if "NotificationShade" in self.host.shell("dumpsys", "window", "displays", "|", "grep", "mCurrentFocus"):
                return
            time.sleep(0.5)
        raise Refused("the notifications did not open")

    def code(self):
        for _ in range(20):
            for node in self.nodes():
                for text in self.words(node):
                    if text.startswith("Code ") and len(text) == 20:
                        return read_code(text)
            time.sleep(0.5)
        raise Refused("no code on screen")


class Flow:
    def __init__(self, host):
        self.host = host
        self.person = Person(host)
        self.done = []

    def passed(self, name):
        self.done.append(name)
        print("PASS", name, flush=True)

    def launch(self):
        require("Status: ok" in self.host.shell("am", "start", "-W", "-n", APP + "/.MainActivity", seconds=60), "launch-failed")
        time.sleep(1)

    def notice(self):
        for attempt in range(3):
            try:
                text = self.host.run(("-s", SERIAL, "shell", "dumpsys", "notification", "--noredact"), 30, limit=1 << 22)
                break
            except Refused:
                # Android answers this with an error now and then on a busy emulator. It only reads.
                if attempt == 2: raise
                time.sleep(1)
        return any(APP in part and "Helper running" in part for part in text.split("NotificationRecord(")[1:])

    def until_notice(self, wanted, seconds=20):
        deadline = time.monotonic() + seconds
        while self.notice() is not wanted:
            require(time.monotonic() < deadline, "notification " + ("missing" if wanted else "still shown"))
            time.sleep(0.5)

    def plug(self, connected):
        self.host.shell("dumpsys", "battery", *(("set", "usb", "1") if connected else ("unplug",)))

    def ask(self):
        """From Home to a helper that waits for a yes."""
        self.person.tap("Connect your computer")
        self.person.tap("Get my code")
        helper = self.host.start(self.person.code())
        helper.expect("HELPER joined")
        self.person.see("Let your computer read three things?")
        return helper

    def allowed(self):
        helper = self.ask()
        self.person.tap("Allow")
        self.person.see("Helper running")
        self.person.see("Shell")
        return helper

    def ended(self, helper, *words):
        helper.expect(*words, seconds=60)
        self.host.until(False, RUNNING)

    def run(self):
        person, host = self.person, self.host
        host.shell("pm", "clear", APP)
        for command in (("pm", "revoke", OTHER, "android.permission.DUMP"), ("input", "keyevent", "KEYCODE_WAKEUP"), ("wm", "dismiss-keyguard")):
            host.shell(*command)
        self.plug(False)
        self.launch()
        person.tap("Continue"); person.tap("Continue"); person.tap("Skip")
        person.see("Start here"); person.tap("No more tips")  # None may come back in the rest of this run.

        person.tap("Connect your computer")
        person.see("USB debugging"); person.see("Plug it in")
        # The emulator has it on. An image that hides that must not make the app say it is off.
        person.see("Check it" if HIDES_DEBUGGING else "On")
        require(person.look("Get my code") is None, "a code was offered without a cable")
        self.plug(True)
        person.see("Connected"); person.tap("Get my code")
        self.passed("code_only_when_connected")

        code = person.code()
        host.other_app(code, "blocked by permission", APP + ".helper")
        host.shell("pm", "grant", OTHER, "android.permission.DUMP")
        host.other_app(code, "refused not-shell-user", APP + ".helper")
        require(person.code() == code, "another app used up the code")
        self.passed("other_app_refused_with_right_code")

        host.start(("B" if code[0] == "A" else "A") + code[1:]).expect("HELPER ended refused wrong-code")
        person.see("Wrong code"); person.see("Nothing was allowed.")
        host.start(code).expect("HELPER ended refused no-offer")
        self.passed("wrong_code_ends_the_code")

        person.tap("New code")
        fresh = person.code()
        require(fresh != code, "the code was reused")
        helper = host.start(fresh)
        helper.expect("HELPER joined")
        person.see("Let your computer read three things?")
        host.start(fresh).expect("HELPER ended refused no-offer")
        time.sleep(4)
        require(self.notice() is False and host.running(RUNNING), "helper did not simply wait")
        person.tap("Don't allow")
        self.ended(helper, "HELPER ended refused denied")
        person.see("Connect your computer")
        self.passed("nothing_without_a_yes")

        helper = self.ask()
        person.tap("1 hour"); person.tap("Allow")
        # Android's own question, asked once. It belongs to the system, so match its button by ID.
        for _ in range(20):
            button = next((n for n in person.nodes() if n.get("resource-id", "").endswith("permission_allow_button")), None)
            if button is not None:
                break
            time.sleep(0.5)
        require(button is not None, "notification question missing")
        person.touch(button)
        person.see("Helper running")
        for text in ({36: "16", 37: "17"}[API], "Owner", "Shell"):
            person.see(text)
        self.until_notice(True)
        self.passed("three_answers_after_a_yes")

        host.shell("input", "keyevent", "KEYCODE_HOME")
        time.sleep(20)
        require(host.running(RUNNING) and self.notice(), "session did not survive in the background")
        self.launch()
        person.see("Helper running")
        person.tap("Settings"); person.see("Look"); person.tap("Stop everything")
        self.ended(helper, "HELPER ended refused stopped")
        person.see("Nothing is running")
        self.until_notice(False)
        person.tap("Done"); person.see("Connect your computer")
        self.passed("stop_from_any_screen")

        if HIDES_DEBUGGING:
            print("stop_from_the_notification not checked: this image has no notification panel", flush=True)
        else:
            helper = self.allowed()
            self.until_notice(True)
            person.open_notices()
            # Two words with a space, so quote them for the shell on the device.
            host.ask_other("pressed", "-e", "press", "'Stop everything'")
            host.shell("cmd", "statusbar", "collapse")
            self.ended(helper, "HELPER ended refused stopped")
            self.launch()
            person.see("Nothing is running"); person.tap("Start again")
            person.see("USB debugging"); person.tap("Not now")
            self.passed("stop_from_the_notification")

        host.shell("appwidget", "grantbind", "--package", OTHER, "--user", "0")
        helper = self.allowed()
        require("Status: ok" in host.shell("am", "start", "-W", "-n", OTHER + "/.WidgetWall", seconds=60), "no widget host")
        time.sleep(3)
        # Its clock never stands still, so its button cannot be looked up. The host puts it at a known place.
        dots = int(re.findall(r"\d+", host.shell("wm", "density"))[-1]) / 160
        host.shell("input", "tap", str(round(WIDGET_STOP[0] * dots)), str(round(WIDGET_STOP[1] * dots)))
        self.ended(helper, "HELPER ended refused stopped")
        person.see("Nothing has access")  # The widget itself says so.
        host.shell("am", "force-stop", OTHER)
        self.until_notice(False)
        self.launch()
        person.see("Nothing is running"); person.tap("Done")
        self.passed("stop_from_the_widget")

        helper = self.allowed()
        self.plug(False)
        self.ended(helper, "HELPER ended refused unplugged")
        person.see("Nothing is running")
        require(any(w.startswith("The cable was unplugged. It ran for") and w.endswith("read three things and changed nothing.")
                    for n in person.nodes() for w in person.words(n)), "wrong summary")
        person.tap("Done")
        self.plug(True)
        self.passed("unplugging_stops_it")

        helper = self.allowed()
        helper.stop()  # Ends only the computer's side, like closing its terminal.
        host.until(False, RUNNING)
        person.see("Nothing is running", 40)  # The app notices when the helper stops answering.
        person.tap("Done")
        self.passed("closing_the_computers_command_stops_it")

        helper = self.allowed()
        host.shell("pkill", "-f", "HelperMai[n]")
        person.see("Nothing is running", 60)
        self.until_notice(False)
        person.tap("Done")
        self.passed("lost_helper_is_noticed")

        helper = self.allowed()
        host.shell("am", "force-stop", APP)
        self.ended(helper, "HELPER ended app-unreachable", "HELPER ended refused no-session")
        self.launch()
        person.see("Connect your computer")
        self.until_notice(False)
        self.passed("closing_the_app_ends_the_helper")
        return {name: True for name in self.done}


class Pictures(Flow):
    """Captures each screen, for a person to look at. Screenshots are switched on only here."""

    def __init__(self, host, folder):
        super().__init__(host)
        self.folder = folder
        self.name = ""

    def take(self, name):
        time.sleep(1.2)
        picture = subprocess.run([str(self.host.adb), "-s", SERIAL, "exec-out", "screencap", "-p"], capture_output=True, timeout=30, check=True).stdout
        require(picture.startswith(b"\x89PNG") and len(picture) < 1 << 24, "no picture")
        (self.folder / f"{self.name}-{name}.png").write_bytes(picture)

    def prepare(self, look, dark, scale):
        self.name = look
        host = self.host
        host.shell("am", "force-stop", APP)
        with tempfile.NamedTemporaryFile("w", suffix=".xml") as file:
            file.write(PREFERENCES % ("true" if dark else "false"))
            file.flush()
            os.chmod(file.name, 0o644)
            host.run(("-s", SERIAL, "push", file.name, DUMP), 30)
        host.shell("run-as", APP, "mkdir", "-p", "shared_prefs")
        host.shell("run-as", APP, "cp", DUMP, "shared_prefs/appearance_and_guidance.xml")
        host.shell("settings", "put", "system", "font_scale", scale)
        self.plug(False)
        self.launch()

    def pages(self, look):
        """Every page outside the helper."""
        person = self.person
        def reach(text):
            # A swipe goes less far on a busy emulator, and large words make the page longer.
            for _ in range(8):
                if person.look(text) is not None: return
                down()
            person.see(text)
        def back(): self.host.shell("input", "keyevent", "KEYCODE_BACK"); time.sleep(0.6)
        def down(times=1):
            for _ in range(times): self.host.shell("input", "swipe", "540", "1100", "540", "400", "300")
            time.sleep(0.6)
        person.see("Start here"); require(person.look("Nothing has access") is None, "a screen reader leaves the tip"); self.take("p-tip-connect"); person.tap("Got it")
        person.see("Nothing has access"); self.take("a-home")
        person.tap("Apps"); person.see("Start practice"); self.take("b-apps-start")
        person.tap("Activity"); person.see("Nothing has happened yet"); self.take("c-activity-empty")
        person.tap("Apps"); person.tap("Start practice")
        person.tap("Ask: Made-up shop, Phone details"); person.see("Allow"); self.take("d-ask")
        person.tap("5 minutes"); person.tap("Allow")
        person.see("You hold the plug"); self.take("q-tip-unplug"); person.tap("Got it")
        person.see("Read: Made-up shop, Phone details"); self.take("e-practice")
        person.tap("Read: Made-up shop, Phone details"); person.tap("Home"); person.see("Nothing has access"); self.take("f-home-practice")
        person.tap("Activity"); person.see("Activity"); self.take("g-activity")
        person.tap("Apps"); person.tap("Lock"); person.see("Locked"); self.take("h-locked"); person.tap("Unlock")
        person.tap("Tools"); person.see("All good"); self.take("i-tools")
        down(); reach("Start without a computer")
        person.tap("Start without a computer"); person.see("Not possible yet"); self.take("j-without-computer"); person.tap("Back")
        person.tap("Settings"); person.see("See it at a glance"); self.take("r-tip-widget"); person.tap("Got it"); person.see("Look"); self.take("k-settings"); down(3); reach("Show the tips again"); self.take("l-settings-end")
        person.tap("See the setup guide again")
        for step in "123":
            person.see(f"Step {step} of 3"); self.take(f"m-setup-{step}")
            person.tap("Continue" if step != "3" else "Skip")
        person.tap("Settings"); person.see("Look"); down(3); reach("Support"); person.tap("Support"); person.see("Report a bug"); self.take("n-support")
        person.tap("Report a bug"); person.see("In a few words"); self.take("o-report"); back(); person.see("Report a security problem")
        person.tap("Back"); person.tap("Home")

    def widget(self, name):
        """The widget in every size, in a test-only app that stands in for the home screen."""
        require("Status: ok" in self.host.shell("am", "start", "-W", "-n", OTHER + "/.WidgetWall", seconds=60), "no widget host")
        time.sleep(2); self.take(name)
        self.host.shell("input", "keyevent", "KEYCODE_BACK"); time.sleep(1)  # Takes the test widgets off again.
        self.host.shell("am", "force-stop", OTHER)
        self.launch()

    def run(self):
        person = self.person
        # Android's question would cover the screen after the first Allow.
        self.host.shell("pm", "grant", APP, "android.permission.POST_NOTIFICATIONS")
        self.host.shell("appwidget", "grantbind", "--package", OTHER, "--user", "0")
        for look, dark, scale in (("dark", True, "1.0"), ("light", False, "1.0"), ("large", True, "2.0")):
            self.prepare(look, dark, scale)
            self.pages(look)
            self.widget("widget-nothing")
            person.see("Connect your computer"); self.take("0-home")
            person.tap("Connect your computer"); person.see("USB debugging"); self.take("1-connect")
            self.plug(True)
            person.see("Connected"); self.take("2-connected")
            person.tap("Get my code"); code = person.code(); self.take("3-code")
            helper = self.host.start(code)
            person.see("Let your computer read three things?"); self.take("4-consent")
            self.widget("widget-asking")
            person.tap("Allow"); person.see("Stop everything")
            time.sleep(4); self.take("5-running")  # Large words can push the last answer below the edge.
            self.widget("widget-running")
            if look != "large":
                person.open_notices(); self.take("6-notification")
                self.host.shell("cmd", "statusbar", "collapse"); self.launch()
            person.tap("Stop everything"); person.see("Nothing is running"); self.take("7-stopped")
            self.ended(helper, "HELPER ended refused stopped")
            person.tap("Start again"); person.tap("Get my code"); person.code()
            self.host.start("AAAAAAAA").expect("HELPER ended refused wrong-code")
            person.see("Wrong code"); self.take("8-refused")


def dropped(host, since):
    """True if the emulator's ADB service lost the computer after [since]. That ends every helper, and no app can cause it."""
    last = host.shell("logcat", "-d", "-s", "adbd", "|", "grep", "'connection terminated'", "|", "tail", "-1")
    return last[:14] >= since if last else False


def connection(host):
    return " ".join(host.shell("ps", "-A", "-o", "PID,STIME,NAME", "|", "grep", "-w", "adbd").split())


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--other", required=True, type=Path)
    parser.add_argument("--receipt", required=True, type=Path)
    parser.add_argument("--pictures", required=True, type=Path)
    args = parser.parse_args()
    require(os.environ.get("GITHUB_ACTIONS") == "true" and os.environ.get("RUNNER_ENVIRONMENT") == "github-hosted",
            "this check runs only on a disposable GitHub-hosted runner")
    tools = Path(os.environ["ANDROID_HOME"]).resolve(strict=True) / "platform-tools"
    adb = (tools / "adb").resolve(strict=True)
    require(adb.parent == tools, "unexpected platform tools")
    run = platform_tools(adb)
    Session(run)  # Refuses anything except the one expected emulator with this app.
    host = Host(adb, run)
    host.apk = host.path_of(APP)
    try:
        host.add(args.other)
        args.pictures.mkdir(parents=True)
        pictures = Pictures(host, args.pictures)
        results, problems = {}, []
        # Pictures first: they help a person see what went wrong in the rest.
        started = connection(host)
        print("The emulator's ADB service:", started, flush=True)
        if HIDES_DEBUGGING: print("No pictures: this image cannot draw the screen for a screen capture", flush=True)
        for part in (Flow(host),) if HIDES_DEBUGGING else (pictures, Flow(host)):
            since = host.shell("date", "'+%m-%d %H:%M:%S'")
            try:
                try:
                    results.update(part.run() or {})
                except Refused as problem:
                    # Repeated once, and only with this proof. Every other failure counts at once.
                    if not isinstance(part, Flow) or not dropped(host, since): raise
                    print("The emulator lost its connection during:", problem, "- running this part again", flush=True)
                    for helper in host.helpers: helper.stop()
                    host.shell("cmd", "statusbar", "collapse")
                    results.update(Flow(host).run() or {})
            except Refused as problem:
                problems.append(str(problem))
                print("FAILED", type(part).__name__, problem, file=sys.stderr, flush=True)
                traceback.print_exc()  # Only source lines, so no code or text from the screen.
                try:
                    print("The emulator's ADB service now:", connection(host), "; at the start:", started, file=sys.stderr, flush=True)
                    print(host.shell("logcat", "-d", "-t", "15", "-s", "adbd"), file=sys.stderr, flush=True)
                    if not HIDES_DEBUGGING: pictures.take("failed-" + type(part).__name__)
                    host.shell("cmd", "statusbar", "collapse")
                except Refused as lost:
                    print("The emulator does not answer:", lost, file=sys.stderr, flush=True)
            host.shell("settings", "put", "system", "font_scale", "1.0")
        require(not problems, "; ".join(problems))
        host.shell("dumpsys", "battery", "reset")
        host.shell("rm", "-f", DUMP)
    finally:
        host.close()
    receipt = {"schema": "android-access-helper-app/1", "scope": "the real app on a disposable hosted emulator", "results": results}
    args.receipt.parent.mkdir(parents=True, exist_ok=True)
    with args.receipt.open("x", encoding="utf-8") as output:
        json.dump(receipt, output, indent=2)
        output.write("\n")
    print(json.dumps(receipt, indent=2), flush=True)
    print("PASS helper in the app", flush=True)


if __name__ == "__main__":
    main()
