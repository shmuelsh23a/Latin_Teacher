"""The vowel lengths of the course's words (roadmap R9, lengths.py).

The first two classes need nothing. The third reads the database that ships in the app, which is committed.
The fourth needs the downloaded sources (LATIN_SOURCES) and skips itself without them; it takes two minutes."""
import collections, contextlib, json, os, sqlite3, sys, types, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import lengths as L

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DB = os.path.join(ROOT, "app", "src", "main", "assets", "content.db")
SOURCES = os.environ.get("LATIN_SOURCES", "")
HAVE = SOURCES and os.path.isfile(os.path.join(SOURCES, "hypotactic", "data.zip")) \
    and os.path.isdir(os.path.join(SOURCES, "LASLA")) and os.path.isfile(os.path.join(SOURCES, L.LEWIS_SHORT)) \
    and os.path.isfile(os.path.join(SOURCES, L.MACRONIZER))


def word(lemma, pos="noun", infl="d1", gender="f", **more):
    """A word as a source has it, and as a row of the app's table: the same fields under both."""
    fields = dict(lemma=lemma, pos=pos, infl=infl, gender=gender, greek=False, case=None, number=None, person=None,
                  tense=None, mood=None, voice=None, vform=None, degree=None)
    fields.update(more)
    return types.SimpleNamespace(**fields)


def row(form, t, **more):
    out = dict(vars(t), form=form, gcase=t.case, enclitic=None, item=None, form_key=None)
    out.update(more)
    return out


def syllable(text, length="short", features=""):
    return {"text": text, "length": length, "features": features}


NOM, ABL, ACC = dict(case="nom", number="sg"), dict(case="abl", number="sg"), dict(case="acc", number="sg")
GEN_PL = dict(case="gen", number="pl")


def lexicon():
    """A small word list: puella and porta in a few forms, each seen five times."""
    lex = L.Lexicon()
    for key, code, t in (
            ("puella", "-SS--S", word("puella", **NOM)), ("puella", "-SS--L", word("puella", **ABL)),
            ("puellam", "-SS--S-", word("puella", **ACC)), ("puellarum", "-SS--L-S-", word("puella", **GEN_PL)),
            ("porta", "-S--S", word("porta", **NOM)), ("portam", "-S--S-", word("porta", **ACC)),
            ("uita", "-L-S", word("uita", **NOM)), ("uitarum", "-L-L-S-", word("uita", **GEN_PL))):
        for _ in range(5):
            lex.add(key, code, t)
            lex.plain[key][(code, "ok")] += 1
    return lex


class RulesTest(unittest.TestCase):
    def test_letters_ignore_marks_and_spelling(self):
        self.assertEqual(L.letters("Trōjae quī"), "troiaequi")
        self.assertEqual(L.letters("Israëlitae, vēnit"), "israelitaeuenit")

    def test_a_form_of_a_table_marks_every_long_vowel(self):
        self.assertEqual(L.code_of_marked("portā"), ("porta", "-S--L"))
        self.assertEqual(L.code_of_marked("puellae"), ("puellae", "-SS--DD"))
        self.assertEqual(L.code_of_marked("quī"), ("qui", "--L"))
        self.assertEqual(L.code_of_marked("lingua"), ("lingua", "-S---S"))

    def test_i_between_vowels_and_before_one_is_a_consonant_in_a_whole_word_only(self):
        self.assertEqual(L.code_of_marked("eius"), ("eius", "S-S-"))
        self.assertEqual(L.code_of_marked("iam"), ("iam", "-S-"))
        self.assertEqual(L.code_of_marked("iō", whole=False), ("io", "SL"))
        self.assertEqual(L.code_of_marked("iīs"), ("iis", "SL-"))

    def test_a_dictionary_leaves_vowels_bare_and_says_less(self):
        code = lambda w: L.code_of_marked(w, dictionary=True)
        self.assertEqual(code("pŏpŭlus"), ("populus", "-S-S-?-"))          # the last vowel: not known
        self.assertEqual(code("mensa"), ("mensa", "-L--?"))                # long before ns
        self.assertEqual(code("Christus"), ("christus", "---c--?-"))      # bare before two consonants
        self.assertEqual(code("jam"), ("iam", "-?-"))
        self.assertEqual(code("Mărī^a"), ("maria", "-S-l?"))               # long or short
        self.assertEqual(code("ā^grārĭus"), ("agrarius", "s--L-S?-"))      # short, the syllable either
        self.assertEqual(code("seu"), ("seu", "-DD"))
        self.assertEqual(code("mĕus"), ("meus", "-S?-"))

    def test_a_word_of_the_published_scansion(self):
        puella = {"text": "puellā", "syllables": [syllable("pu"), syllable("el", "long"), syllable("lā", "long")]}
        self.assertEqual(L.verse_word(puella), ("puella", "-SS--L", "ok"))
        qui = {"text": "quae", "syllables": [syllable("quae", "long")]}
        self.assertEqual(L.verse_word(qui), ("quae", "--DD", "ok"))
        ille = {"text": "ille", "syllables": [syllable("il", "long"), syllable("le", "elided")]}
        self.assertEqual(L.verse_word(ille)[2], "elided")
        dein = {"text": "deinde", "syllables": [syllable("dein", "long", "synizesis"), syllable("de")]}
        self.assertEqual(L.verse_word(dein)[2], "licence")
        self.assertIsNone(L.verse_word({"text": "λόγος", "syllables": [syllable("λό"), syllable("γος")]}))

    def test_one_reading_or_none(self):
        C = collections.Counter
        self.assertEqual(L.settle("puella", C({"-SS--S": 40})), "-SS--S")
        self.assertEqual(L.settle("puella", C({"-SS--S": 40, "-SS--L": 2})), "-SS--S")       # noise
        self.assertIsNone(L.settle("puella", C({"-SS--S": 40, "-SS--L": 9})))                 # two cases
        self.assertIsNone(L.settle("bona", C({"-S-S": 40, "-S-L": 9})))                         # two cases
        self.assertEqual(L.settle("uenit", C({"-S-S-": 9, "-L-S-": 1})), "-S-S-")               # once beside nine
        self.assertIsNone(L.settle("uenit", C({"-S-S-": 3, "-L-S-": 1})))

    def test_a_vowel_the_poets_use_both_ways(self):
        C = collections.Counter
        self.assertEqual(L.settle("mihi", C({"-S-S": 30, "-S-L": 9})), "-S-s")
        self.assertEqual(L.settle("nemo", C({"-L-L": 30, "-L-S": 9})), "-L-l")
        self.assertEqual(L.settle("illius", C({"S--LS-": 30, "S--SS-": 9})), "S--lS-")
        self.assertEqual(L.settle("caue", C({"-S-L": 30, "-S-S": 9})), "-S-l")
        self.assertIsNone(L.settle("mihi", C({"-S-S": 30, "-L-S": 9})))                         # not the last vowel

    def test_a_code_must_be_a_word(self):
        self.assertTrue(L.sound_code("puellae", "-SS--DD"))
        self.assertFalse(L.sound_code("puella", "-SS--"))           # too short
        self.assertFalse(L.sound_code("puella", "-SS--?"))          # a vowel not known
        self.assertFalse(L.sound_code("puella", "-SS-LS"))          # a consonant called long
        self.assertFalse(L.sound_code("puella", "DDS--S"))          # ue is no diphthong
        self.assertFalse(L.sound_code("porta", "-----"))             # no vowel at all

    def test_lengths_shown_to_a_person(self):
        self.assertEqual(L.marked("Puella", "-SS--L"), "Puellā")
        self.assertEqual(L.marked("nemo", "-L-l"), "nēmō")
        self.assertEqual(L.marked("mihi", "-S-s"), "mihĭ")
        self.assertEqual(L.marked("quid?", None), "quid?")

    def test_the_macronizers_way_of_writing(self):
        self.assertEqual(L._b_code("pu^ella_"), ("puella", "-SS--L"))
        self.assertEqual(L._b_code("mihi_^"), ("mihi", "-S-s"))
        self.assertEqual(L._b_code("jam"), ("iam", "-S-"))
        self.assertEqual(L._b_code("me^us"), ("meus", "-SS-"))

    def test_where_two_routes_differ(self):
        self.assertIsNone(L.differ("puella", "-SS--L", "-SS--L"))
        self.assertIsNone(L.differ("mihi", "-S-s", "-S-L"))                       # either
        self.assertEqual(L.differ("puella", "-SS--S", "-SS--L"), "final")
        self.assertEqual(L.differ("christus", "---S--S-", "---L--S-"), "hidden")
        self.assertEqual(L.differ("cecidi", "-S-L-L", "-S-S-L"), "other")


