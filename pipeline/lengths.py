"""Vowel lengths for the words of the course (roadmap R9, step 1).

The sentences are printed without marks of length. This module gives each word its
lengths as an annotation beside the text: one letter of code for each letter of the
word. The word itself is never changed.

    L  a long vowel            S  a short vowel
    l  long, though the poets also use it short in this form (nemo)
    s  short, though the poets also use it long in this form (mihi)
    D  a letter of a diphthong
    -  a consonant, or i and u where they are consonants (iam, uir, qui)

Where a word's lengths are not known the annotation is missing: nothing is guessed.
A vowel before two consonants is coded long only where a source marks it long (rex,
infelix); elsewhere it is coded short, which says no more than that it is not known
to be long: the syllable is long either way, and the stress falls the same.

Where the lengths come from (route "a": sources whose licences the course already
ships under):

  * the scansion of Latin verse published at hypotactic.com (CC BY-SA 4.0): 1.2 million
    words of verse, each printed with a macron on every vowel long by nature;
  * the same lines in the LASLA corpus (CC BY-NC-SA 4.0), where each word has its
    dictionary form and its morphology, verified by hand. Laid over one another, the two
    say that *puella* is short as a nominative and long as an ablative;
  * the course's own tables of forms, which follow Allen & Greenough: the forms of
    *hic*, *is*, *sum* and their like, and the endings of each declension and conjugation;
  * the headwords of Lewis & Short's dictionary as Perseus publishes it (CC BY-SA 4.0),
    for the stem of a word the poets do not use.

A word of the course is looked up by its letters, dictionary form and morphology. Where the
poets never use that form, its lengths are put together from witnesses that must agree
(see `Finder.compose`): other forms of the same word for the stem, and other words with
the same ending and the same morphology for the ending.

A second route ("b", the word list of the Latin Macronizer, GPL 3.0) is read only to be
measured against the first: `python3 pipeline/lengths.py SOURCES` prints the measure.
Nothing of it reaches the course.
"""
import collections
import json
import os
import re
import sys
import unicodedata
import zipfile

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

VOWELS = set("aeiouy")
DIPHTHONGS = ("ae", "au", "oe", "eu", "ei", "ui")
#: features of a syllable in the published scansion that say nothing about the word itself
PLAIN_FEATURES = {"", "dihaeresis", "caesura"}
ENCLITICS = {"que": "--S", "ne": "-S", "ue": "-S", "cum": "-S-"}
#: the texts of LASLA that are verse, by the beginning of the file's name
VERSE = ("Catullus_", "Horatius_", "Juvenalis_", "Lucretius_", "Ovidius_", "Persius_", "Plautus_", "Propertius_",
         "Tibullus_", "Vergilius_", "Seneca_Agamemnon", "Seneca_Hercules", "Seneca_Medea", "Seneca_Oedipus",
         "Seneca_Phaedra", "Seneca_Phoenissae", "Seneca_Thyestes", "Seneca_Troades")
LEWIS_SHORT = os.path.join("lewis-short", "repo", "CTS_XML_TEI", "perseus", "pdllex", "lat", "ls",
                           "lat.ls.perseus-eng2.xml")
MACRONIZER = os.path.join("macronizer", "repo", "latin_macronizer", "macrons.txt")


def letters(s):
    """The letters of a word as every source can be compared: lower case, no marks, i for j, u for v."""
    s = unicodedata.normalize("NFD", s.lower()).replace("æ", "ae").replace("œ", "oe")
    return re.sub(r"[^a-z]", "", s.replace("j", "i").replace("v", "u"))


MACRON, BREVE = "̄", "̆"


def _marks(text):
    """[[letter, mark]] of a printed word: mark is 'L' under a macron, 'S' under a breve, 'C' under both
    (which Lewis & Short prints as a macron with ^ after the letter), or ''. None where a letter is not
    Latin."""
    out = []
    for c in unicodedata.normalize("NFD", text.lower().replace("æ", "ae").replace("œ", "oe")):
        if c in (MACRON, BREVE, "^"):
            if out:
                mark = "L" if c == MACRON else "S"
                out[-1][1] = mark if out[-1][1] in ("", mark) and c != "^" else "C"
        elif unicodedata.combining(c):
            continue
        elif "a" <= c <= "z":
            out.append([c, ""])
        elif c.isalpha():
            return None
    return out


def _consonant_u(chars, i):
    """qui, lingua, suauis: u is part of the consonant before it."""
    if chars[i] != "u" or i == 0 or i + 1 >= len(chars) or chars[i + 1] not in VOWELS:
        return False
    if chars[i - 1] == "q":
        return True
    if chars[i - 1] == "g":
        return i >= 2 and chars[i - 2] == "n"
    return chars[i - 1] == "s" and "".join(chars[i - 1:i + 3]) in ("suad", "suas", "suau", "suav", "sues", "suet")


def _closed(chars, i):
    """Is the vowel at i followed by two consonants, so that its syllable is long whatever the vowel is?
    A stop with l or r does not count (patris), nor does h (ch, ph, th)."""
    after = [c for c in chars[i + 1:i + 5] if c and c != "h"][:3]
    if after[:1] in (["x"], ["z"]):
        return True
    if len(after) < 2 or after[0] in VOWELS or after[1] in VOWELS:
        return False
    return not (after[0] in "pbtdcgf" and after[1] in "lr")


def code_of_marked(word, dictionary=False, whole=True):
    """(letters, code) of a word printed with its marks, as the course's tables and a dictionary print one.

    A table marks every long vowel, so that a vowel without a mark is short; it prints i for the consonant
    too, which is taken as one where it begins a whole word before a vowel or stands between two vowels
    (iam, eius); not in an ending by itself (`whole` unset). Without a mark, ae, au and oe are diphthongs.

    A dictionary (`dictionary`) prints j for that consonant, and leaves many vowels without a mark. Such a
    vowel is '?', not known, but for three cases: before ns and nf it is long (Allen & Greenough, section
    10.d); before two other consonants it is 'c', which says only that the dictionary does not call it long
    (see the head of this file); and eu, ei and ui without a mark are diphthongs, since the dictionary marks
    the two vowels where they are two (meus). A vowel it prints with both marks is 's' before a stop with l
    or r, where the vowel is short and the syllable either (agrarius), and 'l' elsewhere (Maria)."""
    marks = _marks(word)
    if not marks:
        return None
    chars = [c for c, _ in marks]
    code = []
    for i, (c, mark) in enumerate(marks):
        after = chars[i + 1] if i + 1 < len(chars) else ""
        if c not in VOWELS:
            code.append("-")
        elif mark == "C":
            code.append("s" if after and after in "pbtdcgf" and "".join(chars[i + 2:i + 3]) in ("l", "r") else "l")
        elif mark:
            code.append(mark)
        elif _consonant_u(chars, i):
            code.append("-")
        elif c == "i" and whole and not dictionary and after in VOWELS and after not in ("", "i") \
                and (i == 0 or (chars[i - 1] in VOWELS and code[-1] != "-")):
            code.append("-")
        else:
            code.append("?")
    for i in range(len(chars) - 1):
        if code[i] == code[i + 1] == "?" and chars[i] + chars[i + 1] in (DIPHTHONGS if dictionary else DIPHTHONGS[:3]):
            code[i] = code[i + 1] = "D"
    for i, c in enumerate(code):
        if c != "?":
            continue
        if not dictionary:
            code[i] = "S"
        elif "".join(chars[i + 1:i + 3]) in ("ns", "nf"):
            code[i] = "L"
        elif _closed(chars, i):
            code[i] = "c"
    return "".join(chars).replace("j", "i").replace("v", "u"), "".join(code)


# ---------------------------------------------------------------- the published scansion

def _syllable(text):
    """(letters, code) of one syllable as published, or None where it cannot be read."""
    marks = _marks(text)
    if marks is None:
        return None
    if not marks:
        return "", ""
    chars = [c for c, _ in marks]
    vowel = [c in VOWELS for c in chars]
    for i, c in enumerate(chars):                       # here the syllable shows it: su-a beside sua-uis
        if c == "u" and 0 < i < len(chars) - 1 and chars[i - 1] in "qgs" and chars[i + 1] in VOWELS:
            vowel[i] = False
    runs, i = [], 0
    while i < len(chars):
        if vowel[i]:
            j = i
            while j + 1 < len(chars) and vowel[j + 1]:
                j += 1
            runs.append((i, j))
            i = j + 1
        else:
            i += 1
    if len(runs) != 1:
        return None
    a, b = runs[0]
    code = ["-"] * len(chars)
    if a == b:
        code[a] = "L" if marks[a][1] == "L" else "S"
    elif b == a + 1 and not marks[a][1] and not marks[b][1] and chars[a] + chars[b] in DIPHTHONGS:
        code[a] = code[b] = "D"
    else:
        return None
    return "".join(chars).replace("j", "i").replace("v", "u"), "".join(code)


