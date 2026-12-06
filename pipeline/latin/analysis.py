"""Load the annotated sources, work out what each sentence requires, and when it becomes readable."""
import collections, heapq, json, os

from .constructions import constructions
from .corpus import WORD, sentences as sentences_of
from .model import norm, Sentence, Token
from .skills import skills, lemma_skills, _adjective_class
from .sources import lasla, proiel, ldt
from .words import Words, agrees

HERE = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))

# preferred first when the same sentence is in several sources: syntax beats morphology only
READERS = [
    ("perseus-treebank", ldt.read, "treebank_data"),
    ("proiel", proiel.read, "UD_Latin-PROIEL"),
    ("lasla", lasla.read, "LASLA"),
]
INFLECTED = ("noun", "propn", "adj", "verb", "pron", "det", "num")


def load_modules():
    with open(os.path.join(HERE, "modules.json"), encoding="utf-8") as f:
        return {m["id"]: m for m in json.load(f)["modules"]}


def load_curriculum():
    with open(os.path.join(HERE, "curriculum.json"), encoding="utf-8") as f:
        cur = json.load(f)
    unit_of = {}
    for i, u in enumerate(cur["units"]):
        for s in u["skills"]:
            assert s not in unit_of, "skill taught twice: " + s
            unit_of[s] = i
    return cur["units"], unit_of


def load_sentences(sources_dir, profile, hidden=None):
    """All sentences the profile may use, duplicates across sources removed: the first source
    that has a sentence keeps it.

    Now and then the first source has the words and no analysis of them (the Perseus treebank's
    "nihilne te nocturnum praesidium Palati ..." in the first speech against Catiline), and a
    later source has the same sentence analysed. With a list in `hidden`, each such pair is added
    to it as (the sentence kept, the analysed one), so that the second can be kept for reading.
    The caller must judge the first again once the inflection classes are filled in."""
    modules = load_modules()
    seen, out = {}, []
    for module, reader, folder in READERS:
        if profile == "commercial" and not modules[module]["commercial"]:
            continue
        for s in reader(os.path.join(sources_dir, folder)):
            key = " ".join(norm(t.form) for t in s.tokens if t.pos != "punct")
            if not key:
                continue
            if key in seen:
                first = seen[key]
                if hidden is not None and first is not None and first.module != s.module \
                        and unusable(first) == "word without analysis" \
                        and unusable(s) in (None, "no finite verb"):
                    hidden.append((first, s))
                    seen[key] = None        # one stand-in is enough
                continue
            seen[key] = s
            out.append(s)
    return out


def inflection_lexicon(sentences):
    """lemma -> inflection class, from the sources that record it (LASLA)."""
    votes = collections.defaultdict(collections.Counter)
    for s in sentences:
        for t in s.tokens:
            if t.infl and t.pos in INFLECTED:
                group = "verb" if t.pos == "verb" else "nominal"
                votes[(t.lemma, group)][(t.infl, t.gender if t.pos in ("noun", "propn") else None)] += 1
    return {k: c.most_common(1)[0][0] for k, c in votes.items()}


def fill_inflection(sentences, lexicon):
    missing = collections.Counter()
    for s in sentences:
        for t in s.tokens:
            if t.infl is None and t.pos in INFLECTED:
                hit = lexicon.get((t.lemma, "verb" if t.pos == "verb" else "nominal"))
                if hit:
                    t.infl = hit[0]
                else:
                    missing[t.lemma] += 1
    return missing


def unusable(s):
    """Why a sentence cannot be lesson material, or None if it can."""
    if "ragment" in s.work:
        return "fragmentary work"
    finite = False
    for t in s.tokens:
        if t.pos == "punct":
            continue
        if t.pos == "x" or not t.lemma:
            return "word without analysis"
        if t.pos == "verb":
            if not t.vform:
                return "word without analysis"
            if t.vform == "fin":
                finite = True
        elif t.pos in ("noun", "adj", "pron", "det") and not t.case and t.infl != "indecl":
            return "word without analysis"
    if not finite:
        return "no finite verb"
    if s.tokens[0].enclitic:
        return "starts mid-word"
    last = [t for t in s.tokens if t.pos != "punct"][-1]
    if last.pos in ("cconj", "sconj") and not last.enclitic and len(s.tokens) > 1:
        return "ends mid-clause"
    return None


def word_count(s):
    return sum(1 for t in s.tokens if t.pos != "punct" and not t.enclitic)


