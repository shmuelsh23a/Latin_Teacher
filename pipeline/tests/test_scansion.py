"""The scansion checks. The first class needs nothing; the second needs the downloaded
sources (LATIN_SOURCES) and skips itself without them."""
import os, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
import scansion as S

SOURCES = os.environ.get("LATIN_SOURCES", "")
HAVE = SOURCES and os.path.isfile(os.path.join(SOURCES, "hypotactic", "data.zip")) \
    and os.path.isdir(os.path.join(SOURCES, "macronizer", "repo"))


def syl(text, length, word, last, features=""):
    return {"text": text, "length": length, "word": word, "last": last, "features": features}


class RulesTest(unittest.TestCase):
    def test_feet_of_a_hexameter(self):
        self.assertEqual(S.feet("hexameter", "LSSLSSLLLLLSSLL"), [3, 3, 2, 2, 3, 2])
        self.assertEqual(S.feet("hexameter", "LLLLLLLLLSSLL"), [2, 2, 2, 2, 3, 2])
        self.assertIsNone(S.feet("hexameter", "LSLLSSLLLLLSSLL"))        # a foot of long, short
        self.assertIsNone(S.feet("hexameter", "LSSLSSLLLLLSSL"))         # a syllable short of six feet

    def test_feet_of_a_pentameter(self):
        self.assertEqual(S.feet("pentameter", "LSSLSSLLSSLSSL"), [3, 3, 1, 3, 3, 1])
        self.assertEqual(S.feet("pentameter", "LLLLLLSSLSSS"), [2, 2, 1, 3, 3, 1])
        self.assertIsNone(S.feet("pentameter", "LSSLSSLLLLSSL"))          # a spondee in the second half

    def test_letters_ignore_marks_and_spelling(self):
        self.assertEqual(S.letters("Trōjae quī"), "troiaequi")
        self.assertEqual(S.letters("virumque, vēnit"), "uirumqueuenit")

    def test_a_syllable_in_parts(self):
        self.assertEqual(S._parts("quī"), ("qu", "i", "", True))
        self.assertEqual(S._parts("jae"), ("j", "ae", "", False))
        self.assertEqual(S._parts("gui"), ("gu", "i", "", False))
        self.assertEqual(S._parts("cui"), ("c", "ui", "", False))
        self.assertEqual(S._parts("rum"), ("r", "u", "m", False))

    def test_what_a_cluster_counts_for(self):
        self.assertEqual(S._weight("x"), 2)
        self.assertEqual(S._weight("th"), 1)
        self.assertEqual(S._weight("qu"), 1)
        self.assertEqual(S._weight("mqu"), 2)
        self.assertEqual(S._weight("h"), 0)

    def test_alignment_with_the_printed_line(self):
        s = [syl("Ar", "long", 0, False), syl("ma", "short", 0, True), syl("vi", "short", 1, False),
             syl("rum", "long", 1, False), syl("que", "short", 1, True)]
        self.assertEqual(S.align("Arma virumque,", s), [(0, 2), (2, 4), (5, 7), (7, 10), (10, 13)])
        self.assertIsNone(S.align("Arma virosque", s))
        self.assertIsNone(S.align("Arma virumque cano", s))

    def test_elision_keeps_the_consonants(self):
        # mult(um) ill(e) et: the u of "mul" has l, t before the next vowel heard
        s = [syl("mul", "long", 0, False), syl("tum", "elided", 0, True), syl("il", "long", 1, False),
             syl("le", "elided", 1, True), syl("et", "long", 2, True), syl("ter", "long", 3, True)]
        info = S.analyse(s)
        self.assertEqual(info[0]["weight"], 2)
        self.assertEqual(info[2]["weight"], 2)
        self.assertEqual(info[4]["weight"], 2)

    def test_mute_and_liquid(self):
        s = [syl("pa", "short", 0, False), syl("tris", "long", 0, True), syl("a", "short", 1, True)]
        self.assertTrue(S.analyse(s)[0]["mute_liquid"])
        # across two words the syllable is closed: no licence
        s = [syl("at", "long", 0, True), syl("re", "short", 1, False), syl("gem", "long", 1, True)]
        self.assertFalse(S.analyse(s)[0]["mute_liquid"])


@unittest.skipUnless(HAVE, "scansion sources not downloaded")
class LinesTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.index = S.load_published(SOURCES)
        cls.lex = S.load_lexicon(SOURCES)

    def scan(self, text):
        return S.scan(text, self.index, self.lex)

    def codes(self, text):
        result, problems = self.scan(text)
        self.assertEqual(problems, [])
        return result["feet"], "".join(c for _, _, c in result["syllables"])

    def test_the_first_line_of_the_aeneid(self):
        feet, codes = self.codes("Arma virumque cano, Troiae qui primus ab oris")
        self.assertEqual(feet, [3, 3, 2, 2, 3, 2])
        self.assertEqual(codes, "PSSPSSNPDNNSSNX")

    def test_elisions(self):
        feet, codes = self.codes("litora, multum ille et terris iactatus et alto")
        self.assertEqual(feet, [3, 2, 2, 2, 3, 2])
        self.assertEqual(codes.count("E"), 2)

    def test_a_pentameter(self):
        feet, codes = self.codes("tempora si fuerint nubila, solus eris.")
        self.assertEqual(feet, [3, 3, 1, 3, 3, 1])

    def test_a_lengthened_syllable_is_refused(self):
        result, problems = self.scan("Omnia vincit Amor; et nos cedamus Amori.")
        self.assertTrue(any(p.startswith("long without a reason") for p in problems), problems)

    def test_a_licence_is_refused(self):
        result, problems = self.scan("Italiam, fato profugus, Laviniaque venit")
        self.assertTrue(any(p.startswith("licence") for p in problems), problems)

    def test_a_line_that_is_not_verse(self):
        self.assertIsNone(self.scan("Gallia est omnis divisa in partes tres")[0])


if __name__ == "__main__":
    unittest.main()
