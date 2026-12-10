"""LASLA corpus (CIRCSE/LASLA, conllup files): lemma and morphology, hand-verified. No syntax, no punctuation."""
import glob, os, re
from ..model import Sentence
from .. import ud

MODULE = "lasla"

#: LASLA begins the Aeneid with the four lines "Ille ego qui quondam ..." that the manuscripts of Virgil
#: do not have and editions do not print; its first sentence runs on from them into "Arma virumque cano".
#: The sentence is taken from the word given here, so that it is the one the editions print.
BEGINS_AT = {"VerAen01-S-03-1": "arma"}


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
                    if not sent.tokens and BEGINS_AT.get(sent.sid, c[1]) != c[1]:
                        continue
                    t = ud.token(c[1], c[2], c[3], ud.feats(c[5]))
                    t.enclitic = int(c[0]) in attached
                    # plaga, a blow, and plaga, a region, are one dictionary form here and two words in LiLa.
                    # Where LiLa did not choose and the row has two names, the word has none
                    names = {x for x in c[13:] if x.startswith("lila")}
                    t.word_id = names.pop() if len(names) == 1 else None
                    if not sent.tokens:
                        sent.ref = _ref(c[9])
                    sent.tokens.append(t)
        if sent and sent.tokens:
            yield sent
