# -*- coding: utf-8 -*-
"""Checks the RU/EN string resources (docs/design/COPY.md):
- same keys in values/ and values-en/;
- same format placeholders (%1$s, %d, %s) per key;
- no empty values;
- no raw line breaks inside <string> (aapt collapses them into spaces; use explicit \n escapes).
Run from the repository: python tools/check_strings.py
"""
import io
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RU = os.path.join(ROOT, "app", "src", "main", "res", "values", "strings.xml")
EN = os.path.join(ROOT, "app", "src", "main", "res", "values-en", "strings.xml")

STRING_RE = re.compile(r'<string name="([^"]+)"[^>]*>(.*?)</string>', re.S)
PLACEHOLDER_RE = re.compile(r'%(?:\d+\$)?[sd]')


def load(path):
    text = io.open(path, "r", encoding="utf-8").read()
    return {m.group(1): m.group(2) for m in STRING_RE.finditer(text)}


def main():
    ru = load(RU)
    en = load(EN)
    problems = []

    missing_en = sorted(set(ru) - set(en))
    missing_ru = sorted(set(en) - set(ru))
    if missing_en:
        problems.append("missing in values-en: " + ", ".join(missing_en[:20]))
    if missing_ru:
        problems.append("missing in values: " + ", ".join(missing_ru[:20]))

    for name in sorted(set(ru) & set(en)):
        if sorted(PLACEHOLDER_RE.findall(ru[name])) != sorted(PLACEHOLDER_RE.findall(en[name])):
            problems.append("placeholders differ for %s: ru=%s en=%s" % (
                name, PLACEHOLDER_RE.findall(ru[name]), PLACEHOLDER_RE.findall(en[name])))
        for lang, data in (("ru", ru), ("en", en)):
            value = data[name]
            if value.strip() == "":
                problems.append("%s/%s: empty value" % (lang, name))
            if "\n" in value or "\r" in value:
                problems.append("%s/%s: raw line break inside <string>; use an explicit \\n escape" % (lang, name))

    if problems:
        print("STRING CHECK FAILED:")
        for p in problems:
            print(" -", p)
        return 1
    print("STRING CHECK OK: %d keys (ru=%d, en=%d)" % (len(set(ru) | set(en)), len(ru), len(en)))
    return 0


if __name__ == "__main__":
    sys.exit(main())
