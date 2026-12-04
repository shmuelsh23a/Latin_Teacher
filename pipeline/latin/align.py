"""Match annotated sentences to the printed text of a corpus edition.

The annotated sources carry their own copy of each text, without punctuation
or with another editor's readings. A sentence is accepted only if its words
are found in the corpus as an unbroken run, each equal up to spelling
(corpus.fold). The sentence then takes the corpus's text and citation.
"""
import bisect, difflib, zlib

K = 3            # words per anchor
SAMPLE = 4       # one n-gram in SAMPLE is used to guess which edition a text is


def _grams(words):
    return [zlib.crc32(" ".join(words[i:i + K]).encode()) for i in range(len(words) - K + 1)]


def fingerprint(words):
    return {g for g in _grams(words) if g % SAMPLE == 0}


def best_edition(words, prints):
    """prints: {edition_key: fingerprint}. Returns (key, share of sampled n-grams found)."""
    mine = fingerprint(words)
    if not mine:
        return None, 0.0
    best, score = None, 0
    for key, fp in prints.items():
        n = len(mine & fp)
        if n > score:
            best, score = key, n
    return best, score / len(mine)


def _unique_positions(words):
    pos, dup = {}, set()
    for i, g in enumerate(_grams(words)):
        if g in pos:
            dup.add(g)
        else:
            pos[g] = i
    for g in dup:
        del pos[g]
    return pos


def _increasing(pairs):
    """Longest run of (i, j) pairs increasing in both; pairs are sorted by i."""
    tails, tail_idx, prev = [], [], [-1] * len(pairs)
    for n, (_, j) in enumerate(pairs):
        k = bisect.bisect_left(tails, j)
        if k == len(tails):
            tails.append(j)
            tail_idx.append(n)
        else:
            tails[k] = j
            tail_idx[k] = n
        prev[n] = tail_idx[k - 1] if k else -1
    out, n = [], tail_idx[-1] if tail_idx else -1
    while n >= 0:
        out.append(pairs[n])
        n = prev[n]
    return out[::-1]


def align(a, b, b_unique=None):
    """a, b: lists of folded words. Returns a list: for each word of a, the index
    of the equal word in b that it corresponds to, or -1."""
    match = [-1] * len(a)
    if len(a) < K or len(b) < K:
        return match
    b_unique = b_unique if b_unique is not None else _unique_positions(b)
    a_unique = _unique_positions(a)
    pairs = sorted((i, b_unique[g]) for g, i in a_unique.items() if g in b_unique)
    anchors = _increasing(pairs)
    for i, j in anchors:
        for d in range(K):
            match[i + d] = j + d

    def fill(a0, a1, b0, b1):
        if a1 <= a0 or b1 <= b0:
            return
        if (a1 - a0) > 3000 or (b1 - b0) > 3000:
            return
        sm = difflib.SequenceMatcher(None, a[a0:a1], b[b0:b1], autojunk=False)
        for blk in sm.get_matching_blocks():
            for d in range(blk.size):
                match[a0 + blk.a + d] = b0 + blk.b + d

    if not anchors:
        return match
    # between anchors
    for (i1, j1), (i2, j2) in zip(anchors, anchors[1:]):
        if i2 > i1 + K or j2 > j1 + K:
            fill(i1 + K, i2, j1 + K, j2)
    # before the first and after the last, look only as far as the text could reach
    i, j = anchors[0]
    fill(0, i, max(0, j - 2 * i - 20), j)
    i, j = anchors[-1]
    rest = len(a) - (i + K)
    fill(i + K, len(a), j + K, min(len(b), j + K + 2 * rest + 20))
    return match


def run(a, lo, hi, m, b):
    """Is a[lo:hi] an unbroken run of b? m is align()'s answer for a. Words may be
    divided differently (prius quam / priusquam). Returns (first, last) in b, or None."""
    starts = []
    for i in range(lo, min(hi, lo + 4)):
        if m[i] >= 0:
            for d in (0, -1, 1):
                j = m[i] - (i - lo) + d
                if j >= 0 and j not in starts:
                    starts.append(j)
            break
    for first in starts:
        i, j = lo, first
        while i < hi and j < len(b):
            if a[i] == b[j]:
                i, j = i + 1, j + 1
            elif j + 1 < len(b) and a[i] == b[j] + b[j + 1]:
                i, j = i + 1, j + 2
            elif i + 1 < hi and a[i] + a[i + 1] == b[j]:
                i, j = i + 2, j + 1
            else:
                break
        if i == hi:
            return first, j - 1
    return None
