"""Perseus Latin Dependency Treebank 2.1: lemma, morphology and syntax, hand-annotated."""
import glob, os, re
from lxml import etree
from ..model import Sentence, Token, norm

MODULE = "perseus-treebank"

POS = {"n": "noun", "v": "verb", "t": "verb", "a": "adj", "d": "adv", "c": "cconj", "r": "adp", "p": "pron",
       "m": "num", "i": "intj", "e": "intj", "u": "punct"}
TENSE = {"p": "pres", "i": "impf", "r": "perf", "l": "plup", "t": "futp", "f": "fut"}
CASE = {"n": "nom", "g": "gen", "d": "dat", "a": "acc", "b": "abl", "v": "voc", "l": "loc"}
VFORM = {"i": "fin", "s": "fin", "m": "fin", "n": "inf", "p": "part", "d": "ger", "g": "gdv", "u": "sup"}
MOOD = {"i": "ind", "s": "subj", "m": "imp"}
ENCLITICS = {"que", "ne", "ue", "ve"}


def _token(w):
    form = w.get("form") or ""
    tag = (w.get("postag") or "").ljust(9, "-")
    lemma_raw = re.sub(r"\d+$", "", w.get("lemma") or "")
    t = Token(form=form, lemma=norm(lemma_raw), pos=POS.get(tag[0], "x"))
    if not re.search(r"[A-Za-z]", form):
        t.pos = "punct"
        return t
    if t.pos == "noun" and lemma_raw[:1].isupper():
        t.pos = "propn"
    t.person = tag[1] if tag[1] in "123" else None
    t.number = {"s": "sg", "p": "pl"}.get(tag[2])
    t.gender = tag[6] if tag[6] in "mfn" else None
    t.case = CASE.get(tag[7])
    t.degree = {"c": "cmp", "s": "sup"}.get(tag[8])
    if t.pos == "verb":
        t.vform = VFORM.get(tag[4])
        t.mood = MOOD.get(tag[4])
        t.tense = TENSE.get(tag[3])
        t.voice = {"a": "act", "p": "pass", "d": "pass"}.get(tag[5])
    rel = w.get("relation") or ""
    if t.pos == "cconj" and rel.startswith("AuxC"):
        t.pos = "sconj"
    return t


def read(root):
    for path in sorted(glob.glob(os.path.join(root, "v2.1", "Latin", "texts", "*.xml"))):
        work = os.path.basename(path).split(".perseus")[0]
        tree = etree.parse(path, etree.XMLParser(huge_tree=True))
        for s in tree.getroot().iter("sentence"):
            sent = Sentence(MODULE, work, s.get("id"), s.get("subdoc") or "", has_syntax=True)
            ids = {}
            words = [w for w in s.iter("word") if w.get("form") and not w.get("insertion_id")]
            for i, w in enumerate(words, 1):
                ids[w.get("id")] = i
            for w in words:
                t = _token(w)
                t.head = ids.get(w.get("head"), 0)
                t.rel = w.get("relation")
                f = norm(t.form)
                if t.form.startswith("-") or (t.lemma in ENCLITICS and sent.tokens and t.form.islower()
                                              and t.pos != "sconj" and f in ("que", "ue", "c")):   # ne + c = nec
                    t.enclitic = True
                    t.form = t.form.lstrip("-")
                sent.tokens.append(t)
            if sent.words():
                yield sent
