"""Read control state from a uiautomator hierarchy.

Compose exposes a button and its text label as separate accessibility nodes. The
label can report enabled="true" while the button around it is disabled, so the
state of a control must be read from the label and everything that contains it.
"""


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
