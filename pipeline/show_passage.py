#!/usr/bin/env python3
"""Print what the app shows a reader for every word of a reading passage: the dictionary entry, the
gloss, the part of speech and form, and the note; then the questions with their answers.

Reading this through is how a word that shows the wrong dictionary entry (appello "call" for adpulsas,
"brought to land"), a wrong form or a note on the wrong word is found: the content build cannot see them.

usage: show_passage.py PASSAGE_ID_OR_PART [CONTENT_DB]      e.g. show_passage.py phaedrus > /tmp/phaedrus.txt
Every passage whose id contains the first argument is printed; "all" prints every passage.
"""
import json, os, sqlite3, sys

FIELDS = ("gcase", "number", "gender", "person", "tense", "mood", "voice", "vform", "degree")


def main():
    if len(sys.argv) < 2:
        sys.exit(__doc__)
    here = os.path.dirname(os.path.abspath(__file__))
    path = sys.argv[2] if len(sys.argv) > 2 else os.path.join(here, "..", "app", "src", "main", "assets", "content.db")
    db = sqlite3.connect(path)
    db.row_factory = sqlite3.Row
    units = {r["n"]: r["id"] for r in db.execute("select n, id from unit")}
    words = {r["lemma"]: (r["headword"], r["gloss"]) for r in db.execute("select lemma, headword, gloss from word")}
    passages = [p for p in db.execute("select * from passage order by n")
                if sys.argv[1] == "all" or sys.argv[1] in p["id"]]
    if not passages:
        sys.exit("no passage with %s in its id in %s" % (sys.argv[1], path))
    for p in passages:
        lines = json.loads(p["lines"]) if p["lines"] else []
        print("# %s: %s (%s)" % (p["id"], p["title"], p["citation"]))
        print("  pack %s; opens after unit %s; %s; translation: %s; sources: %s" % (
            p["pack"], units[p["unit"]],
            ("verse, %d of %d lines scanned" % (sum("metre" in x for x in lines), len(lines)) if lines else "verse, shown unscanned")
            if p["verse"] else "prose", p["translator"] or "own", p["module"]))
        print("  INTRO: " + p["intro"])
        for r in db.execute("select * from reading where passage=? order by n", (p["id"],)):
            print("\n## %d  %s\n   = %s" % (r["n"] + 1, r["text"], r["translation"]))
            for t in db.execute("select * from reading_token where reading=? order by n", (r["id"],)):
                head, gloss = words.get(t["lemma"], ("?", "?"))
                form = ".".join(t[k] for k in FIELDS if t[k]) or "-"
                extra = []
                if t["enclitic"]:
                    extra.append("ENCLITIC:" + t["enclitic"])
                if t["line_start"]:
                    extra.append("LINE")
                if t["note"]:
                    extra.append("NOTE: " + t["note"])
                print("   %-16s %s | %s | %s %s%s" % (t["form"], head, gloss, t["pos"], form,
                                                    ("  " + "  ".join(extra)) if extra else ""))
        for q in db.execute("select * from question where passage=? order by n", (p["id"],)):
            options = json.loads(q["options"])
            print("\n?? %s  [sentences %s]" % (q["text"], ", ".join(str(k + 1) for k in json.loads(q["sentences"]))))
            print("   RIGHT: " + options[0])
            for o in options[1:]:
                print("   wrong: " + o)
            print("   WHY: " + q["why"])
        print()


if __name__ == "__main__":
    main()
