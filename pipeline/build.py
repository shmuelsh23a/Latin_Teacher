#!/usr/bin/env python3
"""Build the graded sentence bank and the figures for the content report.

usage: build.py SOURCES_DIR CORPUS_DIR --out DIR [--profile free|commercial] [--per-unit 20]
                [--vocabulary frequency|unlock]

SOURCES_DIR is what fetch_sources.sh fills; CORPUS_DIR is corpus/ in this
repository. Writes DIR/content-<profile>.sqlite and DIR/report-<profile>.json.

Steps: load the hand-annotated sentences the profile may use; complete and
cross-check them with the dictionary; find each in the corpus for its printed
text and citation; cut clause excerpts; tag constructions; work out the unit
at which each becomes readable; add the grammar's worked examples (grade B)
and corpus sentences with only one possible reading (grade C).
"""
import argparse, collections, json, os, sqlite3, sys, time

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from latin import analysis as A, corpus as C, match as M
from latin.model import norm
from latin.sources import ag

BUCKETS = [("2-5", 2, 5), ("6-10", 6, 10), ("11-15", 11, 15)]
MODES = [("grammar", None), ("gloss1", 1), ("gloss2", 2)]
OWN_PUNCTUATION = {"perseus-treebank"}      # sources whose own text can be shown as it is


def bucket(n):
    for name, lo, hi in BUCKETS:
        if lo <= n <= hi:
            return name
    return None


