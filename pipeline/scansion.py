"""Scansion of verse lines for Stage 7.

The quantities come from the scansion published at hypotactic.com (David
Chamberlain, CC BY-SA 4.0). This module lays that scansion over a line as
Perseus prints it, and then checks it without trusting it:

  * the pattern must be a hexameter or a pentameter;
  * a syllable called short must not be long by position or hold a diphthong;
  * a syllable called long must be long by position, hold a diphthong, or have
    a vowel that an independent word list (latin-macronizer) calls long;
  * a short vowel must not be one that list knows only as long.

A line is used in the course only if every check passes, so each quantity a
learner is marked against has two sources that agree.
"""
import json
import os
import re
import sys
import unicodedata
import zipfile

VOWELS = set('aeiouy')
DIPHTHONGS = ('ae', 'au', 'oe', 'eu', 'ei', 'ui')
MUTES = set('pbtdcgfk')
LIQUIDS = set('lr')
#: features of the published scansion that mark a licence; such lines are not used
LICENCES = ('hiatus', 'diastole', 'synizesis', 'hardening', 'hypermetric', 'systole', 'AccPl3i')


def strip_marks(s):
    s = unicodedata.normalize('NFD', s)
    return ''.join(c for c in s if not unicodedata.combining(c))


def letters(s):
    """The letters of a text, as both sources can be compared: no marks, i for j, u for v."""
    return re.sub(r'[^a-z]', '', strip_marks(s).lower().replace('j', 'i').replace('v', 'u'))


# ---------------------------------------------------------------- the published scansion

def _walk(x, path, out):
    if isinstance(x, dict):
        if 'segments' in x and 'metre' in x:
            out.append((path, x))
            return
        for k, v in x.items():
            if k in ('licence', 'scansion credit'):
                continue
            _walk(v, path + ([k] if not k.startswith('poem') else []), out)
    elif isinstance(x, list):
        for v in x:
            _walk(v, path, out)


def load_published(sources):
    """{letters of a line: (metre, [syllable dicts with a 'word' index and 'last' flag])}"""
    z = zipfile.ZipFile(os.path.join(sources, 'hypotactic', 'data.zip'))
    index = {}
    for name in z.namelist():
        if not name.endswith('.json'):
            continue
        found = []
        _walk(json.loads(z.read(name)), [], found)
        for path, line in found:
            if line['metre'] not in ('hexameter', 'pentameter'):
                continue
            syllables = []
            words = [w for seg in line['segments'] for w in seg['words'] if w['syllables']]
            for wi, w in enumerate(words):
                for si, s in enumerate(w['syllables']):
                    syllables.append({'text': s['text'], 'length': s['length'], 'features': s['features'],
                                      'word': wi, 'last': si == len(w['syllables']) - 1})
            key = letters(''.join(s['text'] for s in syllables))
            if key and key not in index:
                index[key] = (line['metre'], syllables)
    return index


# ---------------------------------------------------------------- the word list

def load_lexicon(sources):
    """{letters of a form: set of strings, one char per letter: 'L' long vowel, 'S' short or unmarked, '-' other}"""
    lex = {}
    path = os.path.join(sources, 'macronizer', 'repo', 'latin_macronizer', 'macrons.txt')
    for line in open(path, encoding='utf8'):
        parts = line.rstrip('\n').split('\t')
        if len(parts) < 4:
            continue
        marked = parts[3].lower().replace('j', 'i').replace('v', 'u')
        plain, marks = [], []
        for c in marked:
            if c == '_':
                if marks:
                    marks[-1] = 'L'
            elif c == '^':
                continue
            elif c.isalpha():
                plain.append(c)
                marks.append('S' if c in VOWELS else '-')
        lex.setdefault(''.join(plain), set()).add(''.join(marks))
    return lex


ENCLITICS = ('que', 'ne', 'ue')
#: the final i of these is long or short as the verse needs (Allen & Greenough § 604); the list has it short only
COMMON_FINAL_I = ('mihi', 'tibi', 'sibi', 'ubi', 'ibi')


def lexicon_marks(lex, word):
    """Candidate mark strings for a word, an enclitic taken off if need be. None if the list lacks it."""
    if word in COMMON_FINAL_I:
        return lex.get(word, set()) | {m[:-1] + 'L' for m in lex.get(word, set())}
    if word in lex:
        return lex[word]
    for e in ENCLITICS:
        if word.endswith(e) and word[:-len(e)] in lex:
            return {m + '-' * (len(e) - 1) + 'S' if e != 'que' else m + '--S' for m in lex[word[:-len(e)]]}
    return None


# ---------------------------------------------------------------- laying it over the printed line