class FinderTest(unittest.TestCase):
    def setUp(self):
        self.lex = lexicon()
        self.find = L.Finder(self.lex, min_ending=1)

    def test_the_same_letters_are_two_words(self):
        self.assertEqual(self.find.find_token(row("puella", word("puella", **NOM))), ("-SS--S", "exact"))
        self.assertEqual(self.find.find_token(row("Puella", word("puella", **ABL))), ("-SS--L", "exact"))

    def test_a_word_nobody_knows_is_not_guessed(self):
        self.assertEqual(self.find.find_token(row("ignota", word("ignota", **NOM))), (None, "unknown"))
        self.assertEqual(self.find.find_token(row("puellabus", word("puella", case="dat", number="pl"))),
                         (None, "unknown"))

    def test_a_form_is_put_together_from_its_word_and_its_ending(self):
        # portarum: port- from portam, -arum from puellarum and uitarum
        self.assertEqual(self.find.find_token(row("portarum", word("porta", **GEN_PL))), ("-S--L-S-", "composed"))

    def test_no_form_speaks_for_a_last_syllable(self):
        # porta as an ablative: the nominative's short a says nothing, and no other ablative ends alike
        lex = L.Lexicon()
        for key, code, t in (("porta", "-S--S", word("porta", **NOM)), ("portam", "-S--S-", word("porta", **ACC))):
            for _ in range(5):
                lex.add(key, code, t)
        self.assertEqual(L.Finder(lex, min_ending=1).find_token(row("porta", word("porta", **ABL)))[0], None)

    def test_letters_alone_are_believed_only_with_the_right_ending(self):
        # the verse has ulua once, as an ablative; here it is a nominative
        self.lex.plain["ulua"][("-S--L", "ok")] += 4
        self.lex.add_tables([("d1.nom.sg", "port·a"), ("d1.abl.sg", "port·ā")])
        nominative = row("ulva", word("ulua", **NOM), item="d1.nom.sg")
        self.assertEqual(self.find.find_token(nominative), (None, "unknown"))
        ablative = row("ulva", word("ulua", **ABL), item="d1.abl.sg")
        self.assertEqual(self.find.find_token(ablative), ("-S--L", "spelling"))

    def test_the_tables_of_the_course_hold_whole_forms_and_endings(self):
        self.lex.add_tables([("hic.gen.sg", "huius"), ("d1.abl.sg", "port·ā"), ("is.acc.sg.m", "eum")])
        self.lex.plain["eum"][("SS-", "ok")] += 9
        self.lex.plain["eum"][("DD-", "ok")] += 9                        # the verse has it as one syllable too
        pronoun = word("hic", pos="pron", infl=None, gender="m", case="gen", number="sg")
        self.assertEqual(self.find.find_token(row("huius", pronoun, item="hic.gen.sg")), ("-S-S-", "table"))
        is_ = word("is", pos="pron", infl=None, gender="m", **ACC)
        self.assertEqual(self.find.find_token(row("eum", is_, item="is.acc.sg.m")), ("SS-", "table"))
        self.assertEqual(self.find.table_ending("uita", ["d1.abl.sg"]), (1, "L"))
        # mihi: short in the table, and the verse has it long as well: the table's reading, and the mark of both
        self.lex.add_tables([("ego.dat.sg", "mihi")])
        self.lex.plain["mihi"][("-S-S", "ok")] += 30
        self.lex.plain["mihi"][("-S-L", "ok")] += 20
        me = word("ego", pos="pron", infl=None, gender=None, case="dat", number="sg")
        self.assertEqual(self.find.find_token(row("mihi", me, item="ego.dat.sg")), ("-S-s", "table"))
        self.assertEqual(self.find.find_token(row("uita", word("uita", **ABL), item="d1.abl.sg")), ("-L-L", "composed"))

    def test_a_feminine_goes_by_the_first_declension_whatever_its_word_does(self):
        # bona, of bonus: the course names it by the second declension, and its ending is the first's
        self.lex.add_tables([("d1.abl.sg", "port·ā"), ("d2.abl.sg", "serv·ō")])
        bonus = lambda **case: word("bonus", pos="adj", infl="d2", **case)
        for _ in range(5):
            self.lex.add("bona", "-S-S", bonus(**NOM))
            self.lex.add("bonam", "-S-S-", bonus(**ACC))
        self.assertEqual(self.find.find_token(row("bona", bonus(**ABL), item="d2.abl.sg")), ("-S-L", "composed"))

    def test_a_few_sightings_do_not_outweigh_the_other_forms_of_the_word(self):
        # cecidi once under cado with the long i of caedo; the other forms of cado have it short
        perfect = dict(pos="verb", infl="c3", gender=None, number="sg", tense="perf", mood="ind", vform="fin")
        cado = lambda person: word("cado", person=person, **perfect)
        for _ in range(4):
            self.lex.add("cecidit", "-S-S-S-", cado("3"))
            self.lex.add("cecidisti", "-S-SS--L", cado("2"))
        self.lex.add("cecidi", "-S-L-L", cado("1"))
        self.assertEqual(self.find.find_token(row("cecidi", cado("1"))), (None, "unknown"))

    def test_the_final_o_the_later_poets_shorten_is_long(self):
        first = dict(pos="verb", infl="c2", gender=None, number="sg", person="1", tense="pres", mood="ind", vform="fin")
        for _ in range(5):
            self.lex.add("audeo", "DD-SS", word("audeo", **first))
            self.lex.add("cato", "-S-S", word("cato", infl="d3", gender="m", **NOM))
            self.lex.add("modo", "-S-S", word("modo", pos="adv", infl=None, gender=None))
        self.assertEqual(self.find.find_token(row("audeo", word("audeo", **first))), ("DD-Sl", "exact"))
        self.assertEqual(self.find.find_token(row("Cato", word("cato", infl="d3", gender="m", **NOM)))[0], "-S-l")
        self.assertEqual(self.find.find_token(row("modo", word("modo", pos="adv", infl=None, gender=None)))[0], "-S-S")

    def test_an_ending_the_table_has_long_and_the_verse_short(self):
        perfect = dict(pos="verb", infl="c4", gender=None, number="pl", person="3", tense="perf", mood="ind", vform="fin")
        self.lex.add_tables([("v.perf.3pl", "amāv·ērunt")])
        for _ in range(5):
            self.lex.add("audierunt", "DD-SS-S--", word("audio", **perfect))
        got = self.find.find_token(row("audierunt", word("audio", **perfect), item="v.perf.3pl"))
        self.assertEqual(got, ("DD-Sl-S--", "exact"))

    def test_an_enclitic_is_taken_off_first(self):
        got = self.find.find_token(row("puellaque", word("puella", **ABL), enclitic="-que"))
        self.assertEqual(got, ("-SS--L--S", "exact"))

    def test_a_line_of_verse_speaks_for_its_own_words(self):
        self.lex.lines[L.letters("porta puella est")] = [("porta", "-S--L", "ok"), ("puella", "-SS--S", "elided"),
                                                         ("est", "S--", "ok")]
        tokens = [row("porta", word("porta", **NOM)), row("puella", word("puella", **NOM)),
                  row("est", word("sum", pos="verb", infl=None, gender=None))]
        got = L.annotate(self.find, tokens, ["porta puella est"])
        self.assertEqual(got[0], ("-S--L", "line"))                 # whatever the word list says of porta
        self.assertEqual(got[1], ("-SS--S", "exact"))              # elided there: the line does not show the word
        self.assertEqual(got[2], (None, "unknown"))                # the last syllable of a line may be either
        self.assertEqual(L.annotate(self.find, tokens)[0], ("-S--S", "exact"))
        self.assertEqual(L.annotate(self.find, tokens[:2], ["porta puella est"])[0], ("-S--S", "exact"))

    def test_a_dictionary_form_the_course_says_is_two_words(self):
        # occido is to fall with a short i and to kill with a long one; the verse has the infinitive as to kill
        words = [("occido", "fall, set, die (occĭdo); kill (occīdo)", "occido, occidere"), ("porta", "gate (porta)", "porta, -ae f."),
                 ("uita", "life", "vita, -ae f.")]
        self.assertEqual(L.two_words([w[:2] for w in words]), {"occido": 3})
        infinitive = dict(pos="verb", infl="c3", gender=None, tense="pres", vform="inf")
        for _ in range(9):
            self.lex.add("occidere", "S--L-S-S", word("occido", **infinitive))
            self.lex.add("occisus", "S--L-S-", word("occido", pos="verb", infl="c3", gender="m", tense="perf",
                                                     voice="pass", vform="part", **NOM))
        ask = lambda: self.find.find_token(row("occidere", word("occido", **infinitive)))
        killed = row("occisus", word("occido", pos="verb", infl="c3", gender="m", tense="perf", voice="pass",
                                     vform="part", **NOM))
        self.assertEqual(ask(), ("S--L-S-S", "exact"))
        self.lex.add_words(words)
        self.assertEqual(ask(), (None, "unknown"))
        self.assertEqual(self.find.find_token(killed), ("S--L-S-", "exact"))       # no form of to fall
        # and an enclitic does not bring back what the word itself may not have
        and_ = row("occidereque", word("occido", **infinitive), enclitic="-que")
        self.lex.plain["occidereque"][("S--L-S-S--S", "ok")] += 5
        self.assertEqual(self.find.find_token(and_), (None, "unknown"))
        # the line it stands in still says which of the two it is
        self.lex.lines[L.letters("occidere soles")] = [("occidere", "S--S-S-S", "ok"), ("soles", "-L-L-", "ok")]
        tokens = [row("occidere", word("occido", **infinitive)),
                  row("soles", word("sol", infl="d3", gender="m", case="nom", number="pl"))]
        self.assertEqual(L.annotate(self.find, tokens, ["occidere soles"])[0], ("S--S-S-S", "line"))

    def test_two_words_the_source_tells_apart_and_the_course_cannot(self):
        # plaga, a blow, has a long a; plaga, a region, a short one: both feminine nouns
        def plaga(name, **case):
            return word("plaga", word_id=name, **case)
        acc_pl = dict(case="acc", number="pl")
        for _ in range(12):
            self.lex.add("plagas", "--S-L-", plaga("region", **acc_pl))
            self.lex.add("plagae", "--S-DD", plaga("region", case="nom", number="pl"))
        for _ in range(3):
            self.lex.add("plagas", "--L-L-", plaga("blow", **acc_pl))
        ask = lambda: self.find.find_token(row("plagae", plaga(None, case="nom", number="pl")))
        self.assertEqual(ask(), ("--S-DD", "exact"))                 # the commoner word's, until they are told apart
        self.lex.tell_apart()
        self.find = L.Finder(self.lex, min_ending=1)
        self.assertEqual(self.lex.apart, {("plaga", "nominal"): 2})
        self.assertEqual(ask(), (None, "unknown"))
        self.assertEqual(self.find.find_token(row("plagas", plaga(None, **acc_pl))), (None, "unknown"))   # either word
        self.assertEqual(self.find.find_token(row("puella", word("puella", **NOM))), ("-SS--S", "exact"))
        # a sentence that is the source's own carries the source's name for the word, and that says which
        self.assertEqual(self.find.find_token(row("plagas", plaga("blow", **acc_pl))), ("--L-L-", "exact"))
        self.assertEqual(self.find.find_token(row("plagas", plaga("region", **acc_pl))), ("--S-L-", "exact"))
        # but nothing is put together: the verse has no nominative of a blow
        self.assertEqual(self.find.find_token(row("plagae", plaga("blow", case="nom", number="pl"))), (None, "unknown"))

    def test_a_gender_tells_two_words_apart(self):
        # populus, a people, is masculine; populus, a poplar, feminine and long
        for _ in range(9):
            self.lex.add("populus", "-S-S-S-", word("populus", infl="d2", gender="m", word_id="people", **NOM))
        for _ in range(3):
            self.lex.add("populus", "-L-S-S-", word("populus", infl="d2", gender="f", word_id="poplar", **NOM))
        self.lex.tell_apart()
        self.assertEqual(self.lex.apart, {("populus", "nominal"): 1})
        people = word("populus", infl="d2", gender=None, **NOM)             # the course often leaves the gender out
        self.assertEqual(self.find.find_token(row("populus", people)), (None, "unknown"))
        self.lex.add_words([("populus", "people", "populus, -i m.")])
        self.assertEqual(self.find.find_token(row("populus", people)), ("-S-S-S-", "exact"))
        # the word list's second entry of these letters is the source's other word
        self.lex.add_words([("populus2", "poplar", "populus, -i f.")])
        poplar = word("populus2", infl="d2", gender=None, **NOM)
        self.assertEqual(self.find.find_token(row("populus", poplar)), ("-L-S-S-", "exact"))

    def test_a_line_speaks_only_for_what_its_metre_fixes(self):
        # the last syllable of a line, and a vowel before two consonants, are the word list's to say
        self.assertEqual(L.of_line("datis", "-S-S-", "-S-L-", last=True), "-S-L-")
        self.assertEqual(L.of_line("datis", "-S-S-", "-S-L-", last=False), "-S-S-")
        self.assertEqual(L.of_line("datis", "-S-S-", None, last=True), None)
        self.assertEqual(L.of_line("datis", "-S-L-", None, last=True), "-S-L-")
        self.assertEqual(L.of_line("datis", "-S-S-", None, last=False), "-S-S-")
        self.assertEqual(L.of_line("christus", "---L--S-", "---S--S-", last=False), "---S--S-")
        self.assertEqual(L.of_line("femina", "-L-S-S", "-L-S-L", last=False), "-L-S-S")
        self.assertEqual(L.of_line("mihi", "-S-L", "-S-s", last=False), "-S-L")
        notes = []
        self.lex.lines[L.letters("puella porta")] = [("puella", "-SS--L", "ok"), ("porta", "-S--L", "ok")]
        tokens = [row("puella", word("puella", **NOM)), row("porta", word("porta", **NOM))]
        got = L.annotate(self.find, tokens, ["puella porta"], notes)
        self.assertEqual(got, [("-SS--L", "line"), ("-S--S", "line")])
        self.assertEqual(len(notes), 2)
        self.assertIn("puellā in its line and puella elsewhere", notes[0])

    def test_a_line_fixes_nothing_before_two_consonants_and_these_are_told_by_sound(self):
        # x is two consonants: the word list's short vowel stands against the line's long one
        self.assertEqual(L.of_line("dixit", "-L-S-", "-S-S-", last=False), "-S-S-")
        # qu is one, ch is one, and a stop with r does not close the syllable: there the line is believed
        self.assertEqual(L.of_line("aqua", "S--S", "L--S", last=False), "S--S")
        self.assertEqual(L.of_line("machina", "-L--S-S", "-S--S-S", last=False), "-L--S-S")
        self.assertEqual(L.of_line("patris", "-L--S-", "-S--S-", last=False), "-L--S-")
        self.assertEqual(L.of_line("lingua", "-L---S", "-S---S", last=False), "-S---S")        # n and g
        self.assertEqual(L.of_line("soluit", "-L--S-", "-S--S-", last=False), "-S--S-")        # l and u, a consonant
        # a word's last consonant and the first of the next word are two as well: dederis semper
        self.assertEqual(L.of_line("dederis", "-S-S-L-", "-S-S-S-", last=False, before_consonant=True), "-S-S-S-")
        self.assertEqual(L.of_line("dederis", "-S-S-L-", "-S-S-S-", last=False), "-S-S-L-")
        self.assertEqual(L.of_line("dedere", "-S-L-S", "-S-S-S", last=False, before_consonant=True), "-S-L-S")
        self.assertEqual(L.of_line("dea", "-LS", "-SS", last=False, before_consonant=True), "-LS")   # not the last vowel
        for key, code, want in (("semper", None, True), ("iam", None, True), ("iam", "-S-", True), ("uir", "-S-", True),
                                ("ille", "S--S", False), ("honor", None, False), ("ut", None, False),
                                ("ibi", None, False), ("iulus", "SL-S-", False)):
            self.assertEqual(L.begins_with_consonant(key, code), want, key)
        self.lex.lines[L.letters("puellam porta")] = [("puellam", "-SS--L-", "ok"), ("porta", "-S--S", "ok")]
        tokens = [row("puellam", word("puella", **ACC)), row("porta", word("porta", **NOM))]
        self.assertEqual(L.annotate(self.find, tokens, ["puellam porta"], []), [("-SS--S-", "line"), ("-S--S", "line")])
        self.lex.lines[L.letters("puellam uita")] = [("puellam", "-SS--L-", "ok"), ("uita", "-L-S", "ok")]
        tokens = [row("puellam", word("puella", **ACC)), row("uita", word("uita", **NOM))]
        self.assertEqual(L.annotate(self.find, tokens, ["puellam uita"], [])[0], ("-SS--S-", "line"))  # u, a consonant
        self.lex.lines[L.letters("puellam ulua")] = [("puellam", "-SS--L-", "ok"), ("ulua", "S--S", "ok")]
        tokens = [row("puellam", word("puella", **ACC)), row("ulua", word("ulua", **NOM))]
        self.assertEqual(L.annotate(self.find, tokens, ["puellam ulua"], [])[0], ("-SS--L-", "line"))
        # the word list does not know the next word, and the line shows that it begins with a vowel
        self.lex.lines[L.letters("puellam io")] = [("puellam", "-SS--L-", "ok"), ("io", "SL", "ok")]
        tokens = [row("puellam", word("puella", **ACC)), row("io", word("io", pos="intj", infl=None, gender=None))]
        self.assertEqual(self.find.find_token(tokens[1]), (None, "unknown"))
        self.assertEqual(L.annotate(self.find, tokens, ["puellam io"], []), [("-SS--L-", "line"), ("SL", "line")])
        # the next word is elided in the line, which then does not show it: the word list says how it begins
        for _ in range(5):
            self.lex.add("iulus", "SL-S-", word("iulus", infl="d2", gender="m", **NOM))
        self.lex.lines[L.letters("puellam iulus")] = [("puellam", "-SS--L-", "ok"), ("iulus", "SL-S-", "elided")]
        tokens = [row("puellam", word("puella", **ACC)), row("iulus", word("iulus", infl="d2", gender="m", **NOM))]
        self.assertEqual(L.annotate(self.find, tokens, ["puellam iulus"], [])[0], ("-SS--L-", "line"))

    def test_a_table_form_of_two_genders_needs_the_gender(self):
        # idem, the same man, has a long i; idem, the same thing, a short one
        self.lex.add_tables([("idem.nom.sg.m", "īdem"), ("idem.nom.sg.n", "idem"),
                             ("is.gen.sg.m", "eius"), ("is.gen.sg.f", "eius"), ("is.gen.sg.n", "eius")])
        self.lex.plain["idem"][("L-S-", "ok")] += 9
        self.lex.plain["idem"][("S-S-", "ok")] += 9
        idem = lambda gender: word("idem", pos="pron", infl=None, gender=gender, **NOM)
        self.assertEqual(self.find.find_token(row("idem", idem("m"), item="idem.nom.sg.m")), ("L-S-", "table"))
        self.assertEqual(self.find.find_token(row("idem", idem("n"), item="idem.nom.sg.n")), ("S-S-", "table"))
        # the analysis gives no gender, and the item's is only the first that has the letters
        self.assertEqual(self.find.find_token(row("idem", idem(None), item="idem.nom.sg.m")), (None, "unknown"))
        eius = word("is", pos="pron", infl=None, gender=None, case="gen", number="sg")
        self.assertEqual(self.find.find_token(row("eius", eius, item="is.gen.sg.m")), ("S-S-", "table"))

    def test_a_word_without_an_ending_to_check_needs_the_verse_to_have_it_one_way_only(self):
        # pulcherrime: the vocative of the adjective thirty times, the adverb once
        self.lex.plain["pulcherrime"][("-S---S--S-S", "ok")] += 30
        self.lex.plain["pulcherrime"][("-S---S--S-L", "ok")] += 1
        self.lex.plain["bene"][("-S-S", "ok")] += 30
        adverb = lambda lemma: word(lemma, pos="adv", infl=None, gender=None)
        self.assertEqual(self.find.plain("pulcherrime"), "-S---S--S-S")          # one sighting is noise elsewhere
        self.assertEqual(self.find.find_token(row("pulcherrime", adverb("pulchre"))), (None, "unknown"))
        self.assertEqual(self.find.find_token(row("bene", adverb("bene"))), ("-S-S", "spelling"))
        # maxume: the verse has it only where it is elided, which shows nothing of its last vowel
        self.lex.plain["maxume"][("-S-S-L", "elided")] += 4
        self.assertEqual(self.find.plain("maxume"), "-S-S-L")
        self.assertEqual(self.find.find_token(row("maxume", adverb("magnus"))), (None, "unknown"))
        # under the adjective's name the verse has the vocative: that does not vouch for the adverb
        superlative = dict(pos="adj", infl="d2", gender="m", case="voc", number="sg", degree="sup")
        for _ in range(9):
            self.lex.add("pulcherrime", "-S---S--S-S", word("pulcher", **superlative))
        self.assertEqual(self.find.find_token(row("pulcherrime", adverb("pulcher"))), (None, "unknown"))
        # nihil: once in six hundred times the verse has it another way, and under its own name always this way
        self.lex.plain["nihil"][("-S-S-", "ok")] += 60
        self.lex.plain["nihil"][("-S-L-", "ok")] += 1
        for _ in range(9):
            self.lex.add("nihil", "-S-S-", word("nihil", pos="pron", infl=None, gender=None))
        nothing = word("nihil", pos="pron", infl=None, gender="n", **ACC)        # the course gives it a case
        self.assertEqual(self.find.find_token(row("nihil", nothing)), ("-S-S-", "spelling"))
        # a last vowel that the letters have both ways and the word's own name one way is believed as the
        # name has it, and marked as one the poets also have the other way (nihilo: the letters long sixty
        # times and short twenty; under the word's own name always long)
        self.lex.plain["nihilo"][("-S-S-L", "ok")] += 60
        self.lex.plain["nihilo"][("-S-S-S", "ok")] += 20
        for _ in range(30):
            self.lex.add("nihilo", "-S-S-L", word("nihilo", pos="pron", infl=None, gender=None))
        by_nothing = word("nihilo", pos="pron", infl=None, gender="n", **ABL)
        self.assertEqual(self.find.plain("nihilo"), "-S-S-l")
        self.assertEqual(self.find.find_token(row("nihilo", by_nothing)), ("-S-S-l", "spelling"))
        # and the other way about: a last vowel that the word's own name has both ways agrees with the
        # letters, which have it nearly always long (nemo)
        self.lex.plain["nemo"][("-L-L", "ok")] += 600
        self.lex.plain["nemo"][("-L-S", "ok")] += 5
        for n in range(20):
            self.lex.add("nemo", "-L-L" if n < 12 else "-L-S", word("nemo", pos="pron", infl=None, gender=None))
        nobody = word("nemo", pos="pron", infl=None, gender="m", **NOM)
        self.assertEqual(self.find.plain("nemo"), "-L-L")
        self.assertEqual(self.find.under("nemo", "nemo", "nominal"), "-L-l")
        self.assertEqual(self.find.find_token(row("nemo", nobody)), ("-L-L", "spelling"))
        # under its own name in two ways, it is not known
        for _ in range(9):
            self.lex.add("nihil", "-S-L-", word("nihil", pos="pron", infl=None, gender=None))
        self.find = L.Finder(self.lex, min_ending=1)
        self.assertEqual(self.find.find_token(row("nihil", nothing)), (None, "unknown"))

    def test_one_sighting_does_not_make_the_tables_short_ending_long(self):
        # fecerimus: once in all the verse, with the long i Catullus gives it; the table has the ending short
        futp = dict(pos="verb", infl="c3io", gender=None, number="pl", person="1", tense="futp", mood="ind", vform="fin")
        self.lex.add_tables([("v.futp.1pl", "amāv·erimus")])
        self.lex.add("fecerimus", "-L-S-L-S-", word("facio", **futp))
        self.lex.plain["fecerimus"][("-L-S-L-S-", "ok")] += 1
        ask = lambda: self.find.find_token(row("fecerimus", word("facio", **futp), item="v.futp.1pl"))
        self.assertEqual(ask(), ("-L-S-s-S-", "exact"))
        for seen, want in ((2, "-L-S-s-S-"), (3, "-L-S-L-S-")):                     # twice is few, three times is not
            self.lex.add("fecerimus", "-L-S-L-S-", word("facio", **futp))          # counted under the word itself
            self.find = L.Finder(self.lex, min_ending=1)
            self.assertEqual(ask(), (want, "exact"), seen)
        for _ in range(2):                                                        # seen often, it is believed
            self.lex.add("fecerimus", "-L-S-L-S-", word("facio", **futp))
            self.lex.plain["fecerimus"][("-L-S-L-S-", "ok")] += 1
        self.find = L.Finder(self.lex, min_ending=1)
        self.assertEqual(ask(), ("-L-S-L-S-", "exact"))

    def test_thin_evidence_is_counted_by_the_letters_and_not_before_two_consonants(self):
        futp = dict(pos="verb", infl="c3io", gender=None, number="pl", person="1", tense="futp", mood="ind", vform="fin")
        self.lex.add_tables([("v.futp.1pl", "amāv·erimus"), ("v.inf.perf", "amāv·isse")])
        # once under this word, and the letters three times in all (twice where they are elided): believed
        self.lex.add("ceperimus", "-L-S-L-S-", word("capio", **futp))
        self.lex.plain["ceperimus"][("-L-S-L-S-", "ok")] += 1
        self.lex.plain["ceperimus"][("-L-S-L-S-", "elided")] += 2
        got = self.find.find_token(row("ceperimus", word("capio", **futp), item="v.futp.1pl"))
        self.assertEqual(got, ("-L-S-L-S-", "exact"))
        # once under this word, and the letters twice in all: that is still few
        self.lex.add("iecerimus", "-L-S-L-S-", word("iacio", **futp))
        self.lex.plain["iecerimus"][("-L-S-L-S-", "ok")] += 1
        self.lex.plain["iecerimus"][("-L-S-L-S-", "elided")] += 1
        got = self.find.find_token(row("iecerimus", word("iacio", **futp), item="v.futp.1pl"))
        self.assertEqual(got, ("-L-S-s-S-", "exact"))
        # the letters alone, under no word: they do not end as the table has the ending, and are not believed
        self.lex.plain["egerimus"][("-L-S-L-S-", "ok")] += 5
        got = self.find.find_token(row("egerimus", word("ago", **dict(futp, infl="c3")), item="v.futp.1pl"))
        self.assertEqual(got, (None, "unknown"))
        # desisse, for desiisse: before two consonants the metre did not make the vowel long, and the mark stands
        inf = dict(pos="verb", infl="c3", gender=None, tense="perf", vform="inf")
        self.lex.add("desisse", "-L-L--S", word("desino", **inf))
        self.lex.plain["desisse"][("-L-L--S", "ok")] += 1
        got = self.find.find_token(row("desisse", word("desino", **inf), item="v.inf.perf"))
        self.assertEqual(got, ("-L-L--S", "exact"))

    def test_the_letters_do_not_vouch_for_a_word_they_were_seen_as_once(self):
        # cecidi once under cado with the long i of caedo, and nowhere else: the letters are that one sighting
        perfect = dict(pos="verb", infl="c3", gender=None, number="sg", tense="perf", mood="ind", vform="fin")
        cado = lambda person: word("cado", person=person, **perfect)
        for _ in range(4):
            self.lex.add("cecidit", "-S-S-S-", cado("3"))
            self.lex.add("cecidisti", "-S-SS--L", cado("2"))
        self.lex.add("cecidi", "-S-L-L", cado("1"))
        self.lex.plain["cecidi"][("-S-L-L", "ok")] += 1
        self.assertEqual(self.find.find_token(row("cecidi", cado("1"))), (None, "unknown"))

    def test_two_words_are_told_apart_across_the_parts_of_speech_the_app_folds(self):
        # remus, an oar, and Remus: the source calls one a noun and the other a proper noun, the app both nouns
        for _ in range(5):
            self.lex.add("remus", "-L-S-", word("remus", infl="d2", gender="m", word_id="oar", **NOM))
            self.lex.add("remus", "-S-S-", word("remus", pos="propn", infl="d2", gender="m", word_id="Remus", **NOM))
        self.lex.tell_apart()
        self.assertEqual(self.lex.apart, {("remus", "nominal"): 1})
        noun = word("remus", infl="d2", gender="m", **NOM)
        self.assertEqual(self.find.find_token(row("Remus", noun)), (None, "unknown"))
        self.assertEqual(self.find.find_token(row("Remus", word("remus", infl="d2", gender="m", word_id="Remus", **NOM))),
                         ("-S-S-", "exact"))
        # a second entry of the course's word list (remus2) is the same letters in the source
        second = word("remus2", infl="d2", gender="m", **NOM)
        self.assertEqual(self.find.find_token(row("remus", second)), (None, "unknown"))
        self.assertEqual(self.find.find_token(row("remus", word("remus2", infl="d2", gender="m", word_id="oar", **NOM))),
                         ("-L-S-", "exact"))

    def test_a_long_vowel_printed_in_a_short_syllable_is_a_slip(self):
        slip = {"text": "lībēre", "syllables": [syllable("lī", "short"), syllable("bē", "long"), syllable("re")]}
        self.assertEqual(L.verse_word(slip), ("libere", "-L-L-S", "licence"))

    def test_a_length_that_contradicts_the_scansion_shown_is_left_not_known(self):
        text = "Arma virumque cano"
        syllables = [[0, 2, "P"], [2, 4, "S"], [5, 7, "S"], [7, 10, "P"], [10, 13, "S"], [14, 16, "S"], [16, 18, "N"]]
        for key, code in (("arma", "S--L"), ("uirumque", "-S-S---S"), ("cano", "-S-L")):
            self.lex.plain[key][(code, "ok")] += 5
        tokens = [row(f, word(f, pos="adv", infl=None, gender=None)) for f in ("Arma", "virumque", "cano")]
        notes = []
        got = L.annotate_checked(self.find, tokens, [], [(text, syllables)], notes)
        self.assertEqual([code for code, _ in got], [None, "-S-S---S", "-S-L"])
        self.assertEqual(len(notes), 1)
        self.assertIn("Arma as S--L contradicts the scansion (S)", notes[0])

    def test_what_cannot_be_read_aloud_is_not_known(self):
        number = word("cx", pos="num", infl=None, gender=None)
        self.assertEqual(self.find.find_token(row("cx", number)), (None, "unknown"))
        self.lex.plain["cn"][("--", "ok")] += 9                      # Cn. for Gnaeus: the letters are not the word
        self.assertEqual(self.find.find_token(row("Cn", word("cn", pos="propn", infl=None, gender="m"))), (None, "unknown"))
        self.lex.plain["ui"][("-L", "ok")] += 9
        self.assertEqual(self.find.find_token(row("vi", word("ui", pos="num", infl=None, gender=None))), (None, "unknown"))
        self.assertEqual(self.find.find_token(row("vi", word("uis", pos="adv", infl=None, gender=None)))[0], "-L")

    def test_lengths_are_held_against_the_scansion_shown(self):
        text, forms = "Arma virumque cano", ["Arma", "virumque", "cano"]
        syllables = [[0, 2, "P"], [2, 4, "S"], [5, 7, "S"], [7, 10, "P"], [10, 13, "S"], [14, 16, "S"], [16, 18, "N"]]
        good = ["S--S", "-S-S---S", "-S-L"]
        self.assertEqual(L.against_scansion(text, syllables, forms, good), [])
        self.assertEqual(L.against_scansion(text, syllables, forms, ["S--L", "-S-S---S", "-S-S"]),
                         [(0, 3, "S"), (2, 3, "N")])
        self.assertEqual(L.against_scansion(text, syllables, forms, [None, "-S-S---S", "-S-l"]), [])
        self.assertIsNone(L.against_scansion(text, syllables, forms[:2], good[:2]))

    def test_the_macronizers_list_is_asked_by_word_and_morphology(self):
        listed = {"puella": [("n-s---fn-", "puella", "-SS--S"), ("n-s---fb-", "puella", "-SS--L")],
                  "uita": [("n-s---fn-", "uita", "-L-S"), ("v2spma---", "uito", "-L-L")]}
        self.assertEqual(L.find_b(listed, row("puella", word("puella", **ABL))), ("-SS--L", "list"))
        self.assertEqual(L.find_b(listed, row("uita", word("uita", **NOM))), ("-L-S", "list"))
        self.assertEqual(L.find_b(listed, row("puella", word("puella", case="voc", number="pl"))), (None, "ambiguous"))
        self.assertEqual(L.find_b(listed, row("porta", word("porta", **NOM))), (None, "absent"))


