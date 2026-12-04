#!/usr/bin/env python3
"""Download the TEI XML of every Latin document listed in a Perseus Hopper
catalogue (see hopper_catalog.py) through the site's own "download XML" endpoint.

Polite by design: one request at a time, a pause between requests, resumable.

usage: hopper_fetch.py CATALOG.json OUT_DIR [--delay 1.0]
"""
import json, os, sys, time, urllib.parse, urllib.request

UA = "LatinCorpusBuilder/0.1 (educational, single-threaded, 1 req/s)"
BASE = "https://www.perseus.tufts.edu/hopper/dltext?doc="


def main():
    catalog, out = sys.argv[1], sys.argv[2]
    delay = float(sys.argv[sys.argv.index("--delay") + 1]) if "--delay" in sys.argv else 1.0
    os.makedirs(out, exist_ok=True)
    docs = [e for e in json.load(open(catalog)) if e["language"] == "Latin"]
    log = []
    for i, e in enumerate(docs, 1):
        doc = e["doc"]
        path = os.path.join(out, doc.replace("Perseus:text:", "") + ".xml")
        if os.path.exists(path) and os.path.getsize(path) > 500:
            log.append((doc, "cached", os.path.getsize(path)))
            continue
        status, size = "error", 0
        for attempt in range(4):
            try:
                req = urllib.request.Request(BASE + urllib.parse.quote(doc, safe=""), headers={"User-Agent": UA})
                with urllib.request.urlopen(req, timeout=180) as r:
                    data = r.read()
                if b"<TEI" not in data[:4000] and b"<tei" not in data[:4000]:
                    status = "not-tei"
                else:
                    with open(path + ".part", "wb") as f:
                        f.write(data)
                    os.replace(path + ".part", path)
                    status, size = "ok", len(data)
                break
            except Exception as ex:  # network hiccup: back off and retry
                status = "error: %s" % ex
                time.sleep(2 ** (attempt + 1))
        log.append((doc, status, size))
        print("%d/%d %s %s %d" % (i, len(docs), doc, status, size), flush=True)
        time.sleep(delay)
    json.dump(log, open(os.path.join(out, "_fetch_log.json"), "w"), indent=1)
    bad = [l for l in log if l[1] not in ("ok", "cached")]
    print("done: %d ok, %d failed" % (len(log) - len(bad), len(bad)))
    for b in bad:
        print("FAILED", b)


if __name__ == "__main__":
    main()
