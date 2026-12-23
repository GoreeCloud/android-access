import unittest
import xml.etree.ElementTree as ET

from ui_hierarchy import ancestry, dark_status_icons, effectively_enabled, labelled_choice, system_dialog_wait

ACTIVITY = "com.example/com.example.MainActivity"


def hierarchy(button="true", label="true", screen="true"):
    return ET.fromstring(
        f'<hierarchy><node class="screen" enabled="{screen}">'
        f'<node class="button" enabled="{button}"><node text="Clear" enabled="{label}"/></node>'
        '<node text="Sibling" enabled="false"/></node></hierarchy>')


def find(root, text="Clear"):
    return next(n for n in root.iter("node") if n.get("text") == text)


class UiHierarchyTest(unittest.TestCase):
    def test_enabled_label_inside_disabled_button_is_disabled(self):
        root = hierarchy(button="false")
        self.assertEqual("true", find(root).get("enabled"))
        self.assertFalse(effectively_enabled(root, find(root)))

    def test_fully_enabled_control_is_enabled_despite_disabled_sibling(self):
        root = hierarchy()
        self.assertTrue(effectively_enabled(root, find(root)))

    def test_disabled_label_or_screen_is_disabled(self):
        for state in ({"label": "false"}, {"screen": "false"}):
            root = hierarchy(**state)
            self.assertFalse(effectively_enabled(root, find(root)))

    def test_missing_state_is_not_treated_as_enabled(self):
        root = hierarchy()
        del find(root).attrib["enabled"]
        self.assertFalse(effectively_enabled(root, find(root)))

    def test_ancestry_runs_from_label_to_screen(self):
        root = hierarchy()
        self.assertEqual([None, "button", "screen"], [n.get("class") for n in ancestry(root, find(root))])

    def test_node_from_another_hierarchy_is_rejected(self):
        with self.assertRaises(ValueError):
            effectively_enabled(hierarchy(), find(hierarchy()))


    def test_choice_is_labelled_only_when_it_contains_the_label(self):
        joined = ET.fromstring('<hierarchy><node checkable="true"><node text="Clear" checkable="false"/></node></hierarchy>')
        apart = ET.fromstring('<hierarchy><node checkable="false"><node checkable="true"/>'
                              '<node text="Clear" checkable="false"/></node></hierarchy>')
        self.assertTrue(labelled_choice(joined, find(joined)))
        self.assertFalse(labelled_choice(apart, find(apart)))

    def test_only_a_dialog_about_the_system_can_be_waited_out(self):
        def dialog(title, button="aerr_wait"):
            return list(ET.fromstring(f'<h><node package="android" text="{title}"/>'
                                      f'<node package="android" resource-id="android:id/{button}" text="Wait"/></h>').iter("node"))
        self.assertIsNone(system_dialog_wait([], "Android Access"))
        self.assertIsNone(system_dialog_wait(list(hierarchy().iter("node")), "Android Access"))
        self.assertEqual("Wait", system_dialog_wait(dialog("System UI isn't responding"), "Android Access").get("text"))
        for title in ("Android Access isn't responding", "Android Access keeps stopping"):
            with self.assertRaisesRegex(AssertionError, "app stopped working"):
                system_dialog_wait(dialog(title), "Android Access")
        with self.assertRaisesRegex(AssertionError, "Unexpected system dialog"):
            system_dialog_wait(dialog("Something else", button="ok"), "Android Access")

    def test_status_icons_are_read_from_the_right_window(self):
        def dump(flags, other="apr=LIGHT_STATUS_BARS"):
            return (f"  Window #0 Window{{1 u0 StatusBar}}:\n    mAttrs={{x\n      {other}}}\n"
                    f"  Window #1 Window{{2 u0 {ACTIVITY}}}:\n    mAttrs={{x\n      {flags}}}\n")
        self.assertTrue(dark_status_icons(dump("apr=LIGHT_STATUS_BARS LIGHT_NAVIGATION_BARS"), ACTIVITY))
        self.assertFalse(dark_status_icons(dump("fl=1"), ACTIVITY))
        with self.assertRaises(ValueError):
            dark_status_icons("  Window #0 Window{1 u0 StatusBar}:\n", ACTIVITY)


if __name__ == "__main__":
    unittest.main()
