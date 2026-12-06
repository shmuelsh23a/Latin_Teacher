#!/usr/bin/env python3
"""Find stretches of continuous Latin that could become reading passages.

A passage in the reader must be exactly what an edition prints between two citations, and every
sentence of it must be in the sentence bank with a hand-made analysis (see export_passages in
export_app.py). This script looks for such stretches whose grammar a learner has met by the end
of a given unit, and lists the best for a person to read and choose from. It chooses nothing.

    python3 pipeline/find_passages.py --bank build/content-free.sqlite --upto 2.13 --from 2.01

--upto   the last unit the learner has finished; every sentence must be readable with its grammar
--from   the first unit of the stage; passages that use grammar from here on are ranked higher
--spare  the share of sentences that may need later grammar, to be explained in a note;
         default 0. Continuous Latin that stays inside an early stage is very rare.
"""
import argparse
import gzip
import json
import os
import sqlite3
import unicodedata
from bisect import bisect_right

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))


def squeeze(text):
    text = "".join(c for c in unicodedata.normalize("NFD", text) if c not in "́̀")
    return " ".join(unicodedata.normalize("NFC", text).split())


def parent(ref):
    return ref.rsplit(".", 1)[0] if "." in ref else ""


def load_edition(edition):
    """The running text of an edition, and where each of its units begins and ends in it."""
    source, ident = edition.split("/", 1)
    books = json.load(open(os.path.join(ROOT, "corpus", source, "catalog.json"), encoding="utf8"))
    entry = next((e for e in books if e["id"] == ident and e["lang"] == "lat"), None)
    if entry is None:
        return None
    refs, starts, ends, parts, at = [], [], [], [], 0
    with gzip.open(os.path.join(ROOT, "corpus", source, entry["file"]), "rt", encoding="utf8") as f:
        for line in f:
            u = json.loads(line)
            text = squeeze(u["text"])
            if not text:
                continue
            refs.append(u["ref"])
            starts.append(at)
            ends.append(at + len(text))
            parts.append(text)
            at += len(text) + 1
    return {"entry": entry, "text": " ".join(parts), "refs": refs, "starts": starts, "ends": ends}


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--bank", default=os.path.join(ROOT, "build", "content-free.sqlite"))
    ap.add_argument("--upto", required=True)
    ap.add_argument("--from", dest="first", required=True)
    ap.add_argument("--spare", type=float, default=0.0)
    ap.add_argument("--min-words", type=int, default=45)
    ap.add_argument("--max-words", type=int, default=130)
    ap.add_argument("--top", type=int, default=40)
    ap.add_argument("--work", help="only editions whose id or title contains this")
    ap.add_argument("--verse", choices=["yes", "no"], help="only verse, or only prose")
    a = ap.parse_args()

    db = sqlite3.connect(a.bank)
    db.row_factory = sqlite3.Row
    unit_n = {r["id"]: r["n"] for r in db.execute("select n, id from unit")}
    unit_id = {n: i for i, n in unit_n.items()}
    upto, first = unit_n[a.upto], unit_n[a.first]
    taken = set()
    for path in os.listdir(os.path.join(ROOT, "content", "passages")):
        if path.endswith(".md"):
            head = dict(l.split(":", 1) for l in open(os.path.join(ROOT, "content", "passages", path), encoding="utf8")
                        .read().split("## Text")[0].splitlines() if ":" in l and not l.startswith("#"))
            taken.add((head["edition"].strip(), head["from"].strip()))

    found = []
    editions = [r[0] for r in db.execute("select distinct edition from sentence where edition is not null")]
    for edition in sorted(editions):
        ed = load_edition(edition)
        if ed is None:
            continue
        e = ed["entry"]
        if a.work and a.work.lower() not in (e["id"] + " " + e["title"] + " " + e["author"]).lower():
            continue
        verse = e.get("verse_lines", 0) > e.get("units", 1) / 2
        if a.verse and (a.verse == "yes") != verse:
            continue
        where = {}
        for i, ref in enumerate(ed["refs"]):
            where.setdefault(ref, i)
        # place each sentence of the bank in the running text
        placed = []
        for s in db.execute("select id, text, words, unit_grammar, cite_from, grade from sentence "
                            "where edition=? and excerpt_of is null and grade in ('A','R')", (edition,)):
            i = where.get(s["cite_from"])
            if i is None:
                continue
            text = squeeze(s["text"])
            at = ed["text"].find(text, ed["starts"][i])
            if at < 0 or at > ed["ends"][min(i + 1, len(ed["ends"]) - 1)]:
                continue
            placed.append((at, at + len(text), s["words"], s["unit_grammar"], text))
        placed.sort()
        unit_start, unit_end = set(ed["starts"]), set(ed["ends"])
        # every window of sentences that follow one another without a gap, from the start of a
        # printed unit to the end of one
        for i in range(len(placed)):
            if placed[i][0] not in unit_start:
                continue
            words, late, new = 0, 0, 0
            for j in range(i, len(placed)):
                if j > i and placed[j][0] != placed[j - 1][1] + 1:
                    break
                words += placed[j][2]
                if words > a.max_words:
                    break
                g = placed[j][3]
                if g > upto:
                    late += 1
                elif g >= first:
                    new += 1
                if words < a.min_words or placed[j][1] not in unit_end or late > a.spare * (j - i + 1):
                    continue
                u0 = bisect_right(ed["starts"], placed[i][0]) - 1
                u1 = bisect_right(ed["starts"], placed[j][1] - 1) - 1
                if (edition, ed["refs"][u0]) in taken:
                    continue
                # a whole chapter, poem or letter: its neighbours belong to another one
                opens = u0 == 0 or parent(ed["refs"][u0 - 1]) != parent(ed["refs"][u0])
                closes = u1 == len(ed["refs"]) - 1 or parent(ed["refs"][u1 + 1]) != parent(ed["refs"][u1])
                n = j - i + 1
                score = new / n + (0.5 if opens else 0) + (0.5 if closes else 0) - 2.0 * late / n
                found.append({"score": score, "edition": edition, "author": e["author"], "title": e["title"],
                              "from": ed["refs"][u0], "to": ed["refs"][u1], "words": words, "sentences": n,
                              "new": new, "late": late, "opens": opens, "closes": closes, "verse": verse,
                              "latest": unit_id.get(max(p[3] for p in placed[i:j + 1]), "beyond the course"),
                              "text": " ".join(p[4] for p in placed[i:j + 1])})
    # the best window for each starting point, then the best overall, a few per work at most
    best = {}
    for f in found:
        k = (f["edition"], f["from"])
        if k not in best or (f["score"], f["words"]) > (best[k]["score"], best[k]["words"]):
            best[k] = f
    per_work, shown = {}, 0
    for f in sorted(best.values(), key=lambda f: (-f["score"], -f["words"])):
        if per_work.get(f["edition"], 0) >= 4:
            continue
        per_work[f["edition"]] = per_work.get(f["edition"], 0) + 1
        print("%.2f  %s, %s %s to %s  [%s]%s" % (f["score"], f["author"], f["title"], f["from"], f["to"], f["edition"],
                                                "  verse" if f["verse"] else ""))
        print("      %d words, %d sentences, %d on this stage's grammar, %d later; latest unit %s; %s%s"
              % (f["words"], f["sentences"], f["new"], f["late"], f["latest"],
                 "opens a section" if f["opens"] else "", ", closes it" if f["closes"] else ""))
        print("      " + f["text"])
        shown += 1
        if shown >= a.top:
            break
    print("%d windows, %d starting points" % (len(found), len(best)))


if __name__ == "__main__":
    main()
