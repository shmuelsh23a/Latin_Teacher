"""What a learner must have been taught to read a word.

skills(token) returns the set of grammar skills a token needs; lemma_skills(token)
returns only those that belong to the dictionary entry (its declension,
conjugation or pronoun family), which decide when the word can be introduced
as vocabulary. Skill names are the ones used in curriculum.json.
"""

SUM = {"sum", "absum", "adsum", "desum", "insum", "intersum", "obsum", "praesum", "prosum", "subsum", "supersum"}
UOLO = {"uolo", "nolo", "malo"}
EO = {"eo", "abeo", "adeo", "anteeo", "circumeo", "coeo", "exeo", "ineo", "intereo", "introeo", "obeo", "pereo",
      "praeeo", "praetereo", "prodeo", "redeo", "subeo", "transeo", "ueneo", "queo", "nequeo"}
FERO = {"fero", "affero", "adfero", "aufero", "circumfero", "confero", "defero", "differo", "effero", "infero",
        "offero", "perfero", "praefero", "profero", "refero", "suffero", "transfero"}
FIO = {"fio", "confio", "defio", "interfio", "superfio"}
DEFECTIVE = {"inquam", "aio", "memini", "odi", "coepi"}

PERSONAL = {"ego", "tu", "nos", "uos"}
REFLEXIVE = {"sui", "se"}
POSSESSIVE = {"meus", "tuus", "suus", "noster", "uester", "uoster"}
DEMONSTRATIVE = {"is": "pron.is", "hic": "pron.hic", "ille": "pron.ille", "iste": "pron.iste",
                 "ipse": "pron.ipse", "idem": "pron.idem"}
INDEFINITE = {"aliquis", "aliqui", "quidam", "quisque", "quisquam", "quicumque", "quiuis", "quilibet", "quisquis",
              "quispiam", "unusquisque", "nemo", "nihil", "nihilum", "nil", "ecquis", "quisnam", "siquis", "nequis"}
PRONOMINAL_ADJ = {"unus", "nullus", "ullus", "solus", "totus", "alius", "alter", "uter", "neuter", "uterque",
                  "nonnullus", "alteruter"}

DECL = {"d1": "decl.1", "d2": "decl.2", "d3": "decl.3", "d3i": "decl.3i", "d4": "decl.4", "d5": "decl.5",
        "indecl": "decl.indecl"}
CONJ = {"c1": "conj.1", "c2": "conj.2", "c3": "conj.3", "c3io": "conj.3io", "c4": "conj.4"}


def is_deponent(t):
    return t.pos == "verb" and t.lemma.endswith("or")


def _adjective_class(t):
    if t.infl in ("d1", "d2"):
        return "adj.212"
    if t.infl in ("d3", "d3i"):
        return "adj.3"
    if t.infl == "indecl":
        return None
    return "adj.unknown"


def lemma_skills(t):
    p, lemma = t.pos, t.lemma
    out = set()
    if p in ("noun", "propn"):
        if t.greek:
            out.add("decl.greek")
        elif t.infl == "d2" and t.gender == "n":
            out.add("decl.2n")
        else:
            out.add(DECL.get(t.infl, "decl.unknown"))
    elif p == "adj":
        c = _adjective_class(t)
        if c and not t.degree:
            out.add(c)
    elif p in ("pron", "det"):
        if lemma in PERSONAL:
            out.add("pron.pers")
        elif lemma in REFLEXIVE:
            out.add("pron.refl")
        elif lemma in POSSESSIVE:
            out.add("adj.212")
        elif lemma in DEMONSTRATIVE:
            out.add(DEMONSTRATIVE[lemma])
        elif lemma in ("qui", "quis"):
            if t.ptype == "ind":
                out.add("pron.indef")
            elif t.ptype == "int" or (lemma == "quis" and t.ptype != "rel"):
                out.add("pron.int")
            else:
                out.add("pron.rel")
        elif lemma in INDEFINITE:
            out.add("pron.indef")
        elif lemma in PRONOMINAL_ADJ:
            out.add("pron.adj")
        elif t.infl in ("d1", "d2", "d3", "d3i"):
            out.add(_adjective_class(t))        # omnis, multus, tantus, talis ...
        else:
            out.add("pron.other")
    elif p == "num":
        if t.ntype == "ord":
            out.add("num.ord")
        elif t.ntype == "card" or t.ntype is None:
            out.add("num.card")
        else:
            out.add("num.other")
    elif p == "verb":
        irregular = t.infl in ("irr", None)
        if lemma in SUM:
            out.add("v.sum")
        elif lemma == "possum":
            out.add("v.possum")
        elif lemma in UOLO and irregular:
            out.add("v.uolo")
        elif lemma in EO and irregular:
            out.add("v.eo")
        elif lemma in FERO and irregular:
            out.add("v.fero")
        elif lemma in FIO:
            out.add("v.fio")
        elif lemma in DEFECTIVE:
            out.add("v.defective")
        elif t.infl in CONJ:
            out.add(CONJ[t.infl])
        elif t.infl == "irr":
            out.add("v.irreg")
        else:
            out.add("conj.unknown")
        if is_deponent(t):
            out.add("v.dep")
    return out


def skills(t):
    out = lemma_skills(t)
    p = t.pos
    if t.case and p in ("noun", "propn", "adj", "pron", "det", "num", "verb"):
        out.add("case." + t.case)
    if t.degree and p in ("adj", "adv", "det"):
        out.add("deg." + t.degree)
    if p == "verb":
        voice = t.voice or "act"
        if t.vform == "fin":
            if t.mood == "imp":
                out.add("imp.fut" if t.tense == "fut" else "imp." + voice)
            elif t.mood and t.tense:
                out.add("fin.%s.%s.%s" % (t.mood, t.tense, voice))
            else:
                out.add("fin.unknown")
        elif t.vform == "inf":
            out.add("inf.%s.%s" % (t.tense or "pres", voice))
        elif t.vform == "part":
            out.add("part." + (t.tense or "perf"))
        elif t.vform == "gdv":
            out.add("gerundive")
        elif t.vform == "ger":
            out.add("gerund")
        elif t.vform == "sup":
            out.add("supine")
    return out