def align(text, syllables):
    """Each syllable's place in the printed line: [(start, end)], or None if the letters differ."""
    spans, pos = [], 0
    for s in syllables:
        want = letters(s['text'])
        start = None
        for ch in want:
            while pos < len(text) and not letters(text[pos]):
                pos += 1
            if pos >= len(text) or letters(text[pos]) != ch:
                return None
            if start is None:
                start = pos
            pos += 1
        if start is None:
            return None
        spans.append((start, pos))
    if letters(text[pos:]):
        return None
    return spans


def _parts(text):
    """(onset, nucleus, coda, has macron) of one syllable as published, in comparable letters."""
    raw = unicodedata.normalize('NFD', text.lower())
    chars, long_at = [], set()
    for c in raw:
        if c == '̄':
            long_at.add(len(chars) - 1)
        elif unicodedata.combining(c):
            continue
        elif c.isalpha():
            chars.append(c)
    # consonantal u after q, g or s when another vowel follows in the same syllable (quis, lingua, suavis)
    is_vowel = [c in VOWELS for c in chars]
    for i, c in enumerate(chars):
        if c == 'u' and i > 0 and i + 1 < len(chars) and chars[i + 1] in VOWELS:
            if chars[i - 1] in 'qgs':
                is_vowel[i] = False
    first = next((i for i, v in enumerate(is_vowel) if v), None)
    if first is None:
        return ''.join(chars), '', '', False
    last = first
    while last + 1 < len(chars) and is_vowel[last + 1]:
        last += 1
    onset = ''.join(chars[:first])
    nucleus = ''.join(chars[first:last + 1])
    coda = ''.join(chars[last + 1:])
    macron = any(i in long_at for i in range(first, last + 1))
    return onset, nucleus, coda, macron


def _weight(cluster):
    """How many consonants a cluster counts for: h nothing, x and z two, qu one."""
    n, i = 0, 0
    while i < len(cluster):
        c = cluster[i]
        if c == 'h':
            pass
        elif c in 'xz':
            n += 2
        elif c == 'q':
            n += 1
            if i + 1 < len(cluster) and cluster[i + 1] == 'u':
                i += 1
        else:
            n += 1
        i += 1
    return n


def analyse(syllables):
    """For each syllable: nucleus, macron, and what stands between its vowel and the next vowel heard."""
    parts = [_parts(s['text']) for s in syllables]
    out = []
    for i, s in enumerate(syllables):
        onset, nucleus, coda, macron = parts[i]
        cluster, boundary_at, j = coda, None, i
        word_end = s['last']
        if word_end:
            boundary_at = len(cluster)
        while j + 1 < len(syllables):
            j += 1
            o, n, c, _ = parts[j]
            if syllables[j]['length'] == 'elided':
                cluster += o            # its consonants are still spoken; its vowel (and final m) is not
                if syllables[j]['last'] and boundary_at is None:
                    boundary_at = len(cluster)
                continue
            cluster += o
            break
        else:
            j = None
        cluster_spoken = cluster.replace('h', '')
        # intervocalic consonantal i inside a word counts double
        double_j = (not coda and not s['last'] and i + 1 < len(syllables)
                    and parts[i + 1][0].startswith('j'))
        weight = _weight(cluster) + (1 if double_j else 0)
        mute_liquid = (len(cluster_spoken) == 2 and cluster_spoken[0] in MUTES and cluster_spoken[1] in LIQUIDS)
        split_by_words = boundary_at is not None and 0 < len(cluster[:boundary_at].replace('h', '')) < len(cluster_spoken)
        out.append({'nucleus': nucleus, 'macron': macron, 'diphthong': nucleus in DIPHTHONGS,
                    'weight': weight, 'cluster': cluster_spoken, 'mute_liquid': mute_liquid and not split_by_words,
                    'open_before_cluster': s['last'] and not coda and weight >= 2})
    return out


# ---------------------------------------------------------------- the metre

def feet(metre, quantities):
    """The feet of a line as a list of syllable counts, or None if the pattern is not this metre.
    quantities: 'L' or 'S' for each syllable heard; the last may be either."""
    q = list(quantities)
    n = len(q)

    def foot(i):
        if i < n and q[i] == 'L':
            if i + 2 < n and q[i + 1] == 'S' and q[i + 2] == 'S':
                return 3
            if i + 1 < n and q[i + 1] == 'L':
                return 2
        return 0

    if metre == 'hexameter':
        out, i = [], 0
        for _ in range(5):
            f = foot(i)
            if not f:
                return None
            out.append(f)
            i += f
        if n - i != 2 or q[i] != 'L':
            return None
        return out + [2]
    if metre == 'pentameter':
        out, i = [], 0
        for _ in range(2):
            f = foot(i)
            if not f:
                return None
            out.append(f)
            i += f
        if i >= n or q[i] != 'L':
            return None
        out.append(1)
        i += 1
        for _ in range(2):
            if not (i + 2 < n and q[i] == 'L' and q[i + 1] == 'S' and q[i + 2] == 'S'):
                return None
            out.append(3)
            i += 3
        if n - i != 1:
            return None
        return out + [1]
    return None


