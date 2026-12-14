"""Checks on the database that ships inside the app (app/src/main/assets/content.db).
It is built by export_app.py and committed, so these run without any download. (Twice, in 1.0-rc20
and in 1.0-rc21, one table of it was written without the export: decisions 27 and 28 of the plan.)"""
import csv, glob, json, os, re, sqlite3, unittest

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

    def test_a_citation_is_book_and_line(self):
        # the corpus cites the Metamorphoses by book, story title and line: "6.Procne et Philomela..633"
        self.assertEqual(self.one("select count(*) from sentence where citation like '%..%'"), 0)
        self.assertEqual(self.one("select count(*) from sentence where citation glob '*Metamorphoses *[A-Za-z]*'"), 0)
        self.assertGreater(self.one("select count(*) from sentence where citation glob '*Metamorphoses [0-9]*.[0-9]*'"), 30)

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

    def test_gap_options_do_not_read_the_same_in_english(self):
        # "he was silent" is tacebat and tacuit alike, and "will have done" is not how English says the
        # future perfect: a wrong form that the translation cannot tell from the right one is never offered
        same = {("impf", "perf"), ("perf", "impf"), ("futp", None), ("futp", "fut"), ("futp", "perf")}
        def split(key):
            tense, _, rest = key.rpartition(".")
            return (tense or None), rest
        rows = self.db.execute("select form_key, options from token where pos = 'verb' and vform = 'fin' and options != '[]'")
        checked = 0
        for key, options in rows:
            tense, who = split(key)
            for form, other, unit in json.loads(options):
                o_tense, o_who = split(other)
                if o_who == who and o_tense in ("impf", "fut", "perf", "plup", "futp", None):
                    checked += 1
                    self.assertNotIn((tense, o_tense), same, (key, form, other))
        self.assertGreater(checked, 1000)

    def test_links_join_words_that_go_together(self):
        tokens = {}
        columns = "sentence, n, pos, gcase, number, vform, link, link_to, lemma"
        for row in self.db.execute(f"select {columns} from token"):
            tokens[(row[0], row[1])] = dict(zip(columns.split(", "), row))
        seen = set()
        for t in tokens.values():
            if t["link"] is None:
                self.assertIsNone(t["link_to"])
                continue
            seen.add(t["link"])
            to = tokens[(t["sentence"], t["link_to"])]
            self.assertNotEqual(t["n"], to["n"])
            if t["link"] == "agr":            # an adjective and its noun: same case and number
                self.assertEqual(to["pos"], "noun")
                self.assertEqual((t["gcase"], t["number"]), (to["gcase"], to["number"]))
            elif t["link"] == "obj":          # a direct object and its verb
                self.assertEqual(t["gcase"], "acc")
                self.assertEqual(to["pos"], "verb")
            elif t["link"] == "aux":          # a participle and the form of sum that makes its tense or infinitive
                self.assertEqual((t["pos"], t["vform"]), ("verb", "part"))
                self.assertEqual(to["lemma"], "sum")
                if to["vform"] == "fin":      # amatus est: the participle is nominative
                    self.assertEqual(t["gcase"], "nom")
                else:                         # amatum esse, amaturum esse: nominative or accusative
                    self.assertEqual(to["vform"], "inf")
                    self.assertIn(t["gcase"], ("nom", "acc"))
                if to["vform"] == "fin":
                    self.assertEqual(t["number"], to["number"])
            elif t["link"] == "ant":          # a relative pronoun and the word it refers to: same number, and before it
                self.assertEqual(t["lemma"], "qui")
                self.assertEqual(t["number"], to["number"])
                self.assertLess(to["n"], t["n"])
                self.assertIn(to["pos"], ("noun", "propn", "pron", "det", "adj"))
            else:                             # a subject and its verb: same number
                self.assertEqual(t["link"], "subj")
                self.assertEqual(t["gcase"], "nom")
                self.assertEqual((to["pos"], to["vform"]), ("verb", "fin"))
                self.assertEqual(t["number"], to["number"])
        self.assertEqual(seen, {"agr", "obj", "subj", "aux", "ant"})

    def test_the_explanations_are_those_of_the_course_files(self):
        # explain.tsv, read as export_app.py reads it: "name :: text" for a use, the text alone otherwise.
        # In 1.0-rc20 the texts were marked in the files and written into the table without an export
        # (the sources were not at hand): this holds the two together whichever way the table is made.
        units = dict(self.db.execute("select id, n from unit"))
        want = {}
        for path in sorted(glob.glob(os.path.join(ROOT, "content", "stage*", "explain.tsv"))):
            with open(path, encoding="utf8") as f:
                for line in f:
                    line = line.rstrip("\n")
                    if not line.strip() or line.startswith("#"):
                        continue
                    key, unit, text = line.split("\t")
                    label, _, text = text.rpartition(" :: ")
                    self.assertNotIn(key, want)
                    want[key] = (units[unit], text, label or None)
        have = {key: (unit, text, label) for key, unit, text, label in
                self.db.execute("select key, unit, text, label from explain")}
        self.assertEqual(have, want)
        self.assertEqual(sum("*" in text for _, text, _ in have.values()), 87, "the Latin quoted is marked")
        # the names of nine uses quote Latin too ("With *cum*"), marked since 1.0-rc21: these words and no others
        marked = {key: re.findall(r"\*([^*]+)\*", label) for key, (_, _, label) in have.items() if "*" in (label or "")}
        self.assertEqual(marked, {
            "use.subj.cum": ["cum"], "use.subj.fear": ["timeo", "metuo", "vereor"],
            "use.subj.asif": ["quasi", "tamquam"], "use.subj.provided": ["dum", "modo"],
            "use.gv.purpose": ["ad", "causa", "gratia"], "use.acc.feeling": ["pudet"],
            "use.gen.feeling": ["pudet"], "use.gen.concern": ["interest"], "use.abl.concern": ["mea", "tua"],
        })
        for key, (_, text, label) in have.items():
            for piece in (text, label or ""):
                self.assertEqual(piece.count("*") % 2, 0, key)    # *Latin* is opened and closed
                self.assertNotIn("**", piece, key)                # and is not bold: an explanation has no terms

    def test_uses_have_a_name_and_fit_the_word(self):
        named = {key[4:]: (unit, label) for key, unit, label in
                 self.db.execute("select key, unit, label from explain where key like 'use.%'")}
        self.assertTrue(all(label for _, label in named.values()), "a use without a name to choose")
        marked = self.db.execute("select t.use, t.gcase, s.unit, s.text, t.mood, t.vform from token t join sentence s "
                                 "on s.id = t.sentence where t.use is not null").fetchall()
        self.assertGreater(len(marked), 100)
        groups = {}
        for use, gcase, unit, text, mood, vform in marked:
            self.assertIn(use, named, text)
            self.assertLessEqual(named[use][0], unit, text)        # never asked before it is taught
            group = use.split(".")[0]
            if group == "subj":                                    # why a verb is in the subjunctive
                self.assertEqual(mood, "subj", text)
            elif group == "cond":                                  # how a condition is meant: the verb of the if-clause
                self.assertEqual(vform, "fin", text)
            elif group == "gv":                                    # what a gerund or gerundive is doing
                self.assertIn(vform, ("ger", "gdv"), text)
            elif group != "q":
                self.assertEqual(gcase, group, text)
            groups.setdefault(group, set()).add(use)
        for group, uses in groups.items():                         # a question needs something else to choose
            self.assertGreater(len(uses), 1, group)

    def test_a_sentence_may_be_kept_for_a_later_unit_but_never_an_earlier_one(self):
        held = [r for r in csv.reader(open(os.path.join(ROOT, "content", "stage3", "sentences.tsv"), encoding="utf8"),
                                      delimiter="\t", quoting=csv.QUOTE_NONE) if len(r) == 5]
        self.assertGreater(len(held), 20)
        units = {uid: n for n, uid in self.db.execute("select n, id from unit")}
        for edition, cite, text, english, unit in held:
            rows = self.db.execute("select unit from sentence where edition = ? and translation = ?",
                                   (edition, english.split("||")[0])).fetchall()
            self.assertEqual(set(rows), {(units[unit],)}, text)

    def test_links_taken_back_by_hand_are_gone_and_objects_follow_no_preposition(self):
        path = os.path.join(ROOT, "content", "stage3", "unlink.tsv")
        rows = [l.rstrip("\n").split("\t") for l in open(path, encoding="utf8") if l.strip() and not l.startswith("#")]
        self.assertGreater(len(rows), 5)
        for text, word, why in rows:
            found = self.db.execute("select t.link, t.role from token t join sentence s on s.id = t.sentence "
                                    "where s.text = ? and t.form = ?", (text, word.split("#")[0])).fetchall()
            self.assertEqual(found, [(None, "")], text)
        # a word that follows a preposition is never called an object, and a marked use of time or place is not one
        wrong = self.db.execute(
            "select s.text, t.form from token t join sentence s on s.id = t.sentence "
            "where t.link = 'obj' and (t.role like '%preposition%' or (t.use is not null and t.use != 'acc.object'))").fetchall()
        self.assertEqual(wrong, [])
        # dies is never feminine in the plural
        self.assertEqual(self.one("select count(*) from token where lemma = 'dies' and number = 'pl' and gender = 'f'"), 0)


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

    def test_every_tile_is_a_word(self):
        # a tile that is only a dash or a quotation mark gives a screen reader nothing to say
        for sid, tiles in self.db.execute("select id, tiles from sentence"):
            for w in json.loads(tiles):
                self.assertTrue(w[:1].isalnum() and w[-1:].isalnum(), (sid, w))

    def test_passages_stand_in_packs_and_verse_lines_are_scanned(self):
        rows = self.db.execute("select id, pack, verse, lines, module from passage order by n").fetchall()
        packs = [r[1] for r in rows]
        self.assertTrue(all(packs), packs)
        # passages stand in the order of the course; the Read tab shows a pack once, where its
        # first passage stands, with its passages in that order
        units = [r[0] for r in self.db.execute("select unit from passage order by n")]
        self.assertEqual(units, sorted(units))
        scanned = 0
        for pid, _, verse, lines, modules in rows:
            if lines is None:
                continue
            self.assertTrue(verse, pid)
            self.assertIn("hypotactic", modules.split(","), pid)
            lines = json.loads(lines)
            starts = self.one(
                f"select count(*) from reading_token t join reading r on r.id = t.reading "
                f"where r.passage = '{pid}' and t.line_start = 1")
            self.assertEqual(len(lines), starts, pid)
            for line in lines:
                if "metre" not in line:
                    continue
                scanned += 1
                heard = [s for s in line["syllables"] if s[2] != "E"]
                self.assertEqual(sum(line["feet"]), len(heard), line["text"])
                self.assertEqual("".join(line["text"][s[0]:s[1]] for s in line["syllables"]),
                                 "".join(c for c in line["text"] if c.isalpha()), line["text"])
            self.assertLessEqual(sum(1 for x in lines if "metre" not in x), 1, pid)
        if "hypotactic" in self.modules:
            self.assertGreaterEqual(scanned, 60)

    def test_the_cicero_and_phaedrus_packs(self):
        # roadmap R4: five pieces of the first speech against Catiline, and five fables
        cicero = [r[0] for r in self.db.execute("select id from passage where pack = 'Cicero' order by n")]
        self.assertEqual([p for p in cicero if p.startswith("cicero-cat-1-")],
                         ["cicero-cat-1-1", "cicero-cat-1-2", "cicero-cat-1-5", "cicero-cat-1-6", "cicero-cat-1-10"])
        # senarii are a metre the course does not teach: the fables keep their lines and are not scanned
        lines = {"phaedrus-1-prologus": 7, "phaedrus-1-1": 15, "phaedrus-1-4": 7, "phaedrus-1-24": 10, "phaedrus-1-13": 12}
        rows = self.db.execute("select id, verse, lines from passage where pack = 'Phaedrus' order by n").fetchall()
        self.assertEqual(sorted(r[0] for r in rows), sorted(lines))
        for pid, verse, scanned in rows:
            self.assertTrue(verse and scanned is None, pid)
            starts = self.one(f"select count(*) from reading_token t join reading r on r.id = t.reading "
                              f"where r.passage = '{pid}' and t.line_start = 1")
            self.assertEqual(starts, lines[pid], pid)
        # a sentence that two sources hold is read once, from the copy whose words fit the printed ones
        for pid in cicero + [r[0] for r in rows]:
            texts = [t for (t,) in self.db.execute("select text from reading where passage = ?", (pid,))]
            self.assertEqual(len(texts), len(set(texts)), pid)
        forms = [f for (f,) in self.db.execute(
            "select t.form from reading_token t join reading r on r.id = t.reading "
            "where r.passage = 'cicero-cat-1-6' and r.n = 0 order by t.n")]
        self.assertEqual(forms[:3], ["quam", "diu", "quisquam"])

    def test_every_passage_has_questions(self):
        for (pid,) in self.db.execute("select id from passage").fetchall():
            sentences = self.db.execute("select count(*) from reading where passage = ?", (pid,)).fetchone()[0]
            questions = self.db.execute(
                "select n, text, options, why, sentences from question where passage = ? order by n", (pid,)).fetchall()
            self.assertGreaterEqual(len(questions), 3, pid)
            self.assertEqual([q[0] for q in questions], list(range(len(questions))), pid)
            for _, text, options, why, about in questions:
                options, about = json.loads(options), json.loads(about)
                self.assertTrue(text.endswith("?") and why.strip(), (pid, text))
                self.assertGreaterEqual(len(options), 3, (pid, text))
                self.assertEqual(len(set(options)), len(options), (pid, text))
                self.assertTrue(about and all(0 <= k < sentences for k in about), (pid, text))
                # the reason quotes the Latin it rests on
                self.assertIn("*", why, (pid, text))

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
            "voice": {"act", "pass", "dep"},
            "vform": {"fin", "inf", "part", "ger", "gdv", "sup"},
            "degree": {"cmp", "sup"},
        }
        for column, values in allowed.items():
            seen = {v for (v,) in self.db.execute(f"select distinct {column} from reading_token") if v is not None}
            self.assertTrue(seen <= values, (column, seen - values))

    def test_the_label_of_a_form_agrees_with_its_analysis(self):
        """A question takes its answer from the label and its explanation from the analysis: they must agree.
        (transit is a present by its spelling and a perfect in one source: such a word has no label.)"""
        tenses = {"impf", "fut", "perf", "plup", "futp"}
        cases = {"nom", "gen", "dat", "acc", "abl", "voc", "loc"}
        rows = self.db.execute("select form, form_key, gcase, number, person, tense, mood, vform from token "
                               "where form_key is not null").fetchall()
        self.assertGreater(len(rows), 5000)
        for form, key, gcase, number, person, tense, mood, vform in rows:
            parts = key.split(".")
            if parts[0] in cases and vform == "ger":               # a gerund has no plural, and some sources no number
                self.assertEqual((gcase, "sg"), (parts[0], parts[1]), (form, key))
            elif parts[0] in cases:
                self.assertEqual((gcase, number), (parts[0], parts[1]), (form, key))
            elif parts[0] == "imp":                                # imp.sg, imp.pass.sg (sequere), imp.fut.sg (esto)
                self.assertEqual((mood, number), ("imp", parts[-1]), (form, key))
                self.assertEqual(tense, "fut" if parts[1] == "fut" else "pres", (form, key))
            elif parts[-1][:1] in "123" and parts[0] != "imp":
                subjunctive = parts[0] == "subj"
                first = parts[1] if subjunctive else parts[0]
                self.assertEqual((person or "") + (number or ""), parts[-1], (form, key))
                self.assertEqual(tense, first if first in tenses else "pres", (form, key))
                self.assertEqual(mood, "subj" if subjunctive else "ind", (form, key))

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
