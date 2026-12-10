#!/usr/bin/env python3
"""Builds the content database that ships inside the app.

    python3 pipeline/export_app.py BUILD_DIR SOURCES_DIR [--profile free] [--out app/src/main/assets/content.db]

Reads the hand-written course material in content/ (grammar cards, paradigm
tables, the chosen sentences with their translations, the glossary) and joins
it with the analysed sentences in BUILD_DIR/content-<profile>.sqlite, which
pipeline/build.py makes. Nothing is taken from a module that the profile
leaves out.

The export stops with an error if
  - a chosen sentence is not in the analysed database, or its words cannot be
    lined up with the annotation,
  - a word has no glossary entry,
  - a paradigm form is not recognised by the dictionary with the meaning its
    row and column give it, or has an ending not in the list of known endings,
  - a card quotes a sentence that is not among the chosen ones.
"""
import argparse, difflib, glob, gzip, json, os, re, sqlite3, sys, unicodedata, zlib

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
sys.path.insert(0, HERE)

from latin.analysis import load_dictionary, load_modules     # noqa: E402

VERSION = 2
VERSE_STAGE = 7                              # its sentences are whole lines of verse, each with its scansion

AUTHORS = {
    "Plautus, Titus Maccius": "Plautus", "Julius Caesar": "Caesar", "Catullus, C. Valerius": "Catullus",
    "Cicero, Marcus Tullius": "Cicero", "Propertius, Sextus": "Propertius",
    "P. Vergilius Maro (Virgil)": "Virgil", "Seneca, Lucius Annaeus": "Seneca",
    "Petronius Arbiter": "Petronius", "Pliny, the Younger": "Pliny the Younger",
    "Tacitus, Cornelius": "Tacitus", "Cato, Marcus Porcius": "Cato", "Biblia Sacra Vulgata": "Vulgate",
}
TITLES = {"phi1017.phi002.perseus-lat2": "Troades", "phi0959.phi002.perseus-lat2": "Heroides",
          "phi1017.phi015.perseus-lat2": "Epistulae Morales"}

CASES = {"nom": "nominative", "gen": "genitive", "dat": "dative", "acc": "accusative", "abl": "ablative", "voc": "vocative",
         "loc": "locative"}
CASE_UNIT = {"nom": 0, "acc": 2, "gen": 6, "dat": 7, "abl": 8, "voc": 9, "loc": 33}
IMPERATIVE_UNIT, INFINITIVE_UNIT, PASSIVE_UNIT = 9, 10, 24
RARE_IMPERATIVE_UNIT = 47                   # sequere, esto: the imperative of a deponent and the future imperative
GERUND_CASES = ("gen", "dat", "acc", "abl")
PERFECT_INFINITIVE_UNIT = 36


def plain(s):
    """Lower case, no accents or macrons, u for v and i for j: for comparing spellings."""
    s = unicodedata.normalize("NFD", s.lower())
    s = "".join(c for c in s if unicodedata.category(c) != "Mn")
    return s.replace("v", "u").replace("j", "i").replace("æ", "ae").replace("œ", "oe")


def strip_macrons(s):
    return unicodedata.normalize("NFC", "".join(c for c in unicodedata.normalize("NFD", s) if unicodedata.category(c) != "Mn"))


def fail(msg):
    sys.exit("export_app: " + msg)


# ---------------------------------------------------------------- course files

def read_tsv(path, sep="\t", n=None):
    rows = []
    for line in open(path, encoding="utf8"):
        line = line.rstrip("\n")
        if not line.strip() or line.startswith("#"):
            continue
        parts = line.split(sep)
        if n and len(parts) != n:
            fail("%s: expected %d fields: %s" % (path, n, line))
        rows.append(parts)
    return rows


def read_glossary(*paths):
    """{word key: (dictionary form, meaning)}. The key is the lemma, or "lemma/pos" where the
    file gives a meaning for one part of speech only (hic/pron against the adverb hic), or
    "lemma+other" where two sources name one word differently (sui+se)."""
    out = {}
    for path in paths:
        for key, head, gloss in read_tsv(path, "|", 3):
            lemma, _, poses = key.partition("/")
            lemma, *others = lemma.split("+")
            for other in others:
                ALIAS[other] = lemma
            keys = [lemma + "/" + x for x in poses.split(",")] if poses else [lemma]
            for k in keys:
                if k in out:
                    fail("the glossary has %s twice" % k)
                out[k] = (head, gloss)
                SAME_WORD[k] = keys[0]
    return out


def headword_gender(head):
    """The gender a noun's dictionary form states: 'senex, senis m.' -> 'm'; None when it states none."""
    m = re.search(r" ([mfn])\.( pl\.)?$", head.split(" (")[0].strip())
    return m.group(1) if m else None


SAME_WORD = {}      # "hic/det" -> "hic/pron": one dictionary entry for a word tagged in two ways
ALIAS = {}          # "se" -> "sui": one word under two names in the sources
PLURAL_OF = {"ego": "nos", "tu": "uos"}     # some sources file nos under ego


CORRECTIONS = []    # (form, words the sentence begins with, {field: value}): where a source's analysis is wrong


def read_corrections(path):
    """content/analysis.tsv: 'form | how the sentence begins | field=value, field=value'. A correction that
    matches no word of the bank is a mistake in the file; the ones that were used are counted at the end."""
    if not os.path.exists(path):
        return
    for form, begins, changes in read_tsv(path, "|", 3):
        fields = {}
        for change in changes.split(","):
            k, _, v = change.strip().partition("=")
            if k not in ("lemma", "pos", "gcase", "number", "gender", "person", "tense", "mood", "voice", "vform", "degree", "infl"):
                fail("%s: %s is not a field of the analysis" % (path, k))
            fields[k] = v or None
        CORRECTIONS.append([plain(form.strip()), squeeze(begins.strip()), fields, 0])


def load_tokens(src, sentence_id, glossary):
    """The annotated words of a bank sentence, each with the key of its glossary entry as lemma."""
    tokens = [dict(t) for t in src.execute("select * from token where sentence=? order by n", (sentence_id,))]
    if CORRECTIONS:
        text = squeeze(src.execute("select text from sentence where id=?", (sentence_id,)).fetchone()[0])
        for c in CORRECTIONS:
            if text.startswith(c[1]):
                for t in tokens:
                    if plain(t["form"]) == c[0]:
                        t.update(c[2])
                        c[3] += 1
    for t in tokens:
        if t["lemma"] in PLURAL_OF and t["number"] == "pl":
            t["lemma"] = PLURAL_OF[t["lemma"]]
        t["lemma"] = ALIAS.get(t["lemma"], t["lemma"])
        if t["lemma"] == "dies" and t["number"] == "pl" and t["gender"] == "f":
            t["gender"] = "m"                                 # one source calls every dies feminine; in the plural it never is
        t["tense"] = spelled_tense(t) or t["tense"]
        if t["lemma"] == "multus" and plain(t["form"]).startswith("plur") and not t["degree"]:
            t["degree"], t["infl"] = "cmp", "d3"              # plura, called a noun of the second declension by one source
        k = "%s/%s" % (t["lemma"], t["pos"])
        if k in glossary:
            t["lemma"] = SAME_WORD[k]
    return tokens


ROOT_CUT = {"c1": "o", "c2": "eo", "c3": "o", "c3io": "io", "c4": "io"}


def spelled_tense(t):
    """'pres' or 'impf' for a regular subjunctive whose spelling is one and whose tag is the other
    (a source calls audirem a present); None where the tag stands."""
    if t["pos"] != "verb" or t["mood"] != "subj" or t["vform"] != "fin" or t["tense"] not in ("pres", "impf") \
            or t["infl"] not in ROOT_CUT or not t["person"] or t["number"] not in ("sg", "pl"):
        return None
    passive = t["voice"] == "pass"
    lemma, cut = plain(t["lemma"]), ROOT_CUT[t["infl"]] + ("r" if plain(t["lemma"]).endswith("r") else "")
    if not lemma.endswith(cut):
        return None
    table = (PASSIVE if passive else CONJUGATIONS)[t["infl"]]
    person = ("pass." if passive else "") + t["person"] + t["number"]
    spelled = {tense: lemma[:-len(cut)] + table["subj.%s%s" % ("impf." if tense == "impf" else "", person)]
               for tense in ("pres", "impf")}
    other = "impf" if t["tense"] == "pres" else "pres"
    if plain(t["form"]) == spelled[other] != spelled[t["tense"]]:
        return other
    return None


def stable_id(edition, cite, text):
    """A number for a sentence that stays the same when other sentences come and go:
    the learner's review history is kept by it."""
    return zlib.crc32(("%s\t%s\t%s" % (edition, cite, text)).encode("utf8")) & 0x7FFFFFFF


def read_unit(path):
    """One unit file: heading, summary, refs, cards and paradigm tables."""
    unit = {"cards": [], "paradigms": []}
    card = table = None
    para = []

    def flush():
        nonlocal para
        if para and card is not None:
            card["blocks"].append({"t": "p", "text": " ".join(para)})
        para = []

    for raw in open(path, encoding="utf8"):
        line = raw.rstrip("\n")
        if line.startswith("# "):
            unit["id"], unit["title"] = line[2:].split(" ", 1)
        elif line.startswith("summary:"):
            unit["summary"] = line[8:].strip()
        elif line.startswith("refs:"):
            unit["refs"] = line[5:].strip()
        elif line.startswith("## Card:"):
            flush()
            card, table = {"title": line[8:].strip(), "blocks": []}, None
            unit["cards"].append(card)
        elif line.startswith("## Paradigm:"):
            flush()
            pid, title, caption = [x.strip() for x in line[12:].split("|")]
            table, card = {"id": pid, "title": title, "caption": caption, "cols": None, "rows": []}, None
            unit["paradigms"].append(table)
        elif table is not None and line.startswith("|"):
            cells = [c.strip() for c in line.strip().strip("|").split("|")]
            if table["cols"] is None:
                table["cols"] = cells[1:]
            else:
                row = []
                for c in cells[1:]:
                    form, _, meaning = c.partition("::")
                    row.append({"form": form.strip(), "meaning": meaning.strip()})
                table["rows"].append({"label": cells[0], "cells": row})
        elif card is not None:
            if not line.strip():
                flush()
            elif line.startswith("[table "):
                flush()
                card["blocks"].append({"t": "table", "id": line[7:].rstrip("]").strip()})
            elif line.startswith("[ex]"):
                flush()
                card["blocks"].append({"t": "ex", "la": line[4:].strip(), "note": ""})
            elif line.startswith("note:"):
                card["blocks"][-1]["note"] = line[5:].strip()
            elif re.match(r"^(\d+\.|-) ", line):
                flush()
                card["blocks"].append({"t": "li", "text": line.strip()})
            else:
                para.append(line.strip())
    flush()
    return unit


# ---------------------------------------------------------------- sentences

QUOTES = "‘’'\"“”"
WORD = re.compile(r"[^\W\d_]+")


_LINES = {}


def shown_cite(cite):
    """A citation as the learner sees it. The Metamorphoses are cited in the corpus by book, the title of
    the story and line, "6.Procne et Philomela..633"; the learner is shown book and line, "6.633"."""
    m = re.match(r"^(\d+)\.([A-Z].*[A-Za-z]{3}.*)\.(\d+)$", cite)     # not Phaedrus "3.prologus.62"
    return "%s.%s" % (m.group(1), m.group(3)) if m else cite


def verse_lines(edition, cite_from, cite_to):
    """The lines of verse from cite_from to cite_to as the corpus has them, or None if they are not lines."""
    if edition not in _LINES:
        source, _, name = edition.partition("/")
        path = os.path.join(ROOT, "corpus", source, "lat", name + ".jsonl.gz")
        refs, texts = [], {}
        if os.path.exists(path):
            with gzip.open(path, "rt", encoding="utf8") as f:
                for line in f:
                    if line.strip():
                        r = json.loads(line)
                        if r.get("kind") == "l":
                            refs.append(r["ref"])
                            texts[r["ref"]] = r["text"]
        _LINES[edition] = (refs, texts)
    refs, texts = _LINES[edition]
    if cite_from not in texts or cite_to not in texts:
        return None
    i, j = refs.index(cite_from), refs.index(cite_to)
    return [texts[r] for r in refs[i:j + 1]] if 0 <= j - i <= 1 else None


def display(text):
    """The sentence as shown: no stray quotation marks, no trailing comma, colon or semicolon."""
    t = " ".join(text.split()).strip(QUOTES + " ")
    t = t.rstrip(",;: ").strip(QUOTES + " ")
    return t


def key_of(text):
    return plain(display(text)).rstrip(".?! ")


def align(text, tokens, glossary):
    """Gives each printed word the annotation token(s) it stands for.

    The annotation splits off enclitics (ridentque -> rident + que) and spells
    some words differently from the edition. Returns one entry per printed word:
    (start, end, main token, enclitic token or None)."""
    words = [(m.start(), m.end(), m.group()) for m in WORD.finditer(text)]
    toks = [t for t in tokens if t["pos"] != "punct"]
    out, j = [], 0
    for start, end, w in words:
        if j >= len(toks):
            return None
        pw = plain(w)
        k = next((k for k in (1, 2, 3) if "".join(plain(t["form"]) for t in toks[j:j + k]) == pw), None)
        if k is None:
            if difflib.SequenceMatcher(None, pw, plain(toks[j]["form"])).ratio() < 0.7:
                return None
            k = 1
        main, enclitic = toks[j], (toks[j + k - 1] if k > 1 else None)
        if k > 1 and pw in glossary:          # neque annotated as ne + que: one word for the learner
            main = dict(main, lemma=pw, pos="cconj")
            enclitic = None
        if k == 1 and pw == "ne" and "ne/word" in glossary:
            main = dict(main, lemma=SAME_WORD["ne/word"])    # the word ne, not the ending -ne that asks a question
        out.append((start, end, main, enclitic))
        j += k
    return out if j == len(toks) else None


# ---------------------------------------------------------------- forms for fill-the-gap

PERSONS = ["1sg", "2sg", "3sg", "1pl", "2pl", "3pl"]
PRESENT_SYSTEM = ("impf", "fut")                # tenses on the present stem; the present itself has no prefix
PERFECT_SYSTEM = ("perf", "plup", "futp")       # tenses on the perfect stem


def _persons(endings, tense=""):
    return {tense + k: e for k, e in zip(PERSONS, endings.split())}


def _conjugation(pres, impf, fut, imp, inf):
    t = _persons(pres)
    t.update(_persons(impf, "impf."))
    t.update(_persons(fut, "fut."))
    t["imp.sg"], t["imp.pl"] = imp.split()
    t["inf"] = inf
    return t


D1 = {"nom.sg": "a", "gen.sg": "ae", "dat.sg": "ae", "acc.sg": "am", "abl.sg": "a", "voc.sg": "a",
      "nom.pl": "ae", "gen.pl": "arum", "dat.pl": "is", "acc.pl": "as", "abl.pl": "is", "voc.pl": "ae"}
D2M = {"nom.sg": "us", "gen.sg": "i", "dat.sg": "o", "acc.sg": "um", "abl.sg": "o", "voc.sg": "e",
       "nom.pl": "i", "gen.pl": "orum", "dat.pl": "is", "acc.pl": "os", "abl.pl": "is", "voc.pl": "i"}
