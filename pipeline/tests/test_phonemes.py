"""The sounds of a sentence (roadmap R9, phonemes.py and speak.py).

The first two classes need nothing. The third reads the database that ships in the app, the fourth the
sound of the course in app/packs/readAloud, and the fifth the page of voices in studies/voices; the sixth
holds the count that heard.py makes of what a recogniser wrote. No test here runs a voice or the recogniser."""
import contextlib
import hashlib, html, json, os, re, sqlite3, sys, tempfile, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import heard
import lengths as L
import phonemes as P
import speak
import voices_page

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DB = os.path.join(ROOT, "app", "src", "main", "assets", "content.db")
PAGE = os.path.join(ROOT, "studies", "voices")
PACK = os.path.join(ROOT, "app", "packs", "readAloud", "readaloud")


def said(form, code):
    return [s for s, _ in P.sounds(L.letters(form), code)]


def token(form, **more):
    return dict({"form": form, "lemma": form, "pos": "noun", "gcase": None, "enclitic": None}, **more)


def word(form, code, **more):
    return P.Word(token(form, **more), code)


#: the names eSpeak NG's Latin voice reads, the longest first, as it reads them: a diphthong before its vowels
NAMES = re.compile(r"@-\*|R\*|[ptk]<h>|" + "|".join(P.ESPEAK_JOINED) + r"|[aeiouy]:|[a-zA-Z]:?")
NUCLEUS = re.compile("|".join(P.ESPEAK_JOINED) + r"|[aeiouy]:|[aEIOUy]")


def nuclei_read(written):
    """The vowels and diphthongs the voice reads in what it is given, word by word: it takes the longest
    name it knows, and the stress mark and the separator end a name."""
    return [[name for piece in re.split(r"['|]", word) for name in NAMES.findall(piece) if NUCLEUS.fullmatch(name)]
            for word in re.findall(r"\[\[(.+?)\]\]", written)]


def nuclei_meant(spoken):
    return [[P.ESPEAK[s][0] if s == "ui" else P.ESPEAK[s] for s, _ in parts if P.is_vowel(s)]
            for kind, parts in P.written(spoken) if kind == "word"]


def stress(form, code, **more):
    """The word in syllables, the stressed one in capitals."""
    w = word(form, code, **more)
    parts = P.syllables(w.sounds)
    return "-".join("".join(w.sounds[n][0] for n in s).upper() if i == w.stress else "".join(w.sounds[n][0] for n in s)
                    for i, s in enumerate(parts))


