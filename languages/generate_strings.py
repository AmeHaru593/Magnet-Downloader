import json
import pathlib
import shutil
from xml.sax.saxutils import escape

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = pathlib.Path(__file__).resolve().parent / "translations.json"
RES_DIR = ROOT / "core-i18n" / "src" / "main" / "res"

data = json.loads(SRC.read_text(encoding="utf-8"))
locales = [
    "en", "zh-rCN", "zh-rTW", "ja", "ko",
    "vi", "in", "es", "ar", "fr",
    "ms", "my", "sw", "pt", "tl"
]

# Extra Android resource folder aliases so older & newer Android versions match cleanly
aliases = {
    "tl": ["fil"],
}

def android_escape(text: str) -> str:
    s = str(text)
    s = escape(s)
    s = s.replace("\'", "'").replace("'", "\\'")
    s = s.replace('"', '\\"')
    if s.startswith("@") or s.startswith("?"):
        s = "\\" + s
    return s

if RES_DIR.exists():
    for child in RES_DIR.iterdir():
        if child.is_dir() and child.name.startswith("values"):
            shutil.rmtree(child)

def write_locale(folder_name: str, src_loc: str):
    folder = RES_DIR / folder_name
    folder.mkdir(parents=True, exist_ok=True)
    lines = ["<resources>"]
    for key, trans in data.items():
        val = trans.get(src_loc, trans.get("en", key))
        lines.append(f'    <string name="{key}">{android_escape(val)}</string>')
    lines.append("</resources>")
    (folder / "strings.xml").write_text("\n".join(lines) + "\n", encoding="utf-8")

for loc in locales:
    folder_name = "values" if loc == "en" else f"values-{loc}"
    write_locale(folder_name, loc)
    for alias in aliases.get(loc, []):
        write_locale(f"values-{alias}", loc)

print("Generated strings.xml for:", ", ".join(locales), "(+ alias values-fil)")