D2N = {"nom.sg": "um", "gen.sg": "i", "dat.sg": "o", "acc.sg": "um", "abl.sg": "o", "voc.sg": "um",
       "nom.pl": "a", "gen.pl": "orum", "dat.pl": "is", "acc.pl": "a", "abl.pl": "is", "voc.pl": "a"}
# Endings on the present stem: am-, hab-, duc-, cap-, aud-.
CONJUGATIONS = {
    "c1": _conjugation("o as at amus atis ant", "abam abas abat abamus abatis abant",
                       "abo abis abit abimus abitis abunt", "a ate", "are"),
    "c2": _conjugation("eo es et emus etis ent", "ebam ebas ebat ebamus ebatis ebant",
                       "ebo ebis ebit ebimus ebitis ebunt", "e ete", "ere"),
    "c3": _conjugation("o is it imus itis unt", "ebam ebas ebat ebamus ebatis ebant",
                       "am es et emus etis ent", "e ite", "ere"),
    "c3io": _conjugation("io is it imus itis iunt", "iebam iebas iebat iebamus iebatis iebant",
                         "iam ies iet iemus ietis ient", "e ite", "ere"),
    "c4": _conjugation("io is it imus itis iunt", "iebam iebas iebat iebamus iebatis iebant",
                       "iam ies iet iemus ietis ient", "i ite", "ire"),
}


def _passive(pres, impf, fut, inf):
    t = _persons(pres, "pass.")
    t.update(_persons(impf, "impf.pass."))
    t.update(_persons(fut, "fut.pass."))
    t["inf.pass"] = inf
    return t


ACTIVE_ENDINGS = "m s t mus tis nt".split()
PASSIVE_ENDINGS = "r ris tur mur mini ntur".split()


def _subjunctive(present, imperfect, passive=False):
    """The present and imperfect subjunctive from their first persons without the -m: 'ame', 'amare'.
    Keys: 'subj.3sg', 'subj.impf.3sg'; in the passive 'subj.pass.3sg', 'subj.impf.pass.3sg'."""
    voice, endings = ("pass.", PASSIVE_ENDINGS) if passive else ("", ACTIVE_ENDINGS)
    t = {"subj.%s%s" % (voice, k): present + e for k, e in zip(PERSONS, endings)}
    t.update({"subj.impf.%s%s" % (voice, k): imperfect + e for k, e in zip(PERSONS, endings)})
    return t


# The subjunctive on the present stem: amem, habeam, ducam, capiam, audiam; amarem, haberem, ducerem, caperem, audirem.
SUBJUNCTIVE = {"c1": ("e", "are"), "c2": ("ea", "ere"), "c3": ("a", "ere"), "c3io": ("ia", "ere"), "c4": ("ia", "ire")}


for _cls, (_pres, _impf) in SUBJUNCTIVE.items():
    CONJUGATIONS[_cls].update(_subjunctive(_pres, _impf))

# The passive of the present, imperfect and future, on the same stems.
PASSIVE = {
    "c1": _passive("or aris atur amur amini antur", "abar abaris abatur abamur abamini abantur",
                   "abor aberis abitur abimur abimini abuntur", "ari"),
    "c2": _passive("eor eris etur emur emini entur", "ebar ebaris ebatur ebamur ebamini ebantur",
                   "ebor eberis ebitur ebimur ebimini ebuntur", "eri"),
    "c3": _passive("or eris itur imur imini untur", "ebar ebaris ebatur ebamur ebamini ebantur",
                   "ar eris etur emur emini entur", "i"),
    "c3io": _passive("ior eris itur imur imini iuntur", "iebar iebaris iebatur iebamur iebamini iebantur",
                     "iar ieris ietur iemur iemini ientur", "i"),
    "c4": _passive("ior iris itur imur imini iuntur", "iebar iebaris iebatur iebamur iebamini iebantur",
                   "iar ieris ietur iemur iemini ientur", "iri"),
}
for _cls, (_pres, _impf) in SUBJUNCTIVE.items():
    PASSIVE[_cls].update(_subjunctive(_pres, _impf, passive=True))
D4M = {"nom.sg": "us", "gen.sg": "us", "dat.sg": "ui", "acc.sg": "um", "abl.sg": "u", "voc.sg": "us",
       "nom.pl": "us", "gen.pl": "uum", "dat.pl": "ibus", "acc.pl": "us", "abl.pl": "ibus", "voc.pl": "us"}
D4N = {"nom.sg": "u", "gen.sg": "us", "dat.sg": "u", "acc.sg": "u", "abl.sg": "u", "voc.sg": "u",
       "nom.pl": "ua", "gen.pl": "uum", "dat.pl": "ibus", "acc.pl": "ua", "abl.pl": "ibus", "voc.pl": "ua"}
D5 = {"nom.sg": "es", "gen.sg": "ei", "dat.sg": "ei", "acc.sg": "em", "abl.sg": "e", "voc.sg": "es",
      "nom.pl": "es", "gen.pl": "erum", "dat.pl": "ebus", "acc.pl": "es", "abl.pl": "ebus", "voc.pl": "es"}
# The comparative: fortior, fortius. The same for every adjective.
CMP_MF = {"nom.sg": "ior", "gen.sg": "ioris", "dat.sg": "iori", "acc.sg": "iorem", "abl.sg": "iore", "voc.sg": "ior",
          "nom.pl": "iores", "gen.pl": "iorum", "dat.pl": "ioribus", "acc.pl": "iores", "abl.pl": "ioribus", "voc.pl": "iores"}
CMP_N = dict(CMP_MF, **{"nom.sg": "ius", "acc.sg": "ius", "voc.sg": "ius", "nom.pl": "iora", "acc.pl": "iora", "voc.pl": "iora"})
# Endings on the perfect stem: the same for every verb.
PERFECT = {**_persons("i isti it imus istis erunt", "perf."), **_persons("eram eras erat eramus eratis erant", "plup."),
           **_persons("ero eris erit erimus eritis erint", "futp."),
           **_persons("erim eris erit erimus eritis erint", "subj.perf."),
           **_persons("issem isses isset issemus issetis issent", "subj.plup.")}
SUM = {**_persons("sum es est sumus estis sunt"), **_persons("eram eras erat eramus eratis erant", "impf."),
       **_persons("ero eris erit erimus eritis erunt", "fut."), "inf": "esse", **_subjunctive("si", "esse"),
       **{k: "fu" + e for k, e in PERFECT.items()}}
POSSUM = {**_persons("possum potes potest possumus potestis possunt"),
          **{"impf." + k: "pot" + SUM["impf." + k] for k in PERSONS},
          **{"fut." + k: "pot" + SUM["fut." + k] for k in PERSONS}, "inf": "posse", **_subjunctive("possi", "posse"),
          **{k: "potu" + e for k, e in PERFECT.items()}}
# The present participle: amans, amantis. One set of endings on the present stem (ama-, habe-, duce-, capie-, audie-).
PPA_MF = {"nom.sg": "ns", "gen.sg": "ntis", "dat.sg": "nti", "acc.sg": "ntem", "abl.sg": "nte", "voc.sg": "ns",
          "nom.pl": "ntes", "gen.pl": "ntium", "dat.pl": "ntibus", "acc.pl": "ntes", "abl.pl": "ntibus", "voc.pl": "ntes"}
PPA_N = dict(PPA_MF, **{"acc.sg": "ns", "nom.pl": "ntia", "acc.pl": "ntia", "voc.pl": "ntia"})
PPA_ALSO = {"abl.sg": "nti", "acc.pl": "ntis", "gen.pl": "ntum"}     # endings also found: the form is accepted, not offered


def _closed(pres, impf, fut, inf, subj, imp=None, passive=None):
    """A verb written out: the present by persons ('-' where it has no one-word form), the first persons of the
    imperfect and future (the rest follow), the infinitive, the first persons of the present and imperfect
    subjunctive, the imperatives."""
    t = {k: f for k, f in zip(PERSONS, pres.split()) if f != "-"}
    t.update({"impf." + k: impf[:-2] + e for k, e in zip(PERSONS, "am as at amus atis ant".split())})
    if fut.endswith("bo"):
        t.update({"fut." + k: fut[:-2] + e for k, e in zip(PERSONS, "bo bis bit bimus bitis bunt".split())})
    else:
        t.update({"fut." + k: fut[:-2] + e for k, e in zip(PERSONS, "am es et emus etis ent".split())})
    t["inf"] = inf
    t.update(_subjunctive(*(x[:-1] for x in subj.split())))
    if imp:
        t["imp.sg"], t["imp.pl"] = imp.split()
    t.update(passive or {})
    return t


# The irregular verbs of Stage 4, present system. Their perfects (volui, ii, tuli) take the common endings.
IRREGULAR = {
    "uolo": _closed("uolo uis uult uolumus uultis uolunt", "uolebam", "uolam", "uelle", "uelim uellem"),
    "nolo": _closed("nolo - - nolumus - nolunt", "nolebam", "nolam", "nolle", "nolim nollem", "noli nolite"),
    "malo": _closed("malo mauis mauult malumus mauultis malunt", "malebam", "malam", "malle", "malim mallem"),
    "eo": _closed("eo is it imus itis eunt", "ibam", "ibo", "ire", "eam irem", "i ite"),
    "fero": _closed("fero fers fert ferimus fertis ferunt", "ferebam", "feram", "ferre", "feram ferrem", "fer ferte", {
        **_persons("feror ferris fertur ferimur ferimini feruntur", "pass."),
        **_persons("ferebar ferebaris ferebatur ferebamur ferebamini ferebantur", "impf.pass."),
        **_persons("ferar fereris feretur feremur feremini ferentur", "fut.pass."), "inf.pass": "ferri",
        **_subjunctive("fera", "ferre", passive=True)}),
    "fio": _closed("fio fis fit - - fiunt", "fiebam", "fiam", "fieri", "fiam fierem"),
}


def key_for(table, form, t):
    """The label of a form in a table that is written out. Where two cells are spelled the same (feram,
    fuerit), the source's mood says which is meant."""
    keys = [k for k, f in table.items() if f == form]
    same_mood = [k for k in keys if (mood_of(k) == "subj") == (t["mood"] == "subj")]
    return (same_mood or keys or [None])[0]


def irregular_of(t):
    """('eo', 'ab') for a form of abeo: the irregular verb a word belongs to and what stands before it; else None."""
    lemma = bare(t["lemma"])
    if t["pos"] != "verb" or t["infl"] != "irr":
        return None
    for verb in IRREGULAR:
        if lemma == verb:
            return verb, ""
    for verb in ("fero", "eo"):
        if lemma.endswith(verb) and len(lemma) > len(verb):
            return verb, lemma[:-len(verb)]
    return None


def with_v(form):
    """The plain spelling of the tables above as most editions print it: uolo -> volo, uult -> vult, mauis -> mavis."""
    if form[:1] == "u" and form[1:2] in ("a", "e", "i", "o", "u"):
        form = "v" + form[1:]
    return "mav" + form[3:] if form.startswith("mau") else form


def is_deponent(t):
    return t["pos"] == "verb" and bare(t["lemma"]).endswith("or")


SHORT_IMPERATIVE = ("dico", "duco", "facio")            # dic, duc, fac; so too their compounds in -dico, -duco

# The pronouns of Stage 2, by gender: nom gen dat acc abl, singular then plural.
def _pronoun(m, f, n):
    keys = ["%s.%s" % (c, num) for num in ("sg", "pl") for c in ("nom", "gen", "dat", "acc", "abl")]
    return {g: dict(zip(keys, forms.split())) for g, forms in (("m", m), ("f", f), ("n", n))}


PRONOUNS = {
    "is": _pronoun("is eius ei eum eo ei eorum eis eos eis", "ea eius ei eam ea eae earum eis eas eis",
                   "id eius ei id eo ea eorum eis ea eis"),
    "hic": _pronoun("hic huius huic hunc hoc hi horum his hos his", "haec huius huic hanc hac hae harum his has his",
                    "hoc huius huic hoc hoc haec horum his haec his"),
    "ille": _pronoun("ille illius illi illum illo illi illorum illis illos illis",
                     "illa illius illi illam illa illae illarum illis illas illis",
                     "illud illius illi illud illo illa illorum illis illa illis"),
    "iste": _pronoun("iste istius isti istum isto isti istorum istis istos istis",
                     "ista istius isti istam ista istae istarum istis istas istis",
                     "istud istius isti istud isto ista istorum istis ista istis"),
    "ipse": _pronoun("ipse ipsius ipsi ipsum ipso ipsi ipsorum ipsis ipsos ipsis",
                     "ipsa ipsius ipsi ipsam ipsa ipsae ipsarum ipsis ipsas ipsis",
                     "ipsum ipsius ipsi ipsum ipso ipsa ipsorum ipsis ipsa ipsis"),
    "idem": _pronoun("idem eiusdem eidem eundem eodem eidem eorundem eisdem eosdem eisdem",
                     "eadem eiusdem eidem eandem eadem eaedem earundem eisdem easdem eisdem",
                     "idem eiusdem eidem idem eodem eadem eorundem eisdem eadem eisdem"),
    "qui": _pronoun("qui cuius cui quem quo qui quorum quibus quos quibus",
                    "quae cuius cui quam qua quae quarum quibus quas quibus",
                    "quod cuius cui quod quo quae quorum quibus quae quibus"),
    "quis": _pronoun("quis cuius cui quem quo qui quorum quibus quos quibus",
                     "quis cuius cui quem quo quae quarum quibus quas quibus",
                     "quid cuius cui quid quo quae quorum quibus quae quibus"),
}
# Pronouns the course does not drill form by form, but whose case and number can be asked.
OTHER_PRONOUNS = {"aliquis", "aliqui", "quidam", "quisque", "quisquam", "quicumque", "quisquis", "uterque", "nemo",
                  "alius", "quiuis", "quilibet", "unusquisque", "ecquis", "quisnam", "neuter", "uter"}
# The genitive of the personal pronouns (mei, nostri, nostrum) is left out: it is rare and has two forms in the plural.
PERSONAL = {
    "ego": {"nom.sg": "ego", "dat.sg": "mihi", "acc.sg": "me", "abl.sg": "me"},
    "tu": {"nom.sg": "tu", "dat.sg": "tibi", "acc.sg": "te", "abl.sg": "te"},
    "nos": {"nom.pl": "nos", "dat.pl": "nobis", "acc.pl": "nos", "abl.pl": "nobis"},
    "uos": {"nom.pl": "uos", "dat.pl": "uobis", "acc.pl": "uos", "abl.pl": "uobis"},
}
IUS = ("unus", "solus", "totus", "nullus", "ullus", "alter")    # genitive in -ius, dative in -i
SAME_FOR_ALL_GENDERS = ("gen.sg", "dat.sg", "dat.pl", "abl.pl")


def bare(lemma):
    """The word itself, where the dictionary key says which of two words is meant: 'hic/pron' -> 'hic'."""
    return lemma.split("/")[0]


def is_pronoun(lemma):
    return bare(lemma) in PRONOUNS or bare(lemma) in PERSONAL