# ---------------------------------------------------------------- the checks

def scan(text, index, lex):
    """(result, problems). result is None when the line has no usable scansion.

    result = {'metre', 'syllables': [[start, end, code]], 'feet': [...]} with code
    'D' long by a diphthong, 'P' long by position, 'B' long by position and its vowel is long as well,
    'G' long by position, and whether the vowel is long as well is hidden or disputed (before gn, or a form
    the word list knows both ways: lecto), 'L' long before a stop and l or r (the poet's choice),
    'N' long by its vowel alone, 'S' short,
    'M' short before a stop and l or r, 'E' elided, 'X' the last syllable of the line, which may be either."""
    found = index.get(letters(text))
    if not found:
        return None, ['no published scansion']
    metre, syllables = found
    spans = align(text, syllables)
    if spans is None:
        return None, ['letters differ']
    problems = []
    for s in syllables:
        if s['length'] not in ('long', 'short', 'elided'):
            problems.append('unknown length')
        if any(f in s['features'] for f in LICENCES):
            problems.append('licence: ' + s['features'])
    info = analyse(syllables)
    heard = [i for i, s in enumerate(syllables) if s['length'] != 'elided']
    if not heard:
        return None, ['empty']
    quantities = ''.join('L' if syllables[i]['length'] == 'long' else 'S' for i in heard)
    ft = feet(metre, quantities[:-1] + 'L')
    if ft is None:
        problems.append('not a ' + metre)
    codes = []
    for i, s in enumerate(syllables):
        a = info[i]
        if s['length'] == 'elided':
            codes.append('E')
            if not s['last']:
                problems.append('elision inside a word')
            continue
        if i == heard[-1]:
            codes.append('X')
            continue
        # a vowel that ends its word is not made long by the consonants that begin the next
        by_position = a['weight'] >= 2 and not a['open_before_cluster']
        if s['length'] == 'short':
            codes.append('M' if a['mute_liquid'] and (by_position or a['open_before_cluster']) else 'S')
            if a['diphthong'] or a['macron']:
                problems.append('short but long by nature: ' + s['text'])
            elif by_position and not a['mute_liquid']:
                problems.append('short but long by position: ' + s['text'])
            elif a['open_before_cluster'] and not a['mute_liquid']:
                problems.append('short vowel before a cluster: ' + s['text'])
        else:
            if a['diphthong']:
                codes.append('D')
            elif by_position:
                codes.append(('N' if a['macron'] else 'L') if a['mute_liquid'] else 'B' if a['macron'] else 'P')
            elif a['macron']:
                codes.append('N')
            else:
                codes.append('N')
                problems.append('long without a reason: ' + s['text'])
    # the word list: the vowels whose length the metre depends on
    words = {}
    for i, s in enumerate(syllables):
        words.setdefault(s['word'], []).append(i)
    for wi, idxs in words.items():
        word = ''.join(letters(syllables[i]['text']) for i in idxs)
        cands = lexicon_marks(lex, word)
        if cands is None:
            problems.append('not in the word list: ' + word)
            continue
        need, pos, hidden = [], 0, []
        for i in idxs:
            s, a = syllables[i], info[i]
            lt = letters(s['text'])
            # index of the nucleus vowel inside the word
            raw_onset = _parts(s['text'])[0]
            at = pos + len(letters(raw_onset))
            if s['length'] != 'elided' and i != heard[-1] and len(a['nucleus']) == 1:
                if s['length'] == 'short':
                    need.append((at, 'S'))
                elif not (a['weight'] >= 2 and not a['open_before_cluster']):
                    need.append((at, 'L'))
                elif codes[i] == 'P':
                    hidden.append((i, at))
            pos += len(lt)
        ok = any(all(at < len(m) and m[at] == want for at, want in need) for m in cands if len(m) == len(word))
        if not ok:
            problems.append('the word list disagrees: ' + word)
        # long by position, the vowel printed short: is it surely short? Allen & Greenough (§ 603.d) make
        # every vowel before gn long, later grammars do not; and the list may know the form with a long vowel
        fits = [m for m in cands if len(m) == len(word) and all(at < len(m) and m[at] == want for at, want in need)]
        for i, at in hidden:
            if info[i]['cluster'].startswith('gn') or any(m[at] == 'L' for m in fits):
                codes[i] = 'G'
        # hoc and hic before a vowel: long as hocc, hicc where they are nominative or accusative, by the vowel
        # where they are ablative or the adverb. The spelling cannot tell which, so the reason is not asked.
        if word in ('hoc', 'hic') and codes[idxs[0]] == 'N' and any(len(m) == 3 and m[1] == 'S' for m in cands):
            codes[idxs[0]] = 'G'
    spans = divide(text, spans, [s['word'] for s in syllables])
    result = {'metre': metre, 'syllables': [[a, b, c] for (a, b), c in zip(spans, codes)], 'feet': ft}
    return result, problems


