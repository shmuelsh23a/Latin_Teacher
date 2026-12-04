"""Read the text corpus (corpus/ in this repository) as streams of words with positions."""
import gzip, json, os, re
from array import array

from .model import norm

WORD = re.compile(r"[^\W\d_]+", re.UNICODE)

# corpus folder -> module id in modules.json
CORPORA = [("perseus-dl", "perseus-dl"), ("vulgate", "vulgate"), ("hopper", "hopper-only")]

_PREFIX = [
    ("adf", "aff"), ("adg", "agg"), ("adl", "all"), ("adn", "ann"), ("adp", "app"), ("adr", "arr"), ("ads", "ass"),
    ("adt", "att"), ("adc", "acc"), ("adqu", "acqu"), ("inl", "ill"), ("inm", "imm"), ("inp", "imp"), ("inr", "irr"),
    ("inb", "imb"), ("conl", "coll"), ("conm", "comm"), ("conp", "comp"), ("conr", "corr"), ("conb", "comb"),
    ("obp", "opp"), ("obc", "occ"), ("obf", "off"), ("subm", "summ"), ("subp", "supp"), ("subc", "succ"),
    ("subf", "suff"), ("subr", "surr"), ("subg", "sugg"), ("exs", "ex"), ("ecf", "eff"),
]
_SUPERLATIVE = re.compile(r"um(us|a|um|e|i|o|is|os|as|ae|am|arum|orum)$")


_WHOLE = {
    "quom": "cum", "quum": "cum", "set": "sed", "aput": "apud", "aut": "aud",     # haut -> aut, haud -> aud
    "ab": "a", "abs": "a", "ex": "e", "ac": "atque", "uti": "ut", "nei": "ni", "seu": "siue", "neu": "neue",
    "ei": "i", "eis": "is", "eidem": "idem", "eisdem": "isdem",
    "cotidie": "quotidie", "quicquam": "quidquam", "quicquid": "quidquid", "nunquam": "numquam",
    "unquam": "umquam", "tanquam": "tamquam", "eundem": "eumdem", "eandem": "eamdem",
}
_INSIDE = [
    ("uol", "uul"), ("quoi", "cui"), ("tempt", "tent"), ("intelleg", "intellig"), ("neglig", "negleg"),
    ("quatt", "quat"), ("mill", "mil"), ("litt", "lit"), ("iic", "ic"), ("nunqu", "numqu"), ("mps", "ms"),
    ("mpt", "mt"), ("nqu", "mqu"), ("ii", "i"), ("cunque", "cumque"),
]


def fold(word):
    """Key under which spelling variants of the same word form compare equal:
    adfero/affero, uolt/uult, optumus/optimus, omnis/omnes (accusative plural),
    caelum/coelum, harena/arena, consilii/consili, a/ab. Only for comparing two
    editions at the same place in a text; different words can share a key."""
    w = norm(word).replace("h", "").replace("y", "i").replace("k", "c")
    w = w.replace("ae", "e").replace("oe", "e")
    for a, b in _PREFIX:
        if w.startswith(a):
            w = b + w[len(a):]
            break
    for a, b in _INSIDE:
        if a in w:
            w = w.replace(a, b)
    w = _WHOLE.get(w, w)
    w = re.sub(r"uo(s|m)$", r"uu\1", w)
    w = _SUPERLATIVE.sub(r"im\1", w)
    if w.endswith("is"):
        w = w[:-2] + "es"
    return w


class Edition:
    """One Latin edition: its units and every word with the unit it is in and where."""

    def __init__(self, corpus_dir, folder, module, entry):
        self.module = module
        self.id = entry["id"]
        self.key = folder + "/" + entry["id"]
        self.entry = entry
        self.path = os.path.join(corpus_dir, folder, entry["file"])
        self.units = None

    def load(self):
        if self.units is not None:
            return self
        self.units, self.words = [], []
        self.unit_of, self.start, self.end = array("I"), array("I"), array("I")
        with gzip.open(self.path, "rt", encoding="utf-8") as f:
            for line in f:
                u = json.loads(line)
                i = len(self.units)
                self.units.append(u)
                for m in WORD.finditer(u["text"]):
                    self.words.append(fold(m.group()))
                    self.unit_of.append(i)
                    self.start.append(m.start())
                    self.end.append(m.end())
        return self

    def unload(self):
        self.units = None
        self.words = self.unit_of = self.start = self.end = None


def editions(corpus_dir, allowed_modules):
    out = []
    for folder, module in CORPORA:
        if module not in allowed_modules:
            continue
        with open(os.path.join(corpus_dir, folder, "catalog.json"), encoding="utf-8") as f:
            catalog = json.load(f)
        for e in catalog:
            if e["lang"] != "lat" or not e.get("file") or e.get("category", "text") != "text":
                continue
            if folder == "hopper" and e.get("perseus_dl_overlap", 0) >= 0.5:
                continue    # the data release has it
            out.append(Edition(corpus_dir, folder, module, e))
    return out


ABBREV = set("""a c cn d l m n p q t k s ti sex ser sp ap app mam kal non id cos coss pr tr pl f hs des imp aug
    caes ii iii iv v vi vii viii ix x xi xii xv xx cf sc etc""".split())
_END = re.compile(r"([.?!]+[\"'\u201d\u2019\u00bb)\]]*)\s+")


def sentences(edition):
    """Cut a loaded edition into sentences on . ? ! (not after Roman name and date
    abbreviations). Yields (ref_from, ref_to, text)."""
    parts, bounds, pos = [], [], 0
    for u in edition.units:
        parts.append(u["text"])
        bounds.append((pos, pos + len(u["text"]), u["ref"]))
        pos += len(u["text"]) + 1
    text = " ".join(parts)
    spans, start = [], 0
    for m in _END.finditer(text):
        last = re.search(r"([^\W\d_]+)'?$", text[start:m.start()], re.UNICODE)
        if m.group(1).startswith(".") and last and last.group(1).lower() in ABBREV:
            continue
        spans.append((start, m.end(1)))
        start = m.end()
    if start < len(text):
        spans.append((start, len(text)))
    i = 0
    for a, b in spans:
        while i < len(bounds) and bounds[i][1] <= a:
            i += 1
        if i >= len(bounds):
            break
        j = i
        while j + 1 < len(bounds) and bounds[j + 1][0] < b:
            j += 1
        if text[a:b].strip():
            yield bounds[i][2], bounds[j][2], text[a:b].strip()


def translated_refs(corpus_dir, allowed_modules):
    """{work id: set of citations that some English translation in the corpus has}."""
    out = {}
    for folder, module in CORPORA:
        if module not in allowed_modules:
            continue
        with open(os.path.join(corpus_dir, folder, "catalog.json"), encoding="utf-8") as f:
            catalog = json.load(f)
        for e in catalog:
            if e["lang"] != "eng" or not e.get("file"):
                continue
            work = e["id"].rsplit(".", 1)[0] if folder != "vulgate" else e["id"]
            refs = out.setdefault(work, set())
            with gzip.open(os.path.join(corpus_dir, folder, e["file"]), "rt", encoding="utf-8") as f:
                for line in f:
                    refs.add(json.loads(line)["ref"])
    return out


def has_translation(edition_key, ref, translated):
    """Is there an English unit with this citation (or the section above it) for the edition's work?"""
    folder, eid = edition_key.split("/", 1)
    work = eid if folder == "vulgate" else eid.rsplit(".", 1)[0]
    refs = translated.get(work)
    if not refs or not ref:
        return False
    return ref in refs or ref.rsplit(".", 1)[0] in refs
