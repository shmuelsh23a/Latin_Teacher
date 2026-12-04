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

AUTHORS = {
    "Plautus, Titus Maccius": "Plautus", "Julius Caesar": "Caesar", "Catullus, C. Valerius": "Catullus",
    "Cicero, Marcus Tullius": "Cicero", "Propertius, Sextus": "Propertius",
    "P. Vergilius Maro (Virgil)": "Vergil", "Seneca, Lucius Annaeus": "Seneca",
    "Petronius Arbiter": "Petronius", "Pliny, the Younger": "Pliny the Younger",
    "Tacitus, Cornelius": "Tacitus", "Cato, Marcus Porcius": "Cato", "Biblia Sacra Vulgata": "Vulgate",
}
TITLES = {"phi1017.phi002.perseus-lat2": "Troades", "phi0959.phi002.perseus-lat2": "Heroides",
          "phi1017.phi015.perseus-lat2": "Epistulae Morales"}

CASES = {"nom": "nominative", "gen": "genitive", "dat": "dative", "acc": "accusative", "abl": "ablative", "voc": "vocative"}
CASE_UNIT = {"nom": 0, "acc": 2, "gen": 6, "dat": 7, "abl": 8, "voc": 9}
IMPERATIVE_UNIT, INFINITIVE_UNIT = 9, 10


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
    file gives a meaning for one part of speech only (hic/pron against the adverb hic)."""
    out = {}
    for path in paths:
        for key, head, gloss in read_tsv(path, "|", 3):
            lemma, _, poses = key.partition("/")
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


def load_tokens(src, sentence_id, glossary):
    """The annotated words of a bank sentence, each with the key of its glossary entry as lemma."""
    tokens = [dict(t) for t in src.execute("select * from token where sentence=? order by n", (sentence_id,))]
    for t in tokens:
        k = "%s/%s" % (t["lemma"], t["pos"])
        if k in glossary:
            t["lemma"] = SAME_WORD[k]
    return tokens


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
        out.append((start, end, main, enclitic))
        j += k
    return out if j == len(toks) else None


# ---------------------------------------------------------------- forms for fill-the-gap

D1 = {"nom.sg": "a", "gen.sg": "ae", "dat.sg": "ae", "acc.sg": "am", "abl.sg": "a", "voc.sg": "a",
      "nom.pl": "ae", "gen.pl": "arum", "dat.pl": "is", "acc.pl": "as", "abl.pl": "is", "voc.pl": "ae"}
D2M = {"nom.sg": "us", "gen.sg": "i", "dat.sg": "o", "acc.sg": "um", "abl.sg": "o", "voc.sg": "e",
       "nom.pl": "i", "gen.pl": "orum", "dat.pl": "is", "acc.pl": "os", "abl.pl": "is", "voc.pl": "i"}
D2N = {"nom.sg": "um", "gen.sg": "i", "dat.sg": "o", "acc.sg": "um", "abl.sg": "o", "voc.sg": "um",
       "nom.pl": "a", "gen.pl": "orum", "dat.pl": "is", "acc.pl": "a", "abl.pl": "is", "voc.pl": "a"}
C1 = {"1sg": "o", "2sg": "as", "3sg": "at", "1pl": "amus", "2pl": "atis", "3pl": "ant",
      "imp.sg": "a", "imp.pl": "ate", "inf": "are"}
C2 = {"1sg": "eo", "2sg": "es", "3sg": "et", "1pl": "emus", "2pl": "etis", "3pl": "ent",
      "imp.sg": "e", "imp.pl": "ete", "inf": "ere"}
SUM = {"1sg": "sum", "2sg": "es", "3sg": "est", "1pl": "sumus", "2pl": "estis", "3pl": "sunt", "inf": "esse"}
POSSUM = {"1sg": "possum", "2sg": "potes", "3sg": "potest", "1pl": "possumus", "2pl": "potestis",
          "3pl": "possunt", "inf": "posse"}


def form_key(t):
    """The label of the form a token has: 'acc.pl', '3sg', 'imp.sg', 'inf'; None if it is not one the course drills."""
    if t["pos"] in ("noun", "propn", "adj", "det"):
        if t["gcase"] in CASES and t["number"] in ("sg", "pl"):
            return "%s.%s" % (t["gcase"], t["number"])
        return None
    if t["pos"] == "verb":
        if t["vform"] == "inf" and t["tense"] == "pres" and t["voice"] != "pass":
            return "inf"
        if t["vform"] == "fin" and t["tense"] == "pres" and t["voice"] != "pass" and t["number"] in ("sg", "pl"):
            if t["mood"] == "imp" and t["person"] == "2":
                return "imp." + t["number"]
            if t["mood"] == "ind" and t["person"] in ("1", "2", "3"):
                return t["person"] + t["number"]
    return None


def item_of(t):
    """What the learner is practising when asked for this form: 'd1.acc.pl', 'c2.3sg', 'sum.inf'.
    None for forms outside the classes taught so far."""
    key = form_key(t)
    if key is None:
        return None
    if t["lemma"] in ("sum", "possum"):
        return "%s.%s" % (t["lemma"], key)
    if t["infl"] in ("d1", "d2", "c1", "c2"):
        return "%s.%s" % (t["infl"], key)
    return None


def key_unit(key, lemma=None):
    """The unit from which a learner knows this form."""
    if key == "inf":
        return INFINITIVE_UNIT
    if key.startswith("imp."):
        return IMPERATIVE_UNIT
    if "." in key:
        return CASE_UNIT[key.split(".")[0]]
    return INFINITIVE_UNIT if lemma == "possum" else 0 if lemma == "sum" else 1


def recase(form, like):
    return form[:1].upper() + form[1:] if like[:1].isupper() else form


def other_forms(t, printed, head):
    """Every drilled form of the word, spelled the way the edition spells this one: {key: form}.
    Empty when the word is not regular enough to be sure."""
    key, lemma, infl = form_key(t), t["lemma"], t["infl"] or ""
    if key is None:
        return {}
    low = printed.lower()
    if t["pos"] == "verb":
        if lemma in ("sum", "possum"):
            table = SUM if lemma == "sum" else POSSUM
            if plain(printed) != table.get(key):
                return {}
            return {k: recase(f, printed) for k, f in table.items()}
        if not re.match(r"^\w+o, \w+re\b", head):          # licet, oportet: one form only
            return {}
        table = C1 if infl == "c1" else C2 if infl == "c2" else None
        if table is None or key not in table or not low.endswith(table[key]):
            return {}
        stem = printed[:len(printed) - len(table[key])]
        return {k: stem + e for k, e in table.items()}
    if "," not in head:                                       # parum, satis: no other forms
        return {}
    plural_only = " pl." in head
    words = [w.strip(",") for w in head.split()]
    nominative = words[0]
    if t["pos"] in ("adj", "det"):
        gender = t["gender"]
        if gender not in ("m", "f", "n") or infl not in ("d1", "d2") or not nominative.endswith(("us", "er")):
            return {}
        table = {"m": D2M, "f": D1, "n": D2N}[gender]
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
    ending = table[key]
    special_nom = oblique is not None and table is D2M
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


def gap_options(t, printed, head, W, problems):
    """The wrong answers offered when this word is the gap: [[form, key, unit], ...]."""
    key = form_key(t)
    forms = other_forms(t, printed, head)
    if not forms or plain(forms.get(key, "")) != plain(printed):
        return []
    pair = {"2sg": "2pl", "2pl": "2sg", "imp.sg": "imp.pl", "imp.pl": "imp.sg"}
    found = {}
    for k, f in forms.items():
        if plain(f) == plain(printed) or k == pair.get(key):      # English "you" cannot tell one person from several
            continue
        if not head[:1].isupper() and not W.analyse(f):           # names are not in the dictionary
            problems.append("gap form not in dictionary: %s (%s of %s)" % (f, k, t["lemma"]))
            continue
        unit = key_unit(k, t["lemma"])
        if plain(f) not in found or unit < found[plain(f)][2]:    # portae: known from the unit of its earliest meaning
            found[plain(f)] = [f, k, unit]
    return list(found.values())


# ---------------------------------------------------------------- why a word has its form

def role(i, aligned, has_syntax, tokens):
    """A phrase saying what the word is doing, where that is certain; else ''."""
    t = aligned[i][2]
    text = lambda a: a[4][:len(a[4]) - len(a[3]["lemma"])] if a[3] is not None else a[4]     # without -que
    if t["pos"] in ("noun", "propn", "adj", "det") and t["gcase"] in ("acc", "abl"):
        for back in (1, 2):
            if i - back >= 0:
                p = aligned[i - back][2]
                if p["pos"] == "adp":
                    return "it follows the preposition *%s*" % text(aligned[i - back])
                if p["pos"] in ("noun", "propn", "verb"):
                    break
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


# ---------------------------------------------------------------- paradigms

ENDINGS = set("""a ae am ā ārum īs ās us ī ō um e ōrum ōs mus tis s t nt re te sum sumus es estis est sunt""".split())
LABELS = [("nominative", ("case", "nom")), ("genitive", ("case", "gen")), ("dative", ("case", "dat")),
          ("accusative", ("case", "acc")), ("ablative", ("case", "abl")), ("vocative", ("case", "voc")),
          ("singular", ("number", "sg")), ("plural", ("number", "pl")),
          ("masculine", ("gender", "m")), ("feminine", ("gender", "f")), ("neuter", ("gender", "n")),
          ("1st person", ("person", "1")), ("2nd person", ("person", "2")), ("3rd person", ("person", "3")),
          ("infinitive", ("vform", "inf")), ("to one person", ("number", "sg")), ("to several", ("number", "pl"))]


def expected(table, row, col):
    """What a cell must be, read from the table's caption and the row and column labels."""
    want = {}
    for source in (table["caption"], row, col):      # later labels are more specific
        low = source.lower()
        for word, (k, v) in LABELS:
            if word in low:
                want[k] = v
    if "imperative" in table["title"].lower():
        want.update(mood="imp", person="2")
    if want.get("vform") == "inf":
        want = {"vform": "inf"}
    elif "person" in want and "mood" not in want:
        want["mood"] = "ind"
    return want


