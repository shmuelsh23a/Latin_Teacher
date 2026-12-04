import os, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from latin.align import align, run
from latin.corpus import fold


class FoldTest(unittest.TestCase):
    def test_spelling_variants_compare_equal(self):
        for a, b in [("adfero", "affero"), ("uolt", "vult"), ("optumus", "optimus"), ("omnis", "omnes"),
                     ("coelum", "caelum"), ("harena", "arena"), ("quom", "cum"), ("Iuppiter", "Juppiter"),
                     ("seruos", "servus"), ("inlatis", "illatis"), ("iis", "eis"), ("consilii", "consili"),
                     ("Israël", "Israel"), ("temptat", "tentat"), ("ab", "a"), ("eiicere", "eicere")]:
            self.assertEqual(fold(a), fold(b), (a, b))

    def test_different_words_stay_different(self):
        for a, b in [("amat", "amant"), ("rex", "regis"), ("puella", "puellam")]:
            self.assertNotEqual(fold(a), fold(b), (a, b))


class AlignTest(unittest.TestCase):
    def test_finds_a_passage_inside_a_longer_text(self):
        b = "in principio creauit deus celum et terram terra autem erat inanis et uacua et tenebre erant super faciem abissi".split()
        a = "terra autem erat inanis et uacua".split()
        self.assertEqual(align(a, b), [7, 8, 9, 10, 11, 12])

    def test_a_different_reading_is_left_unmatched(self):
        b = "gallia est omnis diuisa in partes tres quarum unam incolunt belge aliam aquitani".split()
        a = "gallia est omnis diuisa in regiones tres quarum unam incolunt belge".split()
        m = align(a, b)
        self.assertEqual(m[5], -1)
        self.assertEqual(m[:5], [0, 1, 2, 3, 4])
        self.assertEqual(m[6:], [6, 7, 8, 9, 10])

    def test_a_run_may_divide_words_differently(self):
        b = "nec prius quam uenit non numquam dixit".split()
        a = "priusquam uenit non numquam".split()
        self.assertEqual(run(a, 0, 4, align(a + ["x", "y", "z"], b), b), (1, 5))
        a = "prius quam uenit nonnumquam dixit".split()
        self.assertEqual(run(a, 0, 5, [1, 2, 3, -1, 6], b), (1, 6))
        self.assertIsNone(run("prius quam abiit".split(), 0, 3, [1, 2, -1], b))


if __name__ == "__main__":
    unittest.main()
