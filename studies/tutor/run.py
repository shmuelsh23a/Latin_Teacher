#!/usr/bin/env python3
"""Puts every case of cases.json to a model that can run on a phone, and writes down what it answers.

Each case is asked afresh (no memory of the others), with the sampling fixed so that a run can be repeated:
  cold         the sentence and the question, nothing else
  translation  (translation cases only) with the course's own translation
  facts        with everything the app holds about the sentence: translation, and for every word its dictionary
               entry, form, role and marked use

  compare      (translation cases only) with the course's translation, and asked to name the difference in
               meaning first and give the verdict last

usage: run.py MODEL.litertlm [--name NAME] [--thinking] [--conditions a,b] [--tasks why,gap] [--every N] [--only N] [--threads N]
Needs the package litert-lm (pip install litert-lm). Answers go to answers.jsonl beside this file, or to
answers-NAME.jsonl; a run that was stopped carries on where it left off, and a condition added later is filled in.
--thinking lets the model reason before it answers; --every N takes every Nth case.
"""
import json, os, sys, time
import litert_lm as L

HERE = os.path.dirname(os.path.abspath(__file__))
TUTOR = ("You are the tutor inside an app that teaches Latin from real sentences of Latin authors. "
         "Answer the learner's question in plain English, in at most three sentences. Be exact about forms and grammar.")
GROUNDED = (" With the question you are given what the app knows about the sentence. It is reliable: build your answer "
            "on it and do not contradict it.")


def prompts(case):
    """(condition, system message, user message) for every condition the case is run under."""
    q = case["question"]
    cold = q if case["task"] == "gap" else "Sentence: %s\n\n%s" % (case["sentence"], q)
    out = [("cold", TUTOR, cold)]
    if case["task"] == "judge":
        out.append(("translation", TUTOR + GROUNDED,
                    "Sentence: %s\nCourse translation: %s\n\n%s" % (case["sentence"], case["translation"], q)))
        out.append(("compare", TUTOR + GROUNDED,
                    "Sentence: %s\nCourse translation: %s\nLearner's translation: %s\n\n"
                    "Does the learner's translation say the same thing as the course translation? A difference of "
                    "wording does not matter. A difference in who does what, in tense, in number, in a negative or in "
                    "the meaning of a word does. First say in one sentence what the difference in meaning is, or that "
                    "there is none. Then end with a line \"Verdict: acceptable\" or \"Verdict: not acceptable\"."
                    % (case["sentence"], case["translation"], case["learner"])))
    out.append(("facts", TUTOR + GROUNDED, "%s\n\nWhat the app knows about the sentence:\n%s" % (q, case["facts"])))
    return out


def main():
    args = sys.argv[1:]
    thinking = "--thinking" in args
    only = int(args[args.index("--only") + 1]) if "--only" in args else None
    threads = int(args[args.index("--threads") + 1]) if "--threads" in args else 4
    name = args[args.index("--name") + 1] if "--name" in args else None
    wanted = args[args.index("--conditions") + 1].split(",") if "--conditions" in args else None
    every = int(args[args.index("--every") + 1]) if "--every" in args else 1
    tasks = args[args.index("--tasks") + 1].split(",") if "--tasks" in args else None
    cases = json.load(open(os.path.join(HERE, "cases.json"), encoding="utf-8"))[::every]
    if only:
        step = max(1, len(cases) // only)
        cases = cases[::step][:only]
    path = os.path.join(HERE, "answers-%s.jsonl" % name if name else "answers.jsonl")
    done = set()
    if os.path.exists(path):
        done = {(r["id"], r["condition"]) for r in map(json.loads, open(path, encoding="utf-8"))}
    L.set_min_log_severity(L.LogSeverity.ERROR)
    t0 = time.time()
    engine = L.Engine(args[0], backend=L.Backend.CPU(thread_count=threads), max_num_tokens=4096)
    print("model loaded in %.1f s" % (time.time() - t0), flush=True)
    with open(path, "a", encoding="utf-8") as out:
        for i, case in enumerate(cases):
            if tasks and case["task"] not in tasks:
                continue
            for condition, system, user in prompts(case):
                if (case["id"], condition) in done or (wanted and condition not in wanted):
                    continue
                t = time.time()
                conv = engine.create_conversation(
                    messages=[L.Message.system(system)],
                    sampler_config=L.SamplerConfig(top_k=1, temperature=0.0, seed=1),
                    thinking_config=L.ThinkingConfig(enable_thinking=thinking),
                    max_output_tokens=1200 if thinking else 220)
                answer = str(conv.send_message(user)).strip()
                out.write(json.dumps({"id": case["id"], "condition": condition, "seconds": round(time.time() - t, 1),
                                      "prompt_chars": len(system) + len(user), "answer": answer}, ensure_ascii=False) + "\n")
                out.flush()
            print("%d/%d %s %.0f s" % (i + 1, len(cases), case["id"], time.time() - t0), flush=True)


if __name__ == "__main__":
    main()
