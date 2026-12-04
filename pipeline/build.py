#!/usr/bin/env python3
"""Milestone 1 report: when does each hand-annotated sentence become readable?

usage: build.py SOURCES_DIR [--profile free|commercial] [--per-unit 20] [--json out.json]
"""
import argparse, collections, json, sys, os

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from latin import analysis as A

BUCKETS = [("2-5", 2, 5), ("6-10", 6, 10), ("11-15", 11, 15)]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("sources")
    ap.add_argument("--profile", default="free", choices=["free", "commercial"])
    ap.add_argument("--per-unit", type=int, default=20)
    ap.add_argument("--json")
    a = ap.parse_args()

    units, unit_of = A.load_curriculum()
    n = len(units)
    everything = A.load_sentences(a.sources, a.profile)
    missing = A.fill_inflection(everything, A.inflection_lexicon(everything))
    schedule, freq = A.vocabulary_schedule(everything, unit_of, n, a.per_unit)
    dropped = collections.Counter()
    sents = []
    for s in everything:
        why = A.unusable(s)
        if why:
            dropped[why] += 1
        else:
            sents.append(s)
    print("sentences loaded: %d; usable: %d; dropped: %s" % (len(everything), len(sents), dict(dropped)))
    by_module = collections.Counter(s.module for s in sents)
    words = collections.Counter()
    for s in sents:
        words[s.module] += A.word_count(s)
    print("profile:", a.profile)
    for m in by_module:
        print("  %-18s %7d sentences %9d words" % (m, by_module[m], words[m]))
    print("  no inflection class for %d tokens (%d lemmas)" % (sum(missing.values()), len(missing)))

    result = {"profile": a.profile, "per_unit": a.per_unit, "modules": dict(by_module), "units": []}
    lengths = [A.word_count(s) for s in sents]
    for glosses in (None, 1, 2):
        graded, unknown = A.grade(sents, unit_of, n, schedule, glosses or 0)
        if unknown:
            print("  skills not in the curriculum:", unknown.most_common(8))
        table = collections.defaultdict(collections.Counter)
        for s, ln, (g, v) in zip(sents, lengths, graded):
            level = g if glosses is None else max(g, v)
            if level >= n:
                continue
            for name, lo, hi in BUCKETS:
                if lo <= ln <= hi:
                    table[level][name] += 1
                    table[level]["syntax" if s.has_syntax else "morph"] += 1
        label = "grammar only" if glosses is None else "grammar + vocabulary, %d glossed word%s allowed" % (glosses, "" if glosses == 1 else "s")
        print("\n== %s: sentences of 2-15 words that first become readable at each unit" % label)
        print("%-6s %-52s %6s %6s %6s | %7s %7s | %8s" % ("unit", "title", "2-5", "6-10", "11-15", "syntax", "morph", "cumul."))
        cum = 0
        rows = []
        for i, u in enumerate(units):
            c = table[i]
            tot = sum(c[b[0]] for b in BUCKETS)
            cum += tot
            rows.append({"unit": u["id"], "2-5": c["2-5"], "6-10": c["6-10"], "11-15": c["11-15"],
                         "syntax": c["syntax"], "morph": c["morph"], "cumulative": cum})
            print("%-6s %-52s %6d %6d %6d | %7d %7d | %8d" % (u["id"], u["title"][:52], c["2-5"], c["6-10"], c["11-15"], c["syntax"], c["morph"], cum))
        result["units"].append({"mode": label, "rows": rows})
    result["vocabulary"] = {units[i]["id"]: [l for l, u in schedule.items() if u == i] for i in range(n)}
    if a.json:
        with open(a.json, "w", encoding="utf-8") as f:
            json.dump(result, f, ensure_ascii=False, indent=1)
    print("\nfirst units' vocabulary:")
    for i in range(4):
        print(" ", units[i]["id"], " ".join(result["vocabulary"][units[i]["id"]]))


if __name__ == "__main__":
    main()