def vocabulary_schedule(sentences, unit_of, n_units, per_unit, pool=None):
    """Assign each lemma the unit that introduces it, per_unit lemmas a unit, never
    before the unit that teaches how the word inflects.

    Without pool: most frequent first, three places in five for nouns, verbs and
    adjectives and the rest for other words. With pool, a list of (grammar unit, lemmas)
    for the sentences on offer: at each unit take the words that complete the most
    sentences whose grammar has been taught, frequency deciding ties."""
    freq = collections.Counter()
    classes = collections.defaultdict(collections.Counter)
    content = collections.Counter()
    for s in sentences:
        if s.excerpt_of:
            continue
        for t in s.tokens:
            if t.pos in ("punct", "propn", "x") or not t.lemma:
                continue
            freq[t.lemma] += 1
            content[t.lemma] += t.pos in ("noun", "verb", "adj")
            for sk in lemma_skills(t):
                classes[t.lemma][sk] += 1
            if t.pos == "adj" and t.degree and _adjective_class(t):
                classes[t.lemma][_adjective_class(t)] += 1      # summus is still an adjective to learn
    earliest = {}
    for lemma, n in freq.items():
        need = [sk for sk, c in classes[lemma].items() if c >= 0.1 * n]
        earliest[lemma] = max((unit_of.get(sk, n_units - 1) for sk in need), default=0)
    by_unit = collections.defaultdict(list)
    for lemma, _ in freq.most_common():
        by_unit[earliest[lemma]].append(lemma)
    schedule = {}
    if pool is None:
        # nouns, verbs and adjectives get most of the places, so that every unit
        # brings words of the kind it teaches and not only particles
        waiting = {True: [], False: []}
        places = {True: per_unit - per_unit * 2 // 5, False: per_unit * 2 // 5}
        for u in range(n_units):
            for lemma in by_unit[u]:
                heapq.heappush(waiting[content[lemma] * 2 > freq[lemma]], (-freq[lemma], lemma))
            taken = 0
            for kind in (True, False, True, False):
                want = places[kind] if taken < per_unit - places[not kind] or kind else per_unit - taken
                want = min(want, per_unit - taken)
                while want > 0 and waiting[kind]:
                    _, lemma = heapq.heappop(waiting[kind])
                    schedule[lemma] = u
                    taken += 1
                    want -= 1
        return schedule, freq

    top = max(freq.values())
    by_grammar = collections.defaultdict(list)
    for g, lemmas in pool:
        if g < n_units and all(l in freq for l in lemmas):
            by_grammar[g].append(set(lemmas))
    open_sentences, allowed = [], set()
    weight = {1: 1.0, 2: 0.25, 3: 0.05}
    for u in range(n_units):
        allowed.update(by_unit[u])
        open_sentences.extend(m for m in (x - schedule.keys() for x in by_grammar[u]) if m)
        for _ in range(per_unit):
            score = collections.Counter()
            for missing in open_sentences:
                w = weight.get(len(missing))
                if w:
                    for lemma in missing:
                        score[lemma] += w
            best = max((l for l in allowed if l not in schedule),
                       key=lambda l: (score.get(l, 0) + freq[l] / top, freq[l]), default=None)
            if best is None:
                break
            schedule[best] = u
            for missing in open_sentences:
                missing.discard(best)
            open_sentences = [m for m in open_sentences if m]
    return schedule, freq


def lemmas_of(s):
    return {t.lemma for t in s.tokens if t.pos not in ("punct", "propn", "x") and t.lemma}


def requirements(sentences, unit_of, n_units, schedule, construction_unit=None):
    """Per sentence: (grammar unit, units of its words' lemmas latest first, construction tags).
    The grammar unit is the latest unit among the sentence's forms and constructions;
    n_units means it needs something the path never teaches."""
    out = []
    unknown = collections.Counter()
    for s in sentences:
        g = 0
        lemma_units = {}
        for t in s.tokens:
            if t.pos == "punct":
                continue
            for sk in skills(t):
                u = unit_of.get(sk)
                if u is None:
                    unknown[sk] += 1
                    u = n_units
                if u > g:
                    g = u
            if t.pos not in ("propn", "x") and t.lemma:
                lemma_units[t.lemma] = schedule.get(t.lemma, n_units)
        tags = constructions(s)
        if construction_unit is not None:
            for tag in tags:
                g = max(g, construction_unit.get(tag, n_units))
        out.append((g, sorted(lemma_units.values(), reverse=True), tags))
    return out, unknown


def level(requirement, glosses=None):
    """The unit at which a sentence becomes readable. glosses=None ignores vocabulary;
    otherwise that many words may be new to the learner and glossed."""
    g, ranked, _ = requirement
    if glosses is None:
        return g
    return max(g, ranked[glosses] if len(ranked) > glosses else 0)


def construction_units(units):
    out = {}
    for i, u in enumerate(units):
        for tag in u.get("constructions", ()):
            out[tag] = i
    return out


# ---- the dictionary as a second source

def load_dictionary(sources_dir):
    return Words(os.path.join(sources_dir, "whitaker", "whitakers-words"))


def fill_inflection_from_dictionary(sentences, W):
    """Where no source gives a word's declension or conjugation, take it from the
    dictionary readings that agree with the annotation, if they agree with each other."""
    filled = 0
    for s in sentences:
        for t in s.tokens:
            if t.infl is not None or t.pos not in INFLECTED:
                continue
            ok = [r for r in W.analyse(t.form) if not r.enclitic and r.entry.infl and agrees(r, t)]
            same = [r for r in ok if r.lemma == t.lemma] or ok
            classes = {(r.entry.infl, r.entry.greek) for r in same}
            if len(classes) == 1:
                (t.infl, t.greek), = classes
                filled += 1
    return filled


def cross_check(s, W):
    """Compare a sentence's annotation with the dictionary, word by word:
    'confirmed' (every word has a dictionary reading that says the same),
    'partly' (some words are not in the dictionary, or not in this sense; the rest agree) or
    'conflict' (the dictionary has the word under the same headword but not with the annotated form)."""
    result = "confirmed"
    for t in s.tokens:
        if t.pos in ("punct", "x") or t.enclitic:
            continue
        readings = [r for r in W.analyse(t.form) if not r.enclitic]
        if any(agrees(r, t) for r in readings):
            continue
        if any(r.lemma == t.lemma for r in readings):
            return "conflict"
        result = "partly"
    return result


_SUBORDINATORS = {"ut", "uti", "ne", "quo", "quin", "quominus", "si", "nisi", "ni", "sin", "cum", "quod", "quia",
                  "dum", "donec", "quamquam", "quamuis", "postquam", "antequam", "priusquam", "ubi", "etsi"}


def token_from_reading(form, r):
    pos = "sconj" if r.pos == "cconj" and r.lemma in _SUBORDINATORS else r.pos
    ptype = None
    if r.pos == "pron" and r.lemma in ("qui", "quis"):
        ptype = "rel" if r.lemma == "qui" else "int"
    return Token(form, r.lemma, pos, r.case, r.number, r.gender if r.gender in ("m", "f", "n") else None, r.person,
                 r.tense, r.mood, r.voice, r.vform, r.degree, ptype, r.ntype, r.entry.infl, r.entry.greek)


def single_reading_sentences(editions, W, seen, lo=2, hi=15):
    """Corpus sentences in which every word can be read in only one way (grade C).
    seen: normalised texts already covered by hand annotation."""
    for ed in editions:
        ed.load()
        for ref_a, ref_b, text in sentences_of(ed):
            words = WORD.findall(text)
            if not lo <= len(words) <= hi or "[...]" in text:
                continue
            key = " ".join(norm(w) for w in words)
            if key in seen:
                continue
            tokens = []
            for w in words:
                common = [r for r in W.analyse(w) if not r.rare]
                keys = {r.key() for r in common}
                if len(keys) != 1:
                    tokens = None
                    break
                r = common[0]
                if r.enclitic:
                    tokens.append(token_from_reading(w[:-len(r.enclitic)], r))
                    tokens.append(Token(w[-len(r.enclitic):], r.enclitic, "cconj", enclitic=True))
                else:
                    tokens.append(token_from_reading(w, r))
            if tokens:
                seen.add(key)
                yield Sentence(ed.module, ed.id, "%s@%s" % (ed.id, ref_a), ref_a, tokens, False, text, ed.key,
                               ref_a, ref_b)
        ed.unload()


def example_levels(example, W, unit_of, n_units):
    """Earliest and latest unit a grammar example could need, over the dictionary's
    readings of its words; and how many of its words the dictionary does not know."""
    lo = hi = unknown = 0
    for w in WORD.findall(example.plain):
        readings = [r for r in W.analyse(w)]
        common = [r for r in readings if not r.rare] or readings
        if not common:
            unknown += 1
            continue
        units = []
        for r in common:
            sk = skills(token_from_reading(w, r))
            units.append(max((unit_of.get(k, n_units) for k in sk), default=0))
        lo, hi = max(lo, min(units)), max(hi, max(units))
    return lo, hi, unknown