class SoundsTest(unittest.TestCase):
    def test_a_long_vowel_is_another_sound_than_a_short_one(self):
        self.assertEqual(said("puella", "-SS--S"), ["p", "u", "e", "l", "l", "a"])
        self.assertEqual(said("puellā", "-SS--L"), ["p", "u", "e", "l", "l", "a:"])
        self.assertEqual(said("nemo", "-L-l"), ["n", "e:", "m", "o:"])          # long, though the poets shorten it
        self.assertEqual(said("mihi", "-S-s"), ["m", "i", "h", "i"])

    def test_the_consonants_of_the_restored_pronunciation(self):
        self.assertEqual(said("Cicero", "-S-S-L"), ["k", "i", "k", "e", "r", "o:"])
        self.assertEqual(said("gens", "-L--"), ["g", "e:", "n", "s"])
        self.assertEqual(said("vir", "-S-"), ["w", "i", "r"])
        self.assertEqual(said("qui", "--L"), ["kw", "i:"])
        self.assertEqual(said("lingua", "-S---S"), ["l", "i", "ng", "gw", "a"])
        self.assertEqual(said("magnus", "-S--S-"), ["m", "a", "ng", "n", "u", "s"])
        self.assertEqual(said("gnatus", "--L-S-")[:2], ["g", "n"])                 # not at the head of a word
        self.assertEqual(said("anceps", "S--S--"), ["a", "ng", "k", "e", "p", "s"])
        self.assertEqual(said("urbs", "S---"), ["u", "r", "p", "s"])
        self.assertEqual(said("obtinet", "S--S-S-")[:3], ["o", "p", "t"])
        self.assertEqual(said("rex", "-L-"), ["r", "e:", "k", "s"])
        self.assertEqual(said("exspecto", "S---S--L"), ["e", "k", "s", "p", "e", "k", "t", "o:"])     # one s
        self.assertEqual(said("saxa", "-S-S"), ["s", "a", "k", "s", "a"])
        self.assertEqual(said("pulcher", "-S---S-")[2:5], ["l", "kh", "e"])
        self.assertEqual(said("philosophia", "--S-S-S--SS")[0], "ph")
        self.assertEqual(said("Athenas", "S--L-L-")[:3], ["a", "th", "e:"])
        # the t and the h of post-habita meet at the join of a compound: no Greek theta
        self.assertEqual(said("posthabita", "-S---S-S-L")[2:6], ["s", "t", "h", "a"])
        # rh is an r: the breath is not a sound of its own
        self.assertEqual(said("Rhenum", "--L-S-"), ["r", "e:", "n", "u", "m"])
        self.assertEqual(said("Myrrhina", "-S---S-S"), ["m", "y", "r", "r", "i", "n", "a"])
        self.assertEqual(said("suavis", "--L-S-")[:3], ["s", "w", "a:"])

    def test_i_between_vowels_is_double(self):
        self.assertEqual(said("eius", "S-S-"), ["e", "j", "j", "u", "s"])
        self.assertEqual(said("maior", "-S-S-"), ["m", "a", "j", "j", "o", "r"])
        # whatever the vowel before it: Troia, whose o the course has long (Allen & Greenough, 11.d)
        self.assertEqual(said("Troia", "--L-S"), ["t", "r", "o:", "j", "j", "a"])
        self.assertEqual(said("Pompeianum", "-S--L-L-S-")[3:7], ["p", "e:", "j", "j"])
        # but single where it begins the second part of a compound
        self.assertEqual(said("eiectus", "L-S--S-"), ["e:", "j", "e", "k", "t", "u", "s"])
        self.assertEqual(said("deiectus", "-L-S--S-")[:4], ["d", "e:", "j", "e"])
        self.assertEqual(said("biiugus", "-S-S-S-")[:4], ["b", "i", "j", "u"])
        for form, code in (("proiecit", "--L-L-S-"), ("seiungo", "-L-S--L"), ("diiudico", "-L-L-S-L"),
                           ("traiecit", "--L-L-S-"), ("praeiudicium", "--DD-L-S-SS-"), ("triiugis", "--S-S-S-"),
                           ("quadriiugis", "--S--S-S-S-")):
            sounds = said(form, code)
            self.assertEqual(sounds.count("j"), 1, form)
        self.assertEqual(said("iam", "-S-"), ["j", "a", "m"])
        self.assertEqual(said("coniunx", "-S--S--"), ["k", "o", "n", "j", "u", "ng", "k", "s"])

    def test_diphthongs(self):
        self.assertEqual(said("poenae", "-DD-DD"), ["p", "oe", "n", "ae"])
        self.assertEqual(said("aurum", "DD-S-")[0], "au")
        self.assertEqual(said("cui", "-DD"), ["k", "ui"])

    def test_a_code_that_is_not_the_words_gives_nothing(self):
        self.assertIsNone(P.sounds("puella", "-SS--"))
        self.assertIsNone(P.sounds("puella", None))

    def test_the_stress_goes_by_the_length_of_the_syllable_before_the_last(self):
        self.assertEqual(stress("amare", "S-L-S"), "a-MA:-re")
        self.assertEqual(stress("regere", "-S-S-S"), "RE-ge-re")
        self.assertEqual(stress("puella", "-SS--S"), "pu-EL-la")                  # long by its two consonants
        self.assertEqual(stress("tenebrae", "-S-S--DD"), "TE-ne-brae")            # a stop with r begins the syllable
        self.assertEqual(stress("vafri", "-S--L"), "WA-fri:")                     # and so does f with it
        self.assertEqual(stress("eius", "S-S-"), "EJ-jus")
        self.assertEqual(stress("rosa", "-S-S"), "RO-sa")
        self.assertEqual(stress("antiqua", "S--L--S"), "an-TI:-kwa")              # qu is one sound
        self.assertEqual(stress("Caesar", "-DD-S-"), "KAE-sar")

    def test_the_stress_before_an_enclitic(self):
        self.assertEqual(stress("virumque", "-S-S---S", enclitic="-que"), "wi-RUM-kwe")
        self.assertEqual(stress("armaque", "S--S--S", enclitic="-que"), "ar-MA-kwe")
        self.assertEqual(stress("itaque", "S-S--S"), "I-ta-kwe")                    # one word: therefore
        self.assertEqual(stress("mecum", "-L-S-", enclitic="-cum"), "ME:-kum")
        self.assertEqual(stress("terrave", "-S--S-S", enclitic="-ve"), "ter-RA-we")
        self.assertEqual(stress("videsne", "-S-L--S", enclitic="-ne"), "wi-DE:S-ne")

    def test_the_exceptions_of_the_grammar(self):
        self.assertEqual(stress("illic", "S--L-"), "il-LI:K")
        self.assertEqual(stress("adhuc", "S--L-"), "ad-HU:K")                       # the one such word the course has
        self.assertEqual(stress("Vergili", "-S--S-L", lemma="Vergilius", gcase="gen"), "wer-GI-li:")
        self.assertEqual(stress("Vergili", "-S--S-L", lemma="Vergilius", gcase="voc"), "wer-GI-li:")
        self.assertEqual(stress("Vergili", "-S--S-L", lemma="Vergilius", gcase="dat"), "WER-gi-li:")
        # a word in -ium keeps it too (ingeni), and the full form in -ii goes by the rule (negotii)
        self.assertEqual(stress("ingeni", "S--S-L", lemma="ingenium", gcase="gen"), "ing-GE-ni:")
        self.assertEqual(stress("negotii", "-S-L-SL", lemma="negotium", gcase="gen"), "ne-GO:-ti-i:")

    def test_a_small_word_that_leans_on_the_next_has_no_stress(self):
        self.assertIsNone(word("in", "S-", pos="adp").stress)
        self.assertIsNone(word("et", "S-", pos="cconj").stress)
        self.assertIsNone(word("si", "-L", pos="sconj").stress)
        self.assertEqual(word("non", "-L-", pos="part").stress, 0)
        self.assertEqual(word("inter", "S--S-", pos="adp").stress, 0)


