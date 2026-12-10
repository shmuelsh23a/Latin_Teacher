"""The sounds of a sentence (roadmap R9, phonemes.py and speak.py).

The first two classes need nothing. The third reads the database that ships in the app, the fourth the
sound of the course in app/packs/readAloud, and the fifth the page of voices in studies/voices; no test
here runs a voice."""
import hashlib, html, json, os, re, sqlite3, sys, tempfile, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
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
        # not the vowels nor m, n, l, w, j. Counted over what the course gives it.
        recorded = {"p", "b", "t", "d", "k", "g", "f", "s", "h", "r", "ph", "th", "kh", "kw", "gw"}
        files = without = consonants = of_them = 0
        others = set()
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            spoken, _ = speak.spoken_of(text, tokens, scansion, line_ends)
            if spoken is None:
                continue
            mine = [s for kind, parts in P.written(spoken) if kind == "word" for s, _ in parts if not P.is_vowel(s)]
            self.assertLessEqual(set(mine), recorded | {"m", "n", "ng", "l", "w", "j"}, name)
            others |= set(mine) - recorded
            files += 1
            without += not recorded & set(mine)
            consonants += len(mine)
            of_them += sum(s in recorded for s in mine)
        said_of_it = "about two thirds of the consonants spoken, in all but two of the {:,} files".format(files)
        self.assertEqual(without, 2)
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

    def test_a_sentence_in_verse_is_given_the_ends_of_its_lines(self):
        # a line of verse that ends without a mark of punctuation ends in a pause all the same: the sentences
        # of the lessons that run over a line's end are given where their lines end
        differ = 0
        for name, text, tokens, scansion, line_ends, _ in self.texts:
            spoken = speak.spoken_of(text, tokens, scansion, line_ends)[0]
            if line_ends and spoken is not None:
                differ += P.ipa(spoken) != P.ipa(speak.spoken_of(text, tokens, scansion, [])[0])
        self.assertGreater(differ, 3)

    def test_a_file_is_the_speech_without_the_silence_around_it(self):
        speech = [0] * 400 + [900] * 100 + [0] * 700           # a tenth of a second of speech in silence
        self.assertEqual(speak.trimmed(speech, 1000), speech[350:549])      # a twentieth of a second is kept
        self.assertEqual(speak.trimmed([0] * 50, 1000), [0] * 50)
        # and that is what the course's files are made of: a voice that says this, and a file that is not written
        name = next(n for n, text, tokens, scansion, ends, _ in self.texts
                    if speak.spoken_of(text, tokens, scansion, ends)[0] is not None)

        class Quiet:
            voice = {"tool": "none"}

            def __init__(self, name):
                pass

            def missing(self):
                return None

            def written(self, spoken, marked, plain):
                return plain

            def say(self, given):
                return speech, 1000

        kept = {}

        def keep(path, samples, rate):
            kept[os.path.basename(path)] = samples
            open(path, "wb").close()

        speaker, write = speak.Speaker, speak.write_ogg
        speak.Speaker, speak.write_ogg = Quiet, keep
        try:
            with tempfile.TemporaryDirectory() as out:
                self.assertIsNone(speak.course(out, "espeak", only=[name], say=lambda line: None))
                self.assertEqual(os.listdir(out), [name + ".ogg"])          # and no list: it is not the course's
        finally:
            speak.Speaker, speak.write_ogg = speaker, write
        self.assertEqual(kept, {name + ".ogg": speech[350:549]})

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


def sound_is_kept():
    """Whether the repository holds the sound itself. It may keep the pack's list alone: the app's tests read
    the list, the pack-carrying build asks for every file, and the tests of the files have nothing to hold."""
    return os.path.isdir(PACK) and any(name.endswith(".ogg") for name in os.listdir(PACK))


