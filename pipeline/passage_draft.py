#!/usr/bin/env python3
"""Show what the bank knows about a stretch of an edition, for writing a passage file.

    python3 pipeline/passage_draft.py EDITION FROM TO [--bank build/content-free.sqlite]

For each sentence between the two citations: the unit whose grammar it needs, its text, and for
each word the form, the glossary key and the analysis. A word marked * has no glossary entry yet.
The sentences are printed as the '## Text' rows of a passage file want them."""
import argparse
import glob
import os
import sqlite3

import export_app as x
from find_passages import load_edition, squeeze


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("edition")
    ap.add_argument("first")
    ap.add_argument("last")
    ap.add_argument("--bank", default=os.path.join(x.ROOT, "build", "content-free.sqlite"))
    ap.add_argument("--brief", action="store_true", help="the sentences only")
    a = ap.parse_args()
    db = sqlite3.connect(a.bank)
    db.row_factory = sqlite3.Row
    unit_id = {r["n"]: r["id"] for r in db.execute("select n, id from unit")}
    content = os.path.join(x.ROOT, "content")
    glossary = x.read_glossary(*(sorted(glob.glob(os.path.join(content, "stage*", "glossary.tsv")))
                                 + [os.path.join(content, "passages", "glossary.tsv")]))
    x.read_corrections(os.path.join(content, "analysis.tsv"))
    ed = load_edition(a.edition)
    i0, i1 = ed["refs"].index(a.first), len(ed["refs"]) - 1 - ed["refs"][::-1].index(a.last)
    lo, hi = ed["starts"][i0], ed["ends"][i1]
    placed = []
    for s in db.execute("select * from sentence where edition=? and excerpt_of is null and grade in ('A','R')", (a.edition,)):
        text = squeeze(s["text"])
        at = ed["text"].find(text, lo)
        if 0 <= at and at + len(text) <= hi:
            placed.append((at, at + len(text), s))
    placed.sort(key=lambda p: p[0])
    at, missing = lo, {}
    n = 0
    for start, end, s in placed:
        if start < at:
            continue        # a second source's copy of what has just been shown, often divided differently
        n += 1
        if start != at:
            print("!! NOT IN THE BANK: " + ed["text"][at:start])
        at = end + 1
        print("%d. [%s, %s, %s] %s" % (n, unit_id.get(s["unit_grammar"], "beyond"), s["module"], s["cite_from"], s["text"]))
        if a.brief:
            continue
        words = []
        for t in x.load_tokens(db, s["id"], glossary):
            feats = ".".join(str(t[k]) for k in ("gcase", "number", "gender", "person", "tense", "mood", "voice", "vform", "degree") if t[k])
            star = "" if t["lemma"] in glossary else "*"
            if star:
                missing.setdefault(t["lemma"], set()).add(t["form"])
            words.append("%s=%s%s/%s%s" % (t["form"], star, t["lemma"], t["pos"], ":" + feats if feats else ""))
        print("   " + "  ".join(words))
    if at - 1 != hi:
        print("!! NOT IN THE BANK: " + ed["text"][at:hi])
    if missing:
        print("no glossary entry: " + ", ".join("%s (%s)" % (k, "/".join(sorted(v))) for k, v in sorted(missing.items())))


if __name__ == "__main__":
    main()
