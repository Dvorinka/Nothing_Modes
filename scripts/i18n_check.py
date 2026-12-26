#!/usr/bin/env python3
"""Validate Nothing Modes Android localization resources in :strings.

Checks:
1. Valid UTF-8 XML and no duplicate keys within any file.
2. Key parity between master (values/strings.xml) and every values-<tag>/strings.xml.
3. Format placeholder parity (%1$s, %2$d, etc.); flags multi-placeholder unindexed formats.
4. Escaping hygiene: unescaped apostrophes, stray em dashes, emojis, broken %%.
5. Required CLDR plural quantities (one/other default; one/few/many/other for cs/pl/ru/uk/etc.).
6. Sync across values-<tag>/ folders, AppLocales.kt enum tags, and app/build.gradle.kts localeFilters.
Optional:
  --strict           Fail if any locale is < 100% or any warning/error occurs.
  --scan-hardcoded   Report likely untranslated UI strings in Android modules.
"""

from __future__ import annotations

import argparse
import re
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
STRINGS_RES = ROOT / "strings" / "src" / "main" / "res"
MASTER_XML = STRINGS_RES / "values" / "strings.xml"
APP_LOCALES_KT = ROOT / "strings" / "src" / "main" / "kotlin" / "com" / "tdvorak" / "nothingmodes" / "strings" / "AppLocales.kt"
APP_GRADLE = ROOT / "app" / "build.gradle.kts"

FORMAT_RE = re.compile(r"%(?:(\d+)\$)?[-#+ 0,(]*(?:\d+)?(?:\.\d+)?[bBhHsScCdoxXeEfgGaA%]")
BRANDS = ("Nothing Modes", "NOTHING MODES", "Nothing OS", "Shizuku")
LITERAL_RE = re.compile(r"\{\w+\}|%(?:title|text|sender|package|placeholders)\b|%%")
UNESCAPED_APOS_RE = re.compile(r"(?<!\\)'")
EMOJI_RE = re.compile(
    "["
    "\U0001F300-\U0001F9FF"
    "\U0001FA00-\U0001FAFF"
    "\U00002600-\U000027BF"
    "\U0001F1E0-\U0001F1FF"
    "]+"
)

REQUIRED_PLURALS = {
    "cs": {"one", "few", "many", "other"},
    "sk": {"one", "few", "many", "other"},
    "pl": {"one", "few", "many", "other"},
    "ru": {"one", "few", "many", "other"},
    "uk": {"one", "few", "many", "other"},
    "ar": {"zero", "one", "two", "few", "many", "other"},
}


def folder_to_bcp47(folder_name: str) -> str:
    tag = folder_name.removeprefix("values-")
    return re.sub(r"-r([A-Z]{2})$", r"-\1", tag)


def bcp47_to_folder(tag: str) -> str:
    if "-" in tag:
        lang, region = tag.split("-", 1)
        if len(region) == 2 and region.isupper():
            return f"values-{lang}-r{region}"
    return f"values-{tag}"


def extract_placeholders(text: str) -> tuple[list[str], bool]:
    """Return sorted normalized placeholder specs and whether multi-arg unindexed format was found."""
    tokens = []
    unindexed = 0
    for m in FORMAT_RE.finditer(text):
        full = m.group(0)
        if full == "%%":
            continue
        pos = m.group(1)
        spec_type = full[-1]
        if pos is None:
            unindexed += 1
            tokens.append(f"?{spec_type}")
        else:
            tokens.append(f"{pos}${spec_type}")
    bad_multi = unindexed >= 2 or (unindexed >= 1 and len(tokens) > unindexed)
    return sorted(tokens), bad_multi