def shown_pos(t):
    """The part of speech the learner is told: is and hic are pronouns also where a source calls them determiners."""
    if t["pos"] in ("pron", "det", "adj") and is_pronoun(t["lemma"]):
        return "pron"
    return {"propn": "noun", "det": "adj"}.get(t["pos"], t["pos"])


def mood_of(key):
    """'subj.impf.3sg' -> 'subj'; None for every other key."""
    return "subj" if key.startswith("subj.") else None


def tense_of(key):
    """'impf.3sg', 'subj.impf.3sg' -> 'impf'; None for the present, the imperative, the infinitive and noun forms."""
    parts = key.split(".")
    first = parts[1] if parts[0] == "subj" else parts[0]
    return first if first in PRESENT_SYSTEM + PERFECT_SYSTEM else None


def voice_of(key):
    """'pass.3sg', 'impf.pass.3sg', 'inf.pass' -> 'pass'; every other key 'act'."""
    return "pass" if "pass" in key.split(".") else "act"


def key_tense(key):
    """The tense a finite form's label names: '3sg' -> 'pres', 'impf.pass.3sg' -> 'impf'."""
    return tense_of(key) or "pres"


def form_key(t):
    """The label of the form a token has: 'acc.pl', '3sg', 'impf.3sg', 'imp.sg', 'inf'; None if it is not one
    the course drills."""
    lemma = bare(t["lemma"])
    if t["pos"] in ("noun", "propn", "adj", "det") or (t["pos"] == "pron" and (is_pronoun(lemma) or lemma in OTHER_PRONOUNS)):
        if lemma in PERSONAL and t["gcase"] in ("gen", "voc"):
            return None                                  # tu beside a name called to: a subject, whatever a source says
        if t["gcase"] in CASES and t["number"] in ("sg", "pl"):
            return "%s.%s" % (t["gcase"], t["number"])
        return None
    if t["pos"] != "verb":
        return None
    if t["vform"] == "part":                # missus and missurus are declined like bonus, mittens like a noun in -ns
        if t["tense"] in ("perf", "fut", "pres") and t["gcase"] in CASES and t["gcase"] != "loc" \
                and t["number"] in ("sg", "pl"):
            return "%s.%s" % (t["gcase"], t["number"])
        return None
    if t["vform"] == "gdv":                 # amandus is declined like bonus
        if t["gcase"] in CASES and t["gcase"] != "loc" and t["number"] in ("sg", "pl"):
            return "%s.%s" % (t["gcase"], t["number"])
        return None
    if t["vform"] == "ger":                 # amandi, amando, amandum: a neuter noun with no nominative and no plural
        return t["gcase"] + ".sg" if t["gcase"] in GERUND_CASES else None
    if t["vform"] == "fin" and t["mood"] == "imp" and t["number"] in ("sg", "pl"):
        if t["tense"] == "pres" and t["person"] == "2" and t["voice"] == "pass":
            return "imp.pass." + t["number"]                  # sequere, sequimini
        if t["tense"] == "fut" and t["voice"] != "pass" and (t["person"] == "2" or t["number"] == "sg"):
            return "imp.fut." + t["number"]                   # esto, "be" and "let him be"; estote
        if t["tense"] != "pres" or t["person"] != "2" or t["voice"] == "pass":
            return None
    if lemma in ("sum", "possum") and t["vform"] == "fin" and t["mood"] in ("ind", "subj"):
        # a closed table: the form says which it is, also where a source's tag for an auxiliary differs
        known = key_for(SUM if lemma == "sum" else POSSUM, plain(t["form"]), t)
        if known and (mood_of(known) == "subj") == (t["mood"] == "subj"):
            return known
    irregular = irregular_of(t)
    if irregular and t["vform"] in ("fin", "inf") and plain(t["form"]).startswith(irregular[1]):
        # written out: the form says which it is (fieri is called active by one source and passive by another)
        known = key_for(IRREGULAR[irregular[0]], plain(t["form"])[len(irregular[1]):], t)
        if known and known.startswith("inf"):
            fits = t["vform"] == "inf"
        elif known and known.startswith("imp."):
            fits = t["mood"] == "imp"
        else:
            fits = known and t["mood"] == (mood_of(known) or "ind") \
                and "%s%s" % (t["person"], t["number"]) == known.split(".")[-1]
            if fits and t["tense"] and key_tense(known) != t["tense"]:
                return None                 # transit: present by its spelling, perfect in the source. Not asked about.
        if fits:
            return known
    passive = t["voice"] == "pass"
    voice = "pass." if passive else ""
    if t["vform"] == "inf" and t["tense"] == "perf" and not passive and plain(t["form"]).endswith("isse"):
        return "inf.perf"
    if t["vform"] == "inf" and t["tense"] == "pres":
        return "inf.pass" if passive else "inf"
    if t["vform"] == "fin" and t["number"] in ("sg", "pl"):
        if t["mood"] == "imp" and t["person"] == "2" and t["tense"] == "pres" and not passive:
            return "imp." + t["number"]
        if t["mood"] == "ind" and t["person"] in ("1", "2", "3"):
            if t["tense"] == "pres":
                return voice + t["person"] + t["number"]
            if t["tense"] in PRESENT_SYSTEM or (t["tense"] in PERFECT_SYSTEM and not passive):
                return "%s.%s%s%s" % (t["tense"], voice, t["person"], t["number"])
        if t["mood"] == "subj" and t["person"] in ("1", "2", "3"):
            if t["tense"] == "pres":
                return "subj.%s%s%s" % (voice, t["person"], t["number"])
            if t["tense"] == "impf" or (t["tense"] in ("perf", "plup") and not passive):
                return "subj.%s.%s%s%s" % (t["tense"], voice, t["person"], t["number"])
    return None


def verb_parts(head):
    """(class, present stem, perfect stem or None) read from a verb's dictionary form: 'duco, ducere, duxi, ductum'
    -> ('c3', 'duc', 'dux'). None for a verb that is not regular in the present (sum, eo, fero, deponents)."""
    m = re.match(r"^(\w+), (\w+)(?:, (\w+))?", head)
    if not m or not m.group(1).endswith("o"):
        return None
    first, inf, perfect = m.groups()
    if inf.endswith("are"):
        cls, stem = "c1", first[:-1]
    elif inf.endswith("ire"):
        if not first.endswith("io"):
            return None
        cls, stem = "c4", first[:-2]
    elif inf.endswith("ere"):
        if first.endswith("eo"):
            cls, stem = "c2", first[:-2]
        elif first.endswith("io"):
            cls, stem = "c3io", first[:-2]
        else:
            cls, stem = "c3", first[:-1]
    else:
        return None
    if not stem or not inf.startswith(stem):
        return None
    return cls, stem, (perfect[:-1] if perfect and perfect.endswith("i") and len(perfect) > 1 else None)


def deponent_parts(head):
    """(class, present stem) of a deponent from its dictionary form: 'sequor, sequi, secutus sum' -> ('c3', 'sequ')."""
    m = re.match(r"^(\w+or), (\w+i)\b", head)
    if not m:
        return None
    first, inf = m.groups()
    if inf.endswith("ari"):
        cls, stem = "c1", first[:-2]
    elif inf.endswith("eri") and first.endswith("eor"):
        cls, stem = "c2", first[:-3]
    elif inf.endswith("iri") and first.endswith("ior"):
        cls, stem = "c4", first[:-3]
    elif first.endswith("ior"):
        cls, stem = "c3io", first[:-3]
    else:
        cls, stem = "c3", first[:-2]
    return (cls, stem) if stem and inf.startswith(stem) else None


def adjective_parts(head):
    """For an adjective of the third declension: (masculine, feminine, neuter nominative, stem);
    None for bonus, -a, -um and for comparatives."""
    words = [w.strip(",") for w in head.split(" (")[0].split()]
    if len(words) == 3 and words[1].endswith("is") and words[2].endswith("e"):
        return words[0], words[1], words[2], words[1][:-2]                  # acer, acris, acre
    if len(words) == 2 and words[0].endswith("is") and words[1].endswith("e") and not words[1].startswith("-"):
        return words[0], words[0], words[1], words[0][:-2]                  # omnis, omne
    if len(words) == 2 and words[1].endswith("is") and not words[1].startswith("-") and not words[0].endswith("or"):
        return words[0], words[0], words[0], words[1][:-2]                  # felix, felicis
    return None


def noun_parts(head):
    """For a noun of the third declension: (nominative, stem, gender); 'rex, regis m.' -> ('rex', 'reg', 'm')."""
    m = re.match(r"^(\w+), (\w+)is ([mfn])\.", head)
    return (m.group(1), m.group(2), m.group(3)) if m else None


def pronoun_gender(t):
    """The gender whose table has this form in this case: eo tagged "masculine or neuter" counts as masculine."""
    key = form_key(t)
    return next((g for g in ("m", "f", "n") if g in (t["gender"] or "mfn")
                 and PRONOUNS[bare(t["lemma"])][g].get(key) == plain(t["form"])), None)


def item_of(t, head=""):
    """What the learner is practising when asked for this form: 'd1.acc.pl', 'c3.fut.3sg', 'v.perf.3sg',
    'sum.inf', 'is.acc.sg.f'. None for forms outside the classes taught so far."""
    key = form_key(t)
    if key is None:
        return None
    lemma, infl = bare(t["lemma"]), t["infl"]
    if key.startswith(("loc.", "imp.pass.", "imp.fut.")):
        return None
    if t["pos"] == "verb" and t["vform"] == "ger":
        return "d2." + key if plain(t["form"]).endswith(D2N[key]) else None
    if t["pos"] == "verb" and t["vform"] == "part" and t["tense"] == "pres":
        ends = [x[key] for x in ((PPA_N,) if t["gender"] == "n" else (PPA_MF,) if t["gender"] in ("m", "f") else (PPA_MF, PPA_N))]
        ends += [PPA_ALSO[key]] if key in PPA_ALSO else []
        return "ppa." + key if plain(t["form"]).endswith(tuple(ends)) else None
    if t["pos"] == "verb" and t["vform"] in ("part", "gdv"):
        table = {"m": D2M, "f": D1, "n": D2N}.get(t["gender"])
        if table is None or not plain(t["form"]).endswith(table[key]):
            return None
        return "%s.%s" % ("d1" if t["gender"] == "f" else "d2", key)
    if key == "inf.perf":
        return "v.inf.perf"
    irregular = irregular_of(t)
    if irregular and IRREGULAR[irregular[0]].get(key) == plain(t["form"])[len(irregular[1]):]:
        return "%s.%s" % (irregular[0], key)
    if t["pos"] == "verb" and voice_of(key) == "pass":
        parts = verb_parts(head)
        cls = infl if infl in PASSIVE else None
        if cls is None or (parts and parts[0] != cls) or not plain(t["form"]).endswith(PASSIVE[cls][key]):
            return None
        return "%s.%s" % (cls, key)
    if t["pos"] == "verb":
        if tense_of(key) in PERFECT_SYSTEM:
            return "v." + key if plain(t["form"]).endswith(PERFECT[key]) else None
        if lemma in ("sum", "possum"):
            return "%s.%s" % (lemma, key)
        parts = verb_parts(head)
        if infl in ("c1", "c2"):
            return "%s.%s" % (infl, key)
        if infl in ("c3", "c3io", "c4") and parts and parts[0] == infl and plain(t["form"]).endswith(CONJUGATIONS[infl][key]):
            return "%s.%s" % (infl, key)
        return None
    if lemma in PERSONAL:
        return "%s.%s" % (lemma, key)
    if lemma in PRONOUNS:
        if key in SAME_FOR_ALL_GENDERS:
            return "%s.%s" % (lemma, key)
        gender = pronoun_gender(t)
        if lemma == "quis" and gender == "f" and key.endswith(".sg"):
            gender = "m"                                      # quis, quem of a woman: the same form, one column in the table
        return "%s.%s.%s" % (lemma, key, gender) if gender else None
    if t["degree"] == "cmp":
        table = CMP_N if t["gender"] == "n" else CMP_MF
        return "cmp." + key if t["pos"] == "adj" and plain(t["form"]).endswith(table[key]) and lemma != "multus" else None
    if t["degree"]:
        return "%s.%s" % (infl, key) if infl in ("d1", "d2") else None
    if lemma in IUS:
        if key in ("gen.sg", "dat.sg"):
            return "ius." + key
        return "%s.%s" % ("d1" if t["gender"] == "f" else "d2", key) if t["gender"] in ("m", "f", "n") else None
    if infl in ("d1", "d2"):
        return "%s.%s" % (infl, key)
    if infl in ("d3", "d3i"):
        if t["pos"] in ("adj", "det"):
            return "a3." + key if adjective_parts(head) else None
        return "%s.%s" % (infl, key) if noun_parts(head) else None
    if infl in ("d4", "d5") and t["pos"] in ("noun", "propn"):
        table = fourth_fifth(infl, head)
        return "%s.%s" % (infl, key) if table and plain(t["form"]).endswith(table[key]) else None
    return None


def fourth_fifth(infl, head):
    """The endings of a noun of the fourth or fifth declension, from its dictionary form; None for domus
    (which mixes two declensions), Jesus (dative Jesu) and anything else that is not regular."""
    nominative = head.split(",")[0].strip()
    if infl == "d4" and nominative.endswith("us") and plain(nominative) not in ("domus", "jesus", "iesus"):
        return D4M
    if infl == "d4" and nominative.endswith("u"):
        return D4N
    if infl == "d5" and nominative.endswith("es"):
        return D5
    return None


TENSE_SKILL = {"impf": "fin.ind.impf.act", "fut": "fin.ind.fut.act", "perf": "fin.ind.perf.act",
               "plup": "fin.ind.plup.act", "futp": "fin.ind.futp.act"}
TENSE_UNIT = {}             # filled from the curriculum: the unit that teaches each tense
SUBJUNCTIVE_SKILL = {None: "fin.subj.pres.act", "impf": "fin.subj.impf.act", "perf": "fin.subj.perf.act",
                     "plup": "fin.subj.plup.act"}
SUBJUNCTIVE_UNIT = {}       # the same for the tenses of the subjunctive; None is the present


def key_unit(key, lemma=None):
    """The unit from which a learner knows this form."""
    tense = tense_of(key)
    if mood_of(key) == "subj":
        return SUBJUNCTIVE_UNIT[tense]
    if key == "inf.perf":
        return PERFECT_INFINITIVE_UNIT
    if key.startswith(("imp.pass.", "imp.fut.")):
        return RARE_IMPERATIVE_UNIT
    if voice_of(key) == "pass":
        return max(TENSE_UNIT[tense] if tense else 0, PASSIVE_UNIT)
    if tense:
        return TENSE_UNIT[tense]
    if key == "inf":
        return INFINITIVE_UNIT
    if key.startswith("imp."):
        return IMPERATIVE_UNIT
    if "." in key:
        return CASE_UNIT[key.split(".")[0]]
    return INFINITIVE_UNIT if lemma == "possum" else 0 if lemma == "sum" else 1


def recase(form, like):
    return form[:1].upper() + form[1:] if like[:1].isupper() else form


def respell(form, u_only):
    """A dictionary spelling in the edition's spelling: editions that print u for v get u."""
    return form.replace("v", "u") if u_only else form


