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


class DivideTest(unittest.TestCase):
    def spans(self, text, parts):
        out, at = [], 0
        for part in parts:
            at = text.index(part, at)
            out.append((at, at + len(part)))
            at += len(part)
        return out

    def divided(self, text, parts, words):
        return [text[a:b] for a, b in S.divide(text, self.spans(text, parts), words)]

    def test_a_single_consonant_goes_with_the_next_vowel(self):
        self.assertEqual(self.divided("poterit", ["pot", "e", "rit"], [0, 0, 0]), ["po", "te", "rit"])
        self.assertEqual(self.divided("abest", ["ab", "est"], [0, 0]), ["a", "best"])
        self.assertEqual(self.divided("tamen", ["tam", "en"], [0, 0]), ["ta", "men"])

    def test_two_consonants_are_divided(self):
        self.assertEqual(self.divided("signa", ["si", "gna"], [0, 0]), ["sig", "na"])
        self.assertEqual(self.divided("disce", ["di", "sce"], [0, 0]), ["dis", "ce"])

    def test_a_stop_with_l_or_r_and_qu_stay_together(self):
        self.assertEqual(self.divided("patris", ["pa", "tris"], [0, 0]), ["pa", "tris"])
        self.assertEqual(self.divided("neque", ["ne", "que"], [0, 0]), ["ne", "que"])
        self.assertEqual(self.divided("aqua", ["a", "qua"], [0, 0]), ["a", "qua"])

    def test_x_stays_with_the_vowel_before_it(self):
        self.assertEqual(self.divided("saxa", ["sa", "xa"], [0, 0]), ["sax", "a"])
        self.assertEqual(self.divided("exigua", ["ex", "i", "gu", "a"], [0, 0, 0, 0]), ["ex", "i", "gu", "a"])

    def test_words_are_not_run_together(self):
        self.assertEqual(self.divided("erat in", ["e", "rat", "in"], [0, 0, 1]), ["e", "rat", "in"])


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
        self.assertEqual(codes, "PSSPSSNBDNNSSNX")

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

    def test_a_stop_with_l_or_r(self):
        # la- in lacrimae is short before cr: 'M'; -ne- in tenebris is long before br: 'L'
        feet, codes = self.codes("sunt lacrimae rerum et mentem mortalia tangunt.")
        self.assertEqual(codes[:4], "PMSD")
        feet, codes = self.codes("qualis enim caecis poterit color esse tenebris?")
        self.assertEqual(codes[-2:], "LX")

    def test_the_syllables_are_divided_by_sound(self):
        text = "qualis enim caecis poterit color esse tenebris?"
        result, problems = self.scan(text)
        self.assertEqual(problems, [])
        self.assertEqual([text[a:b] for a, b, _ in result["syllables"]][6:9], ["po", "te", "rit"])

    def test_a_couplet_is_scanned_line_by_line(self):
        shown = "Arma gravi numero violentaque bella parabam Edere, materia conveniente modis."
        lines = ["Arma gravi numero violentaque bella parabam", "Edere, materia conveniente modis."]
        verse, problems = S.scan_text(shown, lines, self.index, self.lex)
        self.assertEqual(problems, [])
        self.assertEqual([v["metre"] for v in verse], ["hexameter", "pentameter"])
        self.assertEqual(shown[verse[1]["start"]:verse[1]["end"]], lines[1])
        self.assertEqual([shown[a:b] for a, b, _ in verse[1]["syllables"]][:3], ["E", "de", "re"])
        self.assertEqual(verse[1]["feet"], [3, 3, 1, 3, 3, 1])

    def test_a_hidden_quantity_is_not_asked(self):
        # sig- before gn: long by position, and the grammars differ about its vowel; lec-: lectus "bed" or "read"
        text = "Morborum quoque te causas et signa docebo."
        result, problems = self.scan(text)
        self.assertEqual(problems, [])
        self.assertEqual([c for a, b, c in result["syllables"] if text[a:b] == "sig"], ["G"])
        text = "Hoc legat et lecto carmine doctus amet."
        result, problems = self.scan(text)
        self.assertEqual(problems, [])
        self.assertEqual([c for a, b, c in result["syllables"] if text[a:b] == "lec"], ["G"])
        self.assertEqual([c for a, b, c in result["syllables"] if text[a:b] == "doc"], ["P"])

    def test_a_dash_between_two_lines_ends_the_first(self):
        shown = "Altera das nostro victurum nomen amori — Ergo ades et longis versibus adde brevis!"
        lines = ["Altera das nostro victurum nomen amori —", "Ergo ades et longis versibus adde brevis!"]
        verse, problems = S.scan_text(shown, lines, self.index, self.lex)
        self.assertEqual(problems, [])
        self.assertEqual([shown[v["start"]:v["end"]] for v in verse], lines)

    def test_a_line_that_is_not_verse(self):
        self.assertIsNone(self.scan("Gallia est omnis divisa in partes tres")[0])


if __name__ == "__main__":
    unittest.main()