TABLE_CLASS = {"decl1": "d1", "decl2": "d2", "conj1": "c1", "conj2": "c2", "sum": "sum", "possum": "possum"}
ROW_CLASS = [("first declension", "d1"), ("second declension", "d2"), ("first conjugation", "c1"),
             ("second conjugation", "c2"), ("amo,", "c1"), ("habeo,", "c2"), ("sum", "sum"), ("possum", "possum")]


def cell_item(table, row, col):
    """The same label as item_of gives a word in a sentence, for a cell of a table."""
    want = expected(table, row, col)
    cls = TABLE_CLASS.get(table["id"].split(".")[0])
    if table["id"].startswith("adj."):
        cls = {"m": "d2", "f": "d1", "n": "d2"}.get(want.get("gender"))
    if cls is None:
        cls = next((c for label, c in ROW_CLASS if row.lower().startswith(label)), None)
    if cls is None:
        return None
    if want.get("vform") == "inf":
        key = "inf"
    elif want.get("mood") == "imp" and "number" in want:
        key = "imp." + want["number"]
    elif "person" in want and "number" in want:
        key = want["person"] + want["number"]
    elif "case" in want and "number" in want:
        key = "%s.%s" % (want["case"], want["number"])
    else:
        return None
    return "%s.%s" % (cls, key)


