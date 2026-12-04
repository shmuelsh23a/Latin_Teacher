"""Checks on the database that ships inside the app (app/src/main/assets/content.db).
It is built by export_app.py and committed, so these run without any download."""
import json, os, sqlite3, unittest

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
DB = os.path.join(ROOT, "app", "src", "main", "assets", "content.db")
MODULES = os.path.join(ROOT, "pipeline", "modules.json")


class AppContentTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.db = sqlite3.connect(DB)
        with open(MODULES, encoding="utf-8") as f:
            cls.modules = {m["id"]: m for m in json.load(f)["modules"]}
        cls.meta = dict(cls.db.execute("select key, value from meta"))

    @classmethod
    def tearDownClass(cls):
        cls.db.close()

    def one(self, sql):
        return self.db.execute(sql).fetchone()[0]

    def test_only_modules_the_profile_allows(self):
        used = {m for (m,) in self.db.execute("select distinct module from sentence")}
        used |= {e.split("/")[0] for (e,) in self.db.execute("select distinct edition from sentence")}
        self.assertTrue(used <= set(self.modules), used - set(self.modules))
        if self.meta["profile"] == "commercial":
            closed = sorted(m for m in used if not self.modules[m]["commercial"])
            self.assertEqual(closed, [], "non-commercial modules in a commercial build")

    def test_every_source_is_credited(self):
        credited = {t for (t,) in self.db.execute("select title from credit")}
        for m in json.loads(self.meta["report"])["modules"]:
            self.assertIn(self.modules[m]["title"], credited)

    def test_every_sentence_is_complete(self):
        self.assertEqual(self.one("select count(*) from sentence where translation = '' or citation = ''"), 0)
        self.assertEqual(self.one(
            "select count(*) from sentence s where not exists (select 1 from token t where t.sentence = s.id)"), 0)
        self.assertEqual(self.one(
            "select count(*) from token t where not exists (select 1 from word w where w.lemma = t.lemma)"), 0)

    def test_token_offsets_point_at_the_printed_word(self):
        rows = self.db.execute(
            "select s.text, t.start, t.end, t.form from token t join sentence s on s.id = t.sentence")
        for text, start, end, form in rows:
            self.assertTrue(0 <= start < end <= len(text), (text, form))

    def test_lessons_are_numbered_without_gaps(self):
        for n, lessons in self.db.execute("select n, lessons from unit"):
            seen = [l for (l,) in self.db.execute(
                "select distinct lesson from sentence where unit = ? order by 1", (n,))]
            self.assertEqual(seen, list(range(lessons)), f"unit {n}")

    def test_every_unit_teaches_before_it_drills(self):
        for (n,) in self.db.execute("select n from unit"):
            self.assertGreater(self.one(f"select count(*) from card where unit = {n}"), 0)
        self.assertEqual(self.one("select count(*) from explain e where e.unit not in (select n from unit)"), 0)

    def test_gap_options_are_other_forms_of_the_same_word(self):
        for form, options in self.db.execute("select form, options from token where options != '[]'"):
            forms = [o[0] for o in json.loads(options)]
            self.assertNotIn(form.lower(), [f.lower() for f in forms])
            self.assertEqual(len(forms), len(set(forms)))


    # ---------------------------------------------------------------- reading passages

    def test_passages_use_only_allowed_modules(self):
        used = set()
        for modules, edition in self.db.execute("select module, edition from passage"):
            used |= set(modules.split(",")) | {edition.split("/")[0]}
        self.assertTrue(used <= set(self.modules), used - set(self.modules))
        if self.meta["profile"] == "commercial":
            closed = sorted(m for m in used if not self.modules[m]["commercial"])
            self.assertEqual(closed, [], "non-commercial modules in a commercial build")

    def test_every_passage_is_complete(self):
        self.assertGreaterEqual(self.one("select count(*) from passage"), 5)
        units = self.one("select count(*) from unit")
        for pid, unit, verse in self.db.execute("select id, unit, verse from passage"):
            self.assertTrue(0 <= unit < units, pid)
            sentences = self.db.execute(
                "select id, n, text, translation from reading where passage = ? order by n", (pid,)).fetchall()
            self.assertEqual([n for _, n, _, _ in sentences], list(range(len(sentences))), pid)
            for rid, _, text, translation in sentences:
                self.assertTrue(text.strip() and translation.strip(), (pid, text))
                words = self.db.execute(
                    "select start, end, form, line_start from reading_token where reading = ? order by n", (rid,)).fetchall()
                self.assertTrue(words, (pid, text))
                previous = 0
                for start, end, form, _ in words:
                    self.assertEqual(text[start:end], form, (pid, text))
                    self.assertGreaterEqual(start, previous, (pid, text))
                    previous = end
            lines = self.one(
                f"select count(*) from reading_token t join reading r on r.id = t.reading "
                f"where r.passage = '{pid}' and t.line_start = 1")
            self.assertGreaterEqual(lines, 2 if verse else 1, pid)

    def test_every_word_of_a_passage_is_in_the_dictionary(self):
        self.assertEqual(self.one(
            "select count(*) from reading_token t where not exists (select 1 from word w where w.lemma = t.lemma)"), 0)
        self.assertEqual(self.one(
            "select count(*) from reading_token t where t.enclitic is not null and not exists "
            "(select 1 from word w where w.lemma = substr(t.enclitic, 2))"), 0)
        self.assertEqual(self.one("select count(*) from word where headword = '' or gloss = ''"), 0)

    def test_reading_analyses_use_known_values(self):
        allowed = {
            "gcase": {"nom", "gen", "dat", "acc", "abl", "voc", "loc"},
            "number": {"sg", "pl"},
            "person": {"1", "2", "3"},
            "tense": {"pres", "impf", "fut", "perf", "plup", "futp"},
            "mood": {"ind", "subj", "imp"},
            "voice": {"act", "pass"},
            "vform": {"fin", "inf", "part", "ger", "gdv", "sup"},
            "degree": {"cmp", "sup"},
        }
        for column, values in allowed.items():
            seen = {v for (v,) in self.db.execute(f"select distinct {column} from reading_token") if v is not None}
            self.assertTrue(seen <= values, (column, seen - values))

    def test_review_items_name_forms_of_the_tables(self):
        cells = set()
        for (rows,) in self.db.execute("select rows from paradigm"):
            for row in json.loads(rows):
                cells |= {c["item"] for c in row["cells"] if c.get("item")}
        used = {i for (i,) in self.db.execute("select distinct item from token where item is not null")}
        self.assertTrue(used, "no token has a review item")
        # every form the lessons drill has a cell where the learner can look it up; the vocative
        # plural has none of its own, being the nominative plural, as the card on the vocative says
        missing = {i for i in used - cells if not i.endswith(".voc.pl")}
        self.assertEqual(missing, set())


if __name__ == "__main__":
    unittest.main()