def text_key(s):
    return " ".join(norm(t.form) for t in s.tokens if t.pos != "punct")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("sources")
    ap.add_argument("corpus")
    ap.add_argument("--out", required=True)
    ap.add_argument("--profile", default="free", choices=["free", "commercial"])
    ap.add_argument("--per-unit", type=int, default=20, help="new words per unit")
    ap.add_argument("--vocabulary", default="frequency", choices=["unlock", "frequency"],
                    help="how each unit's new words are chosen")
    a = ap.parse_args()
    t0 = time.time()

    def say(*x):
        print("[%4ds]" % (time.time() - t0), *x, flush=True)

    modules = A.load_modules()
    allowed = {k for k, m in modules.items() if a.profile == "free" or m["commercial"]}
    units, unit_of = A.load_curriculum()
    n = len(units)
    construction_unit = A.construction_units(units)
    W = A.load_dictionary(a.sources)

    # ---- grade A: hand-annotated sentences
    hidden = []     # analysed sentences that stand behind an unanalysed copy from an earlier source
    whole = A.load_sentences(a.sources, a.profile, hidden)
    lexicon = A.inflection_lexicon(whole)
    no_class = A.fill_inflection(whole, lexicon)
    filled = A.fill_inflection_from_dictionary(whole, W)
    A.fill_inflection([s for _, s in hidden], lexicon)
    A.fill_inflection_from_dictionary([s for _, s in hidden], W)
    say("annotated sentences:", len(whole), "| inflection class from dictionary for", filled, "words")

    editions = C.editions(a.corpus, allowed)
    matches, match_stats = M.match_all(whole, editions)
    M.apply(whole, matches)
    seen = {text_key(s) for s in whole}
    cut = []
    for i, m in matches.items():
        for e in M.excerpts(whole[i], m):
            k = text_key(e)
            if k not in seen:
                seen.add(k)
                cut.append(e)
    say("found in the corpus:", len(matches), "| clause excerpts:", len(cut))

    dropped = collections.Counter()
    sents, reading_only = [], []
    for s in whole + cut:
        why = A.unusable(s)
        if not why and s.printed is None and s.module not in OWN_PUNCTUATION:
            why = "not found in the corpus (no punctuation to show)"
        if why:
            dropped[("excerpt: " if s.excerpt_of else "") + why] += 1
            # A sentence without a verb is no lesson material, but a passage cannot skip it:
            # "Tantaene animis caelestibus irae?". Kept for the reader only, as grade R.
            if why == "no finite verb" and s.printed is not None and not s.excerpt_of:
                reading_only.append(s)
        else:
            sents.append(s)
    # Where the first source has a sentence without its analysis and a later source has it analysed,
    # the second is kept for the reader too, with the place in the corpus that the first was found at.
    # Lessons never draw on these, and nothing else in the bank changes because of them.
    for first, s in hidden:
        # judged again here: by now the first may have had what it lacked filled in (nihil, indeclinable)
        if A.unusable(first) == "word without analysis" and first.printed is not None:
            s.printed, s.edition, s.cite_from, s.cite_to = first.printed, first.edition, first.cite_from, first.cite_to
            reading_only.append(s)
    # choose each unit's new words to complete as many readable sentences as possible
    grammar_only, _ = A.requirements(sents, unit_of, n, {}, construction_unit)
    pool = [(r[0], A.lemmas_of(s)) for s, r in zip(sents, grammar_only) if 2 <= A.word_count(s) <= 15]
    if a.vocabulary == "frequency":
        pool = None
    schedule, freq = A.vocabulary_schedule(whole, unit_of, n, a.per_unit, pool)
    reqs, unknown_skills = A.requirements(sents, unit_of, n, schedule, construction_unit)
    checks = [A.cross_check(s, W) for s in sents]
    translated = C.translated_refs(a.corpus, allowed)
    has_tr = [bool(s.edition) and C.has_translation(s.edition, s.cite_from, translated) for s in sents]
    say("usable:", len(sents), "| dictionary check:", dict(collections.Counter(checks)))

    # ---- grade C: corpus sentences with one possible reading
    single = list(A.single_reading_sentences(editions, W, seen))
    single_reqs, _ = A.requirements(single, unit_of, n, schedule, construction_unit)
    single_tr = [C.has_translation(s.edition, s.cite_from, translated) for s in single]
    say("single-reading corpus sentences:", len(single))

    # ---- grade B: the grammar's examples
    examples = []
    if "allen-greenough" in allowed:
        root = os.path.join(a.sources, "ag", "alpheios")
        for e in ag.read(root):
            examples.append((e, A.example_levels(e, W, unit_of, n)))
    say("grammar examples:", len(examples))

    # ---- figures
    rows = []
    for i, u in enumerate(units):
        rows.append({"unit": u["id"], "title": u["title"], "grammar": u.get("grammar", []),
                     "A": {m: collections.Counter() for m, _ in MODES}, "C": collections.Counter(),
                     "B": collections.Counter()})
    beyond = collections.Counter()
    for s, r, chk, tr in zip(sents, reqs, checks, has_tr):
        b = bucket(A.word_count(s))
        if not b:
            continue
        for mode, glosses in MODES:
            lv = A.level(r, glosses)
            if lv >= n:
                beyond[mode] += 1
                continue
            c = rows[lv]["A"][mode]
            c[b] += 1
            c["total"] += 1
            c["on_topic"] += A.level(r) == lv        # needs this unit's own grammar, not just its words
            c["excerpt"] += bool(s.excerpt_of)
            c["syntax"] += s.has_syntax
            c["confirmed"] += chk == "confirmed"
            c["conflict"] += chk == "conflict"
            c["translated"] += tr
    for s, r, tr in zip(single, single_reqs, single_tr):
        for mode, glosses in MODES:
            lv = A.level(r, glosses)
            if lv < n:
                rows[lv]["C"][mode] += 1
                if mode == "grammar":
                    rows[lv]["C"]["translated"] += tr
    for e, (lo, hi, unknown) in examples:
        sec = int(e.section.split(".")[0])
        for i, u in enumerate(units):
            if any(x <= sec <= y for x, y in u.get("grammar", ())):
                c = rows[i]["B"]
                c["examples"] += 1
                c["cited"] += bool(e.citation)
                if unknown == 0 and hi <= i:
                    c["readable"] += 1          # every word known and within what has been taught
                elif lo <= i:
                    c["possibly"] += 1
    by_module = collections.Counter(s.module for s in sents if not s.excerpt_of)
    report = {
        "profile": a.profile, "per_unit": a.per_unit, "vocabulary_choice": a.vocabulary,
        "modules": [dict(modules[k], id=k) for k in modules if k in allowed],
        "annotated": {
            "loaded": len(whole), "found_in_corpus": len(matches), "excerpts_cut": len(cut),
            "usable_whole": sum(1 for s in sents if not s.excerpt_of),
            "usable_excerpts": sum(1 for s in sents if s.excerpt_of),
            "by_module": dict(by_module), "dropped": dict(dropped),
            "dictionary_check": dict(collections.Counter(checks)),
            "with_translation": sum(has_tr),
            "inflection_class_from_dictionary": filled,
            "inflection_class_missing": sum(no_class.values()) - filled,
            "beyond_the_path": dict(beyond),
            "skills_not_in_curriculum": dict(unknown_skills.most_common(10)),
        },
        "single_reading": {"sentences": len(single), "with_translation": sum(single_tr)},
        "examples": {"total": len(examples), "with_citation": sum(1 for e, _ in examples if e.citation),
                     "all_words_in_dictionary": sum(1 for _, lv in examples if lv[2] == 0)},
        "match": [{"source": k[0], "work": k[1], "part": k[2], "edition": ed, "share": round(share, 3),
                   "sentences": total, "matched": ok} for k, ed, share, total, ok in match_stats],
        "units": [{"unit": r["unit"], "title": r["title"], "grammar": r["grammar"],
                   "A": {m: dict(c) for m, c in r["A"].items()}, "B": dict(r["B"]), "C": dict(r["C"])}
                  for r in rows],
        "vocabulary": {units[i]["id"]: [l for l, u in schedule.items() if u == i] for i in range(n)},
    }
    os.makedirs(a.out, exist_ok=True)
    with open(os.path.join(a.out, "report-%s.json" % a.profile), "w", encoding="utf-8") as f:
        json.dump(report, f, ensure_ascii=False, indent=1)

    # ---- the sentence bank
    path = os.path.join(a.out, "content-%s.sqlite" % a.profile)
    if os.path.exists(path):
        os.remove(path)
    db = sqlite3.connect(path)
    db.executescript("""
        create table module (id text primary key, title text, licence text, commercial int, credit text, url text, revision text);
        create table unit (n int primary key, id text, stage int, title text, skills text, constructions text, grammar text);
        create table lemma (lemma text primary key, unit int, frequency int, gloss text);
        create table sentence (id integer primary key, grade text, module text, work text, source_id text,
            excerpt_of text, edition text, cite_from text, cite_to text, text text, words int, has_syntax int,
            dictionary_check text, constructions text, unit_grammar int, unit_gloss1 int, unit_gloss2 int,
            has_translation int);
        create table token (sentence int, n int, form text, lemma text, pos text, gcase text, number text, gender text,
            person text, tense text, mood text, voice text, vform text, degree text, infl text, enclitic int,
            head int, rel text, word_id text, primary key (sentence, n)) without rowid;
        create table example (id integer primary key, section text, heading text, latin text, plain text,
            english text, citation text, focus text, unit_earliest int, unit_latest int, unknown_words int);
    """)
    for k in modules:
        if k in allowed:
            m = modules[k]
            db.execute("insert into module values (?,?,?,?,?,?,?)", (k, m["title"], m["licence"], int(m["commercial"]),
                                                                    m["credit"], m.get("url"), m.get("commit")))
    for i, u in enumerate(units):
        db.execute("insert into unit values (?,?,?,?,?,?,?)", (i, u["id"], u["stage"], u["title"], " ".join(u["skills"]),
                                                              " ".join(u.get("constructions", [])),
                                                              json.dumps(u.get("grammar", []))))
    gloss = {}
    for e in W.entries:
        if e.lemma not in gloss or (e.freq < gloss[e.lemma][0]):
            gloss[e.lemma] = (e.freq, e.meaning)
    db.executemany("insert into lemma values (?,?,?,?)",
                   [(l, schedule.get(l), c, gloss.get(l, (None, None))[1]) for l, c in freq.items()])
    sid = 0
    for grade, group, group_reqs, group_checks, group_tr in (("A", sents, reqs, checks, has_tr),
                                                             ("C", single, single_reqs, None, single_tr)):
        for j, (s, r) in enumerate(zip(group, group_reqs)):
            sid += 1
            db.execute("insert into sentence values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", (
                sid, grade, s.module, s.work, s.sid, s.excerpt_of, s.edition, s.cite_from or s.ref, s.cite_to,
                s.printed or s.text(), A.word_count(s), int(s.has_syntax),
                group_checks[j] if group_checks else "single reading", " ".join(sorted(r[2])),
                A.level(r), A.level(r, 1), A.level(r, 2), int(group_tr[j])))
            db.executemany("insert into token values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", [
                (sid, k, t.form, t.lemma, t.pos, t.case, t.number, t.gender, t.person, t.tense, t.mood, t.voice,
                 t.vform, t.degree, t.infl, int(t.enclitic), t.head, t.rel, t.word_id) for k, t in enumerate(s.tokens)])
    for s in reading_only:          # after the others, so that their numbers do not move
        sid += 1
        db.execute("insert into sentence values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", (
            sid, "R", s.module, s.work, s.sid, None, s.edition, s.cite_from or s.ref, s.cite_to,
            s.printed, A.word_count(s), int(s.has_syntax), A.cross_check(s, W), "", n, n, n, 0))
        db.executemany("insert into token values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)", [
            (sid, k, t.form, t.lemma, t.pos, t.case, t.number, t.gender, t.person, t.tense, t.mood, t.voice,
             t.vform, t.degree, t.infl, int(t.enclitic), t.head, t.rel, t.word_id) for k, t in enumerate(s.tokens)])
    for e, (lo, hi, unknown) in examples:
        db.execute("insert into example values (null,?,?,?,?,?,?,?,?,?,?)", (
            e.section, e.heading, e.latin, e.plain, e.english, e.citation, json.dumps(e.focus, ensure_ascii=False),
            lo, hi, unknown))
    db.commit()
    db.execute("create index sentence_unit on sentence (unit_gloss1, words)")
    db.commit()
    db.close()
    say("wrote", path, "(%.0f MB)" % (os.path.getsize(path) / 1e6))


if __name__ == "__main__":
    main()