def divide(text, spans, words):
    """The syllables divided by sound, as the metre hears them: inside a word a single consonant goes with
    the vowel after it (po-te-rit, a-best: Allen & Greenough § 7.a), and of two consonants that are not a stop
    and l or r the first goes with the vowel before (sig-na); x stays with the vowel before it (sax-a).
    The published division, like § 7.b, sometimes
    follows the make-up of the word instead (pot-erit, ab-est). The quantities are not touched."""
    spans = [list(x) for x in spans]
    plain = strip_marks(text).lower()
    for i in range(len(spans) - 1):
        if words[i] != words[i + 1] or spans[i][1] != spans[i + 1][0]:
            continue
        one, two = plain[spans[i][0]:spans[i][1]], plain[spans[i + 1][0]:spans[i + 1][1]]
        if len(one) >= 2 and one[-1] in 'bcdfgklmnprst' and one[-2] in VOWELS and two[:1] in VOWELS \
                and not (one[-2] == 'u' and one[-3:-2] in ('q', 'g') and len(one) == 3):
            if not (len(two) > 1 and two[0] in 'iu' and two[1] in VOWELS and two[:2] not in ('ui',)):
                spans[i][1] -= 1
                spans[i + 1][0] -= 1
        elif one[-1:] in VOWELS and len(two) > 1 and two[0] == 'x':
            spans[i][1] += 1                 # x is two consonants, c and s: sax-a, like ex-i-gu-a
            spans[i + 1][0] += 1
        elif one[-1:] in VOWELS and len(two) > 2 and two[0] in 'bcdfgklmnprst' and two[1] in 'bcdfgklmnprst' \
                and not (two[0] in MUTES and two[1] in LIQUIDS) and two[:2] not in ('ch', 'ph', 'th', 'rh'):
            spans[i][1] += 1
            spans[i + 1][0] += 1
    return [tuple(x) for x in spans]


def scan_text(shown, lines, index, lex):
    """The scansion of a sentence that is one or more whole verse lines, laid over the sentence as shown.

    (verse, problems): verse = [{'metre', 'start', 'end', 'feet', 'syllables': [[start, end, code]]}], places in `shown`."""
    at = [i for i, ch in enumerate(shown) if letters(ch)]
    if letters(shown) != ''.join(letters(l) for l in lines):
        return None, ['the sentence is not these whole lines']
    verse, problems, base = [], [], 0
    for line in lines:
        result, p = scan(line, index, lex)
        problems += p
        if result is None:
            return None, problems
        here = [i for i, ch in enumerate(line) if letters(ch)]
        order = {i: k for k, i in enumerate(here)}
        syllables = []
        for a, b, code in result['syllables']:
            first, last = order[a], order[max(i for i in here if i < b)]
            syllables.append([at[base + first], at[base + last] + 1, code])
        verse.append({'metre': result['metre'], 'start': syllables[0][0], 'end': syllables[-1][1],
                      'feet': result['feet'], 'syllables': syllables})
        base += len(here)
    # a line takes the punctuation beside it: all that stands before the space that divides two lines
    for k, v in enumerate(verse):
        if k == 0:
            v['start'] = 0
        if k == len(verse) - 1:
            v['end'] = len(shown)
        else:
            gap = shown[v['end']:verse[k + 1]['start']]
            # "amori — Ergo": a dash between two lines stays with the line it ends
            cut = gap.rfind(' ') if ' ' in gap else len(gap)
            verse[k + 1]['start'] = v['end'] + (cut + 1 if ' ' in gap else cut)
            v['end'] += cut
    return verse, problems


if __name__ == '__main__':
    sources = sys.argv[1]
    index = load_published(sources)
    lex = load_lexicon(sources)
    for text in sys.argv[2:]:
        result, problems = scan(text, index, lex)
        print(text)
        if result:
            print('  ', result['metre'], result['feet'],
                  ' '.join(text[a:b] + ':' + c for a, b, c in result['syllables']))
        print('  ', problems or 'verified')