def verse_word(word):
    """(letters, code, state) of a word of the published scansion; state is 'ok', 'elided' or 'licence':
    a licence the scansion marks, or a syllable it scans short and prints with a long vowel, which is a
    slip of one or the other."""
    key, code, state = "", "", "ok"
    for s in word["syllables"]:
        got = _syllable(s["text"])
        if got is None:
            return None
        key += got[0]
        code += got[1]
        if s["length"] == "elided" and state == "ok":
            state = "elided"
        if s["length"] not in ("long", "short", "elided") or \
                any(f.strip() not in PLAIN_FEATURES for f in s["features"].split(",")) or \
                (s["length"] == "short" and ("L" in got[1] or "D" in got[1])):
            state = "licence"                           # marked, or a long vowel printed in a short syllable
    if not key or letters(word["text"]) != key:
        return None
    return key, code, state


def _lines(x, out):
    if isinstance(x, dict):
        if "segments" in x and "metre" in x:
            out.append(x)
            return
        for k, v in x.items():
            if k not in ("licence", "scansion credit"):
                _lines(v, out)
    elif isinstance(x, list):
        for v in x:
            _lines(v, out)


def read_verse(sources):
    """Every file of the published scansion as its lines, each a list of words: (letters, code, state), or None
    for a word that cannot be read."""
    with zipfile.ZipFile(os.path.join(sources, "hypotactic", "data.zip")) as z:
        for name in sorted(z.namelist()):
            if not name.endswith(".json"):
                continue
            lines = []
            _lines(json.loads(z.read(name)), lines)
            yield name, [[verse_word(w) for seg in line["segments"] for w in seg["words"] if w["syllables"]]
                         for line in lines]


# ---------------------------------------------------------------- the dictionary

def read_dictionary(sources):
    """{letters of a headword: {code}} from Lewis & Short; empty where the dictionary has not been fetched.
    A vowel the dictionary leaves bare is '?'. Two entries spelled alike with different lengths (populus, a
    people; populus, a poplar) give two codes, and such a headword is no witness."""
    path = os.path.join(sources, LEWIS_SHORT)
    out = collections.defaultdict(set)
    if not os.path.exists(path):
        return out
    entry = re.compile(r'<entryFree[^>]*\bkey="([^"]+)"[^>]*>\s*<orth[^>]*>([^<]+)</orth>')
    with open(path, encoding="utf-8") as f:
        for m in entry.finditer(f.read()):
            got = code_of_marked(m.group(2).replace("-", ""), dictionary=True)
            if got and got[0] == letters(re.sub(r"\d+$", "", m.group(1))):
                out[got[0]].add(got[1])
    return out


# ---------------------------------------------------------------- morphology

def _get(t, k):
    if isinstance(t, dict):
        return t.get("gcase" if k == "case" and "gcase" in t else k)
    return getattr(t, k, None)


def stem_system(t):
    """Forms of one verb that are built on one stem: 'present', 'perfect' or 'supine'; None for other words."""
    if _get(t, "pos") != "verb":
        return None
    vform, tense, voice = _get(t, "vform"), _get(t, "tense"), _get(t, "voice")
    if vform in ("gdv", "ger"):
        return "present"
    if vform == "sup":
        return "supine"
    if vform == "part":
        return "present" if tense == "pres" else "supine"
    if tense in ("perf", "plup", "futp"):
        return "supine" if voice == "pass" and vform != "fin" else "perfect"
    if vform == "inf" and tense == "fut":
        return "supine"
    return "present"


def tag_of(t):
    """What of a word's morphology bears on its lengths, in the form every key below uses:
    (kind, case, number, person, tense, mood, stem, verb form, degree).
    t has the fields of latin.model.Token, or is a row of the app's table `token`. The voice is left out (the
    sources differ on it for sum and for deponents, and no two forms differ in it alone), and so are the
    person of a pronoun and the gender, which is asked for apart."""
    pos = _get(t, "pos")
    if pos == "verb":
        return ("verb", _get(t, "case"), _get(t, "number"), _get(t, "person"), _get(t, "tense"), _get(t, "mood"),
                stem_system(t), _get(t, "vform"), _get(t, "degree"))
    if pos in ("noun", "propn", "adj", "pron", "det", "num"):
        number = None if bare_lemma(_get(t, "lemma")) in ("se", "sui") else _get(t, "number")     # se is both
        return ("nominal", _get(t, "case"), number, None, None, None, None, None, _get(t, "degree"))
    return ("other",) + (None,) * 8


def bare_lemma(lemma):
    return (lemma or "").split("/")[0].split("+")[0]


def unnumbered(lemma):
    """A dictionary form without the figure the course's word list puts on a second entry (edo2): the
    sources file both entries under the letters alone."""
    return lemma.rstrip("0123456789")


# ---------------------------------------------------------------- the word list

class Lexicon:
    """What the sources show: for each key the codes seen and how often."""

    def __init__(self):
        self.exact = collections.defaultdict(collections.Counter)      # (letters, lemma, part of speech, tag, gender)
        self.tagged = collections.defaultdict(collections.Counter)     # (letters, lemma, tag)
        self.shape = collections.defaultdict(collections.Counter)      # (letters, tag)
        self.plain = collections.defaultdict(collections.Counter)      # letters, every poem, tagged or not
        self.by_lemma = collections.defaultdict(set)                   # lemma -> {(letters, tag, class)}
        self.by_tag = collections.defaultdict(set)                     # tag -> {(letters, class, Greek)}
        self.classes = collections.defaultdict(collections.Counter)    # (lemma, kind) -> inflection classes
        self.lines = {}                                                # letters of a line -> its words
        self.held = {}                                                 # the same for the lines left out
        self.dictionary = {}                                           # letters of a headword -> {code}
        self.tables = collections.defaultdict(list)                    # item -> the forms in the course's tables
        self.split = {}                                                # dictionary form -> the vowel two words differ in
        self.ids = collections.defaultdict(lambda: collections.defaultdict(collections.Counter))
        #          (letters, dictionary form, tag) -> the source's name for the word -> codes
        self.families = collections.defaultdict(set)   # (dictionary form, part of speech, gender of a noun) -> names
        self.apart = {}                                # (dictionary form, kind) -> the vowel two of its words differ in
        self.genders = {}                              # dictionary form of a noun -> its gender in the course's word list
        self.words = self.matched = 0

    def add(self, key, code, t):
        tag = tag_of(t)
        self.exact[(key, t.lemma, t.pos, tag, t.gender)][code] += 1
        self.tagged[(key, t.lemma, tag)][code] += 1
        self.shape[(key, tag)][code] += 1
        self.by_lemma[t.lemma].add((key, tag, t.infl))
        self.by_tag[tag].add((key, t.infl, bool(t.greek)))
        if t.infl:
            self.classes[(t.lemma, tag[0])][t.infl] += 1
        word_id = getattr(t, "word_id", None)
        self.ids[(key, t.lemma, tag)][word_id][code] += 1
        if word_id is not None:
            self.families[family_of(t.lemma, t.pos, t.gender)].add(word_id)

    def tell_apart(self):
        """Find the dictionary forms under which the source has two words that differ in the length of a
        vowel of the stem (plaga, a blow, with a long a; plaga, a region, with a short one): `apart` then
        holds where that vowel stands. Two words are found where the verse has the same form, in the same
        morphology, under two of the source's names for a word, each at least twice and each with one
        reading, and the readings differ before the last syllable. A form the source gives no name for a
        word says nothing here."""
        self.apart = {}
        for (key, lemma, tag), words in self.ids.items():
            read = [code for name, codes in words.items()
                    if name is not None and sum(codes.values()) >= 2
                    for code in [settle(key, codes)] if code]
            places = [i for n, a in enumerate(read) for b in read[n + 1:]
                      for i in range(min(last_nucleus(a), last_nucleus(b))) if {a[i], b[i]} == {"L", "S"}]
            if places:
                self.apart[(lemma, tag[0])] = min(places + [self.apart.get((lemma, tag[0]), len(key))])

    def class_of(self, lemma, kind):
        seen = self.classes.get((lemma, kind))
        return seen.most_common(1)[0][0] if seen else None

    def add_tables(self, cells):
        """The cells of the course's tables that name the form they hold: (item, form) pairs, the form as
        printed, with its macrons and with a dot before its ending."""
        for item, form in cells:
            if item and form and form not in self.tables[item]:
                self.tables[item].append(form)

    def add_words(self, words):
        """The entries of the course's word list, (dictionary form, meaning, headword): see `two_words`. The
        headword of a noun ends in its gender ('populus, -i m.'), which is kept for `Finder.find`."""
        self.split = two_words([w[:2] for w in words])
        for lemma, _, headword in (w for w in words if len(w) > 2):
            m = re.search(r" ([mfn])\.$", headword or "")
            if m:
                self.genders[bare_lemma(lemma)] = m.group(1)


