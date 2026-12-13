"""The sounds of a Latin sentence, from its words and their vowel lengths (roadmap R9, step 2).

The pronunciation is the restored classical one, as W. S. Allen's *Vox Latina* describes it and as
Allen & Greenough's grammar teaches it (sections 1-12): c and g are always hard, v is [w], ae and oe are
diphthongs, a long vowel is held longer than a short one, a double consonant is spoken double, gn is
[ŋn] inside a word and n before c, g and q is [ŋ], bs and bt are [ps] and [pt], and ch, ph and th are
k, p and t with a breath after them.

Nothing here knows a length by itself: a word comes with its code from lengths.py, one letter of code
for each letter of the word. A word without a code cannot be turned into sounds, and `sentence`
returns None for a text that has such a word.

A sound is a short name: a vowel ("a", "a:" for the long one), a diphthong ("ae", "au", "oe", "eu",
"ei", "ui"), or a consonant ("k", "kw", "gw", "ng" for [ŋ], "ph", "th", "kh", "j", "w" and the plain
letters). `espeak` and `ipa` write them for a voice.

The stress follows Allen & Greenough, section 12: on the first syllable of a word of two, on the
syllable before the last of a longer word if that syllable is long, else on the one before it; and on
the syllable before an enclitic (-que, -ne, -ve), whatever its length (12.a). A syllable is long if it
has a long vowel or a diphthong, or ends in a consonant; a stop with l or r after it begins the next
syllable (te-ne-brae), as do qu and gu, which are one sound each.

In verse a syllable the scansion marks as elided is not spoken: its vowel is left out, and an m after
it, and the consonants before it run on into the next word: where nothing else is left of the word they
are written at the head of the next one (m' ille). In prose every word is spoken whole.
"""
import hashlib, os, re, unicodedata

import lengths

SHORT = ("a", "e", "i", "o", "u", "y")
DIPHTHONGS = lengths.DIPHTHONGS
STOPS = ("p", "b", "t", "d", "k", "g", "ph", "th", "kh", "f")
#: An i between two vowels is double (eius is ej-jus, Troia troj-ja: Allen & Greenough, section 11.d), but not
#: where it begins the second part of a compound (e-iectus). These are the first parts that end in a vowel:
#: those with a long vowel count only where the word has that vowel long, which tells e-iectus from eius.
#: The rule goes by the letters alone, so a name that begins like a prefix and is no compound (Traianus,
#: Seianus, Seius) would lose its double i; the course has none.
LONG_PREFIXES = ("e", "de", "pro", "se", "di", "tra", "prae")
SHORT_PREFIXES = ("bi", "tri", "quadri")
#: words that have lost a last syllable and keep the stress where it was. Allen & Greenough, section 12, names
#: illic among the exceptions of this kind; adhuc, posthac and antehac are put here by the same reasoning,
#: not on their word. (Of the grammar's three kinds of exception this is one and the genitive and vocative in
#: -i, below, another; the third, compounds of facio such as benefacit, is not here: the course has no such
#: word with sound.)
FINAL_STRESS = {"illic", "illuc", "illac", "istic", "istuc", "istac", "adhuc", "posthac", "antehac"}
#: the enclitics that draw the stress to the syllable before them
DRAWING = ("que", "ne", "ue")
#: words of one syllable that lean on the next word and have no stress of their own
LEANING = ("adp", "cconj", "sconj")


def code_version():
    """A name for this state of the rules: the sound of the course records it, so that a sound made by
    other rules is told (see speak.course)."""
    with open(os.path.abspath(__file__), "rb") as f:
        return hashlib.sha256(f.read().replace(b"\r\n", b"\n")).hexdigest()[:16]


def is_vowel(sound):
    return sound[0] in "aeiouy"


def is_long(sound):
    return sound.endswith(":") or sound in DIPHTHONGS


