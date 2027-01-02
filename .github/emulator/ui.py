# SY-specific file
"""Reads a uiautomator dump: ui.py center <ui.xml> <text> prints where to tap, ui.py text <ui.xml> prints all texts."""
import re
import sys
import xml.etree.ElementTree as ET

command, path = sys.argv[1:3]
nodes = [node for node in ET.parse(path).iter("node")]


def labels(node):
    return [label for label in (node.get("text"), node.get("content-desc")) if label]


if command == "text":
    for node in nodes:
        for label in labels(node):
            print(label.replace("\n", " / "))
else:
    wanted = sys.argv[3]
    # Something hidden behind another window, or off screen, has no size.
    visible = [node for node in nodes if node.get("bounds") != "[0,0][0,0]"]
    exact = [node for node in visible if wanted in labels(node)]
    partial = [node for node in visible if any(wanted in label for label in labels(node))]
    found = exact or partial
    if not found:
        sys.exit(1)
    left, top, right, bottom = map(int, re.findall(r"\d+", found[0].get("bounds")))
    print((left + right) // 2, (top + bottom) // 2)
