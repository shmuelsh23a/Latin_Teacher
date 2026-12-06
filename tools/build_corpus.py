#!/usr/bin/env python3
"""Build the text corpus from Perseus TEI XML.

  build_corpus.py hopper  CATALOG.json RAW_DIR  OUT_DIR
      RAW_DIR holds the XML files saved by hopper_fetch.py.
  build_corpus.py github  CLONE_DIR OUT_DIR
      CLONE_DIR is a checkout of github.com/PerseusDL/canonical-latinLit.

Each edition becomes OUT_DIR/<lang>/<id>.jsonl.gz, one citable unit per line
({"ref", "kind", "text"}), and OUT_DIR/catalog.json describes every edition.
"""
import glob, gzip, json, os, re, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import tei_extract as T

WORD = re.compile(r"[^\W\d_]+", re.UNICODE)


def write_units(path, units):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    # mtime=0 keeps the output byte-identical between runs
    with open(path, "wb") as raw, gzip.GzipFile(fileobj=raw, mode="wb", mtime=0, filename="") as gz:
        for u in units:
            gz.write((json.dumps(u, ensure_ascii=False) + "\n").encode("utf-8"))


def stats(units):
    return {
        "units": len(units),
        "verse_lines": sum(1 for u in units if u["kind"] == "l"),
        "words": sum(len(WORD.findall(u["text"])) for u in units),
    }


def clean(s):
    return " ".join((s or "").split())


LATIN_COMMON = set("et in est non ut cum ad quod qui si sed quae a ex de nec per atque esse aut quam se ab enim hoc iam etiam sunt".split())
MODERN_COMMON = set("der die das und den zu von mit ist nicht auch dem des sich wie vgl the of and to is that with for".split())


def hopper_category(e, units):
    """The Hopper lists some editorial matter and commentaries as "Latin".

    text        an ancient work
    commentary  an ancient commentary written in Latin (Servius)
    neo-latin   modern Latin literature
    editorial   a modern editor's notes, apparatus, introduction or index
    """
    words = [w.lower() for u in units for w in WORD.findall(u["text"])]
    latin = sum(w in LATIN_COMMON for w in words) / max(len(words), 1)
    modern = sum(w in MODERN_COMMON for w in words) / max(len(words), 1)
    t = e["title"].lower()
    if e["author"] == "Francis Glass":
        return "neo-latin"
    if "textual note" in t or "apparatus criticus" in t or re.search(r"\b(introduction|intro)$", t):
        return "editorial"
    if units and (modern > 0.015 or latin < 0.05):
        return "editorial"      # German or English commentary, indexes
    if "erklärt von" in t and latin < 0.15:
        return "editorial"
    if t.startswith("commentary on"):
        return "commentary"
    return "text"


def build_hopper(catalog_path, raw_dir, out_dir):
    catalog = []
    for e in json.load(open(catalog_path)):
        if e["language"] != "Latin":
            continue
        doc_id = e["doc"].replace("Perseus:text:", "")
        src = os.path.join(raw_dir, doc_id + ".xml")
        entry = {
            "id": doc_id, "source": "hopper", "lang": "lat",
            "hopper_doc": e["doc"],
            "url": "https://www.perseus.tufts.edu/hopper/text?doc=" + e["doc"],
            "author": e["author"], "title": e["title"], "editor": e["editor"], "abbr": e["abbr"],
            "parts": e.get("parts", []),
        }
        if not os.path.exists(src):
            entry["status"] = "not downloaded"
            catalog.append(entry)
            continue
        root = T.parse(src)
        units = T.extract_units(root)
        # the terms of each text, word for word: Perseus asks that the statement be left intact
        entry["availability"] = T.header_info(root).get("availability", "")
        entry["category"] = hopper_category(e, units)
        entry.update(stats(units))
        entry["file"] = "lat/%s.jsonl.gz" % doc_id
        write_units(os.path.join(out_dir, entry["file"]), units)
        catalog.append(entry)
    return catalog


def _cts_meta(path):
    root = T.parse(path)
    out = {}
    for el in root.iter():
        name = T._local(el)
        if name == "groupname" and "group" not in out:
            out["group"] = clean("".join(el.itertext()))
        elif name == "work":
            out["work_lang"] = el.get("{http://www.w3.org/XML/1998/namespace}lang")
            for ch in el:
                if T._local(ch) == "title" and "title" not in out:
                    out["title"] = clean("".join(ch.itertext()))
        elif name in ("edition", "translation"):
            urn = el.get("urn", "")
            d = {"type": name}
            for ch in el:
                n = T._local(ch)
                if n in ("label", "description") and n not in d:
                    d[n] = clean("".join(ch.itertext()))
            out.setdefault("versions", {})[urn.split(":")[-1]] = d
    return out


def build_github(clone_dir, out_dir):
    data = os.path.join(clone_dir, "data")
    catalog = []
    for group_dir in sorted(glob.glob(os.path.join(data, "*"))):
        gmeta = _cts_meta(os.path.join(group_dir, "__cts__.xml")) if os.path.exists(os.path.join(group_dir, "__cts__.xml")) else {}
        for work_dir in sorted(glob.glob(os.path.join(group_dir, "*"))):
            if not os.path.isdir(work_dir):
                continue
            cts = os.path.join(work_dir, "__cts__.xml")
            wmeta = _cts_meta(cts) if os.path.exists(cts) else {}
            for src in sorted(glob.glob(os.path.join(work_dir, "*.xml"))):
                base = os.path.basename(src)[:-4]
                if base == "__cts__":
                    continue
                m = re.search(r"-([a-z]{3})\d*$", base)
                lang = m.group(1) if m else "und"
                root = T.parse(src)
                units = T.extract_units(root)
                head = T.header_info(root)
                ver = wmeta.get("versions", {}).get(base, {})
                entry = {
                    "id": base, "source": "perseus-dl", "lang": lang,
                    "urn": "urn:cts:latinLit:" + base,
                    "author": gmeta.get("group") or head.get("author"),
                    "title": wmeta.get("title") or head.get("title"),
                    "label": ver.get("label"), "description": ver.get("description"),
                    "editor": head.get("editor"),
                    "type": ver.get("type") or ("edition" if lang == "lat" else "translation"),
                }
                entry.update(stats(units))
                entry["file"] = "%s/%s.jsonl.gz" % (lang, base)
                write_units(os.path.join(out_dir, entry["file"]), units)
                catalog.append(entry)
    return catalog


def main():
    mode = sys.argv[1]
    if mode == "hopper":
        out_dir = sys.argv[4]
        catalog = build_hopper(sys.argv[2], sys.argv[3], out_dir)
    elif mode == "github":
        out_dir = sys.argv[3]
        catalog = build_github(sys.argv[2], out_dir)
    else:
        sys.exit(__doc__)
    os.makedirs(out_dir, exist_ok=True)
    with open(os.path.join(out_dir, "catalog.json"), "w", encoding="utf-8") as f:
        json.dump(catalog, f, ensure_ascii=False, indent=1)
    by_lang = {}
    for e in catalog:
        d = by_lang.setdefault(e["lang"], [0, 0, 0])
        d[0] += 1
        d[1] += e.get("words", 0)
        d[2] += e.get("units", 0)
    for lang, (n, words, units) in sorted(by_lang.items()):
        print("%s: %d editions, %d words, %d units" % (lang, n, words, units))
    empty = [e["id"] for e in catalog if not e.get("units")]
    if empty:
        print("EMPTY:", empty)


if __name__ == "__main__":
    main()
