"""A sentence that two sources hold: which copy the bank keeps, and which one a reading passage shows."""
import os, sqlite3, sys, unittest
sys.path.insert(0, os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
from latin.model import Sentence, Token
try:                                # the readers of the sources need lxml, which the build on GitHub does not install
    from latin import analysis as A
    import export_app as E
except ImportError:
    A = E = None


def verb(form, lemma):
    return Token(form, lemma, "verb", vform="fin", mood="ind", tense="pres", person="3", number="sg")


def noun(form, lemma, case="nom"):
    return Token(form, lemma, "noun", case=case, number="sg")


@unittest.skipIf(A is None, "the source readers cannot be loaded here")
class HiddenCopyTest(unittest.TestCase):
    """load_sentences keeps the first copy of a sentence. Where that copy has a word its source left
    without analysis, a later source's analysed copy is handed back too, so that it can be kept to read."""

    def load(self, first, second):
        readers, modules = A.READERS, A.load_modules
        A.READERS = [("one", lambda folder: first, "x"), ("two", lambda folder: second, "x")]
        A.load_modules = lambda: {"one": {"commercial": True}, "two": {"commercial": True}}
        try:
            hidden = []
            return A.load_sentences("", "free", hidden), hidden
        finally:
            A.READERS, A.load_modules = readers, modules

    def test_an_unanalysed_first_copy_brings_the_analysed_one_with_it(self):
        bad = Sentence("one", "w", "1", "1", [noun("lupus", "lupus"), Token("uenit", "", "x")])
        good = Sentence("two", "w", "9", "1", [noun("lupus", "lupus"), verb("uenit", "uenio")])
        again = Sentence("two", "w", "10", "2", [noun("lupus", "lupus"), verb("uenit", "uenio")])
        kept, hidden = self.load([bad], [good, again])
        self.assertEqual(kept, [bad])
        self.assertEqual(hidden, [(bad, good)])             # one stand-in is enough

    def test_a_usable_first_copy_stands_alone(self):
        first = Sentence("one", "w", "1", "1", [noun("lupus", "lupus"), verb("uenit", "uenio")])
        second = Sentence("two", "w", "9", "1", [noun("lupus", "lupus"), verb("uenit", "uenio")])
        kept, hidden = self.load([first], [second])
        self.assertEqual((kept, hidden), ([first], []))

    def test_a_second_copy_with_an_unanalysed_word_is_no_use(self):
        bad = Sentence("one", "w", "1", "1", [noun("lupus", "lupus"), Token("uenit", "", "x")])
        worse = Sentence("two", "w", "9", "1", [Token("lupus", "", "x"), verb("uenit", "uenio")])
        kept, hidden = self.load([bad], [worse])
        self.assertEqual((kept, hidden), ([bad], []))

    def test_a_verbless_line_can_stand_in(self):
        bad = Sentence("one", "w", "1", "1", [Token("o", "", "x"), noun("tempora", "tempus", "acc")])
        good = Sentence("two", "w", "9", "1", [Token("o", "o", "intj"), noun("tempora", "tempus", "acc")])
        _, hidden = self.load([bad], [good])
        self.assertEqual(hidden, [(bad, good)])


@unittest.skipIf(E is None, "the source readers cannot be loaded here")
class FirstSourceTest(unittest.TestCase):
    """export_app.first_source: of two copies of one printed sentence, the one a passage shows."""

    def bank(self, copies):
        db = sqlite3.connect(":memory:")
        db.row_factory = sqlite3.Row
        db.execute("create table sentence (id integer, module text)")
        db.execute("create table token (sentence integer, n integer, form text, pos text, lemma text)")
        for sid, (module, forms) in enumerate(copies, 1):
            db.execute("insert into sentence values (?, ?)", (sid, module))
            db.executemany("insert into token values (?, ?, ?, 'x', ?)", [(sid, n, f, f) for n, f in enumerate(forms)])
        return db, db.execute("select * from sentence order by id desc").fetchall()

    def chosen(self, copies, latin):
        db, rows = self.bank(copies)
        return [r["module"] for r in E.first_source(db, rows, latin, {})]

    def test_the_source_read_first_wins(self):
        copies = [("lasla", ["lupus", "uenit"]), ("perseus-treebank", ["lupus", "uenit"])]
        self.assertEqual(self.chosen(copies, "lupus venit."), ["perseus-treebank"])

    def test_unless_its_words_cannot_be_lined_up_with_the_printed_ones(self):
        copies = [("perseus-treebank", ["quamdiu", "uiues"]), ("lasla", ["quam", "diu", "uiues"])]
        self.assertEqual(self.chosen(copies, "quam diu vives?"), ["lasla"])

    def test_two_copies_from_one_source_are_left_for_the_caller_to_refuse(self):
        copies = [("lasla", ["lupus", "uenit"]), ("lasla", ["lupus", "uenit"])]
        self.assertEqual(self.chosen(copies, "lupus venit."), ["lasla", "lasla"])

    def test_one_copy_is_itself(self):
        self.assertEqual(self.chosen([("proiel", ["lupus", "uenit"])], "lupus venit."), ["proiel"])


if __name__ == "__main__":
    unittest.main()
