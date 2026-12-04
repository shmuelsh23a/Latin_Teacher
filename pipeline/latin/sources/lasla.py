"""LASLA corpus (CIRCSE/LASLA, conllup files): lemma and morphology, hand-verified. No syntax, no punctuation."""
import glob, os, re
from ..model import Sentence
from .. import ud

MODULE = "lasla"


def _ref(misc):
    m = re.search(r"CitationHierarchy=([^|]+)", misc)
    if not m:
        return ""
    return ".".join(part.split("_", 1)[1] if "_" in part else part for part in m.group(1).split(","))


def read(root):
    for path in sorted(glob.glob(os.path.join(root, "conllup", "*.conllup"))):
        work = os.path.basename(path)[:-len(".conllup")]
        sent, attached = None, set()
        with open(path, encoding="utf-8") as f:
            for line in f:
                line = line.rstrip("\n")
                if line.startswith("# sent_id"):
                    sent = Sentence(MODULE, work, line.split("=", 1)[1].strip(), "")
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
                        attached = set(range(int(a) + 1, int(b) + 1))   # all but the first part
                        continue
                    if "." in c[0]:
                        continue
                    t = ud.token(c[1], c[2], c[3], ud.feats(c[5]))
                    t.enclitic = int(c[0]) in attached
                    if not sent.tokens:
                        sent.ref = _ref(c[9])
                    sent.tokens.append(t)
        if sent and sent.tokens:
            yield sent