def parse_xml(path: Path) -> tuple[dict[str, tuple[str, bool, bool]], dict[str, dict[str, str]], list[str]]:
    errors: list[str] = []
    strings: dict[str, tuple[str, bool, bool]] = {}
    plurals: dict[str, dict[str, str]] = {}
    try:
        raw = path.read_text(encoding="utf-8")
    except Exception as exc:
        return strings, plurals, [f"{path}: failed to read UTF-8: {exc}"]

    try:
        root = ET.fromstring(raw)
    except ET.ParseError as exc:
        return strings, plurals, [f"{path}: invalid XML: {exc}"]

    for child in root:
        name = child.attrib.get("name", "")
        if child.tag == "string":
            if name in strings:
                errors.append(f"{path.relative_to(ROOT)}: duplicate <string name=\"{name}\">")
            text = "".join(child.itertext())
            translatable = child.attrib.get("translatable", "true").lower() != "false"
            formatted = child.attrib.get("formatted", "true").lower() != "false"
            strings[name] = (text, translatable, formatted)
        elif child.tag == "plurals":
            if name in plurals:
                errors.append(f"{path.relative_to(ROOT)}: duplicate <plurals name=\"{name}\">")
            items: dict[str, str] = {}
            for item in child.findall("item"):
                qty = item.attrib.get("quantity", "")
                if qty in items:
                    errors.append(f"{path.relative_to(ROOT)}: duplicate quantity=\"{qty}\" in <plurals name=\"{name}\">")
                items[qty] = "".join(item.itertext())
            plurals[name] = items
    return strings, plurals, errors


def check_text_hygiene(rel: str, key: str, text: str, formatted: bool = True) -> list[str]:
    issues: list[str] = []
    stripped_outer = text.strip()
    is_quoted = len(stripped_outer) >= 2 and stripped_outer[0] == '"' and stripped_outer[-1] == '"'
    if not is_quoted and UNESCAPED_APOS_RE.search(text):
        issues.append(f"{rel} [{key}]: unescaped apostrophe (') - use \\'")
    if "—" in text:
        issues.append(f"{rel} [{key}]: em dash found - use standard hyphen (-)")
    if EMOJI_RE.search(text):
        issues.append(f"{rel} [{key}]: emoji found")
    # Check stray % not part of valid format spec or %% (skipped when formatted="false")
    if formatted:
        cleaned = FORMAT_RE.sub("", text)
        if "%" in cleaned:
            issues.append(f"{rel} [{key}]: stray '%' (escape literal percent as %% or set formatted=\"false\")")
    return issues


def check_sync(locale_dirs: list[Path]) -> list[str]:
    errors: list[str] = []
    folder_tags = {"en"} | {folder_to_bcp47(d.name) for d in locale_dirs}

    if APP_LOCALES_KT.exists():
        kt = APP_LOCALES_KT.read_text(encoding="utf-8")
        kt_tags = {m.group(1) for m in re.finditer(r'\("([^"]+)",\s*"[^"]*",\s*"[^"]*"\)', kt) if m.group(1)}
        if kt_tags != folder_tags:
            errors.append(
                f"AppLocales.kt tags {sorted(kt_tags)} != resource folders {sorted(folder_tags)}"
            )
    else:
        errors.append(f"Missing {APP_LOCALES_KT.relative_to(ROOT)}")

    if APP_GRADLE.exists():
        gradle = APP_GRADLE.read_text(encoding="utf-8")
        m = re.search(r"localeFilters\s*\+=\s*listOf\(([^)]*)\)", gradle)
        if not m:
            errors.append("app/build.gradle.kts missing androidResources.localeFilters")
        else:
            gradle_tags = set(re.findall(r'"([^"]+)"', m.group(1)))
            if gradle_tags != folder_tags:
                errors.append(
                    f"app/build.gradle.kts localeFilters {sorted(gradle_tags)} != resource folders {sorted(folder_tags)}"
                )
    return errors


