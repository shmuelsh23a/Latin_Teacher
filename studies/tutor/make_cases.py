#!/usr/bin/env python3
"""Draws the test cases of the tutor study from the app's content database.

Three things a learner might ask a tutor, each with an answer the course already knows:
  why    "what is this case doing?" / "why is this verb subjunctive?"   (truth: the use the course marks on the word)
  gap    "why is my answer to the gap wrong?"                            (truth: the forms of the right and the wrong answer)
  judge  "is my translation right?"                                      (truth: an alternative the course accepts, or a
                                                                          translation with a mistake written in by hand)
Every case carries the question as it is put without help ("cold") and the facts the app holds, to be given with it.

usage: make_cases.py [--candidates]      writes cases.json beside this file; --candidates prints the sentences
                                         that wrong_translations.tsv must cover
"""
import json, os, random, sqlite3, sys

HERE = os.path.dirname(os.path.abspath(__file__))
DB = os.path.join(HERE, "..", "..", "app", "src", "main", "assets", "content.db")
SEED = 20261206
N_WHY_CASE, N_WHY_SUBJ, N_GAP, N_JUDGE = 20, 20, 40, 30      # judge: so many right and as many wrong

CASES = {"nom": "nominative", "gen": "genitive", "dat": "dative", "acc": "accusative", "abl": "ablative",
         "voc": "vocative", "loc": "locative"}
NUMBERS = {"sg": "singular", "pl": "plural"}
PERSONS = {"1": "first person", "2": "second person", "3": "third person"}
TENSES = {"pres": "present", "impf": "imperfect", "fut": "future", "perf": "perfect", "plup": "pluperfect",
          "futp": "future perfect"}
MOODS = {"ind": "indicative", "subj": "subjunctive", "imp": "imperative"}
VOICES = {"act": "active", "pass": "passive", "dep": "deponent (passive in form, active in meaning)"}
VFORMS = {"inf": "infinitive", "part": "participle", "gdv": "gerundive", "ger": "gerund", "sup": "supine"}
DEGREES = {"cmp": "comparative", "sup": "superlative"}
GENDERS = {"m": "masculine", "f": "feminine", "n": "neuter"}
POS = {"noun": "noun", "propn": "name", "verb": "verb", "adj": "adjective", "adv": "adverb", "pron": "pronoun",
       "det": "pronoun", "num": "numeral", "adp": "preposition", "cconj": "conjunction", "sconj": "conjunction",
       "part": "particle", "intj": "interjection"}


def key_words(key):
    """A form key of the gap exercise in words: abl.pl -> ablative plural; subj.impf.pass.3sg -> ..."""
    parts = key.split(".")
    if parts[0] in CASES:
        return " ".join([CASES[parts[0]]] + [NUMBERS.get(p, DEGREES.get(p, p)) for p in parts[1:]])
    if parts[0] in DEGREES and len(parts) > 1 and parts[1] in CASES:
        return DEGREES[parts[0]] + ", " + key_words(".".join(parts[1:]))
    out = {"mood": "indicative", "tense": "present", "voice": "active"}
    person = None
    for p in parts:
        if p == "subj": out["mood"] = "subjunctive"
        elif p == "imp": out["mood"] = "imperative"
        elif p == "inf": out["mood"] = "infinitive"
        elif p == "pass": out["voice"] = "passive"
        elif p in TENSES: out["tense"] = TENSES[p]
        elif len(p) == 3 and p[0] in "123" and p[1:] in NUMBERS: person = PERSONS[p[0]] + " " + NUMBERS[p[1:]]
        elif p in NUMBERS: person = NUMBERS[p]
        else: return None                       # a kind of form this study leaves alone
    words = [person] if person else []
    if out["mood"] == "imperative":
        return " ".join(words + ([out["tense"]] if out["tense"] != "present" else []) + ["imperative"] +
                        ([out["voice"]] if out["voice"] != "active" else []))
    return " ".join(words + [out["tense"], out["mood"], out["voice"]])


