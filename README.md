# Latin Teacher

An Android app to learn and practise Latin: Duolingo-style lessons that teach
the grammar explicitly and use real sentences and passages from classical
authors.

- **[docs/PLAN.md](docs/PLAN.md)** — the plan for the app. Start here.
- **[corpus/](corpus/README.md)** — the Latin texts: about 7 million words by
  56 authors from the Perseus Digital Library, plus the Vulgate Bible, with
  English translations.
- **tools/** — the scripts that collected and converted the texts.
- **pipeline/** — builds the graded sentence bank from the corpus and the
  hand-annotated datasets: `fetch_sources.sh`, then `build.py`.
- **[docs/reports/milestone-1.md](docs/reports/milestone-1.md)** — what the
  sentence bank holds: how many real sentences each unit of the course has.

The app itself is not built yet.

Texts are provided by the [Perseus Digital Library](https://www.perseus.tufts.edu/hopper/),
Tufts University. See [corpus/README.md](corpus/README.md) for licences.
