"""Which syntactic constructions a sentence contains.

With a syntax treebank the clause types are read off the tree. Without one
(morphology only) the test is deliberately generous: a sentence is marked as
possibly containing a construction whenever its words allow it, so that it
is never shown to a learner too early.

Tags: relative-clause, ablative-absolute, indirect-statement, purpose-clause,
result-clause, indirect-command, fear-clause, ut-clause (an ut/ne clause of
unknown kind), cum-clause, indirect-question, conditional (with subjunctive).
"""

SAY = set("""dico aio inquam nego narro nuntio respondeo scribo trado fero memoro refero doceo ostendo demonstro
    promitto polliceor iuro fateor confiteor affirmo adfirmo confirmo clamo puto credo arbitror existimo opinor reor
    censeo iudico duco spero confido scio nescio ignoro intellego intelligo sentio uideo audio cognosco comperio
    animaduerto memini obliuiscor reperio inuenio disco suspicor constat apparet certiorem""".split())
MODAL = set("""possum queo nequeo debeo uolo nolo malo soleo coepi incipio desino desisto audeo conor cupio studeo
    statuo constituo decerno iubeo ueto cogo sino patior prohibeo licet oportet decet libet necesse paro propero
    dubito cunctor timeo uereor disco scio nescio""".split())
FEAR = set("timeo metuo uereor pertimesco extimesco paueo formido metus timor periculum".split())
RESULT_VERB = set("facio efficio perficio accido fio euenio contingo sequor consequor restat relinquo".split())
CORRELATIVE = set("tam ita sic adeo tantus talis tot totiens tantopere".split())
UT = {"ut", "uti", "ne", "quo", "quin", "quominus", "neue", "neu"}
SI = {"si", "nisi", "ni", "sin", "quodsi", "siue", "seu", "etsi", "etiamsi", "tametsi", "quasi"}
INTERROGATIVE = set("""cur quare quomodo quemadmodum quam quantus qualis quot quotiens ubi unde quo quando num utrum
    an uter quorsum quantum quantopere ecquis numquid""".split())
SUBJECT = ("SBJ", "nsubj")
SUBSTANTIVE = ("OBJ", "SBJ", "ccomp", "csubj", "xcomp", "PNOM")
ADVERBIAL = ("ADV", "advcl")


def _starts(rel, prefixes):
    return bool(rel) and rel.startswith(prefixes)


def constructions(s):
    T = s.tokens
    words = [t for t in T if t.pos != "punct"]
    out = set()
    lemmas = {t.lemma for t in words}
    subjunctive = [i for i, t in enumerate(T) if t.pos == "verb" and t.mood == "subj"]
    kids = {}
    if s.has_syntax:
        for i, t in enumerate(T):
            kids.setdefault(t.head - 1, []).append(i)

    def head(i):
        h = T[i].head - 1
        return h if 0 <= h < len(T) and h != i else None

    def clause_verb(i):
        """The verb of the clause a subordinator introduces: its head (UD) or its child (Perseus)."""
        h = head(i)
        if h is not None and T[h].pos == "verb" and T[i].rel in ("mark", "advmod", "advcl"):
            return h
        for k in kids.get(i, ()):
            if T[k].pos == "verb":
                return k
            for k2 in kids.get(k, ()):          # through a coordination
                if T[k2].pos == "verb":
                    return k2
        return None

    if any(t.lemma in ("qui", "quicumque") and t.ptype in ("rel", None) and t.pos in ("pron", "det") for t in words):
        out.add("relative-clause")

    # ablative absolute
    for i, t in enumerate(T):
        if t.vform == "part" and t.case == "abl":
            if not s.has_syntax:
                out.add("ablative-absolute")
            elif any(T[k].case == "abl" and _starts(T[k].rel, SUBJECT) for k in kids.get(i, ())):
                out.add("ablative-absolute")

    # accusative and infinitive
    infinitives = [i for i, t in enumerate(T) if t.vform == "inf"]
    if infinitives:
        if s.has_syntax:
            for i in infinitives:
                h = head(i)
                if any(T[k].case == "acc" and _starts(T[k].rel, SUBJECT) for k in kids.get(i, ())):
                    out.add("indirect-statement")
                elif T[i].rel in ("ccomp", "csubj") or (h is not None and T[h].lemma in SAY and
                                                        _starts(T[i].rel, ("OBJ", "SBJ"))):
                    out.add("indirect-statement")
        else:
            accusative = any(t.case == "acc" and t.pos in ("noun", "propn", "pron", "det", "adj") for t in words)
            verbs = {t.lemma for t in words if t.pos == "verb" and t.vform == "fin"}
            if accusative and (verbs & SAY or not verbs & MODAL):
                out.add("indirect-statement")

    if subjunctive:
        for i, t in enumerate(T):
            if t.pos == "punct":
                continue
            family = "ut" if t.lemma in UT and t.pos == "sconj" else \
                     "cum" if t.lemma == "cum" and t.pos == "sconj" else \
                     "si" if t.lemma in SI and t.pos in ("sconj", "cconj", "adv") else None
            if not family:
                continue
            v = clause_verb(i) if s.has_syntax else None
            if s.has_syntax and (v is None or T[v].mood != "subj"):
                if v is not None:
                    continue                    # ut, cum or si with the indicative
            if family == "cum":
                out.add("cum-clause")
            elif family == "si":
                out.add("conditional")
            elif v is None:
                out.add("ut-clause")
            else:
                rel = T[v].rel
                above = head(v) if T[i].rel == "mark" else head(i)
                governor = T[above].lemma if above is not None else ""
                if _starts(rel, SUBSTANTIVE):
                    if governor in FEAR:
                        out.add("fear-clause")
                    elif t.lemma in ("ut", "uti") and governor in RESULT_VERB:
                        out.add("result-clause")
                    else:
                        out.add("indirect-command")
                elif _starts(rel, ADVERBIAL):
                    negated = any(T[k].lemma == "non" for k in kids.get(v, ()))
                    if t.lemma in ("ut", "uti") and (lemmas & CORRELATIVE or negated):
                        out.add("result-clause")
                    else:
                        out.add("purpose-clause")
                else:
                    out.add("ut-clause")
        # indirect question: a question word with a subjunctive
        question = [i for i, t in enumerate(T) if t.ptype == "int" or
                    (t.lemma in INTERROGATIVE and t.pos in ("adv", "pron", "det", "sconj", "part"))]
        if question:
            if not s.has_syntax:
                out.add("indirect-question")
            else:
                for v in subjunctive:
                    if _starts(T[v].rel, SUBSTANTIVE + ("advcl",)) and any(
                            q in kids.get(v, ()) or head(q) in kids.get(v, ()) for q in question):
                        out.add("indirect-question")
    return out
