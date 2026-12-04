"""Whitaker's Words: every reading a dictionary allows for a Latin word form.

Reads the data files of the WORDS program (DICTLINE.GEN, INFLECTS.LAT,
UNIQUES.LAT) and applies its stem + ending tables. It is used to

  * check the hand annotations against an independent source,
  * supply declension and conjugation classes where a source has none,
  * find forms that can be read in only one way,
  * supply short English glosses.

It does not reproduce the whole program: prefixes, suffixes, syncopated
perfects and spelling tricks are left out, so an unusual form may get no
reading. A missing reading is never taken as evidence against an annotation.
"""
import collections, os
from dataclasses import dataclass
from typing import Optional

from .model import norm

CASE = {"NOM": "nom", "GEN": "gen", "DAT": "dat", "ACC": "acc", "ABL": "abl", "VOC": "voc", "LOC": "loc"}
TENSE = {"PRES": "pres", "IMPF": "impf", "FUT": "fut", "PERF": "perf", "PLUP": "plup", "FUTP": "futp"}
MOOD = {"IND": "ind", "SUB": "subj", "IMP": "imp"}
DEGREE = {"POS": None, "COMP": "cmp", "SUPER": "sup", "X": None}
NUMBER = {"S": "sg", "P": "pl"}
NUM_SORT = ["CARD", "ORD", "DIST", "ADVERB"]
NTYPE = {"CARD": "card", "ORD": "ord", "DIST": "dist", "ADVERB": "mult"}
LATE = set("FGH")           # medieval and modern entries and endings
ENCLITICS = ("que", "ne", "ue")
PRONOUN = {"h": "hic", "i": "is", "ill": "ille", "ist": "iste", "ips": "ipse", "ego": "ego", "tu": "tu", "n": "nos",
           "u": "uos", "": "sui", "aliqu": "aliquis", "oll": "ille"}


@dataclass(slots=True)
class Entry:
    id: int
    stems: tuple
    pos: str                # N ADJ V ADV PREP CONJ INTERJ PRON PACK NUM
    decl: int = 0
    var: int = 0
    gender: str = ""
    kind: str = ""          # noun kind, verb kind, pronoun kind, numeral sort, adjective/adverb degree
    age: str = "X"
    freq: str = "X"
    meaning: str = ""
    lemma: str = ""         # dictionary form, normalised
    infl: Optional[str] = None
    greek: bool = False


@dataclass(slots=True)
class Reading:
    entry: Entry
    pos: str                        # as in model.Token
    case: Optional[str] = None
    number: Optional[str] = None
    gender: Optional[str] = None
    person: Optional[str] = None
    tense: Optional[str] = None
    mood: Optional[str] = None
    voice: Optional[str] = None
    vform: Optional[str] = None
    degree: Optional[str] = None
    ntype: Optional[str] = None
    enclitic: Optional[str] = None  # the reading is for the form without this ending
    rare: bool = False              # uncommon ending or entry

    @property
    def lemma(self):
        return self.entry.lemma

    def key(self):
        """What a learner would be asked about the form; gender is left to agreement."""
        gender = self.gender if self.pos in ("noun", "propn") else None
        return (self.entry.lemma, self.pos, self.case, self.number, gender, self.person, self.tense,
                self.mood, self.voice, self.vform, self.degree, self.enclitic)


def _decl_ok(d, v, D, V):
    return d == 0 or (d == D and (v == 0 or V == 0 or v == V))


def _gender_ok(g, G):
    return g == "X" or G == "X" or g == G or (g == "C" and G in "MF") or (G == "C" and g in "MF")


def _noun_class(e):
    d, v = e.decl, e.var
    if d == 9:
        return "indecl", False
    if d in (1, 2, 3) and v >= 6:
        return {1: "d1", 2: "d2", 3: "d3"}[d], True
    if d == 3:
        return ("d3i" if v in (3, 4) else "d3"), False
    return {1: "d1", 2: "d2", 4: "d4", 5: "d5"}.get(d), False


