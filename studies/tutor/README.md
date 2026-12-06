# The tutor study

An experiment on a computer, with no change to the app: can a model small
enough to run on a phone answer a learner's questions about the course's
sentences? The findings are in
[docs/reports/tutor-experiment.md](../../docs/reports/tutor-experiment.md).
This folder holds what is needed to check them or to run the experiment
again.

| File | What it is |
|---|---|
| `make_cases.py` | draws the 140 cases from the app's content database (seeded: the same cases every time) |
| `wrong_translations.tsv` | thirty translations with one mistake each, written by hand |
| `cases.json` | the cases: question, the facts the app holds, and the answer the course knows |
| `run.py` | puts the cases to a model and writes down its answers |
| `answers.jsonl` | Gemma 4 E2B, answering at once |
| `answers-e4b.jsonl` | Gemma 4 E4B, answering at once (asked cold on every second case only) |
| `answers-thinking.jsonl` | Gemma 4 E2B, allowed to reason first, on every second case |
| `score.py` | scores what a program can score, and counts the grades |
| `grades.tsv` | every explanation that was read, with its grade and the reason |
| `grades-second.tsv` | the same answers graded again by a second reader |

`cases.json` was drawn from the content database of version 1.0-rc7 as it
stood before the corrections the study led to (three sentences changed; the
report lists them). Drawn again from today's database the cases are the
same but for those sentences, so `make_cases.py` should not be run over the
`cases.json` that these answers belong to.

## Running it again

The models are not in the repository. They are the LiteRT-LM files that
Google publishes for phones:
[gemma-4-E2B-it.litertlm](https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm)
(2.6 GB) and
[gemma-4-E4B-it.litertlm](https://huggingface.co/litert-community/gemma-4-E4B-it-litert-lm)
(3.7 GB). The runtime is the Python package `litert-lm` (version 0.20.1 was
used), which runs them on a computer's processor.

```bash
python3 -m venv venv && venv/bin/pip install litert-lm
```

```bash
venv/bin/python run.py gemma-4-E2B-it.litertlm
```

```bash
venv/bin/python run.py gemma-4-E4B-it.litertlm --name e4b --conditions facts,translation,compare
```

```bash
venv/bin/python run.py gemma-4-E4B-it.litertlm --name e4b --every 2 --conditions cold
```

```bash
venv/bin/python run.py gemma-4-E2B-it.litertlm --name thinking --thinking --every 2 --tasks why,gap --conditions facts
```

```bash
venv/bin/python run.py gemma-4-E2B-it.litertlm --name thinking --thinking --every 2 --tasks judge --conditions translation
```

```bash
python3 score.py
```

`score.py --run e4b` and `--run thinking` score the other two runs;
`score.py --sheet why` (or `gap`, `judge`) prints the answers beside what
the course knows, which is how they were read. The sampling is fixed, so a
second run on the same kind of machine should give the same answers; this
was not tried on another machine.
