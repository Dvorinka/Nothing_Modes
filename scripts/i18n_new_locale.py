#!/usr/bin/env python3
"""Scaffold a new locale file in :strings from the English master strings.xml.

Usage:
    python3 scripts/i18n_new_locale.py it
    python3 scripts/i18n_new_locale.py pt-rBR
"""

from __future__ import annotations

import re
import sys
import xml.etree.ElementTree as ET
from xml.sax.saxutils import escape
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STRINGS_RES = ROOT / "strings" / "src" / "main" / "res"
MASTER_XML = STRINGS_RES / "values" / "strings.xml"

PLURAL_QUANTITIES = {
    "cs": ["one", "few", "many", "other"],
    "sk": ["one", "few", "many", "other"],
    "pl": ["one", "few", "many", "other"],
    "ru": ["one", "few", "many", "other"],
    "uk": ["one", "few", "many", "other"],
    "ar": ["zero", "one", "two", "few", "many", "other"],
}


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: python3 scripts/i18n_new_locale.py <android-locale-tag> (e.g. de, pt-rBR, ta)")
        return 2

    raw = sys.argv[1].strip()
    if not re.fullmatch(r"[a-z]{2,3}(?:-r[A-Z]{2})?", raw):
        print(f"ERROR: invalid Android resource qualifier '{raw}'. Use e.g. 'de', 'fr', 'pt-rBR', 'ta'.")
        return 2

    bcp47 = re.sub(r"-r([A-Z]{2})$", r"-\1", raw)
    lang_only = bcp47.split("-", 1)[0]
    target_dir = STRINGS_RES / f"values-{raw}"
    target_xml = target_dir / "strings.xml"
    if target_xml.exists():
        print(f"ERROR: {target_xml.relative_to(ROOT)} already exists.")
        return 1

    root = ET.parse(MASTER_XML).getroot()
    lines = ['<?xml version="1.0" encoding="utf-8"?>', "<resources>"]
    qtys = PLURAL_QUANTITIES.get(lang_only, ["one", "other"])

    for child in root:
        name = child.attrib.get("name", "")
        if child.tag == "string":
            if child.attrib.get("translatable", "true").lower() == "false":
                continue
            text = "".join(child.itertext())
            fmt_attr = ' formatted="false"' if child.attrib.get("formatted", "true").lower() == "false" else ""
            lines.append(f'    <string name="{name}"{fmt_attr}>{escape(text)}</string>')
        elif child.tag == "plurals":
            items = {i.attrib.get("quantity", ""): "".join(i.itertext()) for i in child.findall("item")}
            lines.append(f'    <plurals name="{name}">')
            for q in qtys:
                sample = items.get(q, items.get("other", ""))
                lines.append(f'        <item quantity="{q}">{escape(sample)}</item>')
            lines.append("    </plurals>")

    lines.append("</resources>")
    target_dir.mkdir(parents=True, exist_ok=True)
    target_xml.write_text("\n".join(lines) + "\n", encoding="utf-8")

    enum_name = bcp47.upper().replace("-", "_")
    print(f"Created {target_xml.relative_to(ROOT)}")
    print("\nNext steps:")
    print(f'1. Translate all values in {target_xml.relative_to(ROOT)}')
    print(f'2. Add to AppLocale in strings/src/main/kotlin/com/tdvorak/nothingmodes/strings/AppLocales.kt:')
    print(f'     {enum_name}("{bcp47}", "<Native name>", "<English name>"),')
    print(f'3. Add "{bcp47}" to localeFilters in app/build.gradle.kts')
    print("4. Run: python3 scripts/i18n_check.py --strict")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