def _verb_class(e):
    d, v = e.decl, e.var
    if d == 1:
        return "c1"
    if d == 2:
        return "c2"
    if d == 3 and v == 1:
        s1, s2 = e.stems[0], e.stems[1]
        return "c3io" if s2 and s1 == s2 + "i" else "c3"
    if d == 3 and v == 4:
        return "c4"
    return "irr"


class Words:
    def __init__(self, root, late=False):
        self.entries = []
        self.stems = collections.defaultdict(list)       # stem -> [(entry, key)]
        self.endings = collections.defaultdict(list)     # ending -> [inflection tuple]
        self.uniques = collections.defaultdict(list)     # form -> [Reading]
        self.max_ending = 0
        self._inflections(os.path.join(root, "INFLECTS.LAT"), late)
        self._dictionary(os.path.join(root, "DICTLINE.GEN"), late)
        # the program has "sum" built in rather than in its dictionary file
        self._add(Entry(-1, ("s", "", "fu", "fut"), "V", 5, 1, kind="TO_BEING", freq="A", infl="irr",
                        meaning="be; exist; (also used to form verb perfect passive tenses) with NOM PERF PPL"))
        self._uniques(os.path.join(root, "UNIQUES.LAT"))
        self._cache = {}

    # ---- reading the files

    def _inflections(self, path, late):
        with open(path, encoding="latin-1") as f:
            for line in f:
                p = line.split("--")[0].split()
                if not p:
                    continue
                pos = p[0]
                try:
                    if pos == "N":
                        feats, rest = p[1:6], p[6:]          # decl var case number gender
                    elif pos in ("ADJ", "NUM"):
                        feats, rest = p[1:7], p[7:]          # decl var case number gender degree|sort
                    elif pos == "V":
                        feats, rest = p[1:8], p[8:]          # conj var tense voice mood person number
                    elif pos == "VPAR":
                        feats, rest = p[1:9], p[9:]          # conj var case number gender tense voice PPL
                    elif pos in ("SUPINE", "PRON"):
                        feats, rest = p[1:6], p[6:]          # decl var case number gender
                    elif pos == "ADV":
                        feats, rest = p[1:2], p[2:]          # degree
                    elif pos == "PREP":
                        feats, rest = p[1:2], p[2:]          # case
                    elif pos in ("CONJ", "INTERJ"):
                        feats, rest = [], p[1:]
                    else:
                        continue
                    key, size = int(rest[0]), int(rest[1])
                    ending = norm(rest[2]) if size else ""
                    age, freq = rest[-2], rest[-1]
                except (IndexError, ValueError):
                    continue
                if age in LATE and not late:
                    continue
                self.endings[ending].append((pos, tuple(feats), key, freq))
                self.max_ending = max(self.max_ending, len(ending))
        # missing from the file: illa, ipsa, ista as ablative singular feminine
        self.endings["a"].append(("PRON", ("6", "0", "ABL", "S", "F"), 1, "A"))

    def _dictionary(self, path, late):
        with open(path, encoding="latin-1") as f:
            for n, line in enumerate(f):
                stems = tuple(norm(line[i:i + 19]) if "zzz" not in line[i:i + 19] else "" for i in (0, 19, 38, 57))
                part = line[76:100].split()
                flags = line[100:110].split()
                if not part or len(flags) < 5:
                    continue
                e = Entry(n, stems, part[0], age=flags[0], freq=flags[3], meaning=line[110:].strip())
                if e.age in LATE and not late:
                    continue
                pos = e.pos
                try:
                    if pos == "N":
                        e.decl, e.var, e.gender, e.kind = int(part[1]), int(part[2]), part[3], part[4]
                        e.infl, e.greek = _noun_class(e)
                    elif pos == "ADJ":
                        e.decl, e.var, e.kind = int(part[1]), int(part[2]), part[3]
                        e.infl = {1: "d1", 3: "d3i", 9: "indecl"}.get(e.decl)
                        if e.decl == 2 or (e.decl == 3 and e.var >= 6):
                            e.infl, e.greek = "d1", True
                    elif pos == "V":
                        e.decl, e.var, e.kind = int(part[1]), int(part[2]), part[3]
                        e.infl = _verb_class(e)
                    elif pos in ("PRON", "PACK"):
                        e.decl, e.var, e.kind = int(part[1]), int(part[2]), part[3]
                        e.infl = "pron"
                    elif pos == "NUM":
                        e.decl, e.var, e.kind = int(part[1]), int(part[2]), part[3]
                    elif pos in ("ADV", "PREP"):
                        e.kind = part[1]
                except (IndexError, ValueError):
                    continue
                if pos == "V" and e.decl == 8:
                    continue                    # extra archaic forms of verbs listed elsewhere
                if pos == "PACK" or (pos == "PRON" and (e.decl, e.var) == (4, 2)):
                    continue                    # only with an added ending (qui-dam, i-dem): not handled
                self._add(e)

    def _add(self, e):
                pos, stems = e.pos, e.stems
                e.lemma = self._dictionary_form(e)
                self.entries.append(e)
                keys = {1: stems[0], 2: stems[1], 3: stems[2], 4: stems[3]}
                if pos == "ADJ" and e.kind in ("COMP", "SUPER"):
                    keys = {3 if e.kind == "COMP" else 4: stems[0]}
                elif pos == "ADV" and e.kind in ("COMP", "SUPER"):
                    keys = {2 if e.kind == "COMP" else 3: stems[0]}
                elif pos == "ADJ" and e.kind == "POS":
                    keys = {1: stems[0], 2: stems[1]}
                elif pos == "V" and e.kind == "PERFDEF":
                    keys = {3: stems[2] or stems[0], 4: stems[3]}
                for key, stem in keys.items():
                    if stem or e.id == -1 or (pos == "PRON" and key == 1 and "zzz" not in e.stems):
                        self.stems[stem].append((e, key))

    def _dictionary_form(self, e):
        stem = e.stems[0]
        if e.pos == "N":
            want = lambda f: f[2] == "NOM" and f[3] == "S" and _gender_ok(f[4], e.gender)
            pos, key = "N", 1
        elif e.pos == "ADJ":
            degree = e.kind if e.kind in ("COMP", "SUPER") else "POS"
            want = lambda f: f[2] == "NOM" and f[3] == "S" and f[4] in "MXC" and f[5] == degree
            pos, key = "ADJ", {"COMP": 3, "SUPER": 4}.get(e.kind, 1)
        elif e.pos == "V":
            if e.kind == "PERFDEF":
                want = lambda f: f[2:] == ("PERF", "ACTIVE", "IND", "1", "S")
                pos, key, stem = "V", 3, e.stems[2] or e.stems[0]
            elif e.kind == "IMPERS":
                want = lambda f: f[2:] == ("PRES", "ACTIVE", "IND", "3", "S")
                pos, key = "V", 1
            else:
                voice = "PASSIVE" if e.kind == "DEP" else "ACTIVE"
                want = lambda f: f[2:] == ("PRES", voice, "IND", "1", "S")
                pos, key = "V", 1
        elif e.pos == "PRON":
            if stem == "qu":
                return "qui" if e.kind in ("REL", "ADJECT") else "quis"
            return PRONOUN.get(stem, stem)
        else:
            return stem
        best = None
        for ending, infls in self.endings.items():
            for ipos, f, ikey, freq in infls:
                if ipos == pos and ikey == key and _decl_ok(int(f[0]), int(f[1]), e.decl, e.var) and want(f):
                    rank = (int(f[0]) == 0, int(f[1]) == 0, freq)
                    if best is None or rank < best[0]:
                        best = (rank, ending)
        return stem + best[1] if best else stem

    def _uniques(self, path):
        with open(path, encoding="latin-1") as f:
            lines = [l.rstrip("\n") for l in f]
        for i in range(0, len(lines) - 2, 3):
            form, p, meaning = norm(lines[i]), lines[i + 1].split(), lines[i + 2].strip()
            if not form or not p:
                continue
            e = Entry(-1 - i, (form, "", "", ""), p[0], meaning=meaning, lemma=form, infl="irr")
            try:
                if p[0] == "V":
                    e.decl, e.var = int(p[1]), int(p[2])
                    r = self._verb_reading(e, ("V", tuple(p[1:8]), 1, "A"))
                elif p[0] == "N":
                    e.infl = None
                    r = Reading(e, "noun", CASE.get(p[3]), NUMBER.get(p[4]), p[5].lower())
                elif p[0] in ("ADJ", "PRON"):
                    e.infl = "pron" if p[0] == "PRON" else None
                    r = Reading(e, "adj" if p[0] == "ADJ" else "pron", CASE.get(p[3]), NUMBER.get(p[4]), p[5].lower())
                elif p[0] == "ADV":
                    r = Reading(e, "adv")
                else:
                    continue
            except (IndexError, ValueError):
                continue
            if r:
                self.uniques[form].append(r)

    # ---- analysis

    def _verb_reading(self, e, infl):
        ipos, f, key, freq = infl
        dep = e.kind == "DEP"
        if ipos == "V":
            tense, voice, mood, person, number = f[2:7]
            if e.kind == "DEP" and voice != "PASSIVE":
                return None
            if e.kind == "SEMIDEP" and (voice != "ACTIVE" or key == 3):
                return None
            if e.kind == "IMPERS" and mood != "INF" and (person != "3" or number != "S"):
                return None
            if e.kind in ("INTRANS", "TO_BEING") and voice == "PASSIVE" and mood != "INF" and person != "3":
                return None
            r = Reading(e, "verb", tense=TENSE.get(tense), voice="act" if (dep or voice == "ACTIVE") else "pass")
            if mood == "INF":
                r.vform = "inf"
            else:
                r.vform, r.mood, r.person, r.number = "fin", MOOD.get(mood), person, NUMBER.get(number)
            return r
        if ipos == "VPAR":
            case, number, gender, tense, voice = f[2:7]
            if e.kind == "DEP" and tense == "PERF":
                voice = "ACTIVE"
            r = Reading(e, "verb", CASE.get(case), NUMBER.get(number), gender.lower())
            if tense == "FUT" and voice == "PASSIVE":
                r.vform = "gdv"
            else:
                r.vform, r.tense, r.voice = "part", TENSE.get(tense), "act" if voice == "ACTIVE" else "pass"
            return r
        if ipos == "SUPINE":
            return Reading(e, "verb", CASE.get(f[2]), vform="sup")
        return None

    def _readings(self, w):
        out = list(self.uniques.get(w, ()))
        for cut in range(max(0, len(w) - self.max_ending), len(w) + 1):
            stem, ending = w[:cut], w[cut:]
            infls = self.endings.get(ending)
            hits = self.stems.get(stem)
            if not infls or not hits:
                continue
            for e, skey in hits:
                for infl in infls:
                    ipos, f, key, freq = infl
                    if key != skey and not (key == 0 and skey == 1):
                        continue
                    r = None
                    if e.pos == "N" and ipos == "N":
                        if _decl_ok(int(f[0]), int(f[1]), e.decl, e.var) and _gender_ok(f[4], e.gender):
                            r = Reading(e, "propn" if e.kind in ("N", "L") else "noun", CASE.get(f[2]),
                                        NUMBER.get(f[3]),
                                        e.gender.lower() if e.gender in "MFN" else None)
                    elif e.pos == "ADJ" and ipos == "ADJ":
                        degree = {3: "COMP", 4: "SUPER"}.get(key, "POS")
                        if f[5] == degree and _decl_ok(int(f[0]), int(f[1]), e.decl, e.var):
                            r = Reading(e, "adj", CASE.get(f[2]), NUMBER.get(f[3]), f[4].lower(), degree=DEGREE[degree])
                    elif e.pos == "V" and ipos in ("V", "VPAR", "SUPINE"):
                        if _decl_ok(int(f[0]), int(f[1]), e.decl, e.var):
                            r = self._verb_reading(e, infl)
                    elif e.pos in ("PRON", "PACK") and ipos == "PRON":
                        if _decl_ok(int(f[0]), int(f[1]), e.decl, e.var):
                            r = Reading(e, "pron", CASE.get(f[2]), NUMBER.get(f[3]), f[4].lower())
                    elif e.pos == "NUM" and ipos == "NUM":
                        sort = e.kind if e.kind in NUM_SORT else NUM_SORT[key - 1]
                        if f[5] in (sort, "X") and _decl_ok(int(f[0]), int(f[1]), e.decl, e.var):
                            r = Reading(e, "num", CASE.get(f[2]), NUMBER.get(f[3]),
                                        f[4].lower(), ntype=NTYPE.get(sort))
                    elif e.pos == ipos == "ADV":
                        degree = e.kind if e.kind != "X" else ["POS", "COMP", "SUPER"][skey - 1]
                        if f[0] in (degree, "X"):
                            r = Reading(e, "adv", degree=DEGREE[degree])
                    elif e.pos == ipos == "PREP":
                        if f[0] == e.kind:
                            r = Reading(e, "adp", CASE.get(e.kind))
                    elif e.pos == ipos and ipos in ("CONJ", "INTERJ"):
                        r = Reading(e, "cconj" if ipos == "CONJ" else "intj")
                    if r:
                        r.rare = freq not in "XAB" or e.freq in "EFIMN"
                        out.append(r)
        return out

    def analyse(self, form):
        """All readings of a written word, including ones with -que, -ne or -ve split off."""
        w = norm(form)
        if w in self._cache:
            return self._cache[w]
        out = self._readings(w)
        for enc in ENCLITICS:
            if w.endswith(enc) and len(w) > len(enc) + 1:
                for r in self._readings(w[:-len(enc)]):
                    out.append(Reading(r.entry, r.pos, r.case, r.number, r.gender, r.person, r.tense, r.mood,
                                       r.voice, r.vform, r.degree, r.ntype, enc, r.rare))
        self._cache[w] = out
        return out