@unittest.skipUnless(os.path.isfile(os.path.join(PACK, "index.json")), "the sound of the course has not been made")
class PackTest(unittest.TestCase):
    """The sound of the course as the repository keeps it: made by `speak.py course` from this database."""

    @classmethod
    def setUpClass(cls):
        with open(os.path.join(PACK, "index.json"), encoding="utf-8") as f:
            cls.index = json.load(f)
        db = sqlite3.connect("file:%s?mode=ro" % DB, uri=True)
        cls.texts = speak.texts_of(db)
        db.close()

    def test_the_pack_has_a_file_for_every_text_that_has_sounds_and_no_other(self):
        want = [name for name, text, tokens, scansion, line_ends, _ in self.texts
                if speak.spoken_of(text, tokens, scansion, line_ends)[0] is not None]
        self.assertEqual(self.index["names"], want)
        self.assertEqual(self.index["files"], len(want))
        self.assertEqual(self.index["left_out"], len(self.texts) - len(want))
        if sound_is_kept():                 # all of it or none: the list with half the sound is a fault
            self.assertEqual(sorted(os.listdir(PACK)),
                             sorted([name + ".ogg" for name in want] + ["COPYING", "index.json"]))
        else:
            self.assertEqual(sorted(set(os.listdir(PACK)) - {"COPYING"}), ["index.json"])

    def test_the_sound_has_its_licence_beside_it(self):
        # the files are offered under the GPL, version 3 or later (LICENSE.md, "The reading aloud"), and the
        # GPL asks that its text go with what is given out under it: the folder is what a build takes in
        if not sound_is_kept():
            self.skipTest("the repository keeps the pack's list alone")
        with open(os.path.join(PACK, "COPYING"), "rb") as f:
            text = f.read()
        self.assertEqual(hashlib.sha256(text).hexdigest(),          # the text as eSpeak NG's own source carries it
                         "8ceb4b9ee5adedde47b31e975c1d90c73ad27b6b165a1dcd80c7c545eb65b903")
        self.assertEqual(text.decode("utf-8").split()[:7],
                         ["GNU", "GENERAL", "PUBLIC", "LICENSE", "Version", "3,", "29"])
        with open(os.path.join(ROOT, "LICENSE.md"), encoding="utf-8") as f:
            licence = " ".join(f.read().split())
        self.assertIn("The pack is offered under the **GNU General Public License, version 3 or later**", licence)
        self.assertIn("`app/packs/readAloud/readaloud/COPYING`", licence)

    def test_the_pack_was_made_from_these_lengths_with_the_voice_of_the_course(self):
        # after the course is exported again, the sound is made again: pipeline/speak.py course
        self.assertEqual(self.index["lengths"], L.code_version())
        # and after a change to the rules of the sounds as well
        self.assertEqual(self.index["sounds"], P.code_version())
        self.assertEqual(self.index["rate"], speak.RATE)
        self.assertEqual(self.index["format"], "Ogg Opus, one channel, " + speak.BITRATE)
        self.assertEqual(self.index["voice"], speak.VOICE)
        self.assertEqual(self.index["tool"], speak.VOICES[speak.VOICE]["tool"])     # and the version of the tool
        self.assertEqual(self.index["unknown"], speak.UNKNOWN)

    @unittest.skipUnless(sound_is_kept(), "the repository keeps the list of the pack without its sound")
    def test_every_file_is_a_sound_android_plays_by_itself(self):
        size = 0
        for name in self.index["names"]:
            path = os.path.join(PACK, name + ".ogg")
            with open(path, "rb") as f:
                head = f.read(64)
            self.assertEqual(head[:4], b"OggS", name)           # the Ogg container
            self.assertIn(b"OpusHead", head, name)              # with Opus in it, which Android plays from 5.0
            self.assertEqual(head[37], 1, name)                 # one channel
            self.assertGreater(os.path.getsize(path), 1500, name)
            size += os.path.getsize(path)
        self.assertEqual(size, self.index["bytes"])
        self.assertLess(size, 40e6)                             # the pack is a download: it is not to grow unseen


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

    def test_the_voice_of_the_course_is_one_whose_long_vowels_are_longer(self):
        chosen = self.measures["voices"][speak.VOICE]
        self.assertEqual(len(chosen["pairs"]), len(voices_page.PAIRS))
        self.assertGreaterEqual(len(chosen["pairs"]), 8)
        self.assertEqual(chosen["pairs_longer"], len(chosen["pairs"]))
        self.assertEqual(chosen["clipped"], 0)


if __name__ == "__main__":
    unittest.main()