def verb_forms(t, printed, head, u_only):
    key, lemma, low = form_key(t), bare(t["lemma"]), printed.lower()
    if lemma in ("sum", "possum"):
        table = SUM if lemma == "sum" else POSSUM
        if plain(printed) != table.get(key):
            return {}
        return {k: recase(f, printed) for k, f in table.items()}
    if key.startswith(("imp.pass.", "imp.fut.")):
        return {}                                             # asked about, not offered as a gap
    if t["vform"] == "ger":
        if not low.endswith(D2N[key]):
            return {}
        stem = printed[:len(printed) - len(D2N[key])]
        return {k: stem + D2N[k] for k in ("gen.sg", "dat.sg", "acc.sg", "abl.sg")}
    if t["vform"] == "part" and t["tense"] == "pres":
        # The treebanks often give a participle no gender: its own ending then says which table it is from.
        tables = (PPA_N,) if t["gender"] == "n" else (PPA_MF,) if t["gender"] in ("m", "f") else (PPA_MF, PPA_N)
        table = next((x for x in tables if low.endswith(x[key])), None)
        if table is None:
            return {}
        stem = short = printed[:len(printed) - len(table[key])]
        if (irregular_of(t) or ("",))[0] == "eo":       # iens, euntis: the nominative alone has ie-
            if table[key] == "ns":
                stem = short[:-2] + recase("eu", short[-2:])
            else:
                short = stem[:-2] + recase("ie", stem[-2:])
        return {k: (short if e == "ns" else stem) + e for k, e in table.items() if not k.startswith("voc.")}
    if t["vform"] in ("part", "gdv"):
        table = {"m": D2M, "f": D1, "n": D2N}.get(t["gender"])
        if table is None or not low.endswith(table[key]):
            return {}
        stem = printed[:len(printed) - len(table[key])]
        return {k: stem + e for k, e in table.items() if not k.startswith("voc.")}
    irregular = irregular_of(t)
    if irregular:
        verb, before = irregular
        table = IRREGULAR[verb]
        if key in table:
            if plain(printed) != before + table[key]:
                return {}
            return {k: recase(before + (f if u_only else with_v(f)), printed) for k, f in table.items()}
        if key in PERFECT and low.endswith(PERFECT[key]):
            stem = printed[:len(printed) - len(PERFECT[key])]
            return {k: stem + e for k, e in PERFECT.items()}
        return {}
    deponent = deponent_parts(head) if is_deponent(t) else None
    if deponent:
        cls, present = deponent
        table = PASSIVE[cls]
        if t["infl"] != cls or key not in table or not low.endswith(table[key]):
            return {}
        stem = printed[:len(printed) - len(table[key])]
        return {k: stem + e for k, e in table.items()} if plain(stem) == plain(present) else {}
    parts = verb_parts(head)
    if parts is None:                                         # licet, oportet: one form only
        return {}
    cls, present, perfect = parts
    table = dict(CONJUGATIONS[cls], **PASSIVE[cls])
    if t["infl"] in CONJUGATIONS and t["infl"] != cls:
        return {}
    short = cls in ("c3", "c3io") and any(lemma.endswith(x) for x in SHORT_IMPERATIVE)
    forms = {}
    if key in table:
        if not low.endswith(table[key]) or (short and key == "imp.sg"):
            return {}
        stem = printed[:len(printed) - len(table[key])]
        forms.update({k: stem + e for k, e in table.items()})
        if perfect and plain(stem) == plain(present):
            forms.update({k: recase(respell(perfect, u_only), printed) + e for k, e in PERFECT.items()})
    elif key in PERFECT or key == "inf.perf":
        ending = PERFECT.get(key, "isse")
        if not low.endswith(ending):
            return {}
        stem = printed[:len(printed) - len(ending)]
        forms.update({k: stem + e for k, e in PERFECT.items()})
        forms["inf.perf"] = stem + "isse"
        if perfect and plain(stem) == plain(perfect):
            forms.update({k: recase(respell(present, u_only), printed) + e for k, e in table.items()})
    if short:
        forms.pop("imp.sg", None)
    return forms


def third_declension(t, printed, head, u_only, W):
    """Forms of a noun or adjective of the third declension. Where a form has two possible endings
    (-um or -ium, -e or -i, -a or -ia) the dictionary decides; a form it does not know is left out."""
    key = form_key(t)
    if t["pos"] in ("adj", "det"):
        parts = adjective_parts(head)
        if parts is None or t["degree"] or not t["gender"]:
            return {}
        m, f, n, stem = parts
        neuter = t["gender"] == "n"
        nominative = n if neuter else f if t["gender"] == "f" else m
        choices = {"abl.sg": ("i", "e"), "gen.pl": ("ium", "um"), "neut.pl": ("ia", "a")}
    else:
        parts = noun_parts(head)
        if parts is None:
            return {}
        nominative, stem, gender = parts
        neuter = gender == "n"
        i_stem = t["infl"] == "d3i"
        choices = {"abl.sg": ("i", "e") if neuter and nominative.endswith(("e", "al", "ar")) else ("e", "i"),
                   "gen.pl": ("ium", "um") if i_stem else ("um", "ium"), "neut.pl": ("ia", "a") if i_stem else ("a", "ia")}
    stem, nominative = respell(stem, u_only), respell(nominative, u_only)
    name = head[:1].isupper()

    def pick(k, endings):
        case, number = k.split(".")
        for e in endings:
            f = stem + e
            if plain(f) == plain(printed) and k == key:
                return f
        for e in endings:
            if name or any(r.case == case and r.number == number and r.enclitic is None for r in W.analyse(stem + e)):
                return stem + e
        return None

    forms = {"nom.sg": nominative, "voc.sg": nominative, "gen.sg": stem + "is", "dat.sg": stem + "i",
             "abl.sg": pick("abl.sg", choices["abl.sg"]), "gen.pl": pick("gen.pl", choices["gen.pl"]),
             "dat.pl": stem + "ibus", "abl.pl": stem + "ibus"}
    if neuter:
        plural = pick("acc.pl" if key == "acc.pl" else "nom.pl", choices["neut.pl"])
        forms.update({"acc.sg": nominative, "nom.pl": plural, "acc.pl": plural, "voc.pl": plural})
    else:
        forms.update({"acc.sg": stem + "em", "nom.pl": stem + "es", "acc.pl": stem + "es", "voc.pl": stem + "es"})
    forms = {k: recase(f, printed) for k, f in forms.items() if f}
    if " pl." in head:
        forms = {k: f for k, f in forms.items() if not k.endswith(".sg")}
    if t["pos"] == "propn":
        forms = {k: f for k, f in forms.items() if not k.endswith(".pl")}
    return forms


def pronoun_forms(t, printed):
    lemma, key = bare(t["lemma"]), form_key(t)
    if lemma in PERSONAL:
        table = PERSONAL[lemma]
    else:
        gender = pronoun_gender(t)
        if gender is None:
            return {}
        table = PRONOUNS[lemma][gender]
    if table.get(key) != plain(printed):
        return {}
    v = lemma == "uos" and printed[:1].lower() == "v"            # vos, vobis in editions that print v
    return {k: recase("v" + f[1:] if v else f, printed) for k, f in table.items()}


def other_forms(t, printed, head, W=None, u_only=False):
    """Every drilled form of the word, spelled the way the edition spells this one: {key: form}.
    Empty when the word is not regular enough to be sure."""
    key, lemma, infl = form_key(t), bare(t["lemma"]), t["infl"] or ""
    if key is None:
        return {}
    low = printed.lower()
    if t["pos"] == "verb":
        return verb_forms(t, printed, head, u_only)
    if is_pronoun(lemma):
        return pronoun_forms(t, printed)
    if "," not in head:                                       # parum, satis: no other forms
        return {}
    if t["degree"] == "cmp":
        table = CMP_N if t["gender"] == "n" else CMP_MF if t["gender"] in ("m", "f", "fm", "mf") else None
        if table is None or t["pos"] != "adj" or lemma == "multus" or not low.endswith(table[key]):
            return {}
        stem = printed[:len(printed) - len(table[key])]
        return {k: stem + e for k, e in table.items()}
    if infl in ("d3", "d3i"):
        return third_declension(t, printed, head, u_only, W)
    if infl in ("d4", "d5"):
        table = fourth_fifth(infl, head) if t["pos"] in ("noun", "propn") else None
        if table is None or key not in table or not low.endswith(table[key]):
            return {}
        stem = printed[:len(printed) - len(table[key])]
        forms = {k: stem + e for k, e in table.items()}
        if t["pos"] == "propn":
            forms = {k: f for k, f in forms.items() if not k.endswith(".pl")}
        return forms
    if lemma in IUS and t["gender"] in ("m", "f", "n"):
        infl = "d1" if t["gender"] == "f" else "d2"
    plural_only = " pl." in head
    words = [w.strip(",") for w in head.split()]
    nominative = words[0]
    if t["pos"] in ("adj", "det"):
        gender = t["gender"]
        regular = nominative.endswith(("us", "er")) or t["degree"] == "sup"     # fortissimus, from fortis
        if gender not in ("m", "f", "n") or infl not in ("d1", "d2") or not regular or t["degree"] == "cmp":
            return {}                                         # plura, from multus, is not declined like multa
        table = {"m": D2M, "f": D1, "n": D2N}[gender]
        if lemma in IUS:
            table = dict(table, **{"gen.sg": "ius", "dat.sg": "i"})
            table.pop("voc.sg"), table.pop("voc.pl")
        oblique = words[1][:-1] if nominative.endswith("er") and len(words) > 1 and words[1].endswith("a") else None
    else:
        if infl == "d1" and nominative.endswith(("a", "ae")):
            table, oblique = D1, None
        elif infl == "d2" and (t["gender"] == "n" or nominative.endswith(("um", "a"))):
            table, oblique = D2N, None
        elif infl == "d2" and nominative.endswith(("us", "i")):
            table, oblique = D2M, None
        elif infl == "d2" and nominative.endswith(("er", "ir")) and len(words) > 1 and words[1].endswith("i"):
            table, oblique = D2M, words[1][:-1]
        else:
            return {}
    if key not in table:                                      # the locative
        return {}
    if t["degree"] == "sup":
        oblique = None
    if key == "gen.sg" and plain(nominative).endswith(("ium", "ius")) and not low.endswith("ii"):
        return {}                                             # negoti for negotii: the stem is not what is left
    ending = table[key]
    special_nom = oblique is not None and table["nom.sg"] == "us"     # alter, altera: the masculine table of unus too
    if special_nom and key in ("nom.sg", "voc.sg"):
        if plain(printed) != plain(nominative):
            return {}
        stem = recase(oblique.replace("v", "u") if "u" in low and "v" not in low else oblique, printed)
        nom = printed
    else:
        if not low.endswith(ending):
            return {}
        stem = printed[:len(printed) - len(ending)]
        nom = recase(nominative, printed) if special_nom else None
    forms = {}
    for k, e in table.items():
        if plural_only and k.endswith(".sg"):
            continue
        if t["pos"] == "propn" and k.endswith(".pl"):
            continue
        if special_nom and k in ("nom.sg", "voc.sg"):
            forms[k] = nom
        elif k == "voc.sg" and lemma in ("deus", "meus") and k != key:
            continue                                          # deus, mi
        elif k == "voc.sg" and table is D2M and plain(stem).endswith("i"):
            if t["pos"] == "propn" or lemma in ("filius", "genius"):
                forms[k] = stem                               # Clodius: Clodi
            elif k == key:
                forms[k] = stem + e
        elif k == "gen.sg" and table is not D1 and plain(stem).endswith("i") and k != key:
            continue                                          # -ii or -i: editions differ
        else:
            forms[k] = stem + e
    return forms


def confirmed(W, form, key, lemma):
    """Does the dictionary know this form with the meaning the key gives it?"""
    readings = [r for r in W.analyse(form) if r.enclitic is None]
    if is_pronoun(lemma):
        return True                                           # a closed table, written out above
    voice = voice_of(key)
    if bare(lemma).endswith("or"):
        voice = "act"                                         # the dictionary calls a deponent's forms active
    if key == "inf.perf":
        return any(r.vform == "inf" and r.tense == "perf" for r in readings)
    if key in ("inf", "inf.pass"):
        return any(r.vform == "inf" and r.tense == "pres" and r.voice == voice for r in readings)
    if key.startswith("imp."):
        return any(r.mood == "imp" and r.tense == "pres" and r.voice == "act" and r.number == key[4:] for r in readings)
    tense = tense_of(key)
    last = key.split(".")[-1]
    if last in PERSONS:
        return any(r.mood == (mood_of(key) or "ind") and r.voice == voice and r.tense == (tense or "pres") and r.person == last[0]
                   and r.number == last[1:] for r in readings)
    case, number = key.split(".")[:2]
    return any(r.case == case and r.number == number for r in readings)


# Tenses that an English translation does not keep apart for the same person: "they were silent" is tacebant
# and tacuerunt; "if you do so" is si feceris. The second of each pair is never offered as a wrong answer
# for the first.
SAME_IN_ENGLISH = {("impf", "perf"), ("perf", "impf"), ("futp", None), ("futp", "fut"), ("futp", "perf")}
AFTER_IF = {("fut", None), ("fut", "futp"), (None, "fut"), (None, "futp")}    # si potero: "if I can"
IF_WORDS = {"si", "nisi", "cum", "ubi", "dum", "quando", "ut"}


def after_if(i, aligned, text):
    """Is word i in a clause that si, cum or the like begins? (From the last comma or colon to the word.)"""
    for j in range(i - 1, -1, -1):
        if re.search(r"[,;:.?!]", text[aligned[j][1]:aligned[j + 1][0]]):
            return False
        if aligned[j][2]["lemma"] in IF_WORDS and aligned[j][2]["pos"] in ("sconj", "adv", "cconj"):
            return True
    return False


# Verbs that take no object have a passive in the third person singular only: pugnatur, "there is
# fighting", never pugnor. The gap exercise offers no other person of it, and does not mix the voices:
# beside pugnatur, "they fight", pugnant would be right as well; beside evenit, evenitur is no Latin.
NO_PERSONAL_PASSIVE = set("""eo uenio peruenio conuenio aduenio euenio redeo abeo exeo pereo intereo pugno certo
    decerto curro concurro discurro dormio uiuo noceo parco resisto persuadeo seruio pareo appareo obedio oboedio
    studeo faueo placeo sto consto resto maneo remaneo permaneo nato cado accido sedeo iaceo ualeo pateo uaco
    abundo cresco soleo""".split())
# facio has no passive of its own in the present, the imperfect and the future: fio stands for it.
NO_PASSIVE = {"facio"}
# Words with no plural in use.
SINGULAR_ONLY = {"nemo", "uesper", "plebs", "aurum", "caelum"}