def family_of(lemma, pos, gender):
    """What the course knows of a word besides its letters: a noun's gender tells populus, a people, from
    populus, a poplar, and the part of speech liber, a book, from liber, free."""
    return lemma, pos, gender if pos == "noun" else None


#: the parts of speech of the sources that the app shows as one (export_app.shown_pos): a word the course
#: calls a noun may be the source's proper noun (remus, an oar, and Remus)
FOLDED = {"noun": ("noun", "propn"), "propn": ("noun", "propn"),
          "adj": ("adj", "det", "pron"), "det": ("adj", "det", "pron"), "pron": ("adj", "det", "pron")}


def two_words(words):
    """{dictionary form: place} for the entries of the course's word list whose meaning names two words that
    are spelled alike and differ in the length of one vowel: 'fall, set (occĭdo); kill (occīdo)'. `place` is
    where that vowel stands. The sources file both words under the one dictionary form, as the course does,
    so that nothing but the word's own line of verse can say which of the two a form is that has that
    vowel and the letter after it (occidit and occidere are both words; occisus is to kill alone)."""
    out = {}
    for lemma, gloss in words:
        key, codes = letters(bare_lemma(lemma)), set()
        for m in re.finditer(r"\(([^()]+)\)", gloss or ""):
            got = code_of_marked(m.group(1), dictionary=True)
            if got and got[0] == key:
                codes.add(got[1])
        if len(codes) == 2:
            a, b = sorted(codes)
            places = [i for i, (x, y) in enumerate(zip(a, b)) if x != y]
            if len(places) == 1 and {a[places[0]], b[places[0]]} == {"L", "S"}:
                out[key] = places[0]
    return out


def written_words(sentences):
    """The words of a text as written: an enclitic belongs to the word before it. [[letters, [tokens]]]"""
    out = []
    for s in sentences:
        for t in s.tokens:
            if t.pos == "punct":
                continue
            if t.enclitic and out:
                out[-1][1].append(t)
            else:
                out.append(["", [t]])
    for w in out:
        w[0] = "".join(letters(t.form) for t in w[1])
    return out


def build_lexicon(sources, hold_out=()):
    """Lay the LASLA corpus over the published scansion, word by word, and read the dictionary.

    A word of LASLA is taken as the word of the scansion when the five words around it are the same five in
    one poem (or four at the edge of a text), and every place the scansion has those words gives the word the
    same lengths. `hold_out` is a set of lines, as letters, that are left out altogether and kept apart in
    `held`: it is how the list is asked about a line it has not seen."""
    from latin.sources import lasla

    lex = Lexicon()
    held = set(hold_out)
    grams = collections.defaultdict(set)
    for name, lines in read_verse(sources):
        words = []
        for line in lines:
            whole = "".join(w[0] for w in line if w)
            if whole in held:
                if None not in line:
                    lex.held.setdefault(whole, line)
                continue
            if None not in line and whole not in lex.lines:
                lex.lines[whole] = line
            words += line
        keys = [w[0] if w else None for w in words]
        for i, w in enumerate(words):
            if w is None:
                continue
            lex.words += 1
            if w[2] != "licence":
                lex.plain[w[0]][(w[1], w[2])] += 1
            for a, b in ((i - 2, i + 3), (i - 3, i + 1), (i, i + 4)):
                if a >= 0 and b <= len(keys) and None not in keys[a:b]:
                    grams[(i - a, tuple(keys[a:b]))].add((w[1], w[2]))
    by_work = collections.defaultdict(list)
    for s in lasla.read(os.path.join(sources, "LASLA")):
        if s.work.startswith(VERSE):
            by_work[s.work].append(s)
    for work in sorted(by_work):
        words = written_words(by_work[work])
        keys = [w[0] for w in words]
        for i, (key, tokens) in enumerate(words):
            seen = None
            for a, b in ((i - 2, i + 3), (i - 3, i + 1), (i, i + 4)):
                if a >= 0 and b <= len(keys):
                    seen = grams.get((i - a, tuple(keys[a:b])))
                    if seen:
                        break
            if not seen or len(seen) != 1:
                continue
            code, state = next(iter(seen))
            if state != "ok":
                continue
            lex.matched += 1
            at = 0
            for t in tokens:
                n = len(letters(t.form))
                if not t.enclitic and t.lemma:
                    lex.add(key[at:at + n], code[at:at + n], t)
                at += n
    lex.dictionary = dict(read_dictionary(sources))
    lex.tell_apart()
    return lex


# ---------------------------------------------------------------- what the witnesses say

#: a reading seen this seldom beside another is a slip of a source or a licence it did not mark: where the
#: dictionary form, the part of speech, the morphology and the gender are all the same, and elsewhere
NOISE, STRICT_NOISE = 0.1, 0.05
#: how many other words with the same ending and morphology there must be before an ending is taken from them
#: (`hold_out` measures what this is worth)
MIN_ENDING = 5


def agree(counter, noise):
    """One code from the codes seen, or None where they differ by more than noise; or (code, place) where
    they differ in the length of one vowel: the code then has l or s in that place, the length seen more
    often. A reading is noise when its share is under `noise`, or when it was seen once beside one seen
    five times."""
    if not counter:
        return None
    total, top = sum(counter.values()), max(counter.values())
    kept = [c for c, n in sorted(counter.items(), key=lambda x: (-x[1], x[0]))
            if n == top or (n / total >= noise and (n > 1 or top < 5))]
    if len(kept) == 1:
        return kept[0]
    if len({len(c) for c in kept}) != 1:
        return None
    out, places = [], []
    for i, column in enumerate(zip(*kept)):
        if len(set(column)) == 1:
            out.append(column[0])
        elif set(column) == {"L", "S"}:
            out.append(column[0].lower())
            places.append(i)
        else:
            return None
    return None if len(places) != 1 else ("".join(out), places[0])


def common_place(key, code, at):
    """Is this a place where two lengths of one vowel may both stand? A final i or o that the poets use both
    ways (mihi, modo, nemo: Allen & Greenough, section 604), the final e of a word of two syllables whose
    first is short (caue, uide, tace: the same section; not a final a, where the two lengths are two cases),
    the i of the genitive in -ius (illius, section 113.c), and the one vowel of hic and hoc (long as hicc,
    hocc)."""
    vowels = [i for i, c in enumerate(code) if c != "-"]
    iambic = len(vowels) == 2 and code[vowels[0]] == "S" and vowels[1] - vowels[0] == 2
    final = at == len(key) - 1 and (key[at] in "io" or (key[at] == "e" and iambic))
    ius = key.endswith("ius") and at == len(key) - 3
    return final or ius or key in ("hic", "hoc")


def settle(key, counter, noise=NOISE):
    """The one code a key has from what was seen of it, or None."""
    got = agree(counter, noise)
    if got is None or isinstance(got, str):
        return got
    return got[0] if common_place(key, *got) else None


def last_nucleus(code):
    """Where the last syllable's vowel begins in a code."""
    i = len(code) - 1
    while i >= 0 and code[i] == "-":
        i -= 1
    if i > 0 and code[i] == "D" and code[i - 1] == "D":
        i -= 1
    return max(i, 0)


def sound_code(key, code):
    """A code that could be a Latin word: every vowel letter coded, a diphthong only where Latin has one."""
    if len(code) != len(key) or "?" in code or "c" in code:
        return False
    i = 0
    while i < len(key):
        c = code[i]
        if c == "D":
            if code[i + 1:i + 2] != "D" or key[i:i + 2] not in DIPHTHONGS:
                return False
            i += 2
            continue
        if c in "LSls" and key[i] not in VOWELS:
            return False
        if c == "-" and key[i] in "aeoy":
            return False
        i += 1
    return any(c in "LSlsD" for c in code) or not any(ch in VOWELS for ch in key)


def same(a, b):
    """Two codes that say the same: a common vowel agrees with a long and with a short one."""
    return a is not None and b is not None and len(a) == len(b) and \
        all(x == y or (x.upper() in "LS" and y.upper() in "LS" and not (x.isupper() and y.isupper()))
            for x, y in zip(a, b))


# ---------------------------------------------------------------- looking a word up

#: the ways a word's lengths are found, in the order they are tried
HOW = ("line", "table", "exact", "tagged", "shape", "spelling", "composed", "dictionary")
#: evidence seen fewer times than this is held against the other forms of the word before it is believed
FEW = 3


def fits(code, tail):
    """Does a code end as an ending says? A vowel the code calls common fits either length."""
    return len(code) >= len(tail) and \
        all(a == b or (a in "ls" and b in "LS") for a, b in zip(code[len(code) - len(tail):], tail))


