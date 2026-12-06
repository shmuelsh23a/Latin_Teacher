# Corpus

Latin texts from the [Perseus Digital Library](https://www.perseus.tufts.edu/hopper/),
collected on 2026-12-04, converted from TEI XML to plain text with citations,
plus the Vulgate Bible from a public-domain edition.

There are two copies of largely the same Perseus library, because Perseus
publishes it in two places and they differ in coverage and in licence.

| Folder | Source | Latin documents | Latin words | Licence |
|---|---|---|---|---|
| `perseus-dl/` | Perseus's data release, [PerseusDL/canonical-latinLit](https://github.com/PerseusDL/canonical-latinLit) at commit `73723c2` | 364 editions of 351 works, 56 authors | 7.04 million | CC BY-SA 4.0 |
| `hopper/` | The Hopper website, every document its Greco-Roman collection lists as Latin | 281 of 283 | 7.33 million (6.34 million of ancient text) | free for non-commercial use, see below |
| `vulgate/` | [seven1m/open-bibles](https://github.com/seven1m/open-bibles) at commit `3c3298f`: the Clementine Vulgate | 73 books, 35,809 verses | 0.61 million | public domain |

`perseus-dl/` also holds 156 English translations (8.6 million words) covering
148 of the works, divided by the same book/chapter/section numbers as the Latin.
`vulgate/` also holds the Douay-Rheims translation (1899 American edition),
which follows the Vulgate verse by verse: all but 6 Latin verses have an English
verse with the same number.

**Use `perseus-dl/` as the base.** It is newer, corrected, more complete and
has the more permissive licence. The Hopper copy adds only:

- Servius's commentaries on Vergil (373,000 words)
- Cicero, *De Legibus* (18,000 words)
- Augustus, *Res Gestae* (2,600 words)
- Francis Glass, *Washingtonii Vita* (1835; modern Latin)

Everything else on the Hopper is also in the data release, sometimes in a
different edition. In the other direction, the data release has 83 editions
(851,000 words) that the Hopper does not list, mainly Cicero and Tertullian.

## What is missing

Two Hopper documents could not be downloaded:

- **Latin Vulgate** (`1999.02.0060`): the server cuts the file off partway on
  every attempt. The only other route is one request per verse (about 31,000),
  which is not a reasonable load to put on their server. Not in the data
  release either. `vulgate/` replaces it with the Clementine edition from
  another source, so it is not Perseus's text.
- **Propertius, *Elegies*, ed. Katz** (`1999.02.0066`): the site answers "this
  text is not available for download". Propertius is in the data release in
  another edition.

Only the Greco-Roman collection was scraped. The Hopper's Renaissance and
other collections contain later Latin and were left out as not classical.

## Files

Each edition is one gzipped JSON-lines file under `lat/` or `eng/`. One line is
one citable unit, the smallest piece the edition numbers: a verse line or a
prose section.

```json
{"ref": "1.1.1", "kind": "p", "text": "Gallia est omnis divisa in partes tres, quarum unam incolunt Belgae, ..."}
```

- `ref` — the citation within the work (book.chapter.section, book.line,
  poem.line, act.scene.line, ...), as the edition numbers it
- `kind` — `l` for a verse line, `p` for prose
- `text` — the reading text. Notes, speaker names, stage directions, headings,
  deleted text and variant readings are left out. A lacuna is shown as `[...]`.

`catalog.json` in each folder lists every edition with author, title, editor,
identifier (CTS URN or Hopper document id), unit and word counts, and file name.

In `hopper/catalog.json`:

- `category` is `text` (243 ancient works), `commentary` (Servius), `neo-latin`
  (Glass) or `editorial` (34 documents the site labels Latin that are really a
  modern editor's notes, apparatus, introduction or index, many of them in
  German). Use only `text` for teaching material.
- `perseus_dl_overlap` is the share of the document also found in `perseus-dl/`.
- `parts` lists the sub-works of collected editions (e.g. the twelve Lives in
  Suetonius).

## Known rough edges

- Words hyphenated across a line break in the printed edition sometimes keep
  the hyphen (*doma-retur*).
- Spelling conventions differ between editions (*u/v*, *i/j*, whether a
  sentence starts with a capital). The Vulgate uses *j* (*juxta*, *cujus*); its
  *æ/œ* ligatures have been written out as *ae/oe*.
- A few short works have no internal numbering in the source and come out as a
  single unit.
- No macrons, no lemmas, no grammatical annotation. See `docs/PLAN.md`.

## Rebuilding

```bash
python3 tools/hopper_catalog.py collection.html catalog.json   # from a saved copy of the collection page
python3 tools/hopper_fetch.py catalog.json raw/                # one request per second, resumable
python3 tools/build_corpus.py hopper catalog.json raw/ corpus/hopper
python3 tools/build_corpus.py github path/to/canonical-latinLit corpus/perseus-dl
python3 tools/compare_sources.py corpus/hopper corpus/perseus-dl
python3 tools/build_vulgate.py lat-clementine.usfx.xml eng-dra.usfx.xml corpus/vulgate   # files from seven1m/open-bibles
python3 tools/build_sentences.py corpus/perseus-dl corpus/hopper corpus/vulgate --out sentences.jsonl.gz
```

Needs Python 3 and `lxml`. The raw XML is not kept in this repository.

## Licence and credit

**`perseus-dl/`** — Text provided by the Perseus Digital Library, Tufts
University, under a
[Creative Commons Attribution-ShareAlike 4.0 International License](https://creativecommons.org/licenses/by-sa/4.0/).
Perseus asks that modifications be offered back to them. The files here are
derived works and carry the same licence.

**`hopper/`** — Every file downloaded from the Hopper carries this statement,
with the funder varying by text (the National Endowment for the Humanities, the
Mellon Foundation, the Annenberg CPB/Project, Tufts University, NSF and NEH
Digital Libraries Initiative Phase 2, the Fund for the Improvement of
Postsecondary Education, the National Library of Medicine):

> This text may be freely distributed, subject to the following restrictions:
> You credit Perseus, as follows, whenever you use the document: Text provided
> by Perseus Digital Library, with funding from The National Endowment for the
> Humanities. Original version available for viewing and download at
> http://www.perseus.tufts.edu/hopper/. You leave this availability statement
> intact. You use it for non-commercial purposes only. You offer Perseus any
> modifications you make.

So the `hopper/` files may not be used commercially. Three of them (the
*Res Gestae*, Boethius and Sulpicia) carry no statement at all; treat them
the same way.

The statement asks to be left intact. The files here are conversions and do
not hold the XML header it stood in, so the statement of each text is kept,
word for word, in `hopper/catalog.json` under `availability` (empty for the
three texts that have none). `tools/build_corpus.py` writes it there.

**`vulgate/`** — The Clementine Latin Vulgate and the Douay-Rheims Bible (1899
American edition) are in the public domain. Files taken from
[seven1m/open-bibles](https://github.com/seven1m/open-bibles).
