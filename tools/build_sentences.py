#!/usr/bin/env python3
"""Cut the corpus into sentences for practice material.

  build_sentences.py CORPUS_DIR [CORPUS_DIR ...] [--out sentences.jsonl.gz]

Each CORPUS_DIR is an output directory of build_corpus.py; list the preferred
source first. Only ancient texts are used (no commentaries or editorial
matter). Sentences are cut on
. ? ! (Roman name and date abbreviations are not sentence ends), keep the
citation span they came from, and are de-duplicated across editions.
Prints a size profile; with --out also writes the sentence bank.
"""
import collections, gzip, json, os, re, sys

WORD = re.compile(r"[^\W\d_]+", re.UNICODE)
ABBREV = {
    "a", "c", "cn", "d", "l", "m", "n", "p", "q", "t", "k", "s", "ti", "sex", "ser", "sp", "ap", "app",
    "mam", "kal", "non", "id", "cos", "coss", "pr", "tr", "pl", "f", "hs", "des", "imp", "aug", "caes",
    "ii", "iii", "iv", "v", "vi", "vii", "viii", "ix", "x", "xi", "xii", "xv", "xx", "cf", "sc", "etc",
}
END = re.compile(r"([.?!]+[\"'”’»)\]]*)\s+")


def split_sentences(text):
    out, start = [], 0
    for m in END.finditer(text):
        before = text[start:m.start()]
        last = re.search(r"([^\W\d_]+)'?$", before, re.UNICODE)
        if m.group(1).startswith(".") and last and last.group(1).lower() in ABBREV:
            continue
        out.append((start, m.end(1)))
        start = m.end()
    if start < len(text):
        out.append((start, len(text)))
    return out


def sentences_of(units):
    """Yield (ref_from, ref_to, kind, text) for one edition."""
    # join units, remembering which unit each character came from
    parts, bounds, pos = [], [], 0
    for u in units:
        parts.append(u["text"])
        bounds.append((pos, pos + len(u["text"]), u))
        pos += len(u["text"]) + 1
    text = " ".join(parts)
    i = 0
    for a, b in split_sentences(text):
        while i < len(bounds) and bounds[i][1] <= a:
            i += 1
        j = i
        while j + 1 < len(bounds) and bounds[j + 1][0] < b:
            j += 1
        if i >= len(bounds):
            break
        s = text[a:b].strip()
        if s:
            yield bounds[i][2]["ref"], bounds[j][2]["ref"], bounds[i][2]["kind"], s


def main():
    args = sys.argv[1:]
    out_path = None
    if "--out" in args:
        out_path = args[args.index("--out") + 1]
        del args[args.index("--out"):args.index("--out") + 2]
    seen = set()
    buckets = collections.Counter()
    kinds = collections.Counter()
    per_source = collections.Counter()
    total = dupes = 0
    out = gzip.open(out_path, "wt", encoding="utf-8") if out_path else None
    for corpus in args:
        catalog = json.load(open(os.path.join(corpus, "catalog.json")))
        for e in catalog:
            if e["lang"] != "lat" or not e.get("file") or e.get("category", "text") != "text":
                continue
            with gzip.open(os.path.join(corpus, e["file"]), "rt", encoding="utf-8") as f:
                units = [json.loads(line) for line in f]
            for ref_a, ref_b, kind, s in sentences_of(units):
                n = len(WORD.findall(s))
                if n < 2 or "[...]" in s:
                    continue
                # same sentence in another edition: ignore case, punctuation, u/v and i/j
                key = re.sub(r"[\W\d_]+", " ", s.lower().replace("v", "u").replace("j", "i")).strip()
                if key in seen:
                    dupes += 1
                    continue
                seen.add(key)
                total += 1
                per_source[e["source"]] += 1
                kinds["verse" if kind == "l" else "prose"] += 1
                bucket = "2-5" if n <= 5 else "6-10" if n <= 10 else "11-20" if n <= 20 else "21-40" if n <= 40 else "41+"
                buckets[bucket] += 1
                if out:
                    out.write(json.dumps({"src": e["source"], "ed": e["id"],
                                          "ref": ref_a if ref_a == ref_b else ref_a + "-" + ref_b,
                                          "n": n, "kind": kind, "text": s}, ensure_ascii=False) + "\n")
    if out:
        out.close()
    print("sentences: %d unique (%d repeats in other editions dropped)" % (total, dupes))
    print("by source:", dict(per_source))
    print("by form:", dict(kinds))
    for b in ("2-5", "6-10", "11-20", "21-40", "41+"):
        print("  %5s words: %7d  (%4.1f%%)" % (b, buckets[b], 100.0 * buckets[b] / max(total, 1)))


if __name__ == "__main__":
    main()
