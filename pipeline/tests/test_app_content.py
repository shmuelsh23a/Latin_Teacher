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


if __name__ == "__main__":
    unittest.main()