class SentenceTest(unittest.TestCase):
    TEXT = "multum ille et terris"
    TOKENS = [token("multum"), token("ille"), token("et", pos="cconj"), token("terris")]
    CODES = ["-S--S-", "S--S", "S-", "-S--L-"]

    def test_prose_is_spoken_whole(self):
        spoken = P.sentence(self.TEXT, self.TOKENS, self.CODES)
        self.assertEqual(P.ipa(spoken), "mˈʊltʊm ˈɪllɛ ɛt tˈɛrriːs.")
        self.assertEqual(P.espeak(spoken), "[[m'UltUm]] [['Il:E]] [[Et]] [[t'ER*i:s]].")

    def test_the_voice_is_given_its_own_names_for_the_sounds(self):
        # r after a consonant, the n of gn, a stop with its breath: as eSpeak NG's Latin voice names them
        tokens = [token("pulchrae", pos="adj"), token("magnus", pos="adj"), token("Christus"), token("terra")]
        spoken = P.sentence("pulchrae magnus Christus terra", tokens, ["-S----DD", "-S--S-", "---S--S-", "-S--S"])
        self.assertEqual(P.espeak(spoken), "[[p'Ulk<h>@-*aI]] [[m'aNnUs]] [[k<h>@-*'IstUs]] [[t'ER*a]].")
        # and its vowels: oe, au and ei, the Greek y short and long, a long o and a long u
        tokens = [token("poena"), token("aurum"), token("deinde", pos="adv"), token("lyra"), token("Lydia"),
                  token("totum", pos="adj"), token("unus", pos="num")]
        spoken = P.sentence("poena aurum deinde lyra Lydia totum unus", tokens,
                            ["-DD-S", "DD-S-", "-DD--S", "-S-S", "-L-SS", "-L-S-", "L-S-"])
        self.assertEqual(P.espeak(spoken),
                         "[[p'OIna]] [['aURUm]] [[d'eIndE]] [[l'yRa]] [[l'y:dIa]] [[t'o:tUm]] [['u:nUs]].")

    def test_an_elided_syllable_is_not_spoken(self):
        # as scansion.py marks the line: -tum and -le are elided
        scansion = [[0, 3, "P"], [3, 6, "E"], [7, 9, "P"], [9, 11, "E"], [12, 14, "P"], [15, 18, "P"], [18, 21, "X"]]
        spoken = P.sentence(self.TEXT, self.TOKENS, self.CODES, scansion)
        self.assertEqual(P.ipa(spoken), "mˈʊlt ˈɪll ɛt tˈɛrriːs.")

    def test_a_word_elided_to_its_consonants_stands_at_the_head_of_the_next(self):
        tokens = [token("et", pos="cconj"), token("me", pos="pron"), token("ille")]
        codes = ["S-", "-L", "S--S"]
        elided = [[0, 2, "P"], [3, 5, "E"], [6, 8, "P"], [8, 10, "X"]]
        spoken = P.sentence("et me ille", tokens, codes, elided)
        self.assertEqual(P.espeak(spoken), "[[Et]] [[m'Il:E]].")
        self.assertEqual(P.ipa(spoken), "ɛt mˈɪllɛ.")
        # a comma before the elided word is a pause after the word before it
        spoken = P.sentence("et, me ille", tokens, codes, [[0, 2, "P"], [4, 6, "E"], [7, 9, "P"], [9, 11, "X"]])
        self.assertEqual(P.espeak(spoken), "[[Et]], [[m'Il:E]].")
        # and a comma after it is not a second pause
        spoken = P.sentence("et, me, ille", tokens, codes, [[0, 2, "P"], [4, 6, "E"], [8, 10, "P"], [10, 12, "X"]])
        self.assertEqual(P.espeak(spoken), "[[Et]], [[m'Il:E]].")
        self.assertEqual(P.espeak(P.sentence("et me ille", tokens, codes)), "[[Et]] [[m'e:]] [['Il:E]].")

    def test_two_vowels_side_by_side_are_not_written_as_the_voices_diphthong(self):
        # eSpeak NG reads the longest name it knows: E and U together are its diphthong EU, as in heus
        tokens = [token("deus"), token("ait", pos="verb"), token("heus", pos="intj"), token("eamus", pos="verb"),
                  token("domui"), token("cui", pos="pron"), token("poetae")]
        codes = ["-SS-", "SS-", "-DD-", "SL-S-", "-S-SL", "-DD", "-SL-DD"]
        spoken = P.sentence("deus ait heus eamus domui cui poetae", tokens, codes)
        self.assertEqual(P.espeak(spoken),
                         "[[d'E|Us]] [['a|It]] [[h'EUs]] [[E'a:mUs]] [[d'OmUi:]] [[k'Uj]] [[pO'e:taI]].")
        self.assertEqual(nuclei_read(P.espeak(spoken)), nuclei_meant(spoken))
        self.assertEqual(nuclei_read("[[d'EUs]]"), [["EU"]])                     # what the test would read without it
        # a stress mark between the two already keeps them apart, and stays
        with_que = P.sentence("meusque", [token("meusque", enclitic="-que")], ["-SS---S"])
        self.assertEqual(P.espeak(with_que), "[[mE'UskwE]].")
        # in the alphabet the page prints, a diphthong has its mark and two vowels have none
        self.assertEqual(P.ipa(spoken, voices_page.SHOWN, pauses=False).split()[4:6], ["dˈɔmʊiː", "kˈʊɪ\u032f"])

    def test_a_word_without_lengths_leaves_the_sentence_without_sounds(self):
        self.assertIsNone(P.sentence(self.TEXT, self.TOKENS, self.CODES[:3] + [None]))
        self.assertIsNone(P.sentence(self.TEXT, self.TOKENS[:3], self.CODES[:3]))           # not the words of the text
        self.assertIsNone(P.sentence(self.TEXT, self.TOKENS, self.CODES[:3] + ["-S--L"]))   # not the word's code

    def test_the_marks_of_punctuation_are_pauses(self):
        tokens = [token("veni"), token("vidi"), token("vici")]
        codes = ["-L-L", "-L-L", "-L-L"]
        self.assertEqual(P.ipa(P.sentence("Veni, vidi; vici!", tokens, codes)), "wˈeːniː, wˈiːdiː; wˈiːkiː!")
        self.assertEqual(P.ipa(P.sentence("veni — vidi vici", tokens, codes)), "wˈeːniː, wˈiːdiː wˈiːkiː.")
        # of two marks between two words the stronger one is the pause, whichever stands first
        self.assertEqual(P.ipa(P.sentence("veni, vidi?, vici", tokens, codes)), "wˈeːniː, wˈiːdiː? wˈiːkiː.")
        self.assertEqual(P.ipa(P.sentence("veni,. vidi,! vici", tokens, codes)), "wˈeːniː. wˈiːdiː! wˈiːkiː.")
        self.assertEqual(P.ipa(P.sentence("veni vidi vici", tokens, codes, line_ends=[9])), "wˈeːniː wˈiːdiː, wˈiːkiː.")
        # the end of the last line is the end of the text: a full stop, not a comma
        self.assertEqual(P.ipa(P.sentence("veni vidi vici", tokens, codes, line_ends=[9, 14])), "wˈeːniː wˈiːdiː, wˈiːkiː.")

    def test_the_text_with_its_lengths_marked_changes_no_letter(self):
        marked = P.marked_text("Veni, vidi; vici!", [token("veni"), token("vidi"), token("vici")], ["-L-L", "-L-S", None])
        self.assertEqual(marked, "Vēnī, vīdi; vici!")
        self.assertEqual(L.letters(marked), L.letters("Veni, vidi; vici!"))
        # a vowel that is short, though the poets also have it long, is printed without a mark (mihi)
        self.assertEqual(P.marked_text("mihi modo", [token("mihi"), token("modo")], ["-S-s", "-S-l"]), "mihi modō")

    def test_a_voice_of_another_language_is_given_its_own_letters(self):
        spoken = P.sentence("quinque puellae", [token("quinque"), token("puellae")], ["--L---S", "-SS--DD"])
        italian = P.ipa(spoken, speak.ITALIAN, lambda name: speak.double(name, True))
        self.assertEqual(italian, "kwˈiːŋkwɛ puˈɛllai.")
        finnish = P.ipa(spoken, speak.FINNISH, lambda name: speak.double(name, False))
        self.assertEqual(finnish, "kvˈiːŋkve puˈellai.")
        self.assertEqual(speak.double("t"), "tː")