def sounds(key, code):
    """[(sound, place)] for a word: `key` its letters (lengths.letters) and `code` its lengths; place is
    the index of the letter the sound begins at. None where the code is not the word's."""
    if not code or not lengths.sound_code(key, code):
        return None
    out, i = [], 0
    while i < len(key):
        c, k, after = key[i], code[i], key[i + 1:i + 2]
        if k == "D":
            out.append((key[i:i + 2], i))
            i += 2
            continue
        if k in "LlSs":
            out.append((c + (":" if k in "Ll" else ""), i))
        elif c == "i":
            between = out and is_vowel(out[-1][0]) and i + 1 < len(key) and code[i + 1] != "-"
            compound = key[:i] in SHORT_PREFIXES or (key[:i] in LONG_PREFIXES and out and is_long(out[-1][0]))
            out += [("j", i)] * (2 if between and not compound else 1)
        elif c == "u":
            if out and out[-1][0] in ("k", "g") and key[i - 1] in "qg" and out[-1][1] == i - 1:
                out[-1] = (out[-1][0] + "w", i - 1)               # qu and gu are one sound
            else:
                out.append(("w", i))
        elif c in "cpt" and after == "h" and key[:i + 1] != "post":      # post-habita: a t and an h, no theta
            out.append(({"c": "kh", "p": "ph", "t": "th"}[c], i))
            i += 1
        elif c == "r" and after == "h":
            out.append(("r", i))
            i += 1
        elif c in "ckq":
            out.append(("k", i))
        elif c == "x":
            out += [("k", i), ("s", i)]
            if after == "s":                                      # exspecto: the s is said once
                i += 1
        elif c == "g":
            out.append(("ng" if after == "n" and i > 0 else "g", i))
        elif c == "n":
            out.append(("ng" if after and after in "cgqx" else "n", i))
        elif c == "b":
            out.append(("p" if after and after in "st" else "b", i))
        else:
            out.append((c, i))
        i += 1
    return out


def syllables(word):
    """The sounds of a word in syllables: [[sound index]] over `word`, a list of (sound, place). Sounds
    before the first vowel belong to the first syllable, and those after the last to the last."""
    nuclei = [n for n, (s, _) in enumerate(word) if is_vowel(s)]
    if not nuclei:
        return []
    starts = [0]
    for a, b in zip(nuclei, nuclei[1:]):
        between = b - a - 1
        if between == 0:
            starts.append(b)
        elif between >= 2 and word[b - 1][0] in ("l", "r") and word[b - 2][0] in STOPS:
            starts.append(b - 2)
        else:
            starts.append(b - 1)
    ends = starts[1:] + [len(word)]
    return [list(range(s, e)) for s, e in zip(starts, ends)]


def heavy(word, syllable):
    nucleus = next(n for n in syllable if is_vowel(word[n][0]))
    return is_long(word[nucleus][0]) or syllable[-1] != nucleus


def stressed(word, host=None, key="", gen_of_ius=False):
    """Which syllable of a word has the stress: its index in `syllables(word)`, or None for no syllable.
    `host` is how many of the word's sounds belong to it and not to an enclitic that draws the stress."""
    all_syllables = syllables(word)
    if not all_syllables:
        return None
    if host is not None and host < len(word):
        own = [s for s in all_syllables if s[0] < host]
        return len(own) - 1 if own else None
    n = len(all_syllables)
    if n == 1 or key in FINAL_STRESS:
        return n - 1
    if n == 2 or gen_of_ius or heavy(word, all_syllables[-2]):
        return n - 2
    return n - 3


class Word:
    """A word as it is spoken: its sounds, where its syllables begin and which has the stress."""

    def __init__(self, token, code):
        form = token["form"]
        self.key = lengths.letters(form)
        self.sounds = sounds(self.key, code)
        self.stress = None
        if self.sounds is None:
            return
        enclitic = lengths.letters(token.get("enclitic") or "")         # "-que"; "-ve" is written ue here
        host = None
        if enclitic in DRAWING and self.key.endswith(enclitic) and len(self.key) > len(enclitic):
            cut = len(self.key) - len(enclitic)
            host = sum(1 for _, place in self.sounds if place < cut)
        lemma = lengths.letters(lengths.bare_lemma(token.get("lemma")))
        # Vergili, ingeni: the genitive and vocative in -i of a word in -ius or -ium keep the stress of the
        # longer form (Allen & Greenough, section 12, among the exceptions)
        short_i = lemma[-3:] in ("ius", "ium") and self.key == lemma[:-2] and token.get("gcase") in ("gen", "voc")
        self.stress = stressed(self.sounds, host, self.key, short_i)
        if len(syllables(self.sounds)) == 1 and token.get("pos") in LEANING:
            self.stress = None

    def elide(self, start, end):
        """Leave out the vowel that stands in the letters start..end of the word, and an m after it."""
        gone = [n for n, (s, place) in enumerate(self.sounds) if start <= place < end and is_vowel(s)]
        if not gone:
            return
        was = syllables(self.sounds)
        at = next(i for i, syllable in enumerate(was) if gone[0] in syllable)
        keep = [n for n in range(len(self.sounds)) if n not in gone
                and not (n > gone[-1] and self.sounds[n][0] == "m" and n == len(self.sounds) - 1)]
        if self.stress is not None:
            self.stress = None if self.stress == at else self.stress - (self.stress > at)
        self.sounds = [self.sounds[n] for n in keep]

    def parts(self):
        """[(sound, begins a stressed syllable's vowel)] in order."""
        if not self.sounds:
            return []
        all_syllables = syllables(self.sounds)
        mark = None
        if self.stress is not None and self.stress < len(all_syllables):
            mark = next(n for n in all_syllables[self.stress] if is_vowel(self.sounds[n][0]))
        return [(s, n == mark) for n, (s, _) in enumerate(self.sounds)]


