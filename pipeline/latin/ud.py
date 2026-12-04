"""Universal Dependencies features -> Token fields (used by LASLA and PROIEL)."""
from .model import Token, norm

CASE = {"Nom": "nom", "Gen": "gen", "Dat": "dat", "Acc": "acc", "Abl": "abl", "Voc": "voc", "Loc": "loc"}
GENDER = {"Masc": "m", "Fem": "f", "Neut": "n"}
INFL = {
    "IndEurA": "d1", "IndEurO": "d2", "IndEurX": "d3", "IndEurI": "d3i", "IndEurU": "d4", "IndEurE": "d5",
    "LatA": "c1", "LatE": "c2", "LatX": "c3", "LatI2": "c3io", "LatI": "c4",
    "LatAnom": "irr", "LatPron": "pron", "Ind": "indecl",
}
POS = {"AUX": "verb"}


def feats(s):
    if not s or s == "_":
        return {}
    return dict(kv.split("=", 1) for kv in s.split("|"))


def tense_of(f):
    vform, tense, aspect = f.get("VerbForm"), f.get("Tense"), f.get("Aspect")
    if vform == "Fin":
        if tense == "Pres":
            return "pres"
        if tense == "Pqp":
            return "plup"
        if tense == "Past":
            return "perf" if aspect == "Perf" else "impf"
        if tense == "Fut":
            return "futp" if aspect == "Perf" else "fut"
        return None
    if vform in ("Part", "Inf"):
        if aspect == "Perf" or tense == "Past":
            return "perf"
        if aspect == "Prosp" or tense == "Fut":
            return "fut"
        return "pres"
    return None


def token(form, lemma, upos, f):
    t = Token(form=form, lemma=norm(lemma), pos=POS.get(upos, upos.lower()))
    t.case = CASE.get(f.get("Case"))
    num = f.get("Number")
    t.number = "sg" if num == "Sing" else "pl" if num in ("Plur", "Plural") else None
    if "Gender" in f:
        t.gender = "".join(GENDER.get(g, "") for g in f["Gender"].split(",")) or None
    t.person = f.get("Person")
    vf = f.get("VerbForm")
    if vf:
        t.vform = {"Fin": "fin", "Inf": "inf", "Part": "part", "Gdv": "gdv", "Ger": "ger", "Sup": "sup"}.get(vf)
        t.tense = tense_of(f)
        t.mood = {"Ind": "ind", "Sub": "subj", "Imp": "imp"}.get(f.get("Mood"))
        t.voice = {"Act": "act", "Pass": "pass"}.get(f.get("Voice"))
    t.degree = {"Cmp": "cmp", "Abs": "sup", "Sup": "sup"}.get(f.get("Degree"))
    t.ptype = f["PronType"].lower() if "PronType" in f else None
    if f.get("Reflex") == "Yes":
        t.ptype = "refl"
    if f.get("Poss") == "Yes":
        t.ptype = "poss"
    t.ntype = f["NumType"].lower() if "NumType" in f else None
    ic = f.get("InflClass")
    if ic:
        first = ic.split(",")[0]
        t.infl = INFL.get(first)
        if ic in ("IndEurA,IndEurO", "IndEurO,IndEurA"):
            t.infl = "d2"       # an adjective of the first and second declension
    t.greek = f.get("Variant") == "Greek"
    return t