class CourseTest(unittest.TestCase):
    """Everything the course reads aloud, as it stands in the app's database."""

    @classmethod
    def setUpClass(cls):
        db = sqlite3.connect("file:%s?mode=ro" % DB, uri=True)
        cls.texts = speak.texts_of(db)
        cls.verse = {i: n for i, n in db.execute(
            "select r.passage, count(*) from reading_token t join reading r on r.id=t.reading join passage p "
            "on p.id=r.passage where p.verse and t.line_start group by r.passage")}
        cls.sentences = db.execute("select count(*) from sentence").fetchone()[0]
        cls.prose = db.execute("select count(*) from reading r join passage p on p.id=r.passage where not p.verse").fetchone()[0]
        db.close()

    def test_every_sentence_and_every_line_has_a_name_of_its_own(self):
        names = [name for name, *_ in self.texts]
        self.assertEqual(len(names), len(set(names)))
        self.assertEqual(sum(n.startswith("s") for n in names), self.sentences)
        self.assertEqual(sum(n.startswith("r") for n in names), self.prose)
        for passage, lines in self.verse.items():
            mine = [n for n in names if n.startswith("p-%s-" % passage)]
            self.assertIn(len(mine), (lines, lines + 1), passage)      # the first line need not be marked as one
        for name in names:
            self.assertRegex(name, r"^(s\d+|r\d+|p-[a-z0-9-]+-\d+)$")

    def test_the_words_of_a_line_are_the_words_printed_in_it(self):
        for name, text, tokens, *_ in self.texts:
            self.assertEqual([L.letters(w) for w in L.line_words(text)], [L.letters(t["form"]) for t in tokens], name)

    def test_a_text_has_sounds_when_all_its_words_have_lengths_and_only_then(self):
        with_sounds = 0
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            spoken, _ = speak.spoken_of(text, tokens, scansion, line_ends)
            known = all(t["lengths"] for t in tokens)
            self.assertEqual(spoken is not None, known, name)
            if spoken:
                with_sounds += 1
                written = P.espeak(spoken)
                self.assertRegex(written, r"^(\[\[[^\[\] ]+\]\][,;:.?!]? ?)+$", name)
        self.assertGreater(with_sounds / len(self.texts), 0.88)

    def test_the_voice_reads_the_vowels_that_were_meant(self):
        # every word the voice is given, read back by the longest name as the voice reads it: the same vowels
        # and diphthongs as the sounds have, and no word without one (a word elided to its consonants)
        apart = 0
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            spoken, _ = speak.spoken_of(text, tokens, scansion, line_ends)
            if spoken is None:
                continue
            written = P.espeak(spoken)
            read = nuclei_read(written)
            self.assertEqual(read, nuclei_meant(spoken), "%s %s" % (name, written))
            self.assertTrue(all(read), "%s %s" % (name, written))
            apart += written.count("|")
        self.assertGreater(apart, 50)               # deus, meus, eum, ait: some hundred words of the course

    def test_what_is_said_of_the_recordings_in_the_voice_is_so(self):
        # LICENSE.md and the page say how much of what eSpeak NG speaks it plays from recordings in its own
        # data: every stop and fricative and the r (its phoneme tables, phsource/phonemes: WAV and addWav),
        # not the vowels nor m, n, l, w, j. Counted over what the listening page gives it, which is all that
        # eSpeak NG speaks here since the course's sound is made by another tool: the page's twenty sentences.
        recorded = {"p", "b", "t", "d", "k", "g", "f", "s", "h", "r", "ph", "th", "kh", "kw", "gw"}
        files = without = consonants = of_them = 0
        others = set()
        twenty = {name for name, _ in voices_page.TWENTY}
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            if name not in twenty:
                continue
            spoken, _ = speak.spoken_of(text, tokens, scansion, line_ends)
            mine = [s for kind, parts in P.written(spoken) if kind == "word" for s, _ in parts if not P.is_vowel(s)]
            self.assertLessEqual(set(mine), recorded | {"m", "n", "ng", "l", "w", "j"}, name)
            others |= set(mine) - recorded
            files += 1
            without += not recorded & set(mine)
            consonants += len(mine)
            of_them += sum(s in recorded for s in mine)
        self.assertEqual(files, 20)
        said_of_it = "about two thirds of the consonants spoken, in each of the twenty sentences"
        self.assertEqual(without, 0)
        self.assertAlmostEqual(of_them / consonants, 2 / 3, delta=0.03)
        # the consonants it makes without a recording are named too (the n of ng with n)
        self.assertEqual(others, {"m", "n", "ng", "l", "w", "j"})
        the_others = "its vowels and m, n, l, w and j (the v of vir and the i of iam) from tables of formants"
        with open(os.path.join(ROOT, "LICENSE.md"), encoding="utf-8") as f:
            licence = f.read()
        for said in (speak.VOICES["espeak"]["output"], licence):
            said = " ".join(said.replace("*", "").split())
            self.assertIn(said_of_it, said)
            self.assertIn(the_others, said)

    def test_a_voice_of_the_course_is_given_only_what_its_model_takes(self):
        # Kokoro drops without a word any sound that is not among those it learned, and cuts what is longer
        # than it takes in one go into pieces at the marks of punctuation: what the course gives each of its
        # voices is held against both here, and again by the voice itself when it runs (speak.py, _kokoro),
        # which also holds these sounds against the list the model came with
        self.assertEqual(speak.COURSE_VOICES, ("kokoro-it", "kokoro-it-sara"))
        given = {voice: speak.given_to(voice, DB) for voice in speak.COURSE_VOICES}
        for voice, texts in given.items():
            self.assertEqual(speak.VOICES[voice]["kind"], "kokoro")
            used = set("".join(written for _, written in texts))
            self.assertLessEqual(used, speak.KOKORO_SOUNDS, voice)
            # and the list is no wider than what is used: a sound nobody has seen the model take is not in it
            self.assertEqual(used, speak.KOKORO_SOUNDS, voice)
            longest = max(texts, key=lambda pair: len(pair[1]))
            self.assertLessEqual(len(longest[1]), speak.KOKORO_LIMIT, longest[0])
            self.assertTrue(all(written.strip() for _, written in texts))
        # the voices differ in who speaks and in nothing they are told to say
        first = given[speak.COURSE_VOICES[0]]
        self.assertGreater(len(first), 2000)
        for voice in speak.COURSE_VOICES[1:]:
            self.assertEqual(given[voice], first)
            for what in ("tool", "kind", "input", "names", "flap", "pace"):
                self.assertEqual(speak.VOICES[voice][what], speak.VOICES[speak.COURSE_VOICES[0]][what], what)
        self.assertNotEqual(*[speak.VOICES[voice]["model"] for voice in speak.COURSE_VOICES])
        # the name of what a voice was given changes with any text of it
        self.assertEqual(len(speak.stamp(first)), 16)
        self.assertNotEqual(speak.stamp(first), speak.stamp(first[:-1]))
        self.assertNotEqual(speak.stamp(first), speak.stamp(first[:-1] + [(first[-1][0], first[-1][1] + ".")]))

    def test_a_sentence_in_verse_is_given_the_ends_of_its_lines(self):
        # a line of verse that ends without a mark of punctuation ends in a pause all the same: the sentences
        # of the lessons that run over a line's end are given where their lines end
        differ = 0
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            spoken = speak.spoken_of(text, tokens, scansion, line_ends)[0]
            if line_ends and spoken is not None:
                differ += P.ipa(spoken) != P.ipa(speak.spoken_of(text, tokens, scansion, [])[0])
        self.assertGreater(differ, 3)

    def test_a_text_louder_than_a_file_holds_is_turned_down_as_a_whole(self):
        # stored as the model gives it, or at the voice's level, where that fits
        self.assertEqual(speak.levelled([0.5, -0.25, 0.0], 1.0), ([16383, -8191, 0], 1.0))
        self.assertEqual(speak.levelled([1.0, -1.7], 0.57), ([18677, -31751], 0.57))
        self.assertEqual(speak.levelled([], 0.57), ([], 0.57))
        # and where it does not, quieter, so that its loudest sample stands under the limit and none is cut flat:
        # the others keep their size beside it
        samples, level = speak.levelled([1.8, -0.9, 0.45], 0.57)
        self.assertAlmostEqual(level, 0.55, places=9)
        self.assertEqual(samples, [int(speak.CEILING * 32767), -int(speak.CEILING * 32767 / 2), int(speak.CEILING * 32767 / 4)])
        self.assertLess(max(samples), speak.LIMIT)
        samples, level = speak.levelled([-1.25], 1.0)           # whichever side of silence the loudest is
        self.assertEqual((samples, round(level, 9)), ([-int(speak.CEILING * 32767)], 0.792))

    def test_a_file_is_the_speech_without_the_silence_around_it(self):
        speech = [0] * 400 + [900] * 100 + [0] * 700           # a tenth of a second of speech in silence
        self.assertEqual(speak.trimmed(speech, 1000), speech[350:549])      # a twentieth of a second is kept
        self.assertEqual(speak.trimmed([0] * 50, 1000), [0] * 50)
        # and that is what the course's files are made of: a voice that says this, and a file that is not written
        name = next(n for n, text, tokens, scansion, ends, _ in self.texts
                    if speak.spoken_of(text, tokens, scansion, ends)[0] is not None)

        with self.quiet(speech) as kept, tempfile.TemporaryDirectory() as out:
            self.assertIsNone(speak.course(out, "espeak", only=[name], say=lambda line: None))
            self.assertEqual(os.listdir(out), [name + ".ogg"])          # and no list: it is not the course's
        self.assertEqual(kept, {name + ".ogg": speech[350:549]})

    @staticmethod
    @contextlib.contextmanager
    def quiet(speech, turned_down=None):
        """In the place of a voice and of ffmpeg: a voice that says `speech` whatever it is given, and files
        that are empty. What would have been written into each file is what the caller is handed. The text
        `turned_down`, if there is one, is the one the voice says it stored quieter than its level."""
        class Quiet:
            voice = {"tool": "none", "model": "nothing"}

            def __init__(self, name):
                pass

            def missing(self):
                return None

            def written(self, spoken, marked, plain):
                return plain

            def say(self, given):
                self.stored_at = 0.5 if given == turned_down else None
                return speech, 1000

            def pace(self):
                return 1.0

            def made_with(self):
                return "nothing at all"

        kept = {}

        def keep(path, samples, rate):
            kept[os.path.basename(path)] = samples
            open(path, "wb").close()

        speaker, write = speak.Speaker, speak.write_ogg
        speak.Speaker, speak.write_ogg = Quiet, keep
        try:
            yield kept
        finally:
            speak.Speaker, speak.write_ogg = speaker, write

    def test_the_list_of_a_voice_says_what_was_made_and_what_is_no_longer_the_course_goes(self):
        # the whole course in a voice that says one thing: what `course` writes beside the files
        speech = [0] * 100 + [speak.LIMIT, 900, -speak.LIMIT - 5] + [0] * 100
        want = [name for name, text, tokens, scansion, ends, _ in self.texts
                if speak.spoken_of(text, tokens, scansion, ends)[0] is not None]
        said = []
        loud = next(text for name, text, *_ in self.texts if name == want[700])
        with self.quiet(speech, turned_down=loud) as kept, tempfile.TemporaryDirectory() as out:
            for stale in ("s1.ogg", "r1.ogg", "p-no-such-passage-3.ogg", "notes.txt", "index.json"):
                open(os.path.join(out, stale), "wb").close()
            index = speak.course(out, "espeak", say=said.append)
            with open(os.path.join(out, "index.json"), encoding="utf-8") as f:
                self.assertEqual(json.load(f), index)
            # a file of a text the course no longer has is gone; what is no sound of the course is not touched
            self.assertEqual(sorted(os.listdir(out)), sorted([name + ".ogg" for name in want] + ["index.json", "notes.txt"]))
        self.assertEqual(sorted(kept), sorted(name + ".ogg" for name in want))
        self.assertEqual(sorted(index), sorted(LISTED))
        self.assertEqual(index["names"], want)
        self.assertEqual((index["files"], index["left_out"]), (len(want), len(self.texts) - len(want)))
        self.assertEqual((index["voice"], index["tool"], index["model"]), ("espeak", "none", "nothing"))
        self.assertEqual((index["pace"], index["level"], index["made_with"]), (1.0, 1.0, "nothing at all"))
        self.assertEqual(index["given"], speak.stamp([(name, text) for name, text, *_ in self.texts if name in set(want)]))
        self.assertEqual((index["lengths"], index["sounds"]), (L.code_version(), P.code_version()))
        # two samples of each file stand at the limit of what a file holds or beyond it, and the loudest is
        # the one furthest from silence, whichever side of it
        self.assertEqual((index["clipped"], index["loudest"]), (2 * len(want), speak.LIMIT + 5))
        self.assertEqual((index["bytes"], index["seconds"]), (0, round(len(want) * len(speak.trimmed(speech, 1000)) / 1000)))
        # and the run says how it goes: after each 500 files, with what was cut off so far, and at the end; and
        # it names a text that the voice stored quieter than its level, where it comes
        self.assertEqual(len(said), len(want) // 500 + 2)
        self.assertEqual(said[0], "500 files, 1000 samples at the limit, the loudest %d" % (speak.LIMIT + 5))
        self.assertEqual(said[1], "%s would stand above 0.99 of what a file holds: it is stored at 0.500 of what the model gives" % want[700])
        self.assertIn(", 1 turned down as a whole, ", said[-1])

    def test_an_elision_the_app_shows_is_one_the_voice_makes(self):
        elided = heard = 0
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            marks = [s for s in scansion if s[2] == "E"]
            spoken, _ = speak.spoken_of(text, tokens, scansion, line_ends)
            if not marks or spoken is None:
                continue
            whole = P.sentence(text, tokens, [t["lengths"] for t in tokens])
            count = lambda x: sum(1 for kind, w in x if kind == "word" for s, _ in w.parts() if P.is_vowel(s))
            elided += len(marks)
            heard += count(whole) - count(spoken)
            # what is left out is the word's last vowel, and an m after it, before a vowel or an h
            words = lambda x: [[s for s, _ in w.sounds] for kind, w in x if kind == "word"]
            for n, (was, now) in enumerate(zip(words(whole), words(spoken))):
                if was != now:
                    self.assertEqual(was[:len(now)], now, name)
                    self.assertIn(len(was) - len(now), (1, 2), name)
                    self.assertTrue(P.is_vowel(was[len(now)]) and was[len(now) + 1:] in ([], ["m"]), name)
                    self.assertTrue(P.is_vowel(words(whole)[n + 1][0]) or words(whole)[n + 1][0] == "h", name)
        self.assertGreater(elided, 60)              # the scanned lines the course has show some eighty
        self.assertEqual(heard, elided)


def folders_of_the_pack():
    """The folders of the pack, one for each voice it holds."""
    return sorted(name for name in os.listdir(PACK) if os.path.isdir(os.path.join(PACK, name))) if os.path.isdir(PACK) else []


#: what the list of a voice says, `index.json` in its folder: nothing more and nothing less
LISTED = ("voice", "tool", "model", "format", "pace", "level", "made_with", "unknown", "lengths", "sounds", "given",
          "clipped", "loudest", "files", "left_out", "seconds", "bytes", "names")


def sound_is_kept():
    """Whether the repository holds the sound itself. It may keep the pack's lists alone: the app's tests read
    the lists, the pack-carrying build asks for every file, and the tests of the files have nothing to hold."""
    return any(name.endswith(".ogg") for voice in folders_of_the_pack() for name in os.listdir(os.path.join(PACK, voice)))


@unittest.skipUnless(folders_of_the_pack(), "the sound of the course has not been made")
class PackTest(unittest.TestCase):
    """The sound of the course as the repository keeps it: made by `speak.py course` from this database, in
    a folder for each voice of the course."""

    @classmethod
    def setUpClass(cls):
        cls.lists = {}
        for voice in speak.COURSE_VOICES:
            with open(os.path.join(PACK, voice, "index.json"), encoding="utf-8") as f:
                cls.lists[voice] = json.load(f)
        db = sqlite3.connect("file:%s?mode=ro" % DB, uri=True)
        cls.texts = speak.texts_of(db)
        db.close()

    def test_the_pack_has_a_file_for_every_text_that_has_sounds_in_each_voice_and_no_other(self):
        want = [name for name, text, tokens, scansion, line_ends, _ in self.texts
                if speak.spoken_of(text, tokens, scansion, line_ends)[0] is not None]
        # the voices of the course, and nothing else: nothing left of a voice the course no longer has, and no
        # text of a licence (the pack is under the terms of the course)
        self.assertEqual(sorted(os.listdir(PACK)), sorted(speak.COURSE_VOICES))
        kept = sound_is_kept()
        for voice, index in self.lists.items():
            self.assertEqual(index["names"], want, voice)
            self.assertEqual(index["files"], len(want), voice)
            self.assertEqual(index["left_out"], len(self.texts) - len(want), voice)
            if kept:                        # all of it or none: a list with half the sound is a fault
                self.assertEqual(sorted(os.listdir(os.path.join(PACK, voice))),
                                 sorted([name + ".ogg" for name in want] + ["index.json"]), voice)
            else:
                self.assertEqual(os.listdir(os.path.join(PACK, voice)), ["index.json"], voice)

    def test_the_pack_is_under_the_terms_of_the_course_and_the_gpl_lies_beside_what_espeak_made(self):
        # the owner's decision of 2026-12-13 (docs/PLAN.md, decision 20): the pack, which Kokoro speaks, is
        # offered under the terms of the course, and LICENSE.md says so
        with open(os.path.join(ROOT, "LICENSE.md"), encoding="utf-8") as f:
            licence = " ".join(f.read().split())
        self.assertIn("The pack is offered under [CC BY-NC-SA 4.0](https://creativecommons.org/licenses/by-nc-sa/4.0/), "
                      "the terms of the course", licence)
        self.assertNotIn("The pack is offered under the **GNU General Public License", licence)
        # the two voices of the listening page that eSpeak NG made stay under the GPL, which asks that its text
        # go with what is given out under it: it lies beside them now, and no longer in the pack
        with open(os.path.join(PAGE, "COPYING"), "rb") as f:
            text = f.read()
        self.assertEqual(hashlib.sha256(text).hexdigest(),          # the text as eSpeak NG's own source carries it
                         "8ceb4b9ee5adedde47b31e975c1d90c73ad27b6b165a1dcd80c7c545eb65b903")
        self.assertEqual(text.decode("utf-8").split()[:7],
                         ["GNU", "GENERAL", "PUBLIC", "LICENSE", "Version", "3,", "29"])
        self.assertIn("`studies/voices/COPYING`", licence)
        self.assertFalse(os.path.exists(os.path.join(PACK, "COPYING")))

    def test_the_pack_was_made_from_these_lengths_with_the_voices_of_the_course(self):
        for voice, index in self.lists.items():
            told = speak.VOICES[voice]
            # after the course is exported again, the sound is made again: pipeline/speak.py course
            self.assertEqual(index["lengths"], L.code_version(), voice)
            # and after a change to the rules of the sounds as well
            self.assertEqual(index["sounds"], P.code_version(), voice)
            # and after any other change to what the voice is given, whichever file it comes from
            self.assertEqual(index["given"], speak.stamp(speak.given_to(voice, DB)), voice)
            self.assertEqual(index["format"], "Ogg Opus, one channel, " + speak.BITRATE, voice)
            self.assertEqual(index["voice"], voice)
            self.assertEqual(index["tool"], told["tool"], voice)        # and the version of the tool
            self.assertEqual(index["model"], told["model"], voice)
            self.assertEqual(index["pace"], told["pace"], voice)
            self.assertEqual(index["level"], told.get("level", 1.0), voice)
            self.assertEqual(index["unknown"], speak.UNKNOWN, voice)
            # the list is the one `speak.py course` writes at the end of a whole run, and it names what stood
            # between the sounds and the file
            self.assertEqual(sorted(index), sorted(LISTED), voice)
            self.assertRegex(index["made_with"], r"^onnxruntime [\d.]+, ffmpeg version \S+$", voice)
            # no sample of any file stands at the limit of what a file holds: the voice is not cut off at its loudest
            self.assertEqual(index["clipped"], 0, voice)
            # nor near it: a text that would be is turned down as a whole when the sound is made (`levelled`)
            self.assertLessEqual(index["loudest"], int(speak.CEILING * 32767), voice)
            self.assertGreater(index["loudest"], speak.LIMIT // 4, voice)

    @unittest.skipUnless(sound_is_kept(), "the repository keeps the lists of the pack without its sound")
    def test_every_file_is_a_sound_android_plays_by_itself(self):
        for voice, index in self.lists.items():
            size = 0
            for name in index["names"]:
                path = os.path.join(PACK, voice, name + ".ogg")
                with open(path, "rb") as f:
                    head = f.read(64)
                self.assertEqual(head[:4], b"OggS", name)           # the Ogg container
                self.assertIn(b"OpusHead", head, name)              # with Opus in it, which Android plays from 5.0
                self.assertEqual(head[37], 1, name)                 # one channel
                self.assertGreater(os.path.getsize(path), 1500, name)
                size += os.path.getsize(path)
            self.assertEqual(size, index["bytes"], voice)
            # the pack is a download: it is not to grow unseen. The bound is on each voice, as it was on the
            # one voice the pack had; with two voices the pack is twice as large, which the owner asked for
            self.assertLess(size, 40e6, voice)


@unittest.skipUnless(os.path.isfile(os.path.join(PAGE, "index.html")), "the page of voices has not been made")
class PageTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        with open(os.path.join(PAGE, "index.html"), encoding="utf-8") as f:
            cls.page = f.read()
        with open(os.path.join(PAGE, "measures.json"), encoding="utf-8") as f:
            cls.measures = json.load(f)

    def test_the_page_plays_files_that_lie_beside_it_and_loads_nothing_else(self):
        sounds = re.findall(r'data-sound="([^"]+)"', self.page)
        self.assertEqual(list(self.measures["voices"]), list(speak.VOICES))     # every voice was run
        self.assertEqual(self.measures["absent"], {})
        self.assertEqual(len(sounds), 20 * len(speak.VOICES))
        for name in sounds:
            self.assertRegex(name, r"^\d\d-[a-z-]+\.mp3$")
            self.assertTrue(os.path.getsize(os.path.join(PAGE, name)) > 1000, name)
        self.assertNotRegex(self.page, r"(src|href|srcset)\s*=|https?://|url\(|@import|fetch\(|XMLHttpRequest|[\"'(]//")

    def test_the_page_says_of_each_voice_what_the_script_says(self):
        # the tool, its licence, the terms of what it speaks and how it stands to the restored pronunciation:
        # after a change to any of them the page is made again
        for name, voice in speak.VOICES.items():
            for what in ("title", "tool", "tool_licence", "output", "restored"):
                self.assertTrue(html.escape(voice[what]) in self.page, name + ": " + what)

    def test_the_page_shows_each_sentence_as_the_course_has_it(self):
        db = sqlite3.connect("file:%s?mode=ro" % DB, uri=True)
        texts = {name: rest for name, *rest in speak.texts_of(db)}
        db.close()
        self.assertEqual(len(self.measures["sentences"]), 20)
        for row in self.measures["sentences"]:
            text, tokens = texts[row["name"]][:2]
            self.assertEqual(row["text"], text)
            self.assertEqual(row["marked"], P.marked_text(text, tokens, [t["lengths"] for t in tokens]))
            # the Latin as printed, letter for letter, and the marked line under it
            self.assertIn('<p class="latin">%s</p>' % html.escape(text), self.page)
            self.assertIn('<p class="marked">%s</p>' % html.escape(row["marked"]), self.page)

    def test_a_voice_asked_for_by_name_is_made_or_refused(self):
        # `page OUT --voice NAME` keeps the other voices as OUT has them: so there must be a page to keep, and
        # the voice named must be one this machine can run, or the page would lose it without a word
        quiet = lambda line: None
        missing = speak.Speaker.missing
        speak.Speaker.missing = lambda self: "its tool is not here"
        try:
            with tempfile.TemporaryDirectory() as out:
                with self.assertRaises(SystemExit) as refused:
                    voices_page.build(out, DB, say=quiet, only=["kokoro-it-sara"])
                self.assertIn("has no page yet", str(refused.exception))
                with open(os.path.join(PAGE, "measures.json"), "rb") as f, open(os.path.join(out, "measures.json"), "wb") as g:
                    g.write(f.read())
                with self.assertRaises(SystemExit) as refused:
                    voices_page.build(out, DB, say=quiet, only=["kokoro-it-sara"])
                self.assertEqual(str(refused.exception), "kokoro-it-sara cannot be run here: its tool is not here")
                self.assertEqual(os.listdir(out), ["measures.json"])        # and nothing was written
        finally:
            speak.Speaker.missing = missing

    def test_the_voices_of_the_course_were_measured_and_are_not_cut_off(self):
        # The voice of the course was once held to be one whose long vowels are longer in every pair. The owner
        # chose by ear a voice that hardly marks length (docs/PLAN.md, decision 19), so that can no longer be
        # held: what is held is that each voice of the course was measured on every pair, that the page marks
        # it as the course's, that it is not clipped, and that what the app says of its lengths is so
        rows = {name: row for row, name in re.findall(r"(<tr[^>]*><td><strong>([^<]+)</strong>.*?</tr>)", self.page, re.S)}
        self.assertEqual(list(rows), list(speak.VOICES))
        self.assertEqual([name for name, row in rows.items() if row.startswith('<tr class="used">')], list(speak.COURSE_VOICES))
        for voice in speak.COURSE_VOICES:
            chosen = self.measures["voices"][voice]
            self.assertEqual(len(chosen["pairs"]), len(voices_page.PAIRS), voice)
            self.assertGreaterEqual(len(chosen["pairs"]), 8, voice)
            self.assertEqual(chosen["clipped"], 0, voice)
            # "it holds a long vowel hardly longer than a short one" (the app's Profile): by less than a tenth
            self.assertLess(abs(chosen["long_to_short"] - 1), 0.1, voice)
        with open(os.path.join(ROOT, "app", "src", "main", "res", "values", "strings.xml"), encoding="utf-8") as f:
            self.assertIn("it holds a long vowel hardly longer than a short one", f.read())
        # a voice whose sound is stored quieter than its model gives it says so on the page
        for voice, told in speak.VOICES.items():
            self.assertEqual("level" in told, ("stored at %g of" % told.get("level", 1)) in rows[voice], voice)


class HeardTest(unittest.TestCase):
    """How what a recogniser of sounds writes is held against what a voice was given (heard.py)."""

    def test_sounds_that_are_near_each_other_count_as_one_and_length_and_stress_are_left_out(self):
        self.assertEqual(heard.folded("kwˈiːŋkwɛ puˈɛllai."), list("kwiŋkwepuellai"))
        # what the recogniser writes in its own names: a v for the w, a figure on a diphthong, a soft r
        self.assertEqual(heard.folded("kviːŋkveai5rʲ"), list("kwiŋkweair"))
        # and its names for the sounds of other languages that lie beside a sound of this one
        self.assertEqual(heard.folded("ɫʋɸʈɖɳɽɨʉχ"), list("lwftdnriuh"))
        # every sound the course gives a voice is still a sound after it
        self.assertTrue(all(heard.folded(c) for c in speak.KOKORO_SOUNDS - set(" !,.:;?ˈː")))

    def test_a_sound_counts_where_its_like_was_heard_in_its_place(self):
        given = list("brewis")
        self.assertEqual(heard.matched(given, list("brewis")), [True] * 6)
        self.assertEqual(heard.matched(given, list("breis")), [True, True, True, False, True, True])     # one left out
        self.assertEqual(heard.matched(given, list("brewi")), [True] * 5 + [False])                     # the end not spoken
        self.assertEqual(heard.matched(given, list("rewis")), [False] + [True] * 5)
        self.assertEqual(heard.matched(given, list("brevvis")).count(True), 5)                          # one changed, one added
        self.assertEqual(heard.matched(given, []), [False] * 6)
        self.assertEqual(heard.summed([("a", 6, 5, True, False), ("b", 4, 4, True, True)]),
                         {"files": 2, "sounds": 10, "heard": 90.0, "first_sound_heard": 100.0, "last_sound_heard": 50.0})
        self.assertEqual(heard.summed([]), {"files": 0, "sounds": 0})       # no file, and nothing to divide by

    @unittest.skipUnless(os.path.isfile(os.path.join(PAGE, "heard.json")), "nothing has been given to the recogniser")
    def test_what_was_heard_is_of_this_course_and_these_voices(self):
        with open(os.path.join(PAGE, "heard.json"), encoding="utf-8") as f:
            said = json.load(f)
        self.assertEqual((said["recogniser"], said["revision"], said["short"]),
                         (heard.RECOGNISER, heard.REVISION, heard.SHORT))
        self.assertEqual(list(said["course"]), list(speak.COURSE_VOICES))
        self.assertEqual(list(said["page"]), list(speak.VOICES))
        for voice in speak.COURSE_VOICES:
            given = speak.given_to(voice, DB)
            short = sum(1 for _, written in given if len(written) < heard.SHORT)
            others = len(given) - short
            # every short text was heard, and one in so many of the others
            self.assertEqual(said["course"][voice]["short"]["files"], short, voice)
            self.assertEqual(said["course"][voice]["others"]["files"], -(-others // said["every"]), voice)
            self.assertLessEqual(set(said["course"][voice]["ends_not_heard"]), {name for name, _ in given}, voice)
        for voice in speak.VOICES:
            self.assertEqual(said["page"][voice]["files"], 20, voice)


if __name__ == "__main__":
    unittest.main()