def gap_options(t, printed, head, W, problems, u_only, dropped, in_if_clause=False):
    """The wrong answers offered when this word is the gap: [[form, key, unit], ...]."""
    key = form_key(t)
    forms = other_forms(t, printed, head, W, u_only)
    if not forms or plain(forms.get(key, "")) != plain(printed):
        return []
    if t["lemma"] == "deus" and plain(printed).lower() in ("di", "dii", "dis", "diis"):
        return []                                             # the stem of these forms is not de-
    lemma = bare(t["lemma"])
    intransitive = lemma in NO_PERSONAL_PASSIVE
    if intransitive and (t["vform"] == "gdv" or t["vform"] == "part" and t["tense"] == "perf"):
        return []                                             # ventum est, serviendum est: the neuter singular only
    pair = {"2sg": "2pl", "2pl": "2sg", "imp.sg": "imp.pl", "imp.pl": "imp.sg"}
    found = {}
    for k, f in forms.items():
        # English "you" cannot tell one person from several
        same_voice = voice_of(k) == voice_of(key)
        if t["pos"] == "verb" and t["vform"] in ("fin", "inf") and (intransitive or lemma in NO_PASSIVE) and not same_voice:
            continue
        if intransitive and voice_of(k) == "pass" and k.split(".")[-1] in PERSONS and k.split(".")[-1] != "3sg":
            continue
        if lemma in SINGULAR_ONLY and k.endswith(".pl"):
            continue
        if mood_of(k) != mood_of(key) or mood_of(key) == "subj" and tense_of(k) != tense_of(key):
            continue        # the moods are not mixed; and English does not keep the tenses of the subjunctive apart
        if plain(f) == plain(printed) or k.split(".")[-1] == pair.get(key.split(".")[-1]) and tense_of(k) == tense_of(key) \
                and same_voice or k == pair.get(key):
            continue
        if not same_voice and t["pos"] == "verb" and t["vform"] not in ("part", "gdv", "ger") and not confirmed(W, f, k, t["lemma"]):
            continue                                          # no passive of venio to offer, or no active of a passive-only form
        if same_voice and k.split(".")[-1] == key.split(".")[-1] and k.split(".")[-1] in PERSONS:
            tenses = (tense_of(key), tense_of(k))
            if tenses in SAME_IN_ENGLISH or in_if_clause and tenses in AFTER_IF:
                continue
        if not head[:1].isupper() and not is_pronoun(t["lemma"]):  # names are not in the dictionary; pronouns are written out above
            if not W.analyse(f):
                if tense_of(k) or t["infl"] in ("d3", "d3i") or not W.analyse(printed):   # inprimo, tinia: the edition's spelling
                    dropped.add("%s (%s of %s): not in the dictionary" % (f, k, t["lemma"]))
                else:
                    problems.append("gap form not in dictionary: %s (%s of %s)" % (f, k, t["lemma"]))
                continue
            if not confirmed(W, f, k, t["lemma"]):
                dropped.add("%s (%s of %s): the dictionary does not give it this meaning" % (f, k, t["lemma"]))
                continue
        unit = key_unit(k, t["lemma"])
        if plain(f) not in found or unit < found[plain(f)][2]:    # portae: known from the unit of its earliest meaning
            found[plain(f)] = [f, k, unit]
    return list(found.values())


# ---------------------------------------------------------------- why a word has its form

def governed_by(i, aligned):
    """The place of the preposition this word follows, looking back over at most two words; a genitive may stand
    between them (ad rerum ordinem), another noun or a verb may not."""
    for back in (1, 2):
        if i - back < 0:
            break
        before = aligned[i - back][2]
        if before["pos"] == "adp":
            return i - back
        if before["pos"] == "verb" or before["pos"] in ("noun", "propn") and before["gcase"] != "gen":
            break
    return None


def role(i, aligned, has_syntax, tokens):
    """A phrase saying what the word is doing, where that is certain; else ''."""
    t = aligned[i][2]
    text = lambda a: a[4][:len(a[4]) - len(a[3]["lemma"])] if a[3] is not None else a[4]     # without -que
    if t["pos"] in ("noun", "propn", "adj", "det") and t["gcase"] in ("acc", "abl"):
        j = governed_by(i, aligned)
        if j is not None:
            return "it follows the preposition *%s*" % text(aligned[j])
    if t["pos"] in ("adj", "det") and t["gcase"]:
        best = None
        for j, a in enumerate(aligned):
            n = a[2]
            if j != i and n["pos"] in ("noun", "propn") and n["gcase"] == t["gcase"] and n["number"] == t["number"] \
                    and (not n["gender"] or not t["gender"] or set(n["gender"]) & set(t["gender"])):
                if best is None or abs(j - i) < abs(best - i):
                    best = j
        if best is not None:
            return "it agrees with *%s*" % text(aligned[best])
    if t["pos"] in ("noun", "propn", "adj") and t["gcase"] == "acc":
        verbs = [a for a in aligned if a[2]["pos"] == "verb"]
        if has_syntax:
            head = next((a for a in aligned if a[2]["n"] == t["head"] - 1), None)
            if t["rel"] in ("obj", "OBJ") and head is not None and head[2]["pos"] == "verb":
                return "it is the direct object of *%s*" % text(head)
        elif len(verbs) == 1 and not verbs[0][2]["lemma"].endswith("sum"):
            return "it is the direct object of *%s*" % text(verbs[0])
    if has_syntax and t["gcase"] == "gen" and t["rel"] == "nmod":
        head = next((a for a in aligned if a[2]["n"] == t["head"] - 1), None)
        if head is not None and head[2]["pos"] in ("noun", "propn"):
            return "it goes with *%s*" % text(head)
    return ""


# ---------------------------------------------------------------- which word goes with which

INDEFINITE = ("quisquis", "quicumque", "aliquis", "quidam", "quisque", "quisquam", "uterque", "neuter", "nemo")
IMPERSONAL = ("oportet", "licet", "decet", "libet", "pudet", "piget", "paenitet", "taedet", "miseret")
SUBJECT_RELS = {"nsubj", "SBJ"}
OBJECT_RELS = {"obj", "OBJ"}
AUXILIARY_RELS = {"aux", "aux:pass", "AuxV", "cop"}
RELATIVE_RELS = {"acl", "acl:relcl", "ATR", "ATR_CO"}


def find_link(i, aligned, has_syntax):
    """(kind, position of the other word) where it is sure enough to ask the learner for it:
    'agr': the noun an adjective agrees with; 'obj': the verb a word is the direct object of;
    'subj': the verb a noun is the subject of. Without annotated syntax only the plainest cases count:
    one noun that fits the adjective, one verb in the sentence."""
    t = aligned[i][2]
    place = {a[2]["n"]: j for j, a in enumerate(aligned)}
    head = lambda x: place.get(x["head"] - 1) if has_syntax and x["head"] else None
    finite = [j for j, a in enumerate(aligned) if a[2]["pos"] == "verb" and a[2]["vform"] == "fin"]
    verbs = [j for j, a in enumerate(aligned) if a[2]["pos"] == "verb"]
    agree = lambda a, b: a["number"] == b["number"] and bool(a["gender"]) and bool(b["gender"]) \
        and bool(set(a["gender"]) & set(b["gender"]))
    if t["pos"] == "verb" and t["vform"] == "part":
        # missus est: the participle and the form of sum make one verb form between them
        if t["tense"] not in ("perf", "fut") or t["gcase"] not in ("nom", "acc"):
            return None, None
        def auxiliary(j):
            a = aligned[j][2]
            if a["lemma"] != "sum":
                return False
            if form_key(a) == "inf":                          # missum esse, missurum esse: an infinitive in two words
                return True
            return t["tense"] == "perf" and t["gcase"] == "nom" and a["number"] == t["number"] and \
                (form_key(a) or "").removeprefix("subj.").split(".")[0] in PERSONS + ["impf", "fut"]
        if has_syntax:
            found = [j for j, a in enumerate(aligned) if auxiliary(j) and head(a[2]) == i and a[2]["rel"] in AUXILIARY_RELS]
        else:
            found = [j for j in (i - 1, i + 1) if 0 <= j < len(aligned) and auxiliary(j)]
        return ("aux", found[0]) if len(found) == 1 else (None, None)
    if bare(t["lemma"]) == "qui" and t["pos"] in ("pron", "det") and t["gcase"]:
        # the word a relative pronoun stands for: it has the pronoun's gender and number, and comes before it
        fits = [j for j, a in enumerate(aligned) if j < i and a[2]["pos"] in ("noun", "propn", "pron", "det")
                and a[2]["gcase"] and agree(a[2], t) and bare(a[2]["lemma"]) not in ("qui", "quis")]
        if has_syntax:
            x, clause = t, None
            for _ in range(3):
                h = head(x)
                if h is None:
                    break
                x = aligned[h][2]
                if x["pos"] == "verb" and x["vform"] == "fin" or x["rel"] in RELATIVE_RELS:
                    clause = x
                    break
            j = head(clause) if clause is not None else None
            return ("ant", j) if j in fits else (None, None)
        before = i - 2 if i >= 2 and aligned[i - 1][2]["pos"] == "adp" else i - 1
        return ("ant", before) if fits == [before] else (None, None)
    if t["pos"] in ("adj", "det") and t["gcase"]:
        fits = [j for j, a in enumerate(aligned) if j != i and a[2]["pos"] in ("noun", "propn")
                and a[2]["gcase"] == t["gcase"] and a[2]["number"] == t["number"]
                and (not a[2]["gender"] or not t["gender"] or set(a[2]["gender"]) & set(t["gender"]))]
        if len(fits) == 1:
            j = fits[0]
            n = aligned[j][2]
            if has_syntax:
                sure = head(t) == j or head(n) == i or (head(t) is not None and head(t) == head(n))
            else:
                sure = not is_pronoun(t["lemma"]) and bare(t["lemma"]) not in ("qui", "quis") + INDEFINITE
            if sure:
                return "agr", j
        if fits:
            return None, None                                 # an adjective with its noun is not asked about alone
    if t["pos"] in ("noun", "propn", "adj", "det") and t["gcase"] in ("acc", "abl"):
        if governed_by(i, aligned) is not None:               # after a preposition, as in role()
            return None, None
    if t["pos"] in ("noun", "propn") and t["gcase"] == "acc":
        if has_syntax:
            if t["rel"] in OBJECT_RELS and head(t) is not None and aligned[head(t)][2]["pos"] == "verb":
                return "obj", head(t)
        elif len(verbs) == 1 and not aligned[verbs[0]][2]["lemma"].endswith("sum"):
            return "obj", verbs[0]
    if t["pos"] in ("noun", "propn") and t["gcase"] == "nom":
        if has_syntax:
            if t["rel"] in SUBJECT_RELS and head(t) is not None:
                h = head(t)
                if aligned[h][2]["pos"] != "verb":            # a noun or adjective with est: the verb is est
                    h = next((j for j, a in enumerate(aligned) if a[2]["rel"] == "cop" and head(a[2]) == h), None)
                if h is not None and aligned[h][2]["vform"] == "fin":
                    return "subj", h
        elif len(finite) == 1 and len(verbs) <= 2 and not any(a[2]["lemma"] == "sum" for a in aligned):
            v = aligned[finite[0]][2]
            others = [a for a in aligned if a[2]["pos"] in ("noun", "propn", "pron") and a[2]["gcase"] == "nom"]
            if v["person"] == "3" and v["number"] == t["number"] and len(others) == 1 \
                    and (v["lemma"] == "possum" or not v["lemma"].endswith("sum")) and bare(v["lemma"]) not in IMPERSONAL:
                return "subj", finite[0]
    return None, None


# ---------------------------------------------------------------- paradigms

ENDINGS = set("""a ae am ā ārum īs ās us ī ō um e ōrum ōs mus tis s t nt re te sum sumus es estis est sunt
    is em ēs ibus ium ia m
    bam bās bat bāmus bātis bant bō bis bit bimus bitis bunt ēs et ēmus ētis ent
    istī it imus istis ērunt eram erās erat erāmus erātis erant erō eris erit erimus eritis erint erunt
    or ris tur mur minī ntur bar bāris bātur bāmur bāminī bantur bor beris bitur bimur biminī buntur
    ar ēris ētur ēmur ēminī entur rī
    ūs uī ū uum ua eī ēī ē ērum ēbus
    ior ius iōris iōrī iōrem iōre iōrēs iōra iōrum iōribus issimus rimus limus
    ns ntis ntī ntem nte ntēs ntium ntibus ntia isse
    at āmus ātis ant er āris ātur āmur āminī antur r erim erīs erīmus erītis
    tō tōte ere iminī ndī ndō ndum ndus re minī""".split())
LABELS = [("nominative", ("case", "nom")), ("genitive", ("case", "gen")), ("dative", ("case", "dat")),
          ("accusative", ("case", "acc")), ("ablative", ("case", "abl")), ("vocative", ("case", "voc")),
          ("singular", ("number", "sg")), ("plural", ("number", "pl")),
          ("masculine", ("gender", "m")), ("feminine", ("gender", "f")), ("neuter", ("gender", "n")),
          ("1st person", ("person", "1")), ("2nd person", ("person", "2")), ("3rd person", ("person", "3")),
          ("infinitive", ("vform", "inf")), ("to one person", ("number", "sg")), ("to several", ("number", "pl")),
          ("passive", ("voice", "pass")), ("locative", ("case", "loc")), ("participle", ("vform", "part")),
          ("subjunctive", ("mood", "subj")),
          ("comparative", ("degree", "cmp")), ("superlative", ("degree", "sup"))]
TENSE_LABEL = re.compile("future perfect|pluperfect|imperfect|perfect|future|present")
TENSE_NAME = {"future perfect": "futp", "pluperfect": "plup", "imperfect": "impf", "perfect": "perf", "future": "fut",
              "present": "pres"}


def expected(table, row, col):
    """What a cell must be, read from the table's caption and the row and column labels."""
    want = {}
    for source in (table["caption"], row, col):      # later labels are more specific
        low = source.lower()
        for word, (k, v) in LABELS:
            if word in low:
                want[k] = v
        if "masculine and feminine" in low:          # one form for both: the dictionary may call it masculine
            want["gender"] = "m"
        for name in TENSE_LABEL.findall(low):
            want["tense"] = TENSE_NAME[name]
    if "imperative" in table["title"].lower():
        want.update(mood="imp", person="2")
    if want.get("vform") == "inf":
        want = {"vform": "inf", **({"voice": "pass"} if want.get("voice") == "pass" else {}),
                **({"tense": "perf"} if want.get("tense") == "perf" else {})}
    elif "person" in want and "mood" not in want:
        want["mood"] = "ind"
    if "person" not in want and want.get("vform") not in ("inf", "part"):
        want.pop("tense", None)                      # "present" in the caption of a table of nouns
    return want


# The class of the forms in a table: from the first part of the table's id, or else from the row or column label.
TABLE_CLASS = {"decl1": "d1", "decl2": "d2", "decl3": "d3", "decl3i": "d3i", "adj3": "a3", "conj1": "c1", "conj2": "c2",
               "conj3": "c3", "conj3io": "c3io", "conj4": "c4", "perfect": "v", "sum": "sum", "possum": "possum",
               "ius": "ius", "decl4": "d4", "decl5": "d5", "cmp": "cmp", "ppa": "ppa", "volo": "uolo", "nolo": "nolo",
               "malo": "malo", "eo": "eo", "fero": "fero", "fio": "fio", **{k: k for k in PRONOUNS}}
