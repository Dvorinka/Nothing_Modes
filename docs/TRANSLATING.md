# Translating Nothing Modes

All translatable Android app strings live in a **single file per language** inside the `:strings` module:

```text
strings/src/main/res/
  values/strings.xml        # Master English strings (source of truth)
  values-es/strings.xml     # Spanish
  values-hi/strings.xml     # Hindi
  values-cs/strings.xml     # Czech
  values-de/strings.xml     # German
  values-fr/strings.xml     # French
```

You do not need to hunt through separate feature modules. Every screen, widget, Quick Settings tile, notification, and error message reads from `:strings`.

## Adding a new language (3 steps)

1. Generate the starter file:
   ```bash
   python3 scripts/i18n_new_locale.py it       # Italian
   python3 scripts/i18n_new_locale.py pt-rBR   # Brazilian Portuguese
   python3 scripts/i18n_new_locale.py ta       # Tamil
   ```
   Translate every value in `strings/src/main/res/values-<tag>/strings.xml`.

2. Register the locale in two places:
   - Add an entry to `AppLocale` in [AppLocales.kt](../strings/src/main/kotlin/com/tdvorak/nothingmodes/strings/AppLocales.kt).
   - Add the BCP-47 tag (for example `"de"` or `"pt-BR"`) to `androidResources.localeFilters` in [app/build.gradle.kts](../app/build.gradle.kts).

3. Validate:
   ```bash
   python3 scripts/test_i18n.py
   python3 scripts/i18n_check.py --strict
   ```
   The Android CI build runs both checks. A passing result confirms resource structure. Review the wording in context with a fluent speaker, especially permissions, warnings and plural forms.

## Translation guidelines

### Keep brand and technical terms consistent
Leave these terms unchanged for product names and use established local spelling for technical terms:
- `Nothing Modes`, `Nothing OS`
- `Glyph`, `Glyph Matrix`, `Glyph Toy`
- `Shizuku`, `ADB`
- `Wi-Fi`, `Bluetooth`, `NFC`, `USB`, `SMS`
- `URL`, `HTTP`, `JSON`, `OCR`, `Hz`, `ms`, `K`

### Placeholders
- Never drop, rename, or alter format placeholders such as `%1$s`, `%2$d`, or `%d`.
- Multi-argument strings always use positional indices (`%1$s`, `%2$d`) so you can reorder words freely for natural grammar (important for languages such as Hindi).
- Escape literal percent signs as `%%` when a string contains another format placeholder.
- Preserve template variables such as `%title`, `%sender`, `{token}` and `{tokens}` exactly, including in strings marked `formatted="false"`.

### XML escaping & punctuation
- Escape apostrophes as `\'` inside unquoted values.
- Use standard hyphens (`-`), not em dashes.
- Do not add emojis.

### Plurals
- Most languages (including `en`, `es`, `hi`) need `one` and `other`.
- Slavic languages such as Czech (`cs`) require `one`, `few`, `many`, and `other` for every `<plurals>` entry. `scripts/i18n_new_locale.py` inserts the right quantities automatically.

### Searchability
Catalog entries keep English/technical keywords in `searchAliases`, so users can still search for terms like `Wi-Fi`, `DND`, `NFC`, or `Glyph` even when the UI is displayed in another language.

### Checking for untranslated code
To scan Kotlin modules for hardcoded user-facing strings that should be extracted to `:strings`:
```bash
python3 scripts/i18n_check.py --scan-hardcoded
```

### Excluded from app localization
- `:engine-core` stays pure JVM (no Android resources).
- [ModeExplainer](../app/src/main/kotlin/com/tdvorak/nothingmodes/agent/ModeExplainer.kt) / [ModeControlReceiver](../app/src/main/kotlin/com/tdvorak/nothingmodes/agent/ModeControlReceiver.kt) serve the MCP/agent JSON interface and remain in English so automation tool contracts stay stable.
