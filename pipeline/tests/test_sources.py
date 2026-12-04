"""Tests that need the downloaded sources (fetch_sources.sh). Set LATIN_SOURCES to
their folder; without it these are skipped."""
import os, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from latin.model import Token

SOURCES = os.environ.get("LATIN_SOURCES", "")
WORDS = os.path.join(SOURCES, "whitaker", "whitakers-words")
GRAMMAR = os.path.join(SOURCES, "ag", "alpheios")


@unittest.skipUnless(SOURCES and os.path.isdir(WORDS), "dictionary not downloaded")
class DictionaryTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        from latin.words import Words
        cls.W = Words(WORDS)

    def readings(self, form):
        return {(r.lemma, r.case, r.number, r.tense, r.mood, r.vform) for r in self.W.analyse(form)}

    def test_a_verb_form_with_one_reading(self):
        self.assertEqual(self.readings("amat"), {("amo", None, "sg", "pres", "ind", "fin")})

    def test_an_ambiguous_noun_form(self):
        cases = {(c, n) for _, c, n, *_ in self.readings("puellae")}
        self.assertEqual(cases, {("gen", "sg"), ("dat", "sg"), ("loc", "sg"), ("nom", "pl"), ("voc", "pl")})

    def test_sum_and_irregulars(self):
        self.assertIn(("sum", None, "pl", "pres", "ind", "fin"), self.readings("sunt"))
        self.assertIn(("fero", None, "sg", "perf", "ind", "fin"), self.readings("tulit"))
        self.assertIn(("possum", None, "sg", "pres", "ind", "fin"), self.readings("potest"))

    def test_classes(self):
        classes = {r.lemma: r.entry.infl for w in ("capit", "regis", "urbium", "manibus", "rei", "audit")
                   for r in self.W.analyse(w)}
        self.assertEqual(classes["capio"], "c3io")
        self.assertEqual(classes["rex"], "d3")
        self.assertEqual(classes["urbs"], "d3i")
        self.assertEqual(classes["manus"], "d4")
        self.assertEqual(classes["res"], "d5")
        self.assertEqual(classes["audio"], "c4")

    def test_enclitic(self):
        self.assertIn("que", {r.enclitic for r in self.W.analyse("populusque") if r.lemma == "populus"})

    def test_agreement_with_an_annotation(self):
        from latin.words import agrees
        token = Token("regis", "rex", "noun", case="gen", number="sg")
        self.assertTrue(any(agrees(r, token) for r in self.W.analyse("regis")))
        wrong = Token("regis", "rex", "noun", case="abl", number="sg")
        self.assertFalse(any(agrees(r, wrong) for r in self.W.analyse("regis") if r.lemma == "rex"))


@unittest.skipUnless(SOURCES and os.path.isdir(GRAMMAR), "grammar not downloaded")
class GrammarTest(unittest.TestCase):
    def test_examples_carry_section_translation_and_citation(self):
        from latin.sources import ag
        examples = list(ag.read(GRAMMAR))
        self.assertGreater(len(examples), 2500)
        one = next(e for e in examples if e.plain.startswith("Est mihi domi pater"))
        self.assertTrue(one.section.startswith("373"))
        self.assertEqual(one.citation, "Ecl. 3.33")
        self.assertEqual(one.focus, ["mihi"])
        self.assertIn("father at home", one.english)
        self.assertIn("ī", one.latin)          # macrons kept


if __name__ == "__main__":
    unittest.main()


@unittest.skipUnless(SOURCES and os.path.isdir(os.path.join(SOURCES, "UD_Latin-PROIEL")), "PROIEL not downloaded")
class ProielOrderTest(unittest.TestCase):
    def test_books_come_in_reading_order_across_the_three_files(self):
        from latin.sources import proiel
        chapters = []
        for s in proiel.read(os.path.join(SOURCES, "UD_Latin-PROIEL")):
            if s.ref.startswith("MATT "):
                ch = int(s.ref.split(" ")[1].split(".")[0])
                if not chapters or chapters[-1] != ch:
                    chapters.append(ch)
        # chapters 5 and 6 are in the dev and test files; they must sit between 4 and 7
        self.assertEqual(chapters[:28], list(range(1, 29)))
