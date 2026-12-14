#!/usr/bin/env python3
"""Convert the HSK 1-2 grammar markdown into assets/grammar.json for the app.

Usage:
    python3 tools/build_grammar.py [path/to/grammar.md]

The markdown stays the single source of truth: edit it, rerun this, rebuild.
"""

import json
import pathlib
import re
import sys

root = pathlib.Path(__file__).resolve().parent.parent
default_md = root / "content/HSK1-2-grammar-ar.md"
if not default_md.exists():
    default_md = root.parent / "HSK1-2-grammar-ar.md"
md_path = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else default_md
out_path = root / "app/src/main/assets/grammar.json"


def level_of(h1_text):
    if "المستوى الأول" in h1_text:
        return "hsk1"
    if "المستوى الثاني" in h1_text:
        return "hsk2"
    if "الملاحق" in h1_text:
        return "appendix"
    return "intro"


EX_RE = re.compile(r"^(.*?) \*([^*]+)\*(?: ?— ?(.*))?$")


def parse(lines):
    levels = []  # [{id,title,sections:[{title,blocks}]}]
    level = None
    section = None
    i = 0

    def open_level(key, title):
        nonlocal level, section
        level = {"id": key, "title": title, "sections": []}
        levels.append(level)
        section = {"title": "المقدمة", "blocks": []}
        level["sections"].append(section)

    def open_section(title):
        nonlocal section
        section = {"title": title, "blocks": []}
        level["sections"].append(section)

    def add(block):
        if section is not None:
            section["blocks"].append(block)

    while i < len(lines):
        raw = lines[i]
        line = raw.rstrip()
        stripped = line.strip()

        if not stripped:
            i += 1
            continue

        m = re.match(r"^(#{1,4}) (.+)$", stripped)
        if m:
            hashes, text = len(m.group(1)), m.group(2).strip()
            if hashes == 1:
                open_level(level_of(text), text)
            elif hashes == 2:
                open_section(text)
            else:
                add({"t": f"h{hashes}", "x": text})
            i += 1
            continue

        if stripped.startswith("```"):
            body = []
            i += 1
            while i < len(lines) and not lines[i].strip().startswith("```"):
                body.append(lines[i].rstrip())
                i += 1
            i += 1  # closing fence
            add({"t": "formula", "x": "\n".join(body)})
            continue

        if stripped.startswith("|"):
            rows = []
            while i < len(lines) and lines[i].strip().startswith("|"):
                cells = [c.strip() for c in lines[i].strip().strip("|").split("|")]
                if not all(re.fullmatch(r":?-{2,}:?", c) for c in cells):
                    rows.append(cells)
                i += 1
            if rows:
                add({"t": "table", "rows": rows})
            continue

        if stripped.startswith(">"):
            quote = [stripped.lstrip("> ").strip()]
            i += 1
            while i < len(lines) and lines[i].strip().startswith(">"):
                quote.append(lines[i].strip().lstrip("> ").strip())
                i += 1
            add({"t": "quote", "x": " ".join(q for q in quote if q)})
            continue

        if re.fullmatch(r"-{3,}", stripped):
            add({"t": "hr"})
            i += 1
            continue

        m = re.match(r"^[-•] (.+)$", stripped) or re.match(r"^\d+\. (.+)$", stripped)
        if m:
            body = m.group(1).strip()
            ex = EX_RE.match(body)
            if ex and re.search(r"[\u4e00-\u9fff]", ex.group(1)):
                add(
                    {
                        "t": "ex",
                        "zh": ex.group(1).strip(),
                        "py": ex.group(2).strip(),
                        "ar": (ex.group(3) or "").strip(),
                    }
                )
            else:
                add({"t": "li", "x": body})
            i += 1
            continue

        # paragraph: join consecutive plain lines
        para = [stripped]
        i += 1
        while i < len(lines):
            nxt = lines[i].strip()
            if (
                not nxt
                or nxt.startswith(("#", "|", ">", "- ", "• ", "```"))
                or re.match(r"^\d+\. ", nxt)
                or re.fullmatch(r"-{3,}", nxt)
            ):
                break
            para.append(nxt)
            i += 1
        add({"t": "p", "x": " ".join(para)})

    return levels


def clean(levels):
    """Drop empty intro sections and merge the synthetic intro when it has content."""
    for lv in levels:
        lv["sections"] = [s for s in lv["sections"] if s["blocks"]]
        for s in lv["sections"]:
            s["id"] = None  # ids are assigned by position in the app
    return levels


def main():
    lines = md_path.read_text(encoding="utf-8").splitlines()
    levels = clean(parse(lines))
    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(
        json.dumps({"levels": levels}, ensure_ascii=False, indent=1) + "\n",
        encoding="utf-8",
    )
    for lv in levels:
        blocks = sum(len(s["blocks"]) for s in lv["sections"])
        print(
            f"{lv['id']:9s} {len(lv['sections']):3d} sections  {blocks:5d} blocks  {lv['title']}"
        )
    print(f"written {out_path} ({out_path.stat().st_size} bytes)")


if __name__ == "__main__":
    main()