LABEL_CLASS = [("first declension", "d1"), ("second declension", "d2"), ("first conjugation", "c1"),
               ("second conjugation", "c2"), ("third conjugation in -io", "c3io"), ("third conjugation", "c3"),
               ("fourth conjugation", "c4"), ("amo", "c1"), ("habeo", "c2"), ("duco", "c3"), ("capio", "c3io"),
               ("audio", "c4"), ("sum", "sum"), ("possum", "possum"), ("volo", "uolo"), ("nolo", "nolo"),
               ("malo", "malo"), ("eo", "eo"), ("fero", "fero"), ("fio", "fio")]


def cell_item(table, row, col):
    """The same label as item_of gives a word in a sentence, for a cell of a table."""
    want = expected(table, row, col)
    first = table["id"].split(".")[0]
    cls = TABLE_CLASS.get(first)
    if first == "adj":
        cls = {"m": "d2", "f": "d1", "n": "d2"}.get(want.get("gender"))
    if first in ("ego", "tu"):
        cls = {"ego": {"sg": "ego", "pl": "nos"}, "tu": {"sg": "tu", "pl": "uos"}}[first].get(want.get("number"))
    for label in (row, col):
        if cls is None:
            cls = next((c for name, c in LABEL_CLASS if re.match(r"%s\b" % name, label.lower())), None)
    if cls is None:
        return None
    tense = want.get("tense")
    passive = want.get("voice") == "pass"
    if want.get("vform") == "inf" and tense == "perf":
        if passive:
            return None                                  # two words: amatum esse
        cls, key = "v", "inf.perf"
    elif want.get("vform") == "inf":
        key = "inf.pass" if passive else "inf"
    elif want.get("mood") == "imp" and "number" in want:
        if tense == "fut" or passive:
            return None                                  # amato, sequere: shown, and asked about in sentences only
        key = "imp." + want["number"]
    elif "person" in want and "number" in want:
        key = ("pass." if passive else "") + want["person"] + want["number"]
        subjunctive = "subj." if want.get("mood") == "subj" else ""
        if cls in IRREGULAR and subjunctive + key not in IRREGULAR[cls] and not tense:
            return None                                  # non vis: two words
        if tense in PERFECT_SYSTEM:
            if passive:
                return None                              # two words: amatus sum
            cls = "v"
        if tense and tense != "pres":
            key = "%s.%s" % (tense, key)
        elif cls == "v":
            return None
        key = subjunctive + key
    elif "case" in want and "number" in want:
        key = "%s.%s" % (want["case"], want["number"])
        if cls in PERSONAL and want["case"] == "gen":
            return None
        if cls in PRONOUNS and key not in SAME_FOR_ALL_GENDERS:
            if "gender" not in want:
                return None
            key += "." + want["gender"]
        if cls == "ius":
            cls = "ius" if key in ("gen.sg", "dat.sg") else {"m": "d2", "f": "d1", "n": "d2"}.get(want.get("gender"))
            if cls is None:
                return None
    else:
        return None
    return "%s.%s" % (cls, key)


def reading_fits(r, want):
    """Does a dictionary reading have what the cell must be? A pronoun's or adjective's reading for every gender
    fits any gender asked for."""
    for k, v in want.items():
        have = getattr(r, k, None)
        if k == "gender" and have in ("x", "c") and (have == "x" or v in ("m", "f")):
            continue
        if have != v:
            return False
    return r.enclitic is None


DEM = {"i": ("is", "id"), "eun": ("eum",), "ean": ("eam",), "eorun": ("eorum",), "earun": ("earum",)}


def dem_readings(W, word):
    """idem is 'is' with -dem: the dictionary's readings of the first part (eundem: eum)."""
    if not word.lower().endswith("dem"):
        return []
    first = word.lower()[:-3]
    return [r for x in DEM.get(first, (first,)) for r in W.analyse(x) if r.lemma == "is"]


# Forms the dictionary of forms does not make and Lewis and Short's lexicon gives: they stand in a table.
LEXICON_FORMS = {"piguit"}


def check_paradigms(units, W, ag_words):
    problems, attested, total, missing = [], 0, 0, []
    for u in units:
        for p in u["paradigms"]:
            for r in p["rows"]:
                for col, cell in zip(p["cols"], r["cells"]):
                    form = cell["form"]
                    if "–" in form or "∪" in form:        # a pattern of long and short syllables, not a word
                        continue
                    if form.startswith("-"):              # a table of bare endings
                        if form[1:] not in ENDINGS:
                            problems.append("%s: unknown ending %s" % (p["id"], form))
                        continue
                    stem, _, ending = form.rpartition("·")
                    if ending and stem and ending not in ENDINGS:
                        problems.append("%s: %s has an ending not in the list (%s)" % (p["id"], form, ending))
                    word = form.replace("·", "")
                    want = expected(p, r["label"], col)
                    if " " in word:                       # amatus sum: each word must be Latin; the pair is not looked up
                        for part in word.split():
                            if not W.analyse(strip_macrons(part)):
                                problems.append("%s: %s is not in the dictionary" % (p["id"], part))
                        total += 1
                        continue
                    readings = W.analyse(strip_macrons(word)) + dem_readings(W, strip_macrons(word))
                    if not any(reading_fits(x, want) for x in readings) and not (not want and word.lower() in ag_words) \
                            and word.lower() not in LEXICON_FORMS:
                        # a shortened form the dictionary does not make, such as nōsse, stands if the grammar prints it
                        problems.append("%s: %s is not %s according to the dictionary" % (p["id"], word, want))
                    total += 1
                    if word.lower() in ag_words:
                        attested += 1
                    else:
                        missing.append(word)
    return problems, attested, total, sorted(set(missing))


def grammar_words(sources):
    """Every word printed in Allen and Greenough, with its long marks: for checking the tables' macrons."""
    from lxml import html
    words = set()
    for f in glob.glob(os.path.join(sources, "ag", "alpheios", "*.htm")):
        text = unicodedata.normalize("NFC", html.parse(f).getroot().text_content())
        words.update(w.lower() for w in WORD.findall(text))
    return words


# ---------------------------------------------------------------- tiles

def tiles(translation, proper):
    out = []
    for i, w in enumerate(translation.split()):
        w = w.lstrip("'")                                     # an opening quotation mark, not an apostrophe
        if len(w) > 1 and w.endswith("'") and w[-2] in ".,;:!?":
            w = w[:-1]                                        # a closing one, after the stop: go.' (soldiers' keeps its own)
        w = w.strip(".,;:!?\"()\u2014\u2013\u201c\u201d")
        if not any(ch.isalnum() for ch in w):
            continue                                          # a dash standing alone is not a word to place
        if i == 0 and w != "I" and w not in proper:
            w = w[:1].lower() + w[1:]
        out.append(w)
    return out


# ---------------------------------------------------------------- main

# ---------------------------------------------------------------- reading passages

def read_passage(path):
    """A passage file: '# Title', 'key: value' lines, then '## Text' (Latin<TAB>English per sentence),
    '## Notes' ('3.form: note' for a word of the third sentence; '3.form#2: note' for the
    second time that word occurs in it) and '## Questions': '? question', '@ 3' or '@ 3-4' for the
    sentences it is about, '+ the right answer', '- a wrong answer' (two or more), '! why'."""
    p = {"rows": [], "notes": [], "questions": [], "file": os.path.basename(path)}
    part = "head"
    for raw in open(path, encoding="utf8"):
        line = raw.rstrip("\n")
        if not line.strip():
            continue
        if line.startswith("# "):
            p["title"] = line[2:].strip()
        elif line.startswith("## "):
            part = line[3:].strip().lower()
        elif part == "head":
            k, _, v = line.partition(":")
            p[k.strip()] = v.strip()
        elif part == "text":
            latin, _, english = line.partition("\t")
            if not english.strip():
                fail("%s: a sentence has no translation: %s" % (p["file"], latin))
            p["rows"].append((latin.strip(), english.strip()))
        elif part == "notes":
            m = re.match(r"(\d+)\.([^:#]+)(?:#(\d+))?:\s*(.+)", line)
            if not m:
                fail("%s: cannot read the note: %s" % (p["file"], line))
            p["notes"].append((int(m.group(1)), m.group(2).strip(), int(m.group(3) or 0), m.group(4).strip()))
        elif part == "questions":
            mark, text = line[:1], line[1:].strip()
            if mark == "?":
                p["questions"].append({"text": text, "right": [], "wrong": [], "why": "", "about": []})
            elif not p["questions"] or mark not in "@+-!" or not text:
                fail("%s: cannot read the question line: %s" % (p["file"], line))
            elif mark == "@":
                m = re.fullmatch(r"(\d+)(?:-(\d+))?", text)
                if not m:
                    fail("%s: cannot read the sentences of a question: %s" % (p["file"], line))
                p["questions"][-1]["about"] = list(range(int(m.group(1)), int(m.group(2) or m.group(1)) + 1))
            elif mark == "!":
                p["questions"][-1]["why"] = text
            else:
                p["questions"][-1]["right" if mark == "+" else "wrong"].append(text)
    for k in ("title", "id", "edition", "from", "to", "cite", "after", "translation", "intro"):
        if not p.get(k):
            fail("%s: no %s" % (p["file"], k))
    for q in p["questions"]:
        answers = q["right"] + q["wrong"]
        if len(q["right"]) != 1 or len(q["wrong"]) < 2 or len(set(answers)) != len(answers) or not q["why"]:
            fail("%s: a question needs one right answer, two wrong ones and a reason: %s" % (p["file"], q["text"]))
        if not q["about"] or q["about"][0] < 1 or q["about"][-1] > len(p["rows"]):
            fail("%s: a question must name the sentences it is about: %s" % (p["file"], q["text"]))
    return p


def squeeze(text):
    return " ".join(strip_accents(text).split())


def strip_accents(text):
    """Without the acute and grave accents some editions print to mark the metre."""
    return unicodedata.normalize("NFC", "".join(c for c in unicodedata.normalize("NFD", text) if c not in "́̀"))


def corpus_units(entry, source, first, last):
    """The units of an edition from citation `first` to citation `last`, in the order printed."""
    out, inside = [], False
    with gzip.open(os.path.join(ROOT, "corpus", source, entry["file"]), "rt", encoding="utf8") as f:
        for line in f:
            u = json.loads(line)
            if u["ref"] == first:
                inside = True
            elif inside and u["ref"] != last and out and out[-1]["ref"] == last:
                break
            if inside:
                out.append(u)
    if not out or out[-1]["ref"] != last:
        fail("citations %s to %s not found in %s" % (first, last, entry["id"]))
    return out


_SCANSION = {}


def scansion_data(a):
    """The published scansion and the word list it is checked against, loaded once."""
    if "data" not in _SCANSION:
        import scansion
        _SCANSION["data"] = (scansion, scansion.load_published(a.sources_dir), scansion.load_lexicon(a.sources_dir))
    return _SCANSION["data"]


def passage_lines(a, units, allowed):
    """The lines of a verse passage with their scansion, for the reader: [{"text", "metre", "feet", "syllables"}],
    or {"text"} alone for a line whose scansion does not pass every check (a licence). Empty when no line of
    the passage is in a metre the course teaches."""
    if "hypotactic" not in allowed:
        return []
    scansion, published, lengths = scansion_data(a)
    lines = []
    for u in units:
        text = squeeze(u["text"])
        result, why = scansion.scan(text, published, lengths)
        # Here the learner reads the scansion and is not marked against it: a line stands on the published
        # scansion alone where only the check against the word list fails (a name it lacks, mihi, hoc).
        why = [w for w in why if not w.startswith(("the word list disagrees", "not in the word list",
                                                    "long without a reason"))]
        if result is None or why:
            lines.append({"text": text})
        else:
            lines.append({"text": text, "metre": result["metre"], "start": 0, "end": len(text),
                          "feet": result["feet"], "syllables": result["syllables"]})
    return lines if any("metre" in x for x in lines) else []


SOURCE_ORDER = ("perseus-treebank", "proiel", "lasla")      # the order the bank reads its sources in


def first_source(src, rows, latin, glossary):
    """Two sources can hold one sentence with the same printed text and still count as two in the bank,
    because they divide its words differently (quo usque in one, quousque in the other). A passage
    takes such a sentence from the source the bank reads first, unless that copy's words cannot be
    lined up with the printed ones (quam diu as the one word quamdiu) and a later copy's can.
    Anything else is left as it is."""
    modules = [r["module"] for r in rows]
    if len(rows) < 2 or len(set(modules)) != len(rows) or not all(m in SOURCE_ORDER for m in modules):
        return rows
    rows = sorted(rows, key=lambda r: SOURCE_ORDER.index(r["module"]))
    for r in rows:
        words = [dict(t) for t in src.execute("select * from token where sentence=? order by n", (r["id"],))]
        if align(latin, words, glossary) is not None:
            return [r]
    return rows[:1]


