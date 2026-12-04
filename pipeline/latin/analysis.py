"""Load the annotated sources, work out what each sentence requires, and when it becomes readable."""
import collections, json, os

from .model import norm
from .skills import skills, lemma_skills
from .sources import lasla, proiel, ldt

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


def load_sentences(sources_dir, profile):
    """All sentences the profile may use, duplicates across sources removed."""
    modules = load_modules()
    seen, out = set(), []
    for module, reader, folder in READERS:
        if profile == "commercial" and not modules[module]["commercial"]:
            continue
        for s in reader(os.path.join(sources_dir, folder)):
            key = " ".join(norm(t.form) for t in s.tokens if t.pos != "punct")
            if not key or key in seen:
                continue
            seen.add(key)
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
    return None


def word_count(s):
    return sum(1 for t in s.tokens if t.pos != "punct" and not t.enclitic)


def vocabulary_schedule(sentences, unit_of, n_units, per_unit):
    """Assign each lemma the unit that introduces it: most frequent first, but never
    before the unit that teaches how the word inflects."""
    freq = collections.Counter()
    classes = collections.defaultdict(collections.Counter)
    for s in sentences:
        for t in s.tokens:
            if t.pos in ("punct", "propn", "x") or not t.lemma:
                continue
            freq[t.lemma] += 1
            for sk in lemma_skills(t):
                classes[t.lemma][sk] += 1
    earliest = {}
    for lemma, n in freq.items():
        need = [sk for sk, c in classes[lemma].items() if c >= 0.1 * n]
        earliest[lemma] = max((unit_of.get(sk, n_units - 1) for sk in need), default=0)
    by_unit = collections.defaultdict(list)
    for lemma, _ in freq.most_common():
        by_unit[earliest[lemma]].append(lemma)
    schedule, waiting = {}, []
    import heapq
    for u in range(n_units):
        for lemma in by_unit[u]:
            heapq.heappush(waiting, (-freq[lemma], lemma))
        for _ in range(per_unit):
            if not waiting:
                break
            _, lemma = heapq.heappop(waiting)
            schedule[lemma] = u
    return schedule, freq


def grade(sentences, unit_of, n_units, schedule, glosses):
    """Per sentence: (grammar_unit, vocabulary_unit). vocabulary_unit allows `glosses`
    unknown words; n_units means never within the path."""
    out = []
    unknown_skills = collections.Counter()
    for s in sentences:
        g = 0
        lemma_units = {}
        for t in s.tokens:
            if t.pos == "punct":
                continue
            for sk in skills(t):
                u = unit_of.get(sk)
                if u is None:
                    unknown_skills[sk] += 1
                    u = n_units
                if u > g:
                    g = u
            if t.pos not in ("propn", "x") and t.lemma:
                lemma_units[t.lemma] = schedule.get(t.lemma, n_units)
        ranked = sorted(lemma_units.values(), reverse=True)
        v = ranked[glosses] if len(ranked) > glosses else 0
        out.append((g, v))
    return out, unknown_skills
