#!/usr/bin/env python3
"""Install ADR PRO in the CI emulator and capture real app screenshots."""
from __future__ import annotations

import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

PACKAGE = "com.ELE.ADR.Merger"
ACTIVITY = "com.example.MainActivity"
APK = Path("app/build/outputs/apk/debug/app-debug.apk")
OUTPUT = Path("docs/screenshots")
DEVICE_WIDTH = 1080
DEVICE_HEIGHT = 2400


def adb(*args: str, capture: bool = False) -> str:
    result = subprocess.run(
        ["adb", *args],
        check=True,
        text=True,
        stdout=subprocess.PIPE if capture else None,
        stderr=subprocess.PIPE if capture else None,
    )
    return result.stdout if capture else ""


def hierarchy() -> ET.Element:
    adb("shell", "uiautomator", "dump", "/sdcard/window.xml")
    xml = adb("exec-out", "cat", "/sdcard/window.xml", capture=True)
    return ET.fromstring(xml)


def dump_hierarchy(label: str) -> None:
    xml = adb("exec-out", "cat", "/sdcard/window.xml", capture=True)
    Path(f"{label}-hierarchy.xml").write_text(xml, encoding="utf-8")
    print(f"Saved {label} UI hierarchy for diagnostics")


def bounds_center(node: ET.Element) -> tuple[int, int]:
    value = node.attrib["bounds"]
    left_top, right_bottom = value[1:-1].split("][")
    left, top = map(int, left_top.split(","))
    right, bottom = map(int, right_bottom.split(","))
    return (left + right) // 2, (top + bottom) // 2


def tap_node(predicate, description: str, scroll: bool = False) -> None:
    attempts = 9 if scroll else 2
    for _ in range(attempts):
        root = hierarchy()
        match = next((node for node in root.iter() if predicate(node) and "bounds" in node.attrib), None)
        if match is not None:
            x, y = bounds_center(match)
            adb("shell", "input", "tap", str(x), str(y))
            time.sleep(2)
            return
        if scroll:
            adb("shell", "input", "swipe", "540", "2050", "540", "650", "450")
            time.sleep(0.5)
    dump_hierarchy(description.replace(" ", "-"))
    raise RuntimeError(f"Could not find a clickable UI element: {description}")


def tap_demo_card(description: str) -> None:
    # CardItemView is a custom One UI widget. Its clickable text is more stable
    # than relying only on the parent view's resource-id in the accessibility tree.
    tap_node(
        lambda node: node.attrib.get("resource-id", "").endswith(":id/card_load_demo")
        or node.attrib.get("text", "").strip() in {
            "Quick Demo with Sample Files",
            "Demo Daily CSV Files",
        },
        description,
        scroll=True,
    )


def capture(filename: str) -> None:
    time.sleep(2)
    destination = OUTPUT / filename
    destination.parent.mkdir(parents=True, exist_ok=True)
    with destination.open("wb") as image:
        subprocess.run(
            ["adb", "exec-out", "screencap", "-p"],
            check=True,
            stdout=image,
        )
    if destination.stat().st_size < 10_000:
        raise RuntimeError(f"Screenshot looks unexpectedly small: {destination}")
    print(f"Captured {destination} ({destination.stat().st_size} bytes)")


def main() -> None:
    if not APK.is_file():
        raise FileNotFoundError(APK)

    adb("install", "-r", str(APK))
    adb("shell", "am", "force-stop", PACKAGE)
    adb("shell", "am", "start", "-n", f"{PACKAGE}/{ACTIVITY}")
    time.sleep(6)

    # Load the application's own built-in demonstration data.
    tap_demo_card("Load PRO demo data card")
    time.sleep(7)
    capture("adr-pro-demo.png")

    # Switch to legacy mode using the visible tab label.
    tap_node(
        lambda node: node.attrib.get("text", "").strip().upper() == "ADR LOGER",
        "ADR LOGER legacy tab",
    )
    tap_demo_card("Load legacy demo data card")
    time.sleep(7)
    capture("adr-legacy-demo.png")


if __name__ == "__main__":
    main()