def export_passages(a, src, db, glossary, catalog, unit_n, allowed, used_modules, problems, left_out):
    """Continuous passages for the reader. Every sentence must be in the bank with a hand-made
    analysis, and together they must be exactly what the edition prints between the two
    citations: nothing skipped, nothing reordered. Each belongs to a pack: the passages of one author."""
    done = []
    for n, path in enumerate(sorted(glob.glob(os.path.join(a.passages, "*.md")))):
        p = read_passage(path)
        source = p["edition"].split("/")[0]
        entry = catalog.get(p["edition"])
        if entry is None:
            fail("%s: edition not in the corpus catalogue" % p["file"])
        # A passage needs every one of its sentences. In a profile without the module that
        # analysed one of them, the whole passage is left out, as single sentences are.
        # grade R: a sentence without a verb, which the bank keeps for passages only
        found = [first_source(src, src.execute(
            "select * from sentence where edition=? and text=? and grade in ('A','R') and excerpt_of is null",
            (p["edition"], latin)).fetchall(), latin, glossary) for latin, _ in p["rows"]]
        outside = source not in allowed or any(len(r) != 1 or r[0]["module"] not in allowed for r in found)
        if outside and a.profile != "free":
            left_out.append("not in the %s profile, left out: passage %s" % (a.profile, p["id"]))
            continue
        if p["after"] not in unit_n:
            fail("%s: no unit %s" % (p["file"], p["after"]))
        books = json.load(open(os.path.join(ROOT, "corpus", source, "catalog.json"), encoding="utf8"))
        latin_entry = next(e for e in books if e["id"] == entry["id"] and e["lang"] == "lat")
        units = corpus_units(latin_entry, source, p["from"], p["to"])
        printed = squeeze(" ".join(u["text"] for u in units))
        joined = squeeze(" ".join(latin for latin, _ in p["rows"]))
        if p.get("omit-end"):
            joined = squeeze(joined + " " + p["omit-end"])
        if joined != printed:
            k = next((i for i, (x, y) in enumerate(zip(joined, printed)) if x != y), min(len(joined), len(printed)))
            problems.append("%s: the sentences are not the edition's text from %s to %s; they part at: ...%s | ...%s"
                            % (p["file"], p["from"], p["to"], joined[max(0, k - 30):k + 30], printed[max(0, k - 30):k + 30]))
            continue
        # where each printed unit (a line of verse) begins in the running text
        starts, at = set(), 0
        for u in units:
            starts.add(at)
            at += len(squeeze(u["text"])) + 1

        if p["translation"] != "own":       # a published translation: it must be the corpus's, word for word
            english = next((e for e in books if e["id"] == entry["id"] and e["lang"] == "eng"), None)
            if english is None:
                fail("%s: the corpus has no translation of %s" % (p["file"], entry["id"]))
            theirs = squeeze(" ".join(u["text"] for u in corpus_units(english, source, p["from"], p["to"])))
            ours = squeeze(" ".join(e for _, e in p["rows"]))
            if ours != theirs:
                problems.append("%s: the translation is not the corpus's text: %s | %s" % (p["file"], ours, theirs))

        modules, lemmas, words, offset, rows = set(), set(), 0, 0, []
        for i, (latin, english) in enumerate(p["rows"]):
            r = found[i]
            if len(r) != 1:
                fail("%s: not in the bank exactly once (%d): %s" % (p["file"], len(r), latin))
            r = r[0]
            if r["module"] not in allowed or source not in allowed:
                fail("%s: uses a module outside profile %s" % (p["file"], a.profile))
            modules.update((r["module"], source))
            tokens = load_tokens(src, r["id"], glossary)
            aligned = align(latin, tokens, glossary)
            if aligned is None:
                fail("%s: cannot line up the words of: %s" % (p["file"], latin))
            notes = {}
            for sentence, form, which, note in p["notes"]:
                if sentence == i + 1:
                    places = [k for k, (s, e, _, _) in enumerate(aligned) if latin[s:e] == form]
                    if not places or which > len(places):
                        fail("%s: note %d.%s: no such word" % (p["file"], sentence, form))
                    if len(places) > 1 and not which:
                        fail("%s: note %d.%s: the word occurs %d times; write %s#1 or %s#2"
                             % (p["file"], sentence, form, len(places), form, form))
                    notes[places[max(which, 1) - 1]] = note
            sid = stable_id(p["edition"], r["cite_from"], latin)
            squeezed_offsets = []          # the position of each word in the running text
            for s, e, t, enc in aligned:
                squeezed_offsets.append(offset + len(squeeze(latin[:s] + "|")) - 1)
            out = []
            for k, (s, e, t, enc) in enumerate(aligned):
                for x in (t, enc):
                    if x is not None:
                        if x["lemma"] not in glossary:
                            fail("%s: no glossary entry for %s (%s)" % (p["file"], x["lemma"], latin[s:e]))
                        lemmas.add(x["lemma"])
                prev_end = squeezed_offsets[k - 1] + (aligned[k - 1][1] - aligned[k - 1][0]) if k else offset
                line_start = any(prev_end <= b <= squeezed_offsets[k] for b in starts) and (k > 0 or offset in starts)
                pos = shown_pos(t)
                gender = t["gender"] if t["gender"] in ("m", "f", "n") else None
                if pos == "noun":
                    # A noun's gender is a fact of the dictionary. Where the analysis says otherwise
                    # (LASLA's file has senex as neuter), the dictionary form stands, and it is reported.
                    stated = headword_gender(glossary[t["lemma"]][0])
                    if stated and stated != gender:
                        if gender:
                            left_out.append("%s: gender of %s: the analysis has %s, the dictionary form %s; shown as %s"
                                            % (p["id"], latin[s:e], gender, stated, stated))
                        gender = stated
                out.append((sid, k, s, e, latin[s:e], t["lemma"], pos, t["gcase"], t["number"],
                            gender, t["person"], t["tense"], t["mood"],
                            "dep" if is_deponent(t) and t["voice"] == "pass" else t["voice"], t["vform"], t["degree"], ("-" + enc["lemma"]) if enc is not None else None,
                            int(line_start), notes.get(k), None))
                _FOR_LENGTHS[("reading", sid, k)] = {"infl": t["infl"], "form_key": form_key(t),
                                          "item": item_of(t, glossary[t["lemma"]][0]) if enc is None else None}
            rows.append((sid, p["id"], i, latin, english, out))
            words += len(aligned)
            offset += len(squeeze(latin)) + 1
        if len({r[0] for r in rows}) != len(rows):
            fail("%s: two sentences have the same number" % p["file"])
        for sid, pid, i, latin, english, out in rows:
            db.execute("insert into reading values (?,?,?,?,?)", (sid, pid, i, latin, english))
            db.executemany("insert into reading_token values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", out)
        author = AUTHORS.get(entry["author"], entry["author"])
        title = TITLES.get(entry["id"], entry["title"])
        if not p.get("pack"):
            fail("%s: no pack (the author it is listed under)" % p["file"])
        lines = passage_lines(a, units, allowed) if p.get("verse") == "yes" else []
        if lines:
            modules.add("hypotactic")
        db.execute("insert into passage values (?,?,?,?,?,?,?,?,?,?,?,?)",
                   (p["id"], n, unit_n[p["after"]], p["title"], "%s, %s %s" % (author, title, p["cite"]), p["intro"],
                    int(p.get("verse") == "yes"), "" if p["translation"] == "own" else p["translation"],
                    ",".join(sorted(modules)), p["edition"], p["pack"],
                    json.dumps(lines, ensure_ascii=False) if lines else None))
        for i, q in enumerate(p["questions"]):
            # the right answer first: the app shuffles; sentences counted from 0
            db.execute("insert into question values (?,?,?,?,?,?)",
                       (p["id"], i, q["text"], json.dumps(q["right"] + q["wrong"], ensure_ascii=False), q["why"],
                        json.dumps([k - 1 for k in q["about"]])))
        used_modules.update(modules)
        done.append({"id": p["id"], "rows": rows, "words": words, "lemmas": lemmas, "questions": len(p["questions"]),
                     "pack": p["pack"], "lines": len(lines), "scanned": sum("metre" in x for x in lines)})
    return done


#: what the vowel lengths are found by, and the tables of the app do not keep: for each word, by sentence and
#: place, the declension or conjugation its source gives it and the source's own name for the word (which
#: tells malum, an evil, from malum, an apple), and for a word of a passage its form and item
_FOR_LENGTHS = {}
#: the sources the vowel lengths rest on
LENGTH_MODULES = ("hypotactic", "lasla", "lewis-short")


def add_lengths(a, db, allowed, used_modules, notes):
    """Roadmap R9: write the vowel lengths of every word beside it (see lengths.py). They rest on the published
    scansion, on LASLA and on Lewis & Short: a profile without one of these has no lengths. Returns the count
    of what was found, for the report."""
    missing = [m for m in LENGTH_MODULES if m not in allowed]
    if missing:
        notes.append("not in the %s profile, left out: the vowel lengths (they need %s)" % (a.profile, ", ".join(missing)))
        return None
    import lengths as vowel_lengths
    lexicon = vowel_lengths.build_lexicon(a.sources_dir)
    if not lexicon.dictionary:
        fail("Lewis & Short is not in %s: run pipeline/fetch_sources.sh" % a.sources_dir)
    cells, course = vowel_lengths.course_of(db)
    lexicon.add_tables(cells)
    lexicon.add_words(vowel_lengths.words_of(db))
    finder = vowel_lengths.Finder(lexicon)
    # what the app shows of each verse text: a sentence whole, a passage line by line
    scanned = {i: [(text, [s for line in json.loads(verse) for s in line["syllables"]])]
               for i, text, verse in db.execute("select id, text, verse from sentence where verse is not null")}
    scanned.update((i, [(x["text"], x.get("syllables", [])) for x in json.loads(lines)])
                   for i, lines in db.execute("select id, lines from passage where lines is not null"))
    found = []
    for of, tokens, lines in course:
        for t in tokens:
            table = "sentence" if "sentence" in t else "reading"
            t.update(_FOR_LENGTHS.get((table, t[table], t["n"]), {}))
        # The app shows the scansion of a text in verse. A length that contradicts it is not known.
        found.append(vowel_lengths.annotate_checked(finder, tokens, lines, scanned[of] if lines else [], notes))
        for t, (code, _) in zip(tokens, found[-1]):
            if code is not None and len(code) != len(vowel_lengths.letters(t["form"])):
                fail("vowel lengths of %s: %s does not fit the word" % (t["form"], code))
            if "sentence" in t:
                db.execute("update token set lengths=? where sentence=? and n=?", (code, t["sentence"], t["n"]))
            else:
                db.execute("update reading_token set lengths=? where reading=? and n=?", (code, t["reading"], t["n"]))
    used_modules.update(LENGTH_MODULES)
    return dict(vowel_lengths.summary(found), code=vowel_lengths.code_version())