def form_key_of(t):
    """The name the course's tables give a word's form: 'abl.sg', 'fut.3sg'. A row of the app's table `token`
    carries it; for a declined word it is the case and the number. None where it is not known."""
    if isinstance(t, dict) and t.get("form_key"):
        return t["form_key"]
    declined = tag_of(t)[0] == "nominal" or _get(t, "vform") in ("part", "gdv")
    if declined and _get(t, "case") and _get(t, "number"):
        return "%s.%s" % (_get(t, "case"), _get(t, "number"))
    return None


def table_classes(t, tag, infl):
    """The tables of the course a word is declined or conjugated by, from what it is: () where that is not
    known. A superlative and a participle go like bonus, a present participle like amans, whatever the
    word they belong to; a third-declension word has no table for its nominative, which follows no rule."""
    pos, vform, degree = _get(t, "pos"), _get(t, "vform"), _get(t, "degree")
    if pos == "verb":
        if vform == "part" and _get(t, "tense") == "pres":
            return ("ppa",)
        if vform in ("part", "gdv", "ger"):
            return ("d1", "d2")
        if vform in ("fin", "inf"):
            return ("v",) if tag[6] == "perfect" else (infl,) if infl in ("c1", "c2", "c3", "c3io", "c4") else ()
        return ()
    if tag[0] != "nominal":
        return ()
    if degree == "cmp":
        return ("cmp",) if pos == "adj" else ()
    if degree == "sup" or infl in ("d1", "d2"):
        return ("d1", "d2")
    if infl in ("d3", "d3i"):
        first = (tag[1] in ("nom", "voc") and tag[2] == "sg") or (tag[1] == "acc" and tag[2] == "sg" and _get(t, "gender") == "n")
        return () if first else ("d3", "d3i", "a3")
    return (infl,) if infl in ("d4", "d5") else ()


#: every table of a regular declension or conjugation
REGULAR = ("d1", "d2", "d3", "d3i", "d4", "d5", "a3", "cmp", "ppa", "c1", "c2", "c3", "c3io", "c4", "v")


