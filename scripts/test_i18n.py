"""Regression tests for the translator workflow. Run with python3 scripts/test_i18n.py."""
import contextlib
import io
import sys
import tempfile
import unittest
import xml.etree.ElementTree as ET
from pathlib import Path
from unittest.mock import patch

import i18n_check as check
import i18n_new_locale as scaffold


class TranslationTest(unittest.TestCase):
    def test_scaffold_round_trip(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            with patch.multiple(scaffold, ROOT=root, STRINGS_RES=root), \
                    patch.object(sys, "argv", ["i18n_new_locale.py", "pl"]), \
                    contextlib.redirect_stdout(io.StringIO()):
                self.assertEqual(scaffold.main(), 0)
                self.assertEqual(scaffold.main(), 1)
            generated = ET.parse(root / "values-pl/strings.xml")
            master = ET.parse(scaffold.MASTER_XML)
            expected = {e.get("name"): e.text for e in master.findall("string")
                        if e.get("translatable") != "false"}
            self.assertEqual({e.get("name"): e.text for e in generated.findall("string")}, expected)
            for plural in generated.findall("plurals"):
                self.assertEqual({i.get("quantity") for i in plural}, check.REQUIRED_PLURALS["pl"])

    def test_literal_tokens(self):
        self.assertEqual(check.LITERAL_RE.findall("%sender {token} %1$d%% %title"),
                         ["%sender", "{token}", "%%", "%title"])


if __name__ == "__main__":
    unittest.main()