#: the marks of punctuation that make a pause, the weakest first
PAUSES = ",;:.?!"
#: a dash between two words makes the shortest pause
DASHES = "\u2014\u2013"


def sentence(text, tokens, codes, scansion=(), line_ends=()):
    """What is spoken for a text: a list of ("word", Word) and ("pause", mark), mark one of , ; : . ? !
    None where a word of the text has no lengths, or the tokens are not the words of the text.

    `tokens` are rows of the app's table `token` (form, lemma, pos, gcase, enclitic), `codes` their
    lengths, and `scansion` the syllables of the text where it is verse, [start, end, kind] over `text`
    as scansion.py gives them: a syllable of kind E is elided. `line_ends` are the places in `text` where
    a line of verse ends: a short pause is made there where no mark of punctuation stands."""
    spans = [m.span() for m in re.finditer(r"\w+", text) if lengths.letters(m.group())]
    if len(spans) != len(tokens) or any(c is None for c in codes) or \
            any(lengths.letters(text[a:b]) != lengths.letters(t["form"]) for (a, b), t in zip(spans, tokens)):
        return None
    words = [Word(t, c) for t, c in zip(tokens, codes)]
    if any(w.sounds is None for w in words):
        return None
    for start, end, kind in scansion:
        if kind != "E":
            continue
        for (a, b), w in zip(spans, words):
            if a <= start < b:
                places = [i for i in range(a, b) if lengths.letters(text[i])]       # letter -> place in text
                inside = [k for k, i in enumerate(places) if start <= i < end]
                if inside:
                    w.elide(inside[0], inside[-1] + 1)
    out = []
    for n, ((a, b), w) in enumerate(zip(spans, words)):
        out.append(("word", w))
        gap = text[b:spans[n + 1][0]] if n + 1 < len(spans) else text[b:]
        marks = [ch for ch in gap if ch in PAUSES]
        if marks:
            out.append(("pause", max(marks, key=PAUSES.index)))
        elif n + 1 < len(spans) and (any(ch in DASHES for ch in gap) or any(b <= end <= b + len(gap) for end in line_ends)):
            out.append(("pause", ","))
    if not out or out[-1][0] != "pause":
        out.append(("pause", "."))
    return out


# ---------------------------------------------------------------- writing the sounds for a voice

def written(spoken):
    """The words and pauses as a voice is given them: ("word", [(sound, begins a stressed vowel)]) and
    ("pause", mark). A word of which an elision has left only consonants is not a word by itself: its
    consonants stand at the head of the next word."""
    out, carried = [], []
    for kind, x in spoken:
        if kind == "pause":
            if out and out[-1][0] == "word":
                out.append((kind, x))
            continue
        parts = carried + x.parts()
        carried = []
        if not any(is_vowel(s) for s, _ in parts):
            carried = parts
        elif parts:
            out.append(("word", parts))
    if carried:
        out.append(("word", carried))
    return out