class Finder:
    """Looks words up in a Lexicon, and remembers what it has worked out."""

    def __init__(self, lex, min_ending=MIN_ENDING):
        self.lex = lex
        self.min_ending = min_ending
        self._settled = {}
        self._suffixes = {}
        self._plain = {}

    def settled(self, table, k, noise=STRICT_NOISE):
        at = (id(table), k, noise)
        if at not in self._settled:
            self._settled[at] = settle(k[0], table.get(k), noise)
        return self._settled[at]

    def plain(self, key):
        """The one way the verse has these letters, whatever word they are; None if it has two."""
        if key not in self._plain:
            seen, whole = collections.Counter(), collections.Counter()
            for (code, state), n in self.lex.plain.get(key, {}).items():
                whole[code] += n
                if state == "ok":
                    seen[code] += n
            self._plain[key] = settle(key, seen or whole, STRICT_NOISE)
        return self._plain[key]

    def sightings(self, key):
        """How often the verse has these letters, and in how many ways where the word stands whole."""
        seen = self.lex.plain.get(key, {})
        return sum(seen.values()), len({code for code, state in seen if state == "ok"})

    def under(self, key, lemma, kind):
        """The one way the verse has these letters under this dictionary form as this kind of word (a verb,
        a noun or its like, another), whatever their morphology; None where it has them so in two ways, or
        not at all. The kind is asked because a dictionary form may hold two (pulcherrime under pulcher:
        the adjective's vocative, with a short e, and the adverb, with a long one)."""
        seen = collections.Counter()
        for tag in {tag for k, tag, _ in self.lex.by_lemma.get(lemma, ()) if k == key and tag[0] == kind}:
            seen.update(self.lex.tagged.get((key, lemma, tag), {}))
        return settle(key, seen, STRICT_NOISE) if seen else None

    def table(self, key, item):
        """The code of a form the course's own table for this item holds in these very letters (hic, eius,
        sumus): of the ways the verse has the letters, the one with the table's long vowels, so that the
        verse says which i and u are consonants and which two vowels are a diphthong; the table alone where
        the verse has not the letters. None where the table has not the form."""
        for form in self.lex.tables.get(item, ()):
            got = code_of_marked(form.replace("·", ""))
            if not got or got[0] != key:
                continue
            seen = collections.Counter()
            for (code, state), n in self.lex.plain.get(key, {}).items():
                if len(code) == len(key) and all((a == "L") == (b == "L") for a, b in zip(code, got[1])):
                    seen[code] += n
            if seen:                                    # where the verse is of two minds, the table's own reading
                code = settle(key, seen, NOISE) or (got[1] if got[1] in seen else None)
                both = self.plain(key)                  # mihi: short in the table, and long too in the verse
                return both if code and both and both.upper() == code else code
            return got[1] if key not in self.lex.plain and sound_code(key, got[1]) else None
        return None

    def table_ending(self, key, items):
        """(n, code) of the ending the course's tables show for these items in letters like these (port·a
        for puella): the longest that fits. None where no table has one, or two tables differ."""
        found = {}
        for item in items:
            for form in self.lex.tables.get(item, ()):
                tail = code_of_marked(form.rpartition("·")[2], whole=False) if "·" in form else None
                if tail and key.endswith(tail[0]) and len(key) > len(tail[0]):
                    found.setdefault(len(tail[0]), set()).add(tail[1])
        longest = found[max(found)] if found else ()
        return (max(found), next(iter(longest))) if len(longest) == 1 else None

    def ending(self, key, tag, infl, without=None):
        """(n, code of the last n letters) from the other words of this morphology and this declension or
        conjugation that end alike: the longest ending that at least `min_ending` of them have and on which
        they are all at one. Words declined as Greek are not asked. An ending does not begin with i or u,
        which are vowels or consonants by what stands before them. (0, '') if there is none."""
        if (tag, infl) not in self._suffixes:
            index = collections.defaultdict(dict)
            for f, cls, greek in self.lex.by_tag.get(tag, ()):
                if greek or (infl and cls != infl):
                    continue
                code = self.settled(self.lex.shape, (f, tag))
                if code:
                    for n in range(1, min(len(f), 6) + 1):
                        index[f[-n:]][f] = code[-n:].upper()
            self._suffixes[(tag, infl)] = index
        index = self._suffixes[(tag, infl)]
        for n in range(min(len(key), 6), 0, -1):
            if key[-n] in "iu" and n < len(key):
                continue
            others = [c for f, c in index.get(key[-n:], {}).items() if f != key and f != without]
            if len(others) >= self.min_ending and len(set(others)) == 1:
                return n, others[0]
        return 0, ""

    def hints(self, key, lemma, tag, infl, last, before, without=None, dictionary=False):
        """What the other forms of a word say of each letter of this one before its last syllable.

        (said, hinted, closed): said[i] and hinted[i] hold the codes given for the letter at i, each with how
        many times the verse has the forms that give it; closed holds the places where the dictionary prints
        a bare vowel before two consonants.

        A witness is another form of the same word: for a verb, only one built on the same stem, and for the
        syllable before the last (which begins at `before`; the last at `last`) only one of the same tense and
        mood (scriberis is no witness for scriberem), unless that syllable is in the letters the form shares
        with its dictionary form (cena, ceno). The same letters under another morphology (puella for
        puella) are a witness too, and so, where `dictionary` is set, is the headword of Lewis & Short, which
        counts as a form seen `FEW` times.
        A witness speaks for a letter only if the two forms share the letters up to it; it is `said` if they
        also share what follows, which can change a vowel (audi-o beside audi-re, fons and amant beside
        fontis and amatis), and no more than `hinted` if they do not. No form speaks for a last syllable, its
        own or this form's: a vowel may be shortened or lengthened there (amat beside amatis, honor beside
        honoris)."""
        witnesses = []
        head = letters(lemma)
        root = 0                                        # the letters the form shares with its dictionary form
        while root < min(len(key), len(head)) and key[root] == head[root]:
            root += 1
        before = max(before, min(root - 1, last))       # of a vowel of the root every tense may speak (cena)
        for f, ftag, fclass in self.lex.by_lemma.get(lemma, ()):
            if (f == key and ftag == tag) or f == without or ftag[0] != tag[0] or ftag[6] != tag[6] \
                    or (infl and fclass != infl):
                continue
            c = self.settled(self.lex.tagged, (f, lemma, ftag))
            if c:
                same_tense = tag[0] != "verb" or (ftag[4], ftag[5], ftag[7]) == (tag[4], tag[5], tag[7])
                witnesses.append((f + ("#" if f == key else ""), c.upper(), last if same_tense else before,
                                  sum(self.lex.tagged[(f, lemma, ftag)].values())))
        if dictionary and tag[6] in (None, "present"):
            heads = self.lex.dictionary.get(head, ())
            if len(heads) == 1:
                witnesses.append((head + "#", next(iter(heads)), before if tag[0] == "verb" else last, FEW))
        said, hinted, closed = collections.defaultdict(collections.Counter), collections.defaultdict(collections.Counter), set()
        for f, c, limit, weight in witnesses:
            shared = 0
            while shared < min(len(key), len(f)) and key[shared] == f[shared]:
                shared += 1
            for i in range(min(shared, last_nucleus(c), limit)):
                if c[i] == "?":
                    continue
                # the next letter must be shared, and after n or m the one after it too, unless both forms
                # have a vowel there (domin-e beside domin-i)
                near = shared >= i + 3 or (shared == i + 2 and (
                    key[i + 1] not in "nm" or (key[i + 2:i + 3] in VOWELS and f[i + 2:i + 3] in VOWELS)))
                if c[i] == "c":
                    if near:
                        closed.add(i)
                    continue
                hinted[i][c[i]] += weight
                if near:
                    said[i][c[i]] += weight
        return said, hinted, closed

    @staticmethod
    def one(seen):
        """The one code a letter's witnesses give, or None: a vowel the dictionary calls either long or short
        (l, s) gives way to a witness that says which."""
        strong = {v for v in seen if v not in "ls"}
        if len(strong) == 1:
            return next(iter(strong))
        return next(iter(seen)) if not strong and len(seen) == 1 else None

    def conflict(self, key, lemma, tag, infl, code):
        """Do the other forms of the word, and its headword in the dictionary, say another thing of some
        letter before the last syllable than this code does? (cecidi of cado is not cecidi of caedo.)"""
        last = last_nucleus(code)
        before = last_nucleus(code[:last]) if last else 0
        said, _, _ = self.hints(key, lemma, tag, infl, last, before, dictionary=True)
        for i in range(last):
            want = self.one(said[i])
            if want and want not in "ls" and code[i].upper() != want:
                return True
        return False

    def compose(self, key, lemma, tag, infl, without=None, ending=None, dictionary=False, also=None):
        """The lengths of a form the verse does not have under this morphology, from witnesses that must
        agree.

        The ending, with the last syllable in it, comes from other words of the same morphology (see
        `ending`), or from the course's own table where `ending` is given. Each letter before it comes from
        the other forms of the same word (see `hints`), and from the dictionary only where `dictionary` is
        set. Where those forms, or the dictionary, say one thing of a letter and the ending another, nothing
        is said (damus is not amamus). `also` is a second ending, from the other words of the morphology,
        where `ending` is the table's: a letter it reaches is taken from the forms of the word against it
        only if the verse has those forms `FEW` times. Where the dictionary alone speaks of a vowel, and
        prints it bare before two consonants, the vowel is coded short."""
        n, tail = ending or self.ending(key, tag, infl, without)
        code = [None] * (len(key) - n) + list(tail)
        if tail.strip("-"):                             # where the vowels of the last syllable begin
            last = len(key) - n + last_nucleus(tail)
        else:
            last = len(key)
            while last > 0 and key[last - 1] not in VOWELS:
                last -= 1
            while last > 0 and key[last - 1] in VOWELS:
                last -= 1
        inside = tail[:last - (len(key) - n)] if tail.strip("-") else ""
        if inside.strip("-"):                           # and those of the syllable before it
            before = len(key) - n + last_nucleus(inside)
        else:
            before = last
            while before > 0 and key[before - 1] not in VOWELS:
                before -= 1
            while before > 0 and key[before - 1] in VOWELS:
                before -= 1
        with_dictionary, hinted, closed = self.hints(key, lemma, tag, infl, last, before, without, dictionary=True)
        said = with_dictionary if dictionary else self.hints(key, lemma, tag, infl, last, before, without)[0]
        for i in range(len(key)):
            if code[i] is None:
                value = self.one(said[i])
                if value and not self.one(with_dictionary[i]):      # the dictionary says otherwise
                    return None
                if value:
                    code[i] = value
                    other = also[1][i - (len(key) - also[0])] if also and i >= len(key) - also[0] else value
                    if other != value and value not in "ls" and sum(said[i].values()) < FEW:
                        return None
                elif not said[i] and dictionary and i in closed:
                    code[i] = "S"
                elif not said[i] and key[i] not in VOWELS:
                    code[i] = "-"
                else:
                    return None
            elif i < last:
                want = self.one(hinted[i])
                if want and want not in "ls" and want != code[i]:
                    return None
        code = "".join(code)
        return code if sound_code(key, code) else None

    def classical(self, key, code, t, tag, lemma, sure, thin=False):
        """A code from the verse, with the two shortenings of the poets undone, and marked as theirs (l):
        an ending the course's table has long and the verse short (audierunt), and the final o of a verb's
        first person and of a noun like Cato, which the later poets shorten and the grammar has long (Allen &
        Greenough, section 604.g). The other way about, a vowel the table's ending has short and the verse
        long is believed long only where the verse shows it often: on `thin` evidence (fecerimus, once, in
        Catullus) it is the table's short vowel, marked as one the poets also have long (s). Not before
        two consonants, where the metre did not make it long (desisse, for desiisse): there the verse's
        mark stands."""
        out = list(code)
        if sure and len(code) >= sure[0]:
            for i, want in enumerate(sure[1], len(code) - sure[0]):
                if want == "L" and out[i] in "Ss":
                    out[i] = "l"
                elif want == "S" and out[i] == "L" and thin and not _closed(list(key), i):
                    out[i] = "s"
        if key.endswith("o") and out[-1] in "Ss":
            verb = tag[0] == "verb" and tag[3] == "1" and tag[2] == "sg" and tag[7] == "fin"
            noun = tag[0] == "nominal" and tag[1] in ("nom", "voc") and tag[2] == "sg" \
                and letters(lemma).endswith("o") and letters(lemma) not in ("ego", "duo")
            if verb or noun:
                out[-1] = "l"
        return "".join(out)

    def find(self, form, lemma, t, infl=None):
        """(code, how) for a word of the course; (None, 'unknown') where its lengths are not known.

        how: 'table' the course's own table holds this form; 'exact' the verse has this form of this word with
        this part of speech, morphology and gender; 'tagged' the same without the part of speech and the
        gender; 'shape' these letters with this morphology under another dictionary form; 'spelling' the verse
        has these letters in one way only; 'composed' put together from the verse (see `compose`);
        'dictionary' put together with the headword of Lewis & Short, or the headword itself for a word
        that has one form only. A form of a dictionary form that the course's word list says is two words
        (occido) is not known where it has the vowel the two differ in and the letter after it. Where the
        source has two words under one dictionary form (plaga), such a form is known only if the source
        names the word in this very sentence, or the part of speech and the gender leave one word. A form
        the course's table has in two genders with two lengths (idem) is not known where the word's own
        analysis does not give the gender.

        What the verse shows a few times only, or shows of the letters and not of the word ('shape',
        'spelling'), is believed only if the other forms of the word do not all say otherwise; letters
        the verse has fewer than FEW times do not speak for themselves there. The letters alone
        ('spelling') may be another form of the word (ulva and ulva): for a declined or conjugated word
        they are believed only if the ending is the one a table of the course or the other words of that
        morphology have. A word that has no ending to hold them against (an adverb, a word in its
        dictionary form) is believed only if the verse has its letters in one way and no other, not
        once, or has them under this very dictionary form and kind of word in the same way: pulcherrime
        is the adjective thirteen times and the adverb once, and nihil is nihil six hundred times and
        once not. (One way only does not say that the verse has them as this word: an adverb the verse
        has only as an adjective's vocative would take its short e. tests/test_lengths.py holds the
        course's adverbs in -issime against that.)"""
        key = letters(form)
        lemma = bare_lemma(lemma)
        tag = tag_of(t)
        lex = self.lex
        infl = infl or lex.class_of(lemma, tag[0])
        if not any(ch in VOWELS for ch in key) or (_get(t, "pos") == "num" and re.fullmatch("[iuxlcdm]+", key)):
            return None, "unknown"                                  # an abbreviation, or a number in figures
        place = lex.split.get(letters(lemma))
        if place is not None and key[:place + 2] == letters(lemma)[:place + 2]:
            return None, "unknown"                                  # two words in these letters: see `two_words`
        named = unnumbered(lemma)
        place = lex.apart.get((named, tag[0]))
        if place is not None and key[:place + 2] == letters(lemma)[:place + 2]:
            # The source has two words under this dictionary form (see `Lexicon.tell_apart`). Which of them
            # this is, the source says itself where the sentence is its own (`word_id`); elsewhere only the
            # part of speech and a noun's gender can say, and they must leave one word: among all the parts
            # of speech the app shows as this one. Then what the verse has of this very form of that very
            # word is believed, and nothing is put together.
            name = _get(t, "word_id")
            if name is None:
                gender = (lex.genders.get(lemma) or _get(t, "gender")) if _get(t, "pos") == "noun" else None
                names = set()
                for pos in FOLDED.get(_get(t, "pos"), (_get(t, "pos"),)):
                    names |= lex.families.get(family_of(named, pos, gender), set())
                if len(names) != 1:
                    return None, "unknown"
                name = next(iter(names))
            seen = lex.ids.get((key, named, tag), {}).get(name)
            code = settle(key, seen, NOISE) if seen else None
            return (self.classical(key, code, t, tag, lemma, None), "exact") if code else (None, "unknown")
        item, fk = (t.get("item") if isinstance(t, dict) else None), form_key_of(t)
        if item:
            whole = self.table(key, item)
            if whole and _get(t, "gender") is None and item[-2:] in (".m", ".f", ".n"):
                # the item's gender is the export's guess (`pronoun_gender`): the first whose table has
                # the letters. Where the genders differ in a length (idem, the same man; idem, the same
                # thing), the table does not say which this is.
                if len({self.table(key, item[:-1] + g) for g in "mfn"} - {None}) > 1:
                    return None, "unknown"
            if whole:
                return whole, "table"
        # the ending the tables give this word: by the item the course gives it, or by its class
        sure = (self.table_ending(key, [item]) if item else None) or \
            (self.table_ending(key, ["%s.%s" % (c, fk) for c in table_classes(t, tag, infl)]) if fk else None)
        like = self.ending(key, tag, infl)
        check = sure or (like if like[0] else None) or \
            (self.table_ending(key, ["%s.%s" % (c, fk) for c in REGULAR]) if fk else None)
        # may these letters be believed without their morphology? Yes if their ending is the one this
        # morphology has; where no ending is known, only for a word that has no other forms, or in its
        # dictionary form
        alone = tag[0] == "other" or (tag[0] == "nominal" and tag[1] is None) or key == letters(lemma)
        for how, table, k, noise in (
                ("exact", lex.exact, (key, lemma, _get(t, "pos"), tag, _get(t, "gender")), NOISE),
                ("tagged", lex.tagged, (key, lemma, tag), STRICT_NOISE),
                ("shape", lex.shape, (key, tag), STRICT_NOISE)):
            seen = table.get(k)
            if not seen:
                continue
            code = self.settled(table, k, noise)
            if not code and sure:                                   # the table says which ending it is
                code = settle(key, {c: n for c, n in seen.items() if fits(c, sure[1])}, noise)
            if not code:
                continue
            often, _ = self.sightings(key)
            few = sum(seen.values()) < FEW and not (often >= FEW and self.plain(key) == code)
            if (how == "shape" or few) and self.conflict(key, lemma, tag, infl, code):
                continue
            return self.classical(key, code, t, tag, lemma, sure, thin=few), how
        seen = self.plain(key)
        _, ways = self.sightings(key)
        believed = fits(seen, check[1]) if seen and check else \
            alone and (ways == 1 or same(self.under(key, lemma, tag[0]), seen))
        if seen and believed and not self.conflict(key, lemma, tag, infl, seen):
            return self.classical(key, seen, t, tag, lemma, sure), "spelling"
        endings = ([sure] if sure else []) + ([like] if like != sure else [])
        for how, dictionary in (("composed", False), ("dictionary", True)):
            for e in endings:
                code = self.compose(key, lemma, tag, infl, ending=e, dictionary=dictionary,
                                    also=like if e is sure and like[0] else None)
                if code:
                    return self.classical(key, code, t, tag, lemma, sure), how
        heads = lex.dictionary.get(key, ())
        if tag[0] == "other" and letters(lemma) == key and len(heads) == 1:
            code = next(iter(heads)).replace("c", "S")                  # see the head of this file
            if sound_code(key, code):
                return code, "dictionary"
        return None, "unknown"

    def find_token(self, t, infl=None):
        """`find` for a row of the app's table `token` or `reading_token`: an enclitic is taken off first.
        The row may carry more than the table has: `infl`, the declension or conjugation the word's source
        gives it, and for a row of `reading_token` the `form_key` and `item` a row of `token` has."""
        form, enclitic = t["form"], (t.get("enclitic") or "").lstrip("-")
        infl = infl or t.get("infl")
        key = letters(form)
        if enclitic in ENCLITICS and key.endswith(enclitic) and len(key) > len(enclitic):
            host = "".join(ch for ch in form if ch.isalpha())[:len(key) - len(enclitic)]
            code, how = self.find(host, t["lemma"], t, infl)
            if code:
                return code + ENCLITICS[enclitic], how
            if enclitic != "cum":
                return None, "unknown"                                 # the word itself is not known
        elif not enclitic:
            return self.find(form, t["lemma"], t, infl)
        whole = self.plain(key)                                        # mecum, quisquis, tantummodo
        return (whole, "spelling") if whole else (None, "unknown")

    def line(self, text):
        """The words of a line of verse as its own published scansion has them: [(letters, code, state)], or
        None where the scansion has not the line."""
        return self.lex.lines.get(letters(text))