def scan_hardcoded(targets: list[str]) -> int:
    modules = targets or ["ui", "app", "automation-android", "capabilities", "core-shizuku", "nothing-integrations"]
    patterns = [
        re.compile(r'\bText\(\s*(?:text\s*=\s*)?"([A-Za-z][^"$\n]{2,})"'),
        re.compile(r'\b(?:title|subtitle|label|placeholder|description|contentDescription|infoText|searchPlaceholder)\s*=\s*"([A-Za-z][^"$\n]{2,})"'),
        re.compile(r'Toast\.makeText\([^,]+,\s*"([A-Za-z][^"$\n]{2,})"'),
        re.compile(r'setContentTitle\(\s*"([A-Za-z][^"$\n]{2,})"'),
        re.compile(r'setContentText\(\s*"([A-Za-z][^"$\n]{2,})"'),
    ]
    ignore_files = {"ModeExplainer.kt", "ModeControlReceiver.kt", "AppLocales.kt"}
    total = 0
    for mod in modules:
        mod_src = ROOT / mod / "src" / "main"
        if not mod_src.exists():
            continue
        mod_hits: list[str] = []
        for kt in sorted(mod_src.rglob("*.kt")):
            if kt.name in ignore_files:
                continue
            for idx, line in enumerate(kt.read_text(encoding="utf-8").splitlines(), 1):
                stripped = line.strip()
                if stripped.startswith("//") or stripped.startswith("*") or "Log." in stripped:
                    continue
                for pat in patterns:
                    m = pat.search(line)
                    if m:
                        mod_hits.append(f"  {kt.relative_to(ROOT)}:{idx}: {m.group(1)[:80]}")
                        break
        print(f"[scan] {mod}: {len(mod_hits)} likely hardcoded UI strings")
        for hit in mod_hits[:40]:
            print(hit)
        if len(mod_hits) > 40:
            print(f"  ... ({len(mod_hits) - 40} more)")
        total += len(mod_hits)
    return total