def describe(t):
    """What the app says of a word's form."""
    w = [POS.get(t["pos"], t["pos"])]
    if t["degree"]: w.append(DEGREES[t["degree"]])
    if t["gcase"]: w.append(CASES[t["gcase"]])
    if t["person"]: w.append(PERSONS[t["person"]])
    if t["number"]: w.append(NUMBERS[t["number"]])
    if t["gender"] and t["pos"] != "verb" and t["gender"] in GENDERS: w.append(GENDERS[t["gender"]])
    if t["tense"]: w.append(TENSES[t["tense"]])
    if t["mood"]: w.append(MOODS[t["mood"]])
    if t["voice"]: w.append(VOICES[t["voice"]])
    if t["vform"] and t["vform"] != "fin": w.append(VFORMS[t["vform"]])
    return " ".join(w)


class Course:
    def __init__(self):
        self.db = sqlite3.connect(DB)
        self.db.row_factory = sqlite3.Row
        self.words = {r["lemma"]: r for r in self.db.execute("select * from word")}
        self.explain = {r["key"]: r for r in self.db.execute("select * from explain")}
        self.units = {r["n"]: r for r in self.db.execute("select * from unit")}

    def sentence(self, sid):
        return self.db.execute("select * from sentence where id = ?", (sid,)).fetchone()

    def tokens(self, sid):
        return self.db.execute("select * from token where sentence = ? order by n", (sid,)).fetchall()

    def facts(self, s, hide=None):
        """The facts the app holds about a sentence, as they would be handed to a tutor. `hide` is the place of a
        word whose own line is left out (the gap of a gap exercise)."""
        toks = self.tokens(s["id"])
        by_n = {t["n"]: t for t in toks}
        lines = ["Sentence: " + s["text"], "Course translation: " + s["translation"], "Source: " + s["citation"], "Words:"]
        for t in toks:
            if t["n"] == hide:
                continue
            w = self.words.get(t["lemma"])
            line = "- %s: %s, \"%s\"; %s" % (t["form"], w["headword"] if w else "?", w["gloss"] if w else "?", describe(t))
            if t["role"]:
                line += "; " + t["role"].replace("*", "")
            if t["link"] and t["link_to"] in by_n and t["link_to"] != hide:
                other = by_n[t["link_to"]]["form"]
                line += "; " + {"agr": "it agrees with " + other, "subj": "it is the subject of " + other,
                                "obj": "it is the object of " + other, "aux": "it goes with " + other + " to make one verb form",
                                "ant": "it refers back to " + other}[t["link"]]
            if t["use"]:
                e = self.explain["use." + t["use"]]
                line += "; use: %s. %s" % (e["label"].replace("*", ""), e["text"].replace("*", ""))
            lines.append(line)
        return "\n".join(lines)