def check_paradigms(units, W, ag_words):
    problems, attested, total, missing = [], 0, 0, []
    for u in units:
        for p in u["paradigms"]:
            for r in p["rows"]:
                for col, cell in zip(p["cols"], r["cells"]):
                    form = cell["form"]
                    if form.startswith("-"):              # a table of bare endings
                        if form[1:] not in ENDINGS:
                            problems.append("%s: unknown ending %s" % (p["id"], form))
                        continue
                    stem, _, ending = form.rpartition("·")
                    if ending and stem and ending not in ENDINGS:
                        problems.append("%s: %s has an ending not in the list (%s)" % (p["id"], form, ending))
                    word = form.replace("·", "")
                    want = expected(p, r["label"], col)
                    readings = W.analyse(strip_macrons(word))
                    ok = any(all(getattr(x, k, None) == v for k, v in want.items()) for x in readings)
                    if not ok:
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
        w = w.strip(".,;:!?\"")
        if not w:
            continue
        if i == 0 and w != "I" and w not in proper:
            w = w[:1].lower() + w[1:]
        out.append(w)
    return out


# ---------------------------------------------------------------- main

# ---------------------------------------------------------------- reading passages

def read_passage(path):
    """A passage file: '# Title', 'key: value' lines, then '## Text' (Latin<TAB>English per sentence)
    and '## Notes' ('3.form: note' for a word of the third sentence; '3.form#2: note' for the
    second time that word occurs in it)."""
    p = {"rows": [], "notes": [], "file": os.path.basename(path)}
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
    for k in ("title", "id", "edition", "from", "to", "cite", "after", "translation", "intro"):
        if not p.get(k):
            fail("%s: no %s" % (p["file"], k))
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


