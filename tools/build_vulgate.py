#!/usr/bin/env python3
"""Build corpus/vulgate from the public-domain Bibles in
github.com/seven1m/open-bibles: the Clementine Latin Vulgate and the
Douay-Rheims English translation, which follows the Vulgate verse by verse.

usage: build_vulgate.py lat-clementine.usfx.xml eng-dra.usfx.xml OUT_DIR

One file per book, one line per verse, ref = chapter.verse.
"""
import json, os, re, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from lxml import etree
from build_corpus import write_units, stats

SKIP = {"f", "x", "h", "toc", "id", "ide", "rem", "s", "d", "fig", "table"}   # notes, headings, front matter


def plain(text):
    """The Clementine text prints ae/oe as ligatures; the rest of the corpus does not."""
    return text.replace("æ", "ae").replace("Æ", "Ae").replace("œ", "oe").replace("Œ", "Oe")


def read_usfx(path, latin):
    """Return [(book_id, book_name, [units])] in file order."""
    books, cur = [], None
    chapter = verse = None
    buf = []

    def close_verse():
        nonlocal verse
        if cur is not None and verse is not None:
            text = " ".join("".join(buf).split())
            text = re.sub(r"\s+([,;:.!?])", r"\1", text)
            if latin:
                text = plain(text)
            if text:
                cur[2].append({"ref": "%s.%s" % (chapter, verse), "kind": "p", "text": text})
        buf.clear()
        verse = None

    def walk(el):
        nonlocal cur, chapter, verse
        tag = el.tag if isinstance(el.tag, str) else None
        if tag is None or tag in SKIP:
            if tag == "h" and cur is not None and not cur[1]:
                cur[1] = " ".join("".join(el.itertext()).split())
            return
        if tag == "book":
            cur = [el.get("id"), "", []]
            books.append(cur)
            chapter = verse = None
        elif tag == "c":
            close_verse()
            chapter = el.get("id")
        elif tag == "v":
            close_verse()
            verse = el.get("id")
        elif tag == "ve":
            close_verse()
        if el.text and verse is not None:
            buf.append(el.text)
        for ch in el:
            walk(ch)
            if ch.tail and verse is not None:
                buf.append(ch.tail)
        if tag in ("p", "q"):
            buf.append(" ")
        if tag == "book":
            close_verse()

    walk(etree.parse(path, etree.XMLParser(huge_tree=True)).getroot())
    return books


def main():
    lat_path, eng_path, out_dir = sys.argv[1:4]
    catalog = []
    for lang, path, version in (("lat", lat_path, "Clementine Vulgate"),
                                ("eng", eng_path, "Douay-Rheims 1899 American Edition")):
        for book_id, name, units in read_usfx(path, lang == "lat"):
            entry = {
                "id": "vulgate." + book_id, "source": "vulgate", "lang": lang,
                "author": "Biblia Sacra Vulgata", "title": plain(name or book_id), "label": version,
                "type": "edition" if lang == "lat" else "translation",
                "category": "text", "licence": "Public Domain",
            }
            entry.update(stats(units))
            entry["file"] = "%s/%s.jsonl.gz" % (lang, book_id)
            write_units(os.path.join(out_dir, entry["file"]), units)
            catalog.append(entry)
    with open(os.path.join(out_dir, "catalog.json"), "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, indent=1)
    for lang in ("lat", "eng"):
        es = [e for e in catalog if e["lang"] == lang]
        print("%s: %d books, %d verses, %d words" % (lang, len(es), sum(e["units"] for e in es), sum(e["words"] for e in es)))


if __name__ == "__main__":
    main()