def line_words(text):
    """The words of a printed line."""
    return [w for w in re.split(r"[^\w]+", text) if letters(w)]


def of_line(key, line, listed, last, before_consonant=False):
    """The code of a word that stands in a line of verse the app scans: `line` as the published scansion of
    that line prints the word, `listed` as the word list has it (or None), `last` whether it is the last
    word of the line, `before_consonant` whether the next word of the line begins with a consonant.

    The line is believed for what its metre fixes, so that what is heard is what is shown. It fixes nothing
    in the last syllable of a line, nor of a vowel before two consonants, where the syllable is long whatever
    the vowel is: within the word (x and z are two, qu is one, h is none, and a stop with l or r does not
    count), or the word's last consonant and the first of the next word (dederis semper). There the word
    list is believed, and where the list does not know the word, a last syllable is taken from the line
    only if the line prints it long."""
    if listed is None:
        return line if not last or line[last_nucleus(line)] in "LD" else None
    if len(line) != len(listed):
        return line
    # the letters as sounds: i and u where they are consonants, and the u of qu, gu and su, which is none
    chars = [ch if c != "-" or ch not in "iu" else "j" if ch == "i" else "" if key[i - 1:i] in ("q", "g", "s") else "v"
             for i, (ch, c) in enumerate(zip(key, line))]
    end = last_nucleus(line)
    out = list(line)
    for i, (a, b) in enumerate(zip(line, listed)):
        across = before_consonant and i == end and len([c for c in chars[i + 1:] if c and c != "h"]) == 1
        if a != b and a in "LS" and b in "LSls" and ((last and i >= end) or _closed(chars, i) or across):
            out[i] = b
    return "".join(out)


def begins_with_consonant(key, code):
    """Does a word begin with a consonant that closes the syllable before it? `code` is the word's code, or
    None where it is not known: then an i or a u before a vowel is taken as a consonant (iam, uir), so
    that the line is not believed for more than it shows."""
    if not key or key[0] == "h":
        return False
    if key[0] in "iu":
        return code[0] == "-" if code else key[1:2] in VOWELS
    return key[0] not in VOWELS


def annotate(finder, tokens, lines=(), notes=None):
    """[(code, how)] for the words of one sentence, in order: rows of the app's table `token`.

    `lines` are the lines of verse the sentence is made of, as printed, where the app shows its scansion;
    in a passage whose scansion the app shows, also a line of it the app leaves unscanned (Aeneid 1.16,
    for its hiatus), which is read by the published scansion all the same and held against nothing.
    A word of such a line has its lengths from the published scansion of that very line (how: 'line'; see
    `of_line`), unless the word is elided there, or the scansion marks a licence in it: then the line
    does not show what the word is by itself. Other verse is not read this way: a single line is a weaker
    witness than all the lines together, and outside the hexameter and the pentameter many places of a
    line fix no length. Where a line and the word list say different lengths of a vowel, `notes` is told."""
    out = [finder.find_token(t) for t in tokens]
    forms = [letters(t["form"]) for t in tokens]
    at, laid = 0, []
    for text in lines:
        n = len(line_words(text))
        words = finder.line(text)
        if words and [w[0] for w in words] == forms[at:at + n]:
            laid += [(w[1] if w[2] == "ok" else None, i == n - 1) for i, w in enumerate(words)]
        else:
            laid += [(None, False)] * n
        at += n
    if lines and at == len(forms):
        for i, ((line, last), (listed, how)) in enumerate(zip(laid, out)):
            if not line:
                continue
            after = None if last or i + 1 == len(forms) else laid[i + 1][0] or out[i + 1][0]
            code = of_line(forms[i], line, listed, last,
                           not last and i + 1 < len(forms) and begins_with_consonant(forms[i + 1], after))
            if notes is not None and listed and not same(line, listed):
                notes.append("vowel lengths: %s is %s in its line and %s elsewhere; taken as %s: %s"
                             % (tokens[i]["form"], marked(tokens[i]["form"], line), marked(tokens[i]["form"], listed),
                                marked(tokens[i]["form"], code), " ".join(lines)))
            out[i] = (code, "line") if code else (listed, how)
    return out


