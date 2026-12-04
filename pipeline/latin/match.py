"""Give annotated sentences the corpus's printed text and citation."""
import collections
from dataclasses import dataclass

from . import align as AL
from .corpus import fold

OPENING = "\"'“‘(«["
CLOSING = ".,;:!?\"'”’)»]"


@dataclass(slots=True)
class Match:
    edition: object         # corpus.Edition
    first: int              # index of the first word in edition.words
    last: int
    ref_from: str
    ref_to: str
    text: str


def chunk_key(s):
    """Sentences that belong to the same corpus document."""
    if s.module == "proiel" and "Vulgate" in s.work:
        return (s.module, s.work, s.ref.split(" ")[0])     # one chunk per book: MATT, MARK ...
    return (s.module, s.work, "")


def orth_words(s):
    """The sentence as written words: [(folded form, [token indices])], enclitics joined."""
    out = []
    for i, t in enumerate(s.tokens):
        if t.pos == "punct":
            continue
        if t.enclitic and out:
            out[-1][0] += t.form
            out[-1][1].append(i)
        else:
            out.append([t.form, [i]])
    return [(fold(f), idx) for f, idx in out]


def _text(ed, first, last):
    u0, u1 = ed.unit_of[first], ed.unit_of[last]
    a, b = ed.start[first], ed.end[last]
    t0, t1 = ed.units[u0]["text"], ed.units[u1]["text"]
    while a > 0 and t0[a - 1] in OPENING:
        a -= 1
    while b < len(t1) and t1[b] in CLOSING:
        b += 1
    if u0 == u1:
        return t0[a:b]
    return " ".join([t0[a:]] + [ed.units[u]["text"] for u in range(u0 + 1, u1)] + [t1[:b]])


def match_all(sentences, editions, min_share=0.3, log=None):
    """Returns {index in sentences: Match} and per-chunk statistics."""
    prints = {}
    for ed in editions:
        ed.load()
        prints[ed.key] = AL.fingerprint(ed.words)
        ed.unload()
    by_key = {ed.key: ed for ed in editions}

    chunks = collections.defaultdict(list)
    for n, s in enumerate(sentences):
        chunks[chunk_key(s)].append(n)

    choice = {}
    for key, members in chunks.items():
        words = [w for n in members for w, _ in orth_words(sentences[n])]
        ed_key, share = AL.best_edition(words, prints)
        choice[key] = (ed_key, share)

    out, stats = {}, []
    by_edition = collections.defaultdict(list)
    for key, (ed_key, share) in choice.items():
        if ed_key and share >= min_share:
            by_edition[ed_key].append(key)
        else:
            stats.append((key, ed_key, share, len(chunks[key]), 0))
    for ed_key, keys in by_edition.items():
        ed = by_key[ed_key].load()
        b_unique = AL._unique_positions(ed.words)
        for key in keys:
            members = chunks[key]
            a, spans = [], []
            for n in members:
                ws = orth_words(sentences[n])
                spans.append((len(a), len(a) + len(ws)))
                a.extend(w for w, _ in ws)
            m = AL.align(a, ed.words, b_unique)
            ok = 0
            for n, (lo, hi) in zip(members, spans):
                found = AL.run(a, lo, hi, m, ed.words) if hi > lo else None
                if not found:
                    continue
                first, last = found
                out[n] = Match(ed, first, last, ed.units[ed.unit_of[first]]["ref"],
                               ed.units[ed.unit_of[last]]["ref"], _text(ed, first, last))
                ok += 1
            stats.append((key, ed_key, choice[key][1], len(members), ok))
        # the edition stays loaded: Match objects point into it
    return out, stats