SCHEMA = """
create table meta (key text primary key, value text);
create table unit (n int primary key, id text, stage int, title text, summary text, refs text, lessons int);
create table card (unit int, n int, title text, body text, primary key (unit, n));
create table paradigm (id text primary key, unit int, n int, title text, caption text, cols text, rows text);
create table word (lemma text primary key, headword text, gloss text, unit int, pos text, proper int);  -- unit -1: only in the readings
create table sentence (id integer primary key, unit int, lesson int, text text, translation text, alternatives text,
    tiles text, citation text, module text, edition text, verse text);
create table token (sentence int, n int, start int, end int, form text, lemma text, pos text, gcase text, number text,
    gender text, person text, mood text, vform text, form_key text, enclitic text, role text, options text,
    tense text, voice text, degree text, item text, link text, link_to int, use text,
    lengths text,  -- the length of each vowel, a letter for each letter of the form (lengths.py); null: not known
    primary key (sentence, n));
create table passage (id text primary key, n int, unit int, title text, citation text, intro text, verse int,
    translator text, module text, edition text, pack text, lines text);  -- lines: a verse passage's lines, scanned
create table reading (id integer primary key, passage text, n int, text text, translation text);
create table reading_token (reading int, n int, start int, end int, form text, lemma text, pos text, gcase text,
    number text, gender text, person text, tense text, mood text, voice text, vform text, degree text, enclitic text,
    line_start int, note text, lengths text, primary key (reading, n));
create table question (passage text, n int, text text, options text, why text, sentences text, primary key (passage, n));
create table explain (key text primary key, unit int, text text, label text);  -- label: the name of a use, as an answer
create table credit (n int primary key, title text, licence text, credit text, url text);
"""


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("build_dir")
    ap.add_argument("sources_dir")
    ap.add_argument("--profile", default="free")
    ap.add_argument("--content", default=os.path.join(ROOT, "content"),
                    help="the folder that holds stage1/, stage2/, ... (each with its units, sentences.tsv, "
                         "glossary.tsv and explain.tsv)")
    ap.add_argument("--passages", default=os.path.join(ROOT, "content", "passages"))
    ap.add_argument("--out", default=os.path.join(ROOT, "app", "src", "main", "assets", "content.db"))
    ap.add_argument("--report", default=None)
    a = ap.parse_args()

    modules = load_modules()
    allowed = {k for k, m in modules.items() if a.profile == "free" or m["commercial"]}
    src = sqlite3.connect(os.path.join(a.build_dir, "content-%s.sqlite" % a.profile))
    src.row_factory = sqlite3.Row
    W = load_dictionary(a.sources_dir)
    stages = sorted(glob.glob(os.path.join(a.content, "stage[0-9]*")))
    if not stages:
        fail("no stage folders in " + a.content)
    glossary = read_glossary(*[os.path.join(d, "glossary.tsv") for d in stages], os.path.join(a.passages, "glossary.tsv"))
    read_corrections(os.path.join(a.content, "analysis.tsv"))
    units = [read_unit(p) for d in stages for p in sorted(glob.glob(os.path.join(d, "[0-9]*.md")))]
    unit_n = {u["id"]: i for i, u in enumerate(units)}
    course = json.load(open(os.path.join(HERE, "curriculum.json"), encoding="utf8"))["units"]
    if [u["id"] for u in units] != [u["id"] for u in course[:len(units)]]:
        fail("the unit files are not the first %d units of the curriculum, in order" % len(units))
    for tense, skill in TENSE_SKILL.items():
        TENSE_UNIT[tense] = next(i for i, u in enumerate(course) if skill in u["skills"])
    for tense, skill in SUBJUNCTIVE_SKILL.items():
        SUBJUNCTIVE_UNIT[tense] = next(i for i, u in enumerate(course) if skill in u["skills"])
    u_only = {}

    def prints_u(edition):
        """Does this edition print u where others print v (uidet)?"""
        if edition not in u_only:
            u_only[edition] = src.execute("select 1 from sentence where edition=? and text glob '*v*' limit 1",
                                          (edition,)).fetchone() is None
        return u_only[edition]
    catalog = {}
    for source in ("perseus-dl", "vulgate", "hopper"):
        for e in json.load(open(os.path.join(ROOT, "corpus", source, "catalog.json"), encoding="utf8")):
            catalog[source + "/" + e["id"]] = e
    problems, notes = [], []

    # paradigms
    p_problems, attested, total, missing = check_paradigms(units, W, grammar_words(a.sources_dir))
    problems += p_problems

    # sentences
    rows = [r for d in stages for r in read_tsv(os.path.join(d, "sentences.tsv"), "\t")]
    chosen, used_modules, dropped, forms_dropped = [], set(), 0, set()
    for row in rows:
        if len(row) not in (4, 5):
            fail("sentences.tsv: expected 4 or 5 fields: " + "\t".join(row))
        edition, cite, text, english = row[:4]
        # A fifth field keeps a sentence for a later unit than its forms need: a question
        # with num has nothing new in its endings, but belongs with the unit on questions.
        if len(row) == 5 and row[4] not in unit_n:
            fail("sentences.tsv: no unit %s: %s" % (row[4], text))
        held_for = unit_n[row[4]] if len(row) == 5 else 0
        r = src.execute("select * from sentence where edition=? and cite_from=? and text=? and grade='A'",
                        (edition, cite, text)).fetchall()
        if len(r) > 1:        # the same words analysed in two sources: the one with the syntax, if the profile has it
            r = sorted(r, key=lambda x: (x["module"] not in allowed, not x["has_syntax"], x["id"]))[:1]
        if len(r) != 1:
            dropped += 1
            notes.append("not in the %s profile, left out: %s %s %s" % (a.profile, edition, cite, text))
            continue
        r = r[0]
        if r["module"] not in allowed or edition.split("/")[0] not in allowed and edition.split("/")[0] != "hopper":
            dropped += 1
            continue
        if r["unit_grammar"] >= len(units):
            fail("sentence needs grammar beyond the units written: " + text)
        tokens = load_tokens(src, r["id"], glossary)
        shown = display(text)
        aligned = align(shown, tokens, glossary)
        if aligned is None:
            fail("cannot line up the words of: %s" % text)
        aligned = [(s, e, t, enc, shown[s:e]) for s, e, t, enc in aligned]
        for _, _, t, enc, w in aligned:
            for x in (t, enc):
                if x is not None and x["lemma"] not in glossary:
                    fail("no glossary entry for %s (in: %s)" % (x["lemma"], text))
        english = [x.strip() for x in english.split("||")]
        entry = catalog.get(edition)
        if entry is None:
            fail("edition not in the corpus catalogue: " + edition)
        author = AUTHORS.get(entry["author"], entry["author"])
        title = TITLES.get(entry["id"], entry["title"])
        used_modules.update((r["module"], edition.split("/")[0]))
        chosen.append({"row": r, "text": shown, "english": english, "aligned": aligned, "id": stable_id(edition, cite, text),
                       "citation": "%s, %s %s" % (author, title, shown_cite(cite)),
                       "unit": max(r["unit_grammar"], held_for)})
    if not chosen:
        fail("no sentences left in profile " + a.profile)

    # Stage 7 is verse: each of its sentences is one or two whole lines, with a scansion that passes every check
    verse_units = {i for i, u in enumerate(course[:len(units)]) if u["stage"] == VERSE_STAGE}
    if any(c["unit"] in verse_units for c in chosen):
        if "hypotactic" not in allowed:
            fail("Stage 7 needs the scansion module, which profile %s does not have" % a.profile)
        scansion, published, lengths = scansion_data(a)
        for c in chosen:
            if c["unit"] not in verse_units:
                continue
            lines = verse_lines(c["row"]["edition"], c["row"]["cite_from"], c["row"]["cite_to"])
            verse, why = (None, ["not whole lines of verse"]) if lines is None else \
                scansion.scan_text(c["text"], lines, published, lengths)
            if why:
                problems.append("scansion of %s: %s" % (c["text"], "; ".join(why)))
            c["verse"] = verse
        used_modules.add("hypotactic")

    proper = {"I"}
    for head, gloss in glossary.values():
        if head[:1].isupper():
            proper.update(w.strip("(),.;:") for w in gloss.split() if w[:1].isupper())
    for c in chosen:
        for e in c["english"]:
            proper.update(w.strip(".,;:!?'\"") for w in e.split()[1:] if w[:1].isupper())
    proper = {re.sub(r"'s$", "", w) for w in proper} | proper

    # Written beside the old database and moved over it only when every check has passed:
    # a failed export leaves the last good database in place.
    os.makedirs(os.path.dirname(a.out), exist_ok=True)
    unfinished = a.out + ".unfinished"
    if os.path.exists(unfinished):
        os.remove(unfinished)
    db = sqlite3.connect(unfinished)
    db.executescript(SCHEMA)

    # lessons: each unit's sentences, shortest first, dealt out so every lesson gets short and long ones
    per_unit = {}
    for c in chosen:
        per_unit.setdefault(c["unit"], []).append(c)
    lessons = {}
    for n, group in per_unit.items():
        group.sort(key=lambda c: (len(c["aligned"]), c["id"]))
        k = max(3, min(5, round(len(group) / 7)))
        lessons[n] = k
        for i, c in enumerate(group):
            c["lesson"] = i % k

    # what a case is doing in a sentence ("ablative of the agent"), marked by hand for some words: uses.tsv
    explained = {key: uid for d in stages for key, uid, _ in read_tsv(os.path.join(d, "explain.tsv"), "\t", 3)}
    uses = {}
    for d in stages:
        path = os.path.join(d, "uses.tsv")
        for text, word, use in (read_tsv(path, "\t", 3) if os.path.exists(path) else []):
            if "use." + use not in explained:
                problems.append("uses.tsv: no explanation for use.%s" % use)
            uses.setdefault(key_of(text), []).append((word, use, text))
    use_count = 0
    # links the rules or a source get wrong, taken back by hand: unlink.tsv (sentence, word, why)
    unlink = {}
    for d in stages:
        path = os.path.join(d, "unlink.tsv")
        for text, word, _ in (read_tsv(path, "\t", 3) if os.path.exists(path) else []):
            unlink.setdefault(key_of(text), []).append((word, text))
    unlinked = 0
    # wrong answers of the gap exercise that would be right as well, or are not Latin, taken out by hand:
    # nogap.tsv (sentence, word, the forms to take out or * for no gap at this word, why)
    nogap = {}
    for d in stages:
        path = os.path.join(d, "nogap.tsv")
        for text, word, forms, _ in (read_tsv(path, "\t", 4) if os.path.exists(path) else []):
            nogap.setdefault(key_of(text), []).append((word, forms, text))
    gaps_taken_out = 0

    word_unit, gaps = {}, 0
    links_by_rule = []
    by_key = {}
    if len({c["id"] for c in chosen}) != len(chosen):
        fail("two sentences have the same number")
    for c in sorted(chosen, key=lambda c: (c["unit"], c["lesson"], len(c["aligned"]), c["id"])):
        sid = c["id"]
        by_key[key_of(c["text"])] = c
        use_of = {}
        for word, use, text in uses.pop(key_of(c["text"]), []):
            word, _, nth = word.partition("#")
            places = [i for i, a in enumerate(c["aligned"]) if plain(a[4]) == plain(word)]
            if len(places) < int(nth or 1) or (len(places) > 1 and not nth):
                problems.append("uses.tsv: %s is not once in: %s (write word#2 for the second)" % (word, text))
                continue
            i = places[int(nth or 1) - 1]
            t = c["aligned"][i][2]
            # a case, "q" for a question, "subj" for a subjunctive, "cond" for the verb of an if-clause,
            # "gv" for a gerund or gerundive
            group = use.split(".")[0]
            if group not in CASES and group not in ("q", "subj", "cond", "gv") or group in CASES and t["gcase"] != group \
                    or group == "subj" and t["mood"] != "subj" or group == "cond" and t["vform"] != "fin" \
                    or group == "gv" and t["vform"] not in ("ger", "gdv"):
                problems.append("uses.tsv: %s is not %s in: %s" % (word, group, text))
            if unit_n[explained.get("use." + use, units[0]["id"])] > c["unit"]:
                problems.append("uses.tsv: use.%s is taught after the unit of: %s" % (use, text))
            use_of[i] = use
            use_count += 1
        no_link = set()
        for word, text in unlink.pop(key_of(c["text"]), []):
            word, _, nth = word.partition("#")
            places = [i for i, a in enumerate(c["aligned"]) if plain(a[4]) == plain(word)]
            if len(places) < int(nth or 1) or (len(places) > 1 and not nth):
                problems.append("unlink.tsv: %s is not once in: %s (write word#2 for the second)" % (word, text))
                continue
            no_link.add(places[int(nth or 1) - 1])
        not_offered = {}
        for word, forms, text in nogap.pop(key_of(c["text"]), []):
            word, _, nth = word.partition("#")
            places = [i for i, a in enumerate(c["aligned"]) if plain(a[4]) == plain(word)]
            if len(places) < int(nth or 1) or (len(places) > 1 and not nth):
                problems.append("nogap.tsv: %s is not once in: %s (write word#2 for the second)" % (word, text))
                continue
            not_offered[places[int(nth or 1) - 1]] = {plain(f.strip()) for f in forms.split(",")}
        db.execute("insert into sentence values (?,?,?,?,?,?,?,?,?,?,?)",
                   (sid, c["unit"], c["lesson"], c["text"], c["english"][0], json.dumps(c["english"][1:]),
                    json.dumps(tiles(c["english"][0], proper)), c["citation"], c["row"]["module"], c["row"]["edition"],
                    json.dumps(c["verse"]) if c.get("verse") else None))
        for i, (s, e, t, enc, w) in enumerate(c["aligned"]):
            head = glossary[t["lemma"]][0]
            options = gap_options(t, w, head, W, problems, prints_u(c["row"]["edition"]), forms_dropped,
                                  after_if(i, c["aligned"], c["text"])) if enc is None else []
            if i in not_offered:
                not_there = not_offered[i] - {"*"} - {plain(o[0]) for o in options}
                if not_there or not options:
                    problems.append("nogap.tsv: %s is not offered for %s in: %s" % (", ".join(sorted(not_there)) or "nothing", w, c["text"]))
                options = [] if "*" in not_offered[i] else [o for o in options if plain(o[0]) not in not_offered[i]]
                gaps_taken_out += 1
            gaps += bool(options)
            pos = shown_pos(t)
            link, link_to = find_link(i, c["aligned"], c["row"]["has_syntax"])
            why = role(i, c["aligned"], c["row"]["has_syntax"], None)
            if i in no_link:
                if not link and not why:
                    problems.append("unlink.tsv: nothing to take back for %s in: %s" % (w, c["text"]))
                link, link_to, why = None, None, ""
                unlinked += 1
            if use_of.get(i, "acc.object") != "acc.object" and (link == "obj" or "direct object" in why):
                link, link_to, why = None, None, ""           # an accusative of time or place is not an object
            if link and not c["row"]["has_syntax"]:
                links_by_rule.append("%s: %s %s %s" % (c["text"], w, link, c["aligned"][link_to][4]))
            db.execute("insert into token values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                       (sid, i, s, e, w, t["lemma"], pos, t["gcase"], t["number"],
                        t["gender"] if t["gender"] in ("m", "f", "n") else None, t["person"], t["mood"], t["vform"],
                        form_key(t), ("-" + enc["lemma"]) if enc is not None else None,
                        why, json.dumps(options) if options else None,
                        t["tense"], "dep" if is_deponent(t) and t["voice"] == "pass" else t["voice"], t["degree"], item_of(t, head) if enc is None else None, link, link_to,
                        use_of.get(i), None))
            _FOR_LENGTHS[("sentence", sid, i)] = {"infl": t["infl"], "word_id": t.get("word_id")}
            for x in (t, enc):
                if x is not None:
                    word_unit[x["lemma"]] = min(word_unit.get(x["lemma"], 99), c["unit"])

    for rest in uses.values():
        for word, use, text in rest:
            if a.profile == "free":
                problems.append("uses.tsv: not one of the chosen sentences: %s" % text)
    for rest in unlink.values():
        for word, text in rest:
            if a.profile == "free":
                problems.append("unlink.tsv: not one of the chosen sentences: %s" % text)
    for rest in nogap.values():
        for word, forms, text in rest:
            if a.profile == "free":
                problems.append("nogap.tsv: not one of the chosen sentences: %s" % text)
    readings = export_passages(a, src, db, glossary, catalog, unit_n, allowed, used_modules, problems, notes)
    for p in readings:
        for lemma in p["lemmas"]:
            word_unit.setdefault(lemma, -1)

    for lemma, n in word_unit.items():
        head, gloss = glossary[lemma]
        first = head.split(",")[0].split(" (")[0]
        pos = "verb" if re.match(r"^\w+, \w+(re|sse)\b", head) else "other"
        db.execute("insert into word values (?,?,?,?,?,?)", (lemma, head, gloss, n, pos, int(first[:1].isupper())))

    # units, cards, paradigms
    curriculum = {u["id"]: u for u in course}
    tables = {p["id"] for u in units for p in u["paradigms"]}
    for n, u in enumerate(units):
        if u["id"] not in curriculum:
            fail("unit %s is not in the curriculum" % u["id"])
        if n not in lessons:
            fail("unit %s has no sentences" % u["id"])
        db.execute("insert into unit values (?,?,?,?,?,?,?)",
                   (n, u["id"], curriculum[u["id"]]["stage"], u["title"], u["summary"], u["refs"], lessons[n]))
        for k, card in enumerate(u["cards"]):
            if a.profile != "free":      # an example goes when its sentence is not in the profile
                gone = [b for b in card["blocks"] if b["t"] == "ex" and key_of(b["la"]) not in by_key]
                for b in gone:
                    notes.append("not in the %s profile, left out: example in %s: %s" % (a.profile, u["id"], b["la"]))
                card["blocks"] = [b for b in card["blocks"] if b not in gone]
            for b in card["blocks"]:
                if b["t"] == "table" and b["id"] not in tables:
                    fail("%s: no such table %s" % (u["id"], b["id"]))
                if b["t"] == "ex":
                    c = by_key.get(key_of(b["la"]))
                    if c is None:
                        fail("%s: the example is not one of the chosen sentences: %s" % (u["id"], b["la"]))
                    if c["unit"] > n:
                        problems.append("%s: example uses later grammar: %s" % (u["id"], b["la"]))
                    b.update(la=c["text"], en=c["english"][0], cite=c["citation"], sentence=c["id"])
            db.execute("insert into card values (?,?,?,?)", (n, k, card["title"], json.dumps(card["blocks"], ensure_ascii=False)))
        for k, p in enumerate(u["paradigms"]):
            for r in p["rows"]:
                for col, cell in zip(p["cols"], r["cells"]):
                    cell["item"] = None if " " in cell["form"] else cell_item(p, r["label"], col)
            db.execute("insert into paradigm values (?,?,?,?,?,?,?)",
                       (p["id"], n, k, p["title"], p["caption"], json.dumps(p["cols"], ensure_ascii=False),
                        json.dumps(p["rows"], ensure_ascii=False)))

    length_count = add_lengths(a, db, allowed, used_modules, notes)

    for d in stages:
        for key, uid, text in read_tsv(os.path.join(d, "explain.tsv"), "\t", 3):
            label, _, text = text.rpartition(" :: ")       # "Agent :: With a or ab ...": a use has a name to choose
            db.execute("insert into explain values (?,?,?,?)", (key, unit_n[uid], text, label or None))

    n = 0
    for m in modules.values():
        if m["id"] in used_modules or m["id"] in ("whitaker", "allen-greenough"):
            if m["id"] not in allowed:
                fail("module %s is used but is not in profile %s" % (m["id"], a.profile))
            db.execute("insert into credit values (?,?,?,?,?)", (n, m["title"], m["licence"], m["credit"], m["url"]))
            n += 1

    for form, begins, _, used in CORRECTIONS:
        if not used:
            problems.append("analysis.tsv: no word %s in a sentence that begins '%s'" % (form, begins))
    if problems:
        for p in problems:
            print("PROBLEM", p, file=sys.stderr)
        db.close()
        os.remove(unfinished)
        fail("%d problems, nothing written" % len(problems))

    report = {
        "profile": a.profile, "units": len(units), "sentences": len(chosen), "left_out": dropped,
        "sentences_per_unit": {units[n]["id"]: len(g) for n, g in sorted(per_unit.items())},
        "lessons_per_unit": {units[n]["id"]: k for n, k in sorted(lessons.items())},
        "words": len(word_unit), "gap_words": gaps,
        "cards": sum(len(u["cards"]) for u in units), "paradigm_forms": total,
        "paradigm_forms_printed_in_grammar": attested, "paradigm_forms_not_found_in_grammar_text": missing,
        "passages": {p["id"]: {"sentences": len(p["rows"]), "words": p["words"], "questions": p["questions"],
                               "pack": p["pack"], "lines": p["lines"], "scanned": p["scanned"]} for p in readings},
        "modules": sorted(used_modules), "notes": notes, "gap_forms_left_out": sorted(forms_dropped),
        "links_by_rule": sorted(links_by_rule), "uses_marked": use_count, "links_taken_back": unlinked, "gap_words_corrected": gaps_taken_out,
        "vowel_lengths": length_count,
    }
    for k, v in (("version", VERSION), ("profile", a.profile), ("report", json.dumps(report, ensure_ascii=False))):
        db.execute("insert into meta values (?,?)", (k, str(v)))
    db.commit()
    db.execute("vacuum")
    db.close()
    os.replace(unfinished, a.out)
    if a.report:
        json.dump(report, open(a.report, "w", encoding="utf8"), ensure_ascii=False, indent=1)
    print(json.dumps(report, ensure_ascii=False, indent=1))
    print("wrote %s (%d KB)" % (a.out, os.path.getsize(a.out) // 1024))


if __name__ == "__main__":
    main()
