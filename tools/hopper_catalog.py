#!/usr/bin/env python3
"""Parse a saved copy of a Perseus Hopper collection page, e.g.
https://www.perseus.tufts.edu/hopper/collection?collection=Perseus:collection:Greco-Roman
into a JSON catalogue: one entry per document with author, title, editor,
language, citation abbreviation and Perseus document id.

usage: hopper_catalog.py COLLECTION.html CATALOG.json
"""
import html, json, re, sys
from collections import Counter


def text_of(fragment):
    lines = [" ".join(html.unescape(re.sub(r"<[^>]+>", "", line)).split()) for line in fragment.split("\n")]
    return [line for line in lines if line]


def unquote(doc):
    return re.sub(r"%3[aA]", ":", re.sub(r"%3[dD]", "=", html.unescape(doc)))


def main():
    src, out = sys.argv[1], sys.argv[2]
    page = open(src, encoding="utf-8", errors="replace").read()
    entries, seen = [], set()
    for row in re.split(r'<tr id="', page)[1:]:
        row_id = row.split('"', 1)[0]
        if 'class="trHiddenResults"' not in row and 'class="trResults"' not in row:
            continue
        m = re.search(r'<a href="search\?doc=([^"]+)">search this work</a>', row)
        if not m:
            continue  # author heading row
        doc = unquote(m.group(1))
        cell = row[row.find("<td class=\"tdAuthor\"") if "<td class=\"tdAuthor\"" in row else row.find("<td class='tdAuthor'"):m.start()]
        cell = cell.split('<ul class="subdoc">')[0]
        lines = text_of(cell)
        lang = next((re.fullmatch(r"\((\w+)\)", l).group(1) for l in lines if re.fullmatch(r"\(\w+\)", l)), None)
        abbr = next((l[1:-1].strip() for l in lines if l.startswith("[") and l.endswith("]")), None)
        rest = [l for l in lines if not re.fullmatch(r"\(\w+\)", l) and not (l.startswith("[") and l.endswith("]"))]
        author = row_id.split(",")[0]
        if len(rest) > 1 and rest[0].rstrip(".") == author:
            rest = rest[1:]     # single-work authors: the cell repeats the author's name
        if len(rest) == 1 and ". " in rest[0]:
            rest = rest[0].split(". ", 1)   # "Vitae. Albert Fleckeisen" on one line
        title = rest[0].rstrip(".") if rest else ""
        editor = " ".join(rest[1:]).rstrip(".")
        parts = re.findall(r'<li><a class="aResultsHeader" href="text\?doc=[^"]+">(.*?)</a>', row, re.S)
        key = (doc, lang)
        if key in seen:
            continue
        seen.add(key)
        entries.append({
            "doc": doc, "author": author, "title": title, "editor": editor,
            "language": lang, "abbr": abbr,
            "parts": [" ".join(html.unescape(re.sub(r"<[^>]+>", "", p)).split()) for p in parts],
        })
    with open(out, "w", encoding="utf-8") as f:
        json.dump(entries, f, ensure_ascii=False, indent=1)
    print(len(entries), "documents;", dict(Counter(e["language"] for e in entries)))


if __name__ == "__main__":
    main()