#: eSpeak NG's names for the sounds of its Latin voice (phsource/ph_latin, dictsource/la_rules). It has no
#: diphthong ui: cui and huic are given u and the consonant i, which is one syllable as the diphthong is
ESPEAK = {"a": "a", "a:": "a:", "e": "E", "e:": "e:", "i": "I", "i:": "i:", "o": "O", "o:": "o:", "u": "U",
          "u:": "u:", "y": "y", "y:": "y:", "ae": "aI", "au": "aU", "oe": "OI", "eu": "EU", "ei": "eI", "ui": "Uj",
          "ng": "N", "kw": "kw", "gw": "gw", "ph": "p<h>", "th": "t<h>", "kh": "k<h>", "r": "R"}
#: the names of that voice's diphthongs. The voice reads the longest name it knows, so two vowels of two
#: syllables whose names make one of these together (de-us, a-it) are written with its separator between
ESPEAK_JOINED = ("aI", "aU", "OI", "EU", "eI")


def espeak(spoken):
    """The text to give eSpeak NG's Latin voice: each word in its phoneme names between [[ and ]], the
    stress marked before its vowel, a double consonant with a colon, and the marks of punctuation
    between the words for its pauses and the fall of its voice."""
    out = []
    for kind, parts in written(spoken):
        if kind == "pause":
            out[-1] += parts
            continue
        word, n = [], 0
        while n < len(parts):
            s, mark = parts[n]
            name = ESPEAK.get(s, s)
            if not is_vowel(s) and n + 1 < len(parts) and parts[n + 1][0] == s:
                word.append("R*" if s == "r" else name + ":")
                n += 1
            elif s == "r" and n and not is_vowel(parts[n - 1][0]):
                word.append("@-*")                          # as the voice's own rules write r after a consonant
            elif n and not mark and is_vowel(s) and is_vowel(parts[n - 1][0]) \
                    and ESPEAK[parts[n - 1][0]] + name in ESPEAK_JOINED:
                word.append("|" + name)                     # two vowels, not the diphthong their names spell
            else:
                word.append(("'" if mark else "") + name)
            n += 1
        out.append("[[" + "".join(word) + "]]")
    return " ".join(out)


#: the International Phonetic Alphabet, written the way eSpeak NG writes it for the neural voices that were
#: trained on its output: the stress mark stands before the vowel
IPA = {"a": "a", "a:": "aː", "e": "ɛ", "e:": "eː", "i": "ɪ", "i:": "iː", "o": "ɔ", "o:": "oː", "u": "ʊ", "u:": "uː",
       "y": "y", "y:": "yː", "ae": "aɪ", "au": "aʊ", "oe": "ɔɪ", "eu": "ɛʊ", "ei": "ɛɪ", "ui": "ʊɪ",
       "ng": "ŋ", "kw": "kw", "gw": "ɡw", "g": "ɡ", "ph": "pʰ", "th": "tʰ", "kh": "kʰ", "r": "r"}


def ipa(spoken, names=None, double=None, pauses=True):
    """The sounds in the International Phonetic Alphabet, a space between words. `names` are a voice's
    own letters where they differ from `IPA`; `double` writes a double consonant from its letter, which
    is written twice without it."""
    table = dict(IPA, **(names or {}))
    out = []
    for kind, parts in written(spoken):
        if kind == "pause":
            if pauses:
                out[-1] += parts
            continue
        word, n = [], 0
        while n < len(parts):
            s, mark = parts[n]
            name = table.get(s, s)
            if not is_vowel(s) and n + 1 < len(parts) and parts[n + 1][0] == s:
                word.append(double(name) if double else name + name)
                n += 1
            else:
                word.append(("ˈ" if mark else "") + name)
            n += 1
        out.append("".join(word))
    return " ".join(out)


def _without_breve(word):
    """A word as `lengths.marked` prints it, without the breve of a vowel the poets also have long."""
    return unicodedata.normalize("NFC", unicodedata.normalize("NFD", word).replace(lengths.BREVE, ""))


def marked_text(text, tokens, codes):
    """The text as printed, with a macron on each vowel known to be long and nothing else changed: what a
    person reads beside the sound, and what a voice that reads marked text is given. A word without
    lengths stays as printed."""
    spans = [m.span() for m in re.finditer(r"\w+", text) if lengths.letters(m.group())]
    if len(spans) != len(tokens):
        return text
    out, at = [], 0
    for (a, b), code in zip(spans, codes):
        out.append(text[at:a])
        out.append(_without_breve(lengths.marked(text[a:b], code)) if code else text[a:b])
        at = b
    out.append(text[at:])
    return "".join(out)
