import unittest
import xml.etree.ElementTree as ET

from ui_hierarchy import ancestry, effectively_enabled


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


if __name__ == "__main__":
    unittest.main()
