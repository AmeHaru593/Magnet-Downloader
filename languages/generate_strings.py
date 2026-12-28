import json
import pathlib
import shutil
from xml.sax.saxutils import escape

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = pathlib.Path(__file__).resolve().parent / "translations.json"
RES_DIR = ROOT / "core-i18n" / "src" / "main" / "res"

def android_escape(val: str) -> str:
    s = str(val).replace("\\", "\\\\")
    s = escape(s)
    return s.replace("'", "\\'").replace('"', '\\"')

data = json.loads(SRC.read_text(encoding="utf-8"))
locales = [
    "en", "zh-rCN", "zh-rTW", "ja", "ko",
    "vi", "in", "es", "ar", "fr",
    "ms", "my", "sw", "pt", "tl"
]

if RES_DIR.exists():
    for child in RES_DIR.iterdir():
        if child.is_dir() and child.name.startswith("values"):
            shutil.rmtree(child)

for loc in locales:
    folder = RES_DIR / ("values" if loc == "en" else f"values-{loc}")
    folder.mkdir(parents=True, exist_ok=True)
    lines = ["<resources>"]
    for key, trans in data.items():
        val = trans.get(loc, trans.get("en", key))
        lines.append(f'    <string name="{key}">{android_escape(val)}</string>')
    lines.append("</resources>")
    (folder / "strings.xml").write_text("\n".join(lines) + "\n", encoding="utf-8")

print("Generated strings.xml for:", ", ".join(locales))
