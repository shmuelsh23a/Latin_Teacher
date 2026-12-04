import os, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from latin.constructions import constructions
from latin.model import Sentence, Token


def sentence(tokens, syntax=False):
    return Sentence("test", "w", "1", "1", tokens, syntax)


class WithoutSyntax(unittest.TestCase):
    """Morphology only: anything that could be the construction counts."""

    def test_ablative_participle_may_be_an_ablative_absolute(self):
        s = sentence([Token("urbe", "urbs", "noun", case="abl"),
                      Token("capta", "capio", "verb", case="abl", vform="part", tense="perf"),
                      Token("rediit", "redeo", "verb", vform="fin", mood="ind", tense="perf")])
        self.assertIn("ablative-absolute", constructions(s))

    def test_cum_with_subjunctive(self):
        s = sentence([Token("cum", "cum", "sconj"), Token("uenisset", "uenio", "verb", vform="fin", mood="subj"),
                      Token("dixit", "dico", "verb", vform="fin", mood="ind")])
        self.assertEqual(constructions(s), {"cum-clause"})

    def test_ut_with_indicative_is_nothing_special(self):
        s = sentence([Token("ut", "ut", "sconj"), Token("uides", "uideo", "verb", vform="fin", mood="ind")])
        self.assertEqual(constructions(s), set())

    def test_infinitive_with_accusative_after_a_verb_of_saying(self):
        s = sentence([Token("dicit", "dico", "verb", vform="fin", mood="ind"), Token("puellam", "puella", "noun", case="acc"),
                      Token("uenire", "uenio", "verb", vform="inf", tense="pres")])
        self.assertIn("indirect-statement", constructions(s))

    def test_infinitive_after_possum_is_not_indirect_statement(self):
        s = sentence([Token("rosam", "rosa", "noun", case="acc"), Token("uidere", "uideo", "verb", vform="inf"),
                      Token("potest", "possum", "verb", vform="fin", mood="ind")])
        self.assertEqual(constructions(s), set())


class WithSyntax(unittest.TestCase):
    def test_purpose_clause_in_universal_dependencies(self):
        # uenit ut uideat: ut marks uideat, which is an adverbial clause of uenit
        s = sentence([Token("uenit", "uenio", "verb", vform="fin", mood="ind", head=0, rel="root"),
                      Token("ut", "ut", "sconj", head=3, rel="mark"),
                      Token("uideat", "uideo", "verb", vform="fin", mood="subj", head=1, rel="advcl")], True)
        self.assertEqual(constructions(s), {"purpose-clause"})

    def test_fear_clause(self):
        s = sentence([Token("timeo", "timeo", "verb", vform="fin", mood="ind", head=0, rel="root"),
                      Token("ne", "ne", "sconj", head=3, rel="mark"),
                      Token("ueniat", "uenio", "verb", vform="fin", mood="subj", head=1, rel="ccomp")], True)
        self.assertEqual(constructions(s), {"fear-clause"})

    def test_ablative_participle_without_a_subject_is_not_absolute(self):
        s = sentence([Token("in", "in", "adp", head=2, rel="case"),
                      Token("urbe", "urbs", "noun", case="abl", head=4, rel="obl"),
                      Token("capta", "capio", "verb", case="abl", vform="part", head=2, rel="acl"),
                      Token("manet", "maneo", "verb", vform="fin", mood="ind", head=0, rel="root")], True)
        self.assertEqual(constructions(s), set())


if __name__ == "__main__":
    unittest.main()
