"""Read control and window state from emulator dumps.

Compose exposes a button and its text label as separate accessibility nodes. The
label can report enabled="true" while the button around it is disabled, so the
state of a control must be read from the label and everything that contains it.
"""
import re


def ancestry(root, node):
    """Return node and its containing hierarchy nodes, innermost first."""
    parents = {child: parent for parent in root.iter() for child in parent}
    if node is not root and node not in parents:
        raise ValueError("Node is not part of this hierarchy")
    chain = []
    while node is not None and node.tag == "node":
        chain.append(node)
        node = parents.get(node)
    return chain


def effectively_enabled(root, node):
    """True only when the node and every node containing it are explicitly enabled."""
    chain = ancestry(root, node)
    return bool(chain) and all(item.get("enabled") == "true" for item in chain)


def labelled_choice(root, label):
    """True when a choice (radio button or checkbox) contains its label, so it can be announced."""
    return any(item.get("checkable") == "true" for item in ancestry(root, label)[1:])


def system_dialog_wait(nodes, app_name):
    """Return the Wait button of a dialog about the system itself, or None when there is no dialog.

    A dialog that names the app under test, or that offers no Wait button, is a failure.
    """
    dialog = [n for n in nodes if n.get("package") == "android"]
    if not dialog:
        return None
    text = " / ".join(filter(None, (n.get("text") for n in dialog)))
    if app_name in text:
        raise AssertionError("The app stopped working: " + text)
    for item in dialog:
        if item.get("resource-id") == "android:id/aerr_wait":
            return item
    raise AssertionError("Unexpected system dialog: " + text)


def dark_status_icons(window_dump, activity):
    """True when the activity asks for dark status bar icons, for use on a light background."""
    blocks = re.split(r"(?m)^\s*Window #\d+ ", window_dump)
    block = [b for b in blocks if re.match(r"Window\{[^}]*" + re.escape(activity) + r"\}", b)]
    if len(block) != 1:
        raise ValueError(f"Expected one window for the activity, found {len(block)}")
    flags = re.search(r"\bapr=([^\n]*)", block[0])
    return bool(flags) and "LIGHT_STATUS_BARS" in flags[1]


def blank_capture(raw):
    """True if the middle of a raw `screencap` picture is completely black, as Android draws a blocked app."""
    if len(raw) < 16:
        raise ValueError("Unreadable screen capture")
    width, height = (int.from_bytes(raw[i:i + 4], "little") for i in (0, 4))
    if not width or not height or len(raw) != 16 + width * height * 4:
        raise ValueError("Unreadable screen capture")
    pixels = memoryview(raw)[16 + width * (height // 4) * 4:16 + width * (height * 3 // 4) * 4]
    return not any(any(pixels[channel::4]) for channel in range(3))