def export_passages(a, src, db, glossary, catalog, unit_n, allowed, used_modules, problems, left_out):
    """Continuous passages for the reader. Every sentence must be in the bank with a hand-made
    analysis, and together they must be exactly what the edition prints between the two
    citations: nothing skipped, nothing reordered."""
    done = []
    for n, path in enumerate(sorted(glob.glob(os.path.join(a.passages, "*.md")))):
        p = read_passage(path)
        source = p["edition"].split("/")[0]
        entry = catalog.get(p["edition"])
        if entry is None:
            fail("%s: edition not in the corpus catalogue" % p["file"])
        # A passage needs every one of its sentences. In a profile without the module that
        # analysed one of them, the whole passage is left out, as single sentences are.
        found = [src.execute("select * from sentence where edition=? and text=? and grade='A' and excerpt_of is null",
                             (p["edition"], latin)).fetchall() for latin, _ in p["rows"]]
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
                pos = {"propn": "noun", "det": "adj"}.get(t["pos"], t["pos"])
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
                            t["voice"], t["vform"], t["degree"], ("-" + enc["lemma"]) if enc is not None else None,
                            int(line_start), notes.get(k)))
            rows.append((sid, p["id"], i, latin, english, out))
            words += len(aligned)
            offset += len(squeeze(latin)) + 1
        if len({r[0] for r in rows}) != len(rows):
            fail("%s: two sentences have the same number" % p["file"])
        for sid, pid, i, latin, english, out in rows:
            db.execute("insert into reading values (?,?,?,?,?)", (sid, pid, i, latin, english))
            db.executemany("insert into reading_token values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", out)
        author = AUTHORS.get(entry["author"], entry["author"])
        title = TITLES.get(entry["id"], entry["title"])
        db.execute("insert into passage values (?,?,?,?,?,?,?,?,?,?)",
                   (p["id"], n, unit_n[p["after"]], p["title"], "%s, %s %s" % (author, title, p["cite"]), p["intro"],
                    int(p.get("verse") == "yes"), "" if p["translation"] == "own" else p["translation"],
                    ",".join(sorted(modules)), p["edition"]))
        used_modules.update(modules)
        done.append({"id": p["id"], "rows": rows, "words": words, "lemmas": lemmas})
    return done


SCHEMA = """
create table meta (key text primary key, value text);
create table unit (n int primary key, id text, stage int, title text, summary text, refs text, lessons int);
create table card (unit int, n int, title text, body text, primary key (unit, n));
create table paradigm (id text primary key, unit int, n int, title text, caption text, cols text, rows text);
create table word (lemma text primary key, headword text, gloss text, unit int, pos text, proper int);  -- unit -1: only in the readings
create table sentence (id integer primary key, unit int, lesson int, text text, translation text, alternatives text,
    tiles text, citation text, module text, edition text);
create table token (sentence int, n int, start int, end int, form text, lemma text, pos text, gcase text, number text,
    gender text, person text, mood text, vform text, form_key text, enclitic text, role text, options text,
    tense text, voice text, degree text, item text, primary key (sentence, n));
create table passage (id text primary key, n int, unit int, title text, citation text, intro text, verse int,
    translator text, module text, edition text);
create table reading (id integer primary key, passage text, n int, text text, translation text);
create table reading_token (reading int, n int, start int, end int, form text, lemma text, pos text, gcase text,
    number text, gender text, person text, tense text, mood text, voice text, vform text, degree text, enclitic text,
    line_start int, note text, primary key (reading, n));
create table explain (key text primary key, unit int, text text);
create table credit (n int primary key, title text, licence text, credit text, url text);
"""


