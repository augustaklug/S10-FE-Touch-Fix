#!/usr/bin/env bash
set -euo pipefail
out=$(mktemp -d)
trap 'rm -rf "$out"' EXIT
javac -d "$out" app/src/main/java/br/com/touchfix/s10fe/FirmwareCompatibility.java tests/FirmwareCompatibilityTest.java
java -cp "$out" br.com.touchfix.s10fe.FirmwareCompatibilityTest
python3 - <<'PY'
import xml.etree.ElementTree as ET
from pathlib import Path
import re
base=Path('app/src/main/res')
strings=lambda locale: {s.attrib['name']:s.text for s in ET.parse(base/locale/'strings.xml').getroot()}
en,pt=strings('values'),strings('values-pt')
assert en.keys()==pt.keys(), 'Translation keys differ'
for key in en:
    assert en[key] and pt[key], key
    assert sorted(re.findall(r'%\d+\$[ds]',en[key]))==sorted(re.findall(r'%\d+\$[ds]',pt[key])), key
refs=set()
for p in Path('app/src/main/java').rglob('*.java'):
    refs.update(re.findall(r'(?<!android\.)R\.string\.(\w+)',p.read_text()))
assert refs<=en.keys(), refs-en.keys()
print(f'OK: {len(en)} bilingual string resources, placeholders and Java references')
PY