class CourseTest(unittest.TestCase):
    """The lengths as they stand in the app's database."""

    @classmethod
    def setUpClass(cls):
        cls.cells, cls.course = L.read_course(DB)
        cls.tokens = [t for _, tokens, _ in cls.course for t in tokens]
        with contextlib.closing(sqlite3.connect(DB)) as db:
            cls.report = json.loads(dict(db.execute("select key, value from meta"))["report"])
            cls.scanned = {i: [(text, [s for line in json.loads(verse) for s in line["syllables"]])]
                           for i, text, verse in db.execute("select id, text, verse from sentence where verse is not null")}
            cls.scanned.update((i, [(x["text"], x.get("syllables", [])) for x in json.loads(lines)])
                               for i, lines in db.execute("select id, lines from passage where lines is not null"))

    def test_every_code_fits_its_word(self):
        for t in self.tokens:
            if t["lengths"] is not None:
                self.assertTrue(L.sound_code(L.letters(t["form"]), t["lengths"]), (t["form"], t["lengths"]))

    def test_most_words_are_known_and_the_count_is_the_reports(self):
        known = sum(t["lengths"] is not None for t in self.tokens)
        whole = sum(all(t["lengths"] is not None for t in tokens) for _, tokens, _ in self.course)
        self.assertEqual(self.report["vowel_lengths"]["words"], len(self.tokens))
        self.assertEqual(self.report["vowel_lengths"]["known"], known)
        self.assertEqual(self.report["vowel_lengths"]["whole"], whole)
        self.assertEqual(self.report["vowel_lengths"]["texts"], len(self.course))
        self.assertGreater(known / len(self.tokens), 0.97)
        self.assertGreater(whole / len(self.course), 0.88)

    def test_the_database_was_made_by_this_state_of_the_code(self):
        # after a change to lengths.py the course is exported again: pipeline/export_app.py
        self.assertEqual(self.report["vowel_lengths"]["code"], L.code_version())

    def test_no_adverb_has_the_short_e_of_an_adjectives_vocative(self):
        # The letters of fortissime are the adverb, with a long e, and the vocative of the adjective, with a
        # short one; the verse has the vocative far oftener, and letters alone cannot tell (the review of
        # step 1: docs/reports/roadmap-r9.md). So an adverb in -e made from an adjective is long, or not
        # known. The adverbs whose e is short are few, and are written here.
        short = {"bene", "male", "saepe", "forte", "facile", "prope", "nempe", "inde", "unde", "deinde", "quoque",
                 "usque", "undique", "ubique", "utrimque", "denique", "neque", "namque", "nonne", "fortasse"}
        with contextlib.closing(sqlite3.connect(DB)) as db:
            rows = db.execute("select form, lengths, enclitic from token where pos = 'adv' union all "
                              "select form, lengths, enclitic from reading_token where pos = 'adv'").fetchall()
        adverbs = []
        for form, code, enclitic in rows:
            key, enclitic = L.letters(form), L.letters(enclitic or "")
            if enclitic and key.endswith(enclitic) and len(key) > len(enclitic):
                key, code = key[:-len(enclitic)], code and code[:-len(enclitic)]
            if key.endswith("e") and not key.endswith(("ae", "oe")) and key not in short:
                adverbs.append((key, code))
        superlatives = [code for key, code in adverbs if key.endswith(("issime", "errime", "illime"))]
        self.assertGreater(len(adverbs), 100)
        self.assertGreater(len(superlatives), 3)
        self.assertTrue(any(superlatives))
        for key, code in adverbs:
            self.assertIn(code and code[-1], (None, "L"), key)

    def test_the_nominative_in_a_is_short_and_the_ablative_long(self):
        # In prose the case decides. In a scanned line the line decides, and the test below holds it. The
        # one word it decides against the course is *femina* in Ovid, Ars 3.23, which the course's analysis
        # calls an ablative and which is a nominative there, as the line has it: a fault of the analysis,
        # reported in docs/reports/roadmap-r9.md.
        seen, by_line = collections.Counter(), []
        for t in self.tokens:
            if t.get("item") in ("d1.nom.sg", "d1.abl.sg") and t["form"].endswith("a") and t["lengths"]:
                want = "Ss" if t["item"] == "d1.nom.sg" else "Ll"
                if t["lengths"][-1] not in want and t["sentence"] in self.scanned:
                    by_line.append(t["form"])
                    continue
                self.assertIn(t["lengths"][-1], want, (t["form"], t["item"], t["lengths"], t["sentence"]))
                seen[t["item"]] += 1
        self.assertGreater(seen["d1.nom.sg"], 300)
        self.assertGreater(seen["d1.abl.sg"], 80)
        self.assertEqual(by_line, ["femina"])

    def test_no_length_contradicts_the_scansion_the_app_shows(self):
        checked = 0
        for of, tokens, lines in self.course:
            at = 0
            for text, syllables in self.scanned[of] if lines else []:
                n = len(L.line_words(text))
                part, at = tokens[at:at + n], at + n
                faults = L.against_scansion(text, syllables, [t["form"] for t in part], [t["lengths"] for t in part])
                self.assertEqual(faults, [], text)
                checked += bool(syllables)
        self.assertGreater(checked, 200)    # 153 sentences in verse and 72 scanned lines of the passages

    def test_the_sources_of_the_lengths_are_credited(self):
        for module in ("hypotactic", "lasla", "lewis-short"):
            self.assertIn(module, self.report["modules"])


