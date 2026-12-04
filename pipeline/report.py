#!/usr/bin/env python3
"""Print the tables of the content report from build.py's output.

usage: report.py DIR        (DIR holds report-free.json and/or report-commercial.json)
"""
import json, os, sys

MODES = [("grammar", "Grammar only"), ("gloss1", "Grammar and vocabulary, 1 new word glossed"),
         ("gloss2", "Grammar and vocabulary, 2 new words glossed")]


def sections(ranges):
    return ", ".join(str(a) if a == b else "%d–%d" % (a, b) for a, b in ranges)


def main():
    folder = sys.argv[1]
    for profile in ("free", "commercial"):
        path = os.path.join(folder, "report-%s.json" % profile)
        if not os.path.exists(path):
            continue
        r = json.load(open(path, encoding="utf-8"))
        a = r["annotated"]
        print("## Profile: %s\n" % profile)
        print("Modules: " + "; ".join("%s (%s)" % (m["id"], m["licence"]) for m in r["modules"]) + "\n")
        print("| | |\n|---|---|")
        print("| Hand-annotated sentences loaded | %d |" % a["loaded"])
        print("| Found in the corpus text | %d (%.0f%%) |" % (a["found_in_corpus"], 100 * a["found_in_corpus"] / a["loaded"]))
        print("| Usable whole sentences | %d |" % a["usable_whole"])
        print("| Usable clause excerpts | %d |" % a["usable_excerpts"])
        total = sum(a["dictionary_check"].values())
        for k, label in (("confirmed", "every word confirmed by the dictionary"),
                         ("partly", "some words not in the dictionary, none contradicted"),
                         ("conflict", "a word contradicted by the dictionary")):
            n = a["dictionary_check"].get(k, 0)
            print("| … %s | %d (%.1f%%) |" % (label, n, 100 * n / total))
        print("| … with an English translation of the passage in the corpus | %d |" % a["with_translation"])
        print("| Grammar examples (grade B) | %d, %d with a citation |" % (r["examples"]["total"], r["examples"]["with_citation"]))
        print("| Corpus sentences with one possible reading (grade C) | %d |" % r["single_reading"]["sentences"])
        print()
        for mode, label in MODES:
            print("### %s: %s\n" % (profile, label))
            print("Sentences of 2–15 words that first become readable at each unit.\n")
            print("| Unit | Title | A&G §§ | New | on the unit's topic | 2–5 words | 6–10 | 11–15 | excerpts | with syntax tree | Running total | Grade B examples | Grade C |")
            print("|---|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|")
            cum = 0
            for u in r["units"]:
                c = u["A"][mode]
                cum += c.get("total", 0)
                print("| %s | %s | %s | %d | %d | %d | %d | %d | %d | %d | %d | %d | %d |" % (
                    u["unit"], u["title"], sections(u["grammar"]), c.get("total", 0), c.get("on_topic", 0),
                    c.get("2-5", 0), c.get("6-10", 0), c.get("11-15", 0), c.get("excerpt", 0), c.get("syntax", 0),
                    cum, u["B"].get("examples", 0), u["C"].get(mode, 0)))
            print()


if __name__ == "__main__":
    main()
