"""The common shape every source is converted to."""
import re, unicodedata
from dataclasses import dataclass, field
from typing import Optional


def norm(s):
    """Spelling-independent key for a form or lemma: lower case, u for v, i for j,
    no accents or ligatures, letters only."""
    s = unicodedata.normalize("NFD", s.lower()).replace("\u00e6", "ae").replace("\u0153", "oe")
    return re.sub(r"[^a-z]", "", s.replace("v", "u").replace("j", "i"))


@dataclass(slots=True)
class Token:
    form: str
    lemma: str                      # normalised with norm()
    pos: str                        # noun propn verb adj adv pron det num adp cconj sconj part intj x punct
    case: Optional[str] = None      # nom gen dat acc abl voc loc
    number: Optional[str] = None    # sg pl
    gender: Optional[str] = None    # m f n, or combinations such as "mf"
    person: Optional[str] = None    # 1 2 3
    tense: Optional[str] = None     # pres impf fut perf plup futp
    mood: Optional[str] = None      # ind subj imp
    voice: Optional[str] = None     # act pass
    vform: Optional[str] = None     # fin inf part gdv ger sup
    degree: Optional[str] = None    # cmp sup (positive is None)
    ptype: Optional[str] = None     # pronoun type: prs rel dem int ind ...
    ntype: Optional[str] = None     # numeral type: card ord dist mult
    infl: Optional[str] = None      # d1 d2 d3 d3i d4 d5 c1 c2 c3 c3io c4, irr, pron, indecl
    greek: bool = False
    enclitic: bool = False          # written attached to the previous token (-que, -ne, -ve, -cum)
    head: int = 0                   # 1-based index of the syntactic head in the sentence; 0 = root or none
    rel: Optional[str] = None       # syntactic relation, in the source's own labels
    word_id: Optional[str] = None   # the source's own name for the word, where it tells two words spelled alike apart


@dataclass(slots=True)
class Sentence:
    module: str                     # id in modules.json
    work: str                       # source's identifier of the text
    sid: str                        # source's sentence id
    ref: str                        # citation as the source gives it
    tokens: list = field(default_factory=list)
    has_syntax: bool = False
    printed: Optional[str] = None   # the sentence as a corpus edition prints it, once matched
    edition: Optional[str] = None   # corpus edition key, e.g. "perseus-dl/phi0448.phi001.perseus-lat2"
    cite_from: Optional[str] = None
    cite_to: Optional[str] = None
    excerpt_of: Optional[str] = None    # sid of the sentence this clause was cut from

    def words(self):
        return [t for t in self.tokens if t.pos != "punct"]

    def text(self):
        out = []
        for t in self.tokens:
            if t.enclitic and out:
                out[-1] += t.form
            elif t.pos == "punct" and out and t.form not in "([‘“":
                out[-1] += t.form
            else:
                out.append(t.form)
        return " ".join(out)