def annotate_checked(finder, tokens, lines, scanned, notes):
    """`annotate`, and then the lengths held against the scansion the app shows of the text: `scanned` is
    [(text, syllables)] for the texts the words stand in, in order. A length that contradicts it is left not
    known, and `notes` is told."""
    got = annotate(finder, tokens, lines, notes)
    at = 0
    for text, syllables in scanned:
        n = len(line_words(text))
        forms, codes = [t["form"] for t in tokens[at:at + n]], [code for code, _ in got[at:at + n]]
        for w, _, kind in against_scansion(text, syllables, forms, codes) or []:
            if got[at + w][0] is not None:
                notes.append("vowel lengths: %s as %s contradicts the scansion (%s) of: %s; left not known"
                             % (forms[w], got[at + w][0], kind, text))
                got[at + w] = (None, "unknown")
        at += n
    return got


def against_scansion(text, syllables, forms, codes):
    """Hold the lengths of the words of a text against the scansion the app shows of it.

    `text` is the text as printed, `syllables` its syllables as scansion.py gives them, [start, end, kind],
    and `forms` and `codes` its words in order with their lengths (None: not known). Returns the places that
    contradict, [(word, letter, kind)]: a long vowel or a diphthong in a syllable the scansion has short (S,
    M), a long vowel in one it has long only by a stop with l or r (L), a short vowel in one it has long by
    the vowel (N, B), no diphthong where it has one (D). None if the words are not the words of the text."""
    spans = [m.span() for m in re.finditer(r"\w+", text) if letters(m.group())]
    if len(spans) != len(forms) or any(letters(text[a:b]) != letters(f) for (a, b), f in zip(spans, forms)):
        return None
    faults = []
    for start, end, kind in syllables:
        w = next((i for i, (a, b) in enumerate(spans) if a <= start < b), None)
        if w is None or codes[w] is None or kind not in "SMNLBD":
            continue
        places = [i for i in range(spans[w][0], spans[w][1]) if letters(text[i])]
        if len(places) != len(codes[w]):
            continue
        inside = [(k, codes[w][k]) for k, i in enumerate(places) if start <= i < end and codes[w][k] != "-"]
        for k, c in inside:
            if (kind in "SM" and c in "LD") or (kind == "L" and c == "L") or (kind in "NB" and c == "S") \
                    or (kind == "D" and c != "D"):
                faults.append((w, k, kind))
    return faults


def summary(found):
    """What a run of `annotate` over the course came to: [[(code, how)]], a list for each text of
    `course_of`: a sentence, a sentence of a passage, or a whole passage whose scansion the app shows."""
    how = collections.Counter(h for sentence in found for _, h in sentence)
    words = sum(how.values())
    return {"words": words, "known": words - how["unknown"], "how": dict(how), "texts": len(found),
            "whole": sum(1 for sentence in found if all(code for code, _ in sentence))}


def marked(form, code):
    """A word with its lengths, for a person to read: a macron on a long vowel, a breve on a short one that
    the poets also use long."""
    out, i = [], 0
    for ch in form:
        if not ch.isalpha():
            out.append(ch)
            continue
        c = code[i] if code and i < len(code) else "-"
        i += 1
        out.append(ch + (MACRON if c in "Ll" else BREVE if c == "s" else ""))
    return unicodedata.normalize("NFC", "".join(out))


# ---------------------------------------------------------------- how good is a composed form?

def hold_out(lex, finder=None, every=7):
    """Take forms the verse has out of the list, one at a time, and put each together from the others.
    {'asked', 'answered', 'right', 'wrong': [(letters, lemma, composed, seen)]}: what `compose` is worth."""
    finder = finder or Finder(lex)
    out = {"asked": 0, "answered": 0, "right": 0, "wrong": []}
    for n, (key, lemma, tag) in enumerate(sorted(lex.tagged, key=str)):
        if n % every or tag[0] == "other" or sum(lex.tagged[(key, lemma, tag)].values()) < 2:
            continue
        seen = finder.settled(lex.tagged, (key, lemma, tag))
        if not seen:
            continue
        out["asked"] += 1
        got = finder.compose(key, lemma, tag, lex.class_of(lemma, tag[0]), without=key)
        if got:
            out["answered"] += 1
            if same(got, seen):
                out["right"] += 1
            else:
                out["wrong"].append((key, lemma, got, seen))
    return out


# ---------------------------------------------------------------- the course, and the measure of the two routes

def course_of(db):
    """The words of the app's database: (the cells of its tables of forms, [(id, tokens, lines)]), one entry
    for a sentence, for a sentence of a passage, and for a whole passage whose scansion the app shows, which
    is one run of words over its lines. tokens are rows of `token` or `reading_token` as dicts; lines are
    the lines of verse as printed where the app shows their scansion, or empty. Of a passage they are all
    its lines, and one of them may be a line the app leaves unscanned (see `annotate`)."""
    def rows(sql, *args):
        cursor = db.execute(sql, args)
        names = [d[0] for d in cursor.description]
        return [dict(zip(names, r)) for r in cursor]

    cells = [(cell.get("item"), cell.get("form", "")) for p in rows("select rows from paradigm")
             for row in json.loads(p["rows"]) for cell in row["cells"]]
    out = []
    for s in rows("select id, text, verse from sentence order by id"):
        lines = [s["text"][v["start"]:v["end"]] for v in json.loads(s["verse"] or "[]")]
        out.append((s["id"], rows("select * from token where sentence=? order by n", s["id"]), lines))
    for p in rows("select id, lines from passage order by n"):
        tokens = rows("select t.* from reading_token t join reading r on r.id=t.reading where r.passage=? "
                      "order by r.n, t.n", p["id"])
        lines = [x["text"] for x in json.loads(p["lines"] or "[]")]
        if lines:
            out.append((p["id"], tokens, lines))
        else:
            by_reading = collections.defaultdict(list)
            for t in tokens:
                by_reading[t["reading"]].append(t)
            out += [(r, ts, []) for r, ts in by_reading.items()]
    return cells, out


def words_of(db):
    """The course's word list for `Lexicon.add_words`: [(dictionary form, meaning, headword)]."""
    return db.execute("select lemma, gloss, headword from word").fetchall()


def read_course(path, words=False):
    """`course_of` for the database in a file, which is only read; with `words`, `words_of` as a third."""
    import sqlite3
    db = sqlite3.connect("file:%s?mode=ro" % path, uri=True)
    try:
        return course_of(db) + ((words_of(db),) if words else ())
    finally:
        db.close()


def check_lines(finder, course):
    """Ask a word list that has not seen the course's lines of verse for the words of those lines, and hold
    each answer against the line's own scansion. `finder` must come from `build_lexicon(hold_out=...)`.
    {'words', 'vowels', 'long in a short place', 'short in a long place', 'other', 'examples'}"""
    out = collections.Counter()
    examples = []
    for _, tokens, lines in course:
        at = 0
        for text in lines:
            n = len(line_words(text))
            words = finder.lex.held.get(letters(text))
            part, at = tokens[at:at + n], at + n
            if not words or [w[0] for w in words] != [letters(t["form"]) for t in part]:
                continue
            for t, w in zip(part, words):
                code, how = finder.find_token(t)
                if not code or w[2] != "ok":
                    continue
                out["words"] += 1
                for mine, theirs in zip(code, w[1]):
                    if mine == "-" and theirs == "-":
                        continue
                    out["vowels"] += 1
                    if mine.upper() == theirs or (mine in "ls" and theirs in "LS"):
                        continue
                    kind = "long in a short place" if (mine, theirs) == ("L", "S") else \
                        "short in a long place" if (mine, theirs) == ("S", "L") else "other"
                    out[kind] += 1
                    examples.append((t["form"], code, w[1], how, kind))
    return dict(out, examples=examples)


#: the letters of the Macronizer's morphological tag for the course's names: its places are part of speech,
#: person, number, tense, mood, voice, gender, case, degree
_B_TAG = {"number": (2, {"sg": "s", "pl": "p"}), "person": (1, {"1": "1", "2": "2", "3": "3"}),
          "tense": (3, {"pres": "p", "impf": "i", "fut": "f", "perf": "r", "plup": "l", "futp": "t"}),
          "case": (7, {"nom": "n", "gen": "g", "dat": "d", "acc": "a", "abl": "b", "voc": "v", "loc": "l"}),
          "mood": (4, {"ind": "i", "subj": "s", "imp": "m"}),
          "vform": (4, {"inf": "n", "part": "p", "gdv": "gd", "ger": "gd", "sup": "u"})}


