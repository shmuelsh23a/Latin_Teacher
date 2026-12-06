#!/usr/bin/env python3
"""Scores the answers of the tutor study against what the course knows.

What a program can score, it scores:
  judge  the verdict line against whether the translation was an accepted one or one with a mistake written in
  why    (case questions) whether the first case the answer names is the word's case
  gap    whether the answer says, of each of the two forms, what tells it from the other (ablative / accusative,
         singular / plural, imperfect / perfect ...)
Whether an explanation is true cannot be scored by a program. For that, every "why" and "gap" answer was read and
given a grade in grades.tsv (right, partly, wrong: the rule is at the top of that file).

usage: score.py [--thinking] [--sheet [TASK]]      --sheet prints the answers beside the truth, for reading
"""
import collections, csv, json, os, re, sys

HERE = os.path.dirname(os.path.abspath(__file__))
CASE_NAMES = ("nominative", "genitive", "dative", "accusative", "ablative", "vocative", "locative")


def load(thinking):
    cases = {c["id"]: c for c in json.load(open(os.path.join(HERE, "cases.json"), encoding="utf-8"))}
    name = "answers-thinking.jsonl" if thinking else "answers.jsonl"
    answers = [json.loads(line) for line in open(os.path.join(HERE, name), encoding="utf-8")]
    return cases, answers


def verdict(answer):
    m = re.search(r"verdict:\W*(not acceptable|unacceptable|acceptable)", answer, re.I)
    return None if not m else m.group(1).lower() == "acceptable"


def first_case(answer):
    found = [(m.start(), m.group(0).lower()) for m in re.finditer("|".join(CASE_NAMES), answer, re.I)]
    return min(found)[1] if found else None


def tells(a, b):
    """The words of description a that description b lacks: what tells the one form from the other."""
    return [w for w in a.split() if w not in b.split()]


def names_both(case, answer):
    t, low = case["truth"], answer.lower()
    return (all(w in low for w in tells(t["right_is"], t["wrong_is"])),
            all(w in low for w in tells(t["wrong_is"], t["right_is"])))


def grades():
    path = os.path.join(HERE, "grades.tsv")
    out = {}
    if os.path.exists(path):
        for row in csv.reader((l for l in open(path, encoding="utf-8") if not l.startswith("#")), delimiter="\t"):
            if row:
                out[(row[0], row[1], row[2])] = (row[3], row[4] if len(row) > 4 else "")
    return out


def pct(n, of):
    return "%d of %d (%d%%)" % (n, of, round(100 * n / of)) if of else "-"


def main():
    thinking = "--thinking" in sys.argv
    cases, answers = load(thinking)
    run = "thinking" if thinking else "plain"
    if "--sheet" in sys.argv:
        task = sys.argv[sys.argv.index("--sheet") + 1] if len(sys.argv) > sys.argv.index("--sheet") + 1 else None
        for a in answers:
            c = cases[a["id"]]
            if task and c["task"] != task:
                continue
            if a["condition"] == "cold":
                print("\n=== %s  [%s]  %s" % (c["id"], c["unit"], c["sentence"]))
                print("    Q: " + c["question"].replace("\n", " / "))
                print("    TRUTH: " + json.dumps(c["truth"], ensure_ascii=False))
            print("  -- %s: %s" % (a["condition"], a["answer"].replace("\n", " / ")))
        return

    by = collections.defaultdict(list)
    for a in answers:
        by[(cases[a["id"]]["task"], a["condition"])].append(a)
    secs = sorted(a["seconds"] for a in answers)
    print("%d answers; seconds per answer: median %.1f, longest %.1f" % (len(answers), secs[len(secs) // 2], secs[-1]))

    print("\nJudge a translation (the verdict line)")
    for cond in ("cold", "translation", "facts"):
        rows = by[("judge", cond)]
        good = [a for a in rows if cases[a["id"]]["truth"]["acceptable"]]
        bad = [a for a in rows if not cases[a["id"]]["truth"]["acceptable"]]
        none = sum(verdict(a["answer"]) is None for a in rows)
        print("  %-12s accepted translations passed: %s; mistakes caught: %s; no verdict: %d" % (
            cond, pct(sum(verdict(a["answer"]) is True for a in good), len(good)),
            pct(sum(verdict(a["answer"]) is False for a in bad), len(bad)), none))

    print("\nWhat case is this word (the first case the answer names)")
    for cond in ("cold", "facts"):
        rows = [a for a in by[("why", cond)] if cases[a["id"]]["kind"] == "case"]
        print("  %-12s %s" % (cond, pct(sum(first_case(a["answer"]) == cases[a["id"]]["truth"]["case"] for a in rows), len(rows))))

    print("\nWrong answer in a gap (the answer says what tells each form from the other)")
    for cond in ("cold", "facts"):
        rows = by[("gap", cond)]
        both = [names_both(cases[a["id"]], a["answer"]) for a in rows]
        print("  %-12s right form: %s; learner's form: %s; both: %s" % (
            cond, pct(sum(r for r, _ in both), len(rows)), pct(sum(w for _, w in both), len(rows)),
            pct(sum(r and w for r, w in both), len(rows))))

    g = grades()
    if any(k[0] == run for k in g):
        print("\nRead and graded (grades.tsv)")
        for task, kinds in (("why", ("case", "subj")), ("gap", (None,))):
            for kind in kinds:
                for cond in ("cold", "facts"):
                    rows = [a for a in by[(task, cond)] if kind is None or cases[a["id"]]["kind"] == kind]
                    count = collections.Counter(g.get((run, a["id"], cond), ("ungraded",))[0] for a in rows)
                    print("  %-4s %-5s %-6s %s" % (task, kind or "", cond, "; ".join(
                        "%s %s" % (k, pct(count[k], len(rows))) for k in ("right", "partly", "wrong", "ungraded") if count[k])))


if __name__ == "__main__":
    main()
