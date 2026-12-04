#!/usr/bin/env python3
"""Measure how much of each Hopper document is also in the Perseus data
release, and record it in the Hopper catalogue as "perseus_dl_overlap"
(share of the document's 5-word sequences found in the data release,
ignoring case, punctuation and u/v, i/j spelling).

usage: compare_sources.py HOPPER_DIR PERSEUS_DL_DIR
"""
import gzip, json, os, re, sys


def shingles(path):
    w = []
    with gzip.open(path, "rt", encoding="utf-8") as f:
        for line in f:
            w += re.findall(r"[a-z]+", json.loads(line)["text"].lower().replace("v", "u").replace("j", "i"))
    return {hash(" ".join(w[i:i + 5])) for i in range(len(w) - 5)}


def main():
    hop, dl = sys.argv[1], sys.argv[2]
    hcat = json.load(open(os.path.join(hop, "catalog.json")))
    dcat = [e for e in json.load(open(os.path.join(dl, "catalog.json"))) if e["lang"] == "lat"]
    in_dl, in_hop = set(), set()
    dl_sets = {}
    for e in dcat:
        dl_sets[e["id"]] = shingles(os.path.join(dl, e["file"]))
        in_dl |= dl_sets[e["id"]]
    for e in hcat:
        if not e.get("file"):
            continue
        s = shingles(os.path.join(hop, e["file"]))
        if e["category"] != "editorial":
            in_hop |= s
        e["perseus_dl_overlap"] = round(len(s & in_dl) / max(len(s), 1), 3)
    with open(os.path.join(hop, "catalog.json"), "w", encoding="utf-8") as f:
        json.dump(hcat, f, ensure_ascii=False, indent=1)
    real = [e for e in hcat if e.get("file") and e["category"] != "editorial"]
    only_hop = [e for e in real if e["perseus_dl_overlap"] < 0.5]
    print("Hopper documents (excluding editorial matter): %d, %d words" % (len(real), sum(e["words"] for e in real)))
    print("  of which not in the data release: %d, %d words" % (len(only_hop), sum(e["words"] for e in only_hop)))
    for e in sorted(only_hop, key=lambda e: -e["words"]):
        print("    %-14s %-28s %-45s %7d  %.2f" % (e["id"], e["author"][:28], e["title"][:45], e["words"], e["perseus_dl_overlap"]))
    only_dl = [(e, len(dl_sets[e["id"]] & in_hop) / max(len(dl_sets[e["id"]]), 1)) for e in dcat]
    only_dl = [(e, c) for e, c in only_dl if c < 0.5]
    print("Data-release editions not on the Hopper: %d, %d words" % (len(only_dl), sum(e["words"] for e, _ in only_dl)))
    by_author = {}
    for e, _ in only_dl:
        by_author[e["author"]] = by_author.get(e["author"], 0) + e["words"]
    for a, n in sorted(by_author.items(), key=lambda x: -x[1]):
        print("    %-45s %7d" % (a, n))


if __name__ == "__main__":
    main()
