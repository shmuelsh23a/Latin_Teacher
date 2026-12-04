"""PROIEL treebank, Universal Dependencies release: lemma, morphology and syntax, hand-annotated."""
import os
from ..model import Sentence
from .. import ud

MODULE = "proiel"


def read(root):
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
                        yield sent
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
            yield sent