def main():
    ap = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    ap.add_argument("build_dir")
    ap.add_argument("sources_dir")
    ap.add_argument("--profile", default="free")
    ap.add_argument("--content", default=os.path.join(ROOT, "content", "stage1"))
    ap.add_argument("--passages", default=os.path.join(ROOT, "content", "passages"))
    ap.add_argument("--out", default=os.path.join(ROOT, "app", "src", "main", "assets", "content.db"))
    ap.add_argument("--report", default=None)
    a = ap.parse_args()

    modules = load_modules()
    allowed = {k for k, m in modules.items() if a.profile == "free" or m["commercial"]}
    src = sqlite3.connect(os.path.join(a.build_dir, "content-%s.sqlite" % a.profile))
    src.row_factory = sqlite3.Row
    W = load_dictionary(a.sources_dir)
    glossary = read_glossary(os.path.join(a.content, "glossary.tsv"), os.path.join(a.passages, "glossary.tsv"))
    units = [read_unit(p) for p in sorted(glob.glob(os.path.join(a.content, "[0-9]*.md")))]
    unit_n = {u["id"]: i for i, u in enumerate(units)}
    catalog = {}
    for source in ("perseus-dl", "vulgate", "hopper"):
        for e in json.load(open(os.path.join(ROOT, "corpus", source, "catalog.json"), encoding="utf8")):
            catalog[source + "/" + e["id"]] = e
    problems, notes = [], []

    # paradigms
    p_problems, attested, total, missing = check_paradigms(units, W, grammar_words(a.sources_dir))
    problems += p_problems

    # sentences
    rows = read_tsv(os.path.join(a.content, "sentences.tsv"), "\t", 4)
    chosen, used_modules, dropped = [], set(), 0
    for edition, cite, text, english in rows:
        r = src.execute("select * from sentence where edition=? and cite_from=? and text=? and grade='A'",
                        (edition, cite, text)).fetchall()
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
                       "citation": "%s, %s %s" % (author, title, cite), "unit": r["unit_grammar"]})
    if not chosen:
        fail("no sentences left in profile " + a.profile)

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

    word_unit, gaps = {}, 0
    by_key = {}
    if len({c["id"] for c in chosen}) != len(chosen):
        fail("two sentences have the same number")
    for c in sorted(chosen, key=lambda c: (c["unit"], c["lesson"], len(c["aligned"]), c["id"])):
        sid = c["id"]
        by_key[key_of(c["text"])] = c
        db.execute("insert into sentence values (?,?,?,?,?,?,?,?,?,?)",
                   (sid, c["unit"], c["lesson"], c["text"], c["english"][0], json.dumps(c["english"][1:]),
                    json.dumps(tiles(c["english"][0], proper)), c["citation"], c["row"]["module"], c["row"]["edition"]))
        for i, (s, e, t, enc, w) in enumerate(c["aligned"]):
            head = glossary[t["lemma"]][0]
            options = gap_options(t, w, head, W, problems) if enc is None else []
            gaps += bool(options)
            pos = {"propn": "noun", "det": "adj"}.get(t["pos"], t["pos"])
            db.execute("insert into token values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)",
                       (sid, i, s, e, w, t["lemma"], pos, t["gcase"], t["number"],
                        t["gender"] if t["gender"] in ("m", "f", "n") else None, t["person"], t["mood"], t["vform"],
                        form_key(t), ("-" + enc["lemma"]) if enc is not None else None,
                        role(i, c["aligned"], c["row"]["has_syntax"], None), json.dumps(options) if options else None,
                        t["tense"], t["voice"], t["degree"], item_of(t) if enc is None else None))
            for x in (t, enc):
                if x is not None:
                    word_unit[x["lemma"]] = min(word_unit.get(x["lemma"], 99), c["unit"])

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
    curriculum = {u["id"]: u for u in json.load(open(os.path.join(HERE, "curriculum.json"), encoding="utf8"))["units"]}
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
                    cell["item"] = cell_item(p, r["label"], col)
            db.execute("insert into paradigm values (?,?,?,?,?,?,?)",
                       (p["id"], n, k, p["title"], p["caption"], json.dumps(p["cols"], ensure_ascii=False),
                        json.dumps(p["rows"], ensure_ascii=False)))

    for key, uid, text in read_tsv(os.path.join(a.content, "explain.tsv"), "\t", 3):
        db.execute("insert into explain values (?,?,?)", (key, unit_n[uid], text))

    n = 0
    for m in modules.values():
        if m["id"] in used_modules or m["id"] in ("whitaker", "allen-greenough"):
            if m["id"] not in allowed:
                fail("module %s is used but is not in profile %s" % (m["id"], a.profile))
            db.execute("insert into credit values (?,?,?,?,?)", (n, m["title"], m["licence"], m["credit"], m["url"]))
            n += 1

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
        "passages": {p["id"]: {"sentences": len(p["rows"]), "words": p["words"]} for p in readings},
        "modules": sorted(used_modules), "notes": notes,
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