def main() -> int:
    parser = argparse.ArgumentParser(description="Validate Nothing Modes translations.")
    parser.add_argument("--strict", action="store_true", help="Fail if any locale is incomplete or has warnings.")
    parser.add_argument("--scan-hardcoded", nargs="*", metavar="MODULE", help="Scan modules for hardcoded UI strings.")
    args = parser.parse_args()

    if args.scan_hardcoded is not None:
        scan_hardcoded(args.scan_hardcoded)
        return 0

    if not MASTER_XML.exists():
        print(f"ERROR: master strings file missing: {MASTER_XML}", file=sys.stderr)
        return 1

    master_strings, master_plurals, errors = parse_xml(MASTER_XML)
    warnings: list[str] = []

    trans_strings = {k: (v[0], v[2]) for k, v in master_strings.items() if v[1]}
    total_master = len(trans_strings) + len(master_plurals)

    for k, (text, formatted) in trans_strings.items():
        errors.extend(check_text_hygiene("values/strings.xml", k, text, formatted))
        if formatted:
            _, bad_multi = extract_placeholders(text)
            if bad_multi:
                errors.append(f"values/strings.xml [{k}]: multiple format args must use positional indices (%1$s, %2$d)")
    for k, items in master_plurals.items():
        for qty, text in items.items():
            errors.extend(check_text_hygiene("values/strings.xml", f"{k}[{qty}]", text))
            _, bad_multi = extract_placeholders(text)
            if bad_multi:
                errors.append(f"values/strings.xml [{k}[{qty}]]: multiple format args must use positional indices")
        if not {"one", "other"}.issubset(items.keys()):
            errors.append(f"values/strings.xml [{k}]: master plural must have 'one' and 'other'")

    locale_dirs = sorted(p for p in STRINGS_RES.iterdir() if p.is_dir() and p.name.startswith("values-"))
    errors.extend(check_sync(locale_dirs))

    print(f"Master (values/strings.xml): {len(trans_strings)} strings + {len(master_plurals)} plurals ({total_master} translatable keys)")
    print(f"{'Locale':<12} {'Strings':<12} {'Plurals':<12} {'Coverage':<10} {'Missing':<8} {'Extra':<6}")
    print("-" * 64)

    for ldir in locale_dirs:
        tag = folder_to_bcp47(ldir.name)
        lang_only = tag.split("-", 1)[0]
        xml_path = ldir / "strings.xml"
        rel = str(xml_path.relative_to(ROOT))
        if not xml_path.exists():
            errors.append(f"{ldir.relative_to(ROOT)}: missing strings.xml")
            continue

        loc_strings, loc_plurals, loc_errs = parse_xml(xml_path)
        errors.extend(loc_errs)

        missing_s = sorted(set(trans_strings) - set(loc_strings))
        extra_s = sorted(set(loc_strings) - set(trans_strings))
        missing_p = sorted(set(master_plurals) - set(loc_plurals))
        extra_p = sorted(set(loc_plurals) - set(master_plurals))

        for k in missing_s:
            msg = f"{rel}: missing string '{k}'"
            (errors if args.strict else warnings).append(msg)
        for k in missing_p:
            msg = f"{rel}: missing plural '{k}'"
            (errors if args.strict else warnings).append(msg)
        for k in extra_s:
            errors.append(f"{rel}: extra/unknown string '{k}'")
        for k in extra_p:
            errors.append(f"{rel}: extra/unknown plural '{k}'")

        for k, (text, _, loc_formatted) in loc_strings.items():
            if k not in trans_strings:
                continue
            master_text, master_formatted = trans_strings[k]
            if master_formatted != loc_formatted:
                errors.append(f"{rel} [{k}]: formatted attribute mismatch master={master_formatted} locale={loc_formatted}")
            errors.extend(check_text_hygiene(rel, k, text, loc_formatted))
            if any(brand in master_text and brand not in text for brand in BRANDS):
                errors.append(f"{rel} [{k}]: missing product name")
            if sorted(LITERAL_RE.findall(master_text)) != sorted(LITERAL_RE.findall(text)):
                errors.append(f"{rel} [{k}]: literal token mismatch")
            if master_formatted and loc_formatted:
                m_ph, _ = extract_placeholders(master_text)
                l_ph, bad_multi = extract_placeholders(text)
                if bad_multi:
                    errors.append(f"{rel} [{k}]: multiple format args must use positional indices")
                if m_ph != l_ph:
                    errors.append(f"{rel} [{k}]: placeholder mismatch master={m_ph} locale={l_ph}")

        req_qty = REQUIRED_PLURALS.get(lang_only, {"one", "other"})
        for k, items in loc_plurals.items():
            if k not in master_plurals:
                continue
            missing_qty = sorted(req_qty - set(items.keys()))
            if missing_qty:
                errors.append(f"{rel} [{k}]: missing CLDR plural quantities {missing_qty}")
            m_ph, _ = extract_placeholders(master_plurals[k].get("other", ""))
            for qty, text in items.items():
                errors.extend(check_text_hygiene(rel, f"{k}[{qty}]", text))
                l_ph, bad_multi = extract_placeholders(text)
                if bad_multi:
                    errors.append(f"{rel} [{k}[{qty}]]: multiple format args must use positional indices")
                if m_ph != l_ph:
                    errors.append(f"{rel} [{k}[{qty}]]: placeholder mismatch master={m_ph} locale={l_ph}")

        done_s = len(trans_strings) - len(missing_s)
        done_p = len(master_plurals) - len(missing_p)
        pct = 100.0 if total_master == 0 else ((done_s + done_p) / total_master) * 100.0
        print(f"{tag:<12} {done_s}/{len(trans_strings):<8} {done_p}/{len(master_plurals):<8} {pct:>6.1f}%    {len(missing_s) + len(missing_p):<8} {len(extra_s) + len(extra_p):<6}")

    for w in warnings:
        print(f"WARN: {w}")
    for e in errors:
        print(f"ERROR: {e}", file=sys.stderr)

    if errors or (args.strict and warnings):
        print(f"\nFAILED: {len(errors)} error(s), {len(warnings)} warning(s).", file=sys.stderr)
        return 1
    print("\nOK: all i18n checks passed.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
