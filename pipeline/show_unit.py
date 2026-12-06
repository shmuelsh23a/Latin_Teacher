#!/usr/bin/env python3
"""Print what the app shows a learner for every word of a unit's sentences: the dictionary entry, the
gloss, the form, what the word is said to be doing, and the wrong answers of the gap exercise.

Reading this through is how wrong dictionary entries (liber "free" for libros, "books"), wrong links
between words and wrong answers that are right are found: the content build cannot see them.

usage: show_unit.py UNIT_ID [CONTENT_DB]        e.g. show_unit.py 6.04 > /tmp/6.04.txt
"""
import json, os, sqlite3, sys


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    here = os.path.dirname(os.path.abspath(__file__))
    path = sys.argv[2] if len(sys.argv) > 2 else os.path.join(here, "..", "app", "src", "main", "assets", "content.db")
    db = sqlite3.connect(path)
    db.row_factory = sqlite3.Row
    unit = db.execute("select n, id, lessons from unit where id=?", (sys.argv[1],)).fetchone()
    if unit is None:
        sys.exit("no unit %s in %s" % (sys.argv[1], path))
    words = {r["lemma"]: (r["headword"], r["gloss"]) for r in db.execute("select lemma, headword, gloss from word")}
    sentences = db.execute("select * from sentence where unit=? order by lesson, length(text), id", (unit["n"],)).fetchall()
    print("# unit %s: %d sentences in %d lessons" % (unit["id"], len(sentences), unit["lessons"]))
    for s in sentences:
        english = " || ".join([s["translation"]] + json.loads(s["alternatives"] or "[]"))
        print("\n## lesson %d  %s  (%s)\n   = %s" % (s["lesson"] + 1, s["text"], s["citation"], english))
        for t in db.execute("select * from token where sentence=? order by n", (s["id"],)):
            head, gloss = words.get(t["lemma"], ("?", "?"))
            notes = [t["form_key"] or "-"]
            if t["enclitic"]:
                notes.append("ENCLITIC:" + t["enclitic"])
            if t["role"]:
                notes.append("ROLE:" + t["role"])
            if t["link"]:
                notes.append("LINK:%s->%s" % (t["link"], t["link_to"]))
            if t["use"]:
                notes.append("USE:" + t["use"])
            if t["options"]:
                notes.append("GAP:" + ",".join(o[0] for o in json.loads(t["options"])))
            print("   %-16s %s | %s | %s" % (t["form"], head, gloss, "  ".join(notes)))


if __name__ == "__main__":
    main()