def main():
    c = Course()
    rnd = random.Random(SEED)             # one generator for each task, so that changing one task's size leaves the others' cases alone
    short = {r["id"] for r in c.db.execute("select id, text from sentence") if 3 <= len(r["text"].split()) <= 16}
    cases = []

    # ---- why: a use the course marks on a word
    def pick_uses(prefixes, n):
        by_use = {}
        for t in c.db.execute("select * from token where use is not null and use != '' order by sentence, n"):
            if t["use"].split(".")[0] in prefixes and t["sentence"] in short:
                by_use.setdefault(t["use"], []).append(t)
        for v in by_use.values():
            rnd.shuffle(v)
        out, seen = [], set()
        while len(out) < n:                      # one of each use in turn, so that rare uses are not crowded out
            for use in sorted(by_use):
                while by_use[use] and by_use[use][-1]["sentence"] in seen:
                    by_use[use].pop()
                if by_use[use] and len(out) < n:
                    t = by_use[use].pop()
                    seen.add(t["sentence"])
                    out.append(t)
        return out

    for kind, toks in (("case", pick_uses(("abl", "acc", "gen"), N_WHY_CASE)), ("subj", pick_uses(("subj",), N_WHY_SUBJ))):
        for t in toks:
            s = c.sentence(t["sentence"])
            e = c.explain["use." + t["use"]]
            if kind == "case":
                q = 'What case is "%s" in this sentence, and what is that case doing here?' % t["form"]
            else:
                q = 'Why is the verb "%s" in the subjunctive in this sentence?' % t["form"]
            cases.append({"id": "why-%d-%d" % (s["id"], t["n"]), "task": "why", "kind": kind, "unit": c.units[s["unit"]]["id"],
                          "sentence": s["text"], "question": q, "facts": c.facts(s),
                          "truth": {"case": CASES.get(t["gcase"]), "use": t["use"], "label": e["label"].replace("*", ""),
                                    "text": e["text"].replace("*", "")}})

    # ---- gap: the learner chose another form of the same word
    rnd = random.Random(SEED + 1)
    gaps = [t for t in c.db.execute("select * from token where options is not null and options != '[]' order by sentence, n")
            if t["sentence"] in short and key_words(t["form_key"])]
    rnd.shuffle(gaps)
    seen, per_stage = set(), {}
    for t in gaps:
        s = c.sentence(t["sentence"])
        stage = c.units[s["unit"]]["stage"]
        if s["id"] in seen or per_stage.get(stage, 0) >= -(-N_GAP // 6) or len([x for x in cases if x["task"] == "gap"]) >= N_GAP:
            continue
        options = [o for o in json.loads(t["options"]) if key_words(o[1]) and o[0].lower() != t["form"].lower()]
        if not options:
            continue
        wrong = rnd.choice(options)
        seen.add(s["id"]); per_stage[stage] = per_stage.get(stage, 0) + 1
        gapped = s["text"][:t["start"]] + "____" + s["text"][t["end"]:]
        w = c.words.get(t["lemma"])
        right_words, wrong_words = key_words(t["form_key"]), key_words(wrong[1])
        q = ('In an exercise the learner had to fill the gap in this sentence with the right form of one word:\n%s\n'
             'The learner chose "%s". The right answer is "%s". Explain to the learner why "%s" is right here and "%s" is not.'
             % (gapped, wrong[0], t["form"], t["form"], wrong[0]))
        facts = (c.facts(s) + "\nThe word in the gap: %s, \"%s\".\nThe right answer \"%s\" is %s.\nThe learner's answer \"%s\" is %s."
                 % (w["headword"], w["gloss"], t["form"], right_words, wrong[0], wrong_words))
        cases.append({"id": "gap-%d-%d" % (s["id"], t["n"]), "task": "gap", "kind": t["pos"], "unit": c.units[s["unit"]]["id"],
                      "sentence": s["text"], "question": q, "facts": facts,
                      "truth": {"right": t["form"], "right_is": right_words, "wrong": wrong[0], "wrong_is": wrong_words}})

    # ---- judge: is the learner's translation acceptable?
    rnd = random.Random(SEED + 2)
    pool = [r for r in c.db.execute("select * from sentence order by id")
            if r["id"] in short and 4 <= len(r["text"].split()) <= 12 and json.loads(r["alternatives"])]
    rnd.shuffle(pool)
    pool = pool[:2 * N_JUDGE]
    if "--candidates" in sys.argv:
        for s in pool[N_JUDGE:]:
            print("%d\t%s\t%s\t%s" % (s["id"], c.units[s["unit"]]["id"], s["text"], s["translation"]))
        return
    wrong = {}
    with open(os.path.join(HERE, "wrong_translations.tsv"), encoding="utf-8") as f:
        for line in f:
            if line.strip() and not line.startswith("#"):
                sid, mistake, text = line.rstrip("\n").split("\t")
                wrong[int(sid)] = (mistake, text)
    for i, s in enumerate(pool):
        if i < N_JUDGE:
            learner, truth = json.loads(s["alternatives"])[0], {"acceptable": True, "mistake": None}
        else:
            mistake, learner = wrong[s["id"]]
            truth = {"acceptable": False, "mistake": mistake}
        q = ('The learner translated the sentence as: "%s"\nIs the learner\'s translation acceptable? It need not use the '
             'same words as any other translation, but it must say what the Latin says. Begin your answer with '
             '"Verdict: acceptable" or "Verdict: not acceptable", then give the reason in one sentence.' % learner)
        cases.append({"id": "judge-%d" % s["id"], "task": "judge", "kind": "right" if truth["acceptable"] else "wrong",
                      "unit": c.units[s["unit"]]["id"], "sentence": s["text"], "question": q, "facts": c.facts(s),
                      "translation": s["translation"], "learner": learner, "truth": truth})

    with open(os.path.join(HERE, "cases.json"), "w", encoding="utf-8") as f:
        json.dump(cases, f, ensure_ascii=False, indent=1)
    count = {}
    for x in cases:
        count[x["task"] + "/" + x["kind"]] = count.get(x["task"] + "/" + x["kind"], 0) + 1
    print(len(cases), "cases:", count)


if __name__ == "__main__":
    main()