@unittest.skipUnless(HAVE, "sources of the vowel lengths not downloaded")
class SourcesTest(unittest.TestCase):
    """A word list that has not seen the course's own lines of verse."""

    @classmethod
    def setUpClass(cls):
        cls.cells, cls.course, words = L.read_course(DB, words=True)
        cls.lex = L.build_lexicon(SOURCES, hold_out={L.letters(text) for _, _, lines in cls.course for text in lines})
        cls.lex.add_tables(cls.cells)
        cls.lex.add_words(words)
        cls.find = L.Finder(cls.lex)

    def test_the_two_sources_are_laid_over_one_another(self):
        self.assertGreater(self.lex.words, 1000000)
        self.assertGreater(self.lex.matched, 400000)
        self.assertGreater(len(self.lex.dictionary), 40000)

    def test_puella_in_two_cases(self):
        puella = word("puella", **NOM)
        self.assertEqual(self.find.find_token(row("puella", puella)), ("-SS--S", "exact"))
        self.assertEqual(self.find.find_token(row("puella", word("puella", **ABL))), ("-SS--L", "exact"))

    def test_words_of_unseen_lines_agree_with_their_scansion(self):
        got = L.check_lines(self.find, self.course)
        wrong = got.get("long in a short place", 0) + got.get("short in a long place", 0) + got.get("other", 0)
        self.assertGreater(got["words"], 1500)
        self.assertLess(wrong / got["vowels"], 0.005, got["examples"])

    def test_forms_put_together_agree_with_the_verse(self):
        got = L.hold_out(self.lex, self.find, every=7)
        self.assertGreater(got["answered"], 2000)
        self.assertLess(len(got["wrong"]) / got["answered"], 0.01, got["wrong"])

    def test_the_two_routes_seldom_differ(self):
        listed = L.read_macronizer(SOURCES)
        both = apart = 0
        for _, tokens, _ in self.course:
            for t in tokens:
                a, b = t["lengths"], L.find_b(listed, t)[0]
                if a and b:
                    both += 1
                    apart += L.differ(L.letters(t["form"]), a, b) in ("final", "other")
        self.assertGreater(both, 17000)
        self.assertLess(apart / both, 0.005)


if __name__ == "__main__":
    unittest.main()