# the same word is filed under different parts of speech by different sources
_SAME_WORD_CLASS = [{"adj", "pron"}, {"adj", "num"}, {"adv", "cconj"}, {"adj", "noun"}, {"adv", "adp"}, {"verb", "adj"},
                    {"noun", "pron"}, {"noun", "num"}, {"pron", "num"}, {"adv", "noun"}, {"adv", "adj"},
                    {"adv", "pron"}, {"adv", "verb"}, {"adv", "num"}]


def agrees(r, t):
    """Does a dictionary reading say the same as an annotated token (model.Token)?
    Only what both record is compared."""
    pos = {"propn": "noun", "det": "pron", "sconj": "cconj", "part": "adv", "intj": "adv"}
    a, b = pos.get(r.pos, r.pos), pos.get(t.pos, t.pos)
    if a != b and {a, b} not in _SAME_WORD_CLASS:
        return False
    if a != b and "adv" in (a, b):
        return True         # an adverb in one source, a fixed case form in the other: nocte, tanto, parum
    if r.pos == "verb" and t.pos == "verb":
        rv = "gdv" if r.vform == "ger" else r.vform
        tv = "gdv" if t.vform == "ger" else t.vform
        if rv != tv:
            return False
        for name in ("tense", "mood", "person"):
            x, y = getattr(r, name), getattr(t, name)
            if x and y and x != y and not (name == "tense" and "for" in t.form[:5] and t.lemma.endswith("sum")):
                return False        # fore, foret: the sources disagree among themselves on the tense
        if r.voice and t.voice and r.voice != t.voice and not r.entry.kind == "DEP" and not t.lemma.endswith("or"):
            return False
    if r.case and t.case and r.case != t.case:
        return False
    if r.number and t.number and r.number != t.number:
        return False
    if r.degree != t.degree and r.pos == "adj" and t.pos == "adj" and (r.degree or t.degree) and r.entry.kind == "X":
        return False
    return True
