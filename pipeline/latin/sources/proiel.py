"""PROIEL treebank, Universal Dependencies release: lemma, morphology and syntax, hand-annotated."""
import os, re
from ..model import Sentence
from .. import ud

MODULE = "proiel"


def read(root):
    """The release splits the treebank into three files by chapter: Matthew 5 is in the
    second (dev) and Matthew 6 in the third (test). The first file is in reading order,
    so the sentences of the other two are put back into it where their citation belongs.
    The matching against the printed text needs each book in reading order."""
    parts = {"train": [], "dev": [], "test": []}
    for part, sent in _read_files(root):
        parts[part].append(sent)
    out = parts["train"]
    for sent in parts["dev"] + parts["test"]:
        book, place = _place(sent)
        at = last = None
        for i, other in enumerate(out):
            if other.work != sent.work:
                continue
            other_book, other_place = _place(other)
            if other_book != book:
                continue
            last = i
            if other_place > place:
                at = i
                break
        if at is None:
            at = len(out) if last is None else last + 1
        out.insert(at, sent)
    return out


def _place(sent):
    """("MATT", ((5, ""), (3, ""))) for the citation "MATT 5.3"; "16a" becomes (16, "a")."""
    book, _, rest = sent.ref.rpartition(" ")
    place = []
    for piece in re.split(r"[.\s]+", rest):
        m = re.match(r"(\d*)(.*)", piece)
        place.append((int(m.group(1)) if m.group(1) else -1, m.group(2)))
    return book, tuple(place)


def _read_files(root):
    for part in ("train", "dev", "test"):
        path = os.path.join(root, "la_proiel-ud-%s.conllu" % part)
        sent, source, attached = None, "", set()
        with open(path, encoding="utf-8") as f:
            for line in f:
                line = line.rstrip("\n")
                if line.startswith("# source"):
                    source = line.split("=", 1)[1].strip()
                elif line.startswith("# sent_id"):
                    work = "Jerome's Vulgate" if "Vulgate" in source else source.split(",")[0].strip()
                    sent = Sentence(MODULE, work, line.split("=", 1)[1].strip(), "", has_syntax=True)
                    attached = set()
                elif not line:
                    if sent and sent.tokens:
                        yield part, sent
                    sent = None
                elif line.startswith("#") or sent is None:
                    continue
                else:
                    c = line.split("\t")
                    if "-" in c[0]:
                        a, b = c[0].split("-")
                        attached = set(range(int(a) + 1, int(b) + 1))
                        continue
                    if "." in c[0]:
                        continue
                    t = ud.token(c[1], c[2], c[3], ud.feats(c[5]))
                    t.head = int(c[6]) if c[6].isdigit() else 0
                    t.rel = c[7]
                    # this release writes -que and -ve as separate words without marking them
                    t.enclitic = int(c[0]) in attached or (t.lemma in ("que", "ue") and bool(sent.tokens))
                    if not sent.tokens and "Ref=" in c[9]:
                        sent.ref = c[9].split("Ref=", 1)[1].split("|")[0].replace("_", " ")
                    sent.tokens.append(t)
        if sent and sent.tokens:
            yield part, sent