def _b_code(word):
    """(letters, code) of an entry of the Macronizer's list: _ after a long vowel, ^ after a short one or
    between two vowels that are not a diphthong, both after a vowel that is either; j and v are consonants."""
    chars, code = [], []
    for c in word.lower():
        if c == "_" and code:
            code[-1] = "L"
        elif c == "^" and code:
            code[-1] = "s" if code[-1] == "L" else "S"
        elif "a" <= c <= "z":
            chars.append(c)
            code.append("?" if c in VOWELS else "-")
    for i, c in enumerate(chars):
        if code[i] == "?" and _consonant_u(chars, i):
            code[i] = "-"
    for i in range(len(chars) - 1):
        if code[i] == code[i + 1] == "?" and chars[i] + chars[i + 1] in DIPHTHONGS:
            code[i] = code[i + 1] = "D"
    return letters("".join(chars)), "".join(code).replace("?", "S")


def read_macronizer(sources):
    """{letters: [(tag, lemma, code)]} from the Macronizer's list (route b; GPL 3.0, measured and not used)."""
    out = collections.defaultdict(list)
    with open(os.path.join(sources, MACRONIZER), encoding="utf-8") as f:
        for line in f:
            parts = line.rstrip("\n").split("\t")
            if len(parts) == 4:
                key, code = _b_code(parts[3])
                if key == letters(parts[0]) and sound_code(key, code):
                    out[key].append((parts[1], letters(re.sub(r"\d+$", "", parts[2])), code))
    return out


def find_b(listed, t):
    """(code, how) for a word of the course from the Macronizer's list: the entries with these letters, of
    them those with this dictionary form if there are any, of them those whose tag fits this morphology if
    there are any; the code if they then all give one, else (None, 'ambiguous'), or (None, 'absent')."""
    form, enclitic = t["form"], (t.get("enclitic") or "").lstrip("-")
    key, tail = letters(form), ""
    if enclitic in ENCLITICS and key.endswith(enclitic) and len(key) > len(enclitic) and key not in listed:
        key, tail = key[:-len(enclitic)], ENCLITICS[enclitic]
    entries = listed.get(key)
    if not entries:
        return None, "absent"
    lemma = letters(bare_lemma(t["lemma"]))
    entries = [e for e in entries if e[1] == lemma] or entries

    def fits(tag):
        for name, (place, names) in _B_TAG.items():
            want = names.get(_get(t, name))
            if want and len(tag) == 9 and tag[place] not in want:
                return False
        return True
    entries = [e for e in entries if fits(e[0])] or entries
    codes = {e[2] for e in entries}
    return (codes.pop() + tail, "list") if len(codes) == 1 else (None, "ambiguous")


def differ(key, a, b):
    """Where two codes of one word say different lengths of a vowel: None, or 'hidden' where every such vowel
    stands before two consonants, so that the syllable is long either way and route a does not claim the
    vowel (see the head of this file), 'final' where it is the last vowel of the word, or 'other'. A vowel
    either code calls common agrees with both."""
    if len(a) != len(b):
        return "other"
    places = [i for i, (x, y) in enumerate(zip(a, b)) if {x, y} == {"L", "S"}]
    if not places:
        return None
    consonant = [c == "-" for c in a]
    chars = ["b" if consonant[i] else ch for i, ch in enumerate(key)]
    twice = [i for i in places if _closed(chars, i) or (a[i + 1:i + 2] == "-" and key[i + 1:i + 2] == "i")]
    if len(twice) == len(places):
        return "hidden"
    return "final" if places == [last_nucleus(a)] else "other"


def measure(sources, db_path, say=print):
    """Print what each route covers of the course, where they differ, and the two checks of route a.
    Route a is what the database holds, where the export has written the lengths into it; without them it
    is worked out here, a little short of the export, which knows each word's declension from its source."""
    cells, course, words = read_course(db_path, words=True)
    lex = build_lexicon(sources)
    lex.add_tables(cells)
    lex.add_words(words)
    finder = Finder(lex)
    if all("lengths" in t for _, tokens, _ in course for t in tokens):
        found = [[(t["lengths"], "stored" if t["lengths"] else "unknown") for t in tokens] for _, tokens, _ in course]
    else:
        found = [annotate(finder, tokens, lines) for _, tokens, lines in course]
    a = summary(found)
    say("Route a (verse scansion, LASLA, the course's tables, Lewis & Short): %d of %d words (%.1f%%), "
        "%d of %d texts whole (%.1f%%)" % (a["known"], a["words"], 100 * a["known"] / a["words"],
                                           a["whole"], a["texts"], 100 * a["whole"] / a["texts"]))
    say("  by way: " + ", ".join("%s %d" % (h, n) for h, n in sorted(a["how"].items())))
    listed = read_macronizer(sources)
    found_b = [[find_b(listed, t) for t in tokens] for _, tokens, _ in course]
    b = summary([[(c, "unknown" if c is None else h) for c, h in sentence] for sentence in found_b])
    why = collections.Counter(h for sentence in found_b for _, h in sentence)
    say("Route b (the Macronizer's list): %d of %d words (%.1f%%), %d of %d texts whole (%.1f%%); "
        "%d words absent, %d with two readings it cannot choose between"
        % (b["known"], b["words"], 100 * b["known"] / b["words"], b["whole"], b["texts"],
           100 * b["whole"] / b["texts"], why["absent"], why["ambiguous"]))
    both, apart = 0, collections.defaultdict(collections.Counter)
    for (_, tokens, _), fa, fb in zip(course, found, found_b):
        for t, (ca, ha), (cb, _) in zip(tokens, fa, fb):
            if ca and cb:
                both += 1
                kind = differ(letters(t["form"]), ca, cb)
                if kind:
                    apart[kind][(t["form"].lower(), marked(t["form"].lower(), ca), marked(t["form"].lower(), cb))] += 1
    say("Both routes know %d words. They differ in the length of a vowel in %d: %d where the vowel stands before "
        "two consonants (route a does not claim such a vowel), %d in the last syllable, %d elsewhere."
        % (both, sum(sum(c.values()) for c in apart.values()), sum(apart["hidden"].values()),
           sum(apart["final"].values()), sum(apart["other"].values())))
    for kind in ("final", "other", "hidden"):
        for (form, ma, mb), n in apart[kind].most_common():
            say("  %-7s %-18s a: %-18s b: %-18s %d" % (kind, form, ma, mb, n))
    only_a = sum(1 for fa, fb in zip(found, found_b) for (ca, _), (cb, _) in zip(fa, fb) if ca and not cb)
    only_b = sum(1 for fa, fb in zip(found, found_b) for (ca, _), (cb, _) in zip(fa, fb) if cb and not ca)
    say("Known to a alone: %d words; to b alone: %d words" % (only_a, only_b))
    held = hold_out(lex, finder, every=3)
    say("Forms put together, tried on forms the verse has: %d asked, %d answered, %d wrong (%.2f%%)"
        % (held["asked"], held["answered"], len(held["wrong"]), 100 * len(held["wrong"]) / max(1, held["answered"])))
    lines = {letters(text) for _, _, ls in course for text in ls}
    blind = build_lexicon(sources, hold_out=lines)
    blind.add_tables(cells)
    blind.add_words(words)
    checked = check_lines(Finder(blind), course)
    say("The course's %d lines of verse, asked of a list that has not seen them: %d words, %d vowels; "
        "%d long in a place the line has short, %d short in a place the line has long, %d other"
        % (len(lines), checked.get("words", 0), checked.get("vowels", 0), checked.get("long in a short place", 0),
           checked.get("short in a long place", 0), checked.get("other", 0)))
    for form, mine, theirs, how, kind in checked["examples"]:
        say("  %-16s here: %-16s the line: %-16s %-10s %s" % (form, marked(form, mine), marked(form, theirs), how, kind))
    return {"a": a, "b": b, "apart": {k: sum(c.values()) for k, c in apart.items()}, "held": held, "lines": checked}


def code_version():
    """A short name for this file as it stands, which the export writes beside the lengths: a database made
    by another state of the file is an old one (tests/test_lengths.py). It is this file's name only: what
    `export_app.add_lengths` and the sources' readers hand over is not in it, and a change there shows
    only in a new export."""
    import hashlib
    with open(os.path.abspath(__file__), "rb") as f:
        return hashlib.sha256(f.read().replace(b"\r\n", b"\n")).hexdigest()[:16]


if __name__ == "__main__":
    if len(sys.argv) < 2:
        sys.exit("usage: lengths.py SOURCES [content.db]")
    here = os.path.dirname(os.path.abspath(__file__))
    measure(sys.argv[1], sys.argv[2] if len(sys.argv) > 2 else
            os.path.join(here, os.pardir, "app", "src", "main", "assets", "content.db"))
