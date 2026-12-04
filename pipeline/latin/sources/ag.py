"""Allen and Greenough's New Latin Grammar (1903): its worked examples.

Reads the HTML edition published by the Alpheios Project (from Perseus and
Dickinson College Commentaries). Each example is a Latin phrase or sentence
set off on its own line with an English translation, under a numbered
section of the grammar; many carry a citation and underline the word that
shows the rule.
"""
import glob, os, re, unicodedata
from dataclasses import dataclass, field

from lxml import html

BLOCKS = {"p", "li", "ol", "ul", "table", "div", "td", "tr", "tbody", "h1", "h2", "h3", "h4", "blockquote", "body"}
SECTION = re.compile(r"^(\d{1,3})\.$")
ANCHOR = re.compile(r"^(\d{1,3})(?:\.([a-z0-9]+))*$")
CITATION = re.compile(r"^\s*\(([^()]{2,40})\)")


@dataclass
class Example:
    section: str            # "373" or "373.a"
    heading: str            # the grammar's heading above the section
    latin: str              # with macrons, as printed
    english: str
    citation: str = ""      # as printed, with "id." filled in from the example before
    focus: list = field(default_factory=list)   # underlined words
    file: str = ""

    @property
    def plain(self):
        return strip_macrons(self.latin)


def strip_macrons(s):
    return unicodedata.normalize("NFC", "".join(c for c in unicodedata.normalize("NFD", s)
                                                if unicodedata.category(c) != "Mn"))


def _clean(s):
    return " ".join(s.replace("\xa0", " ").split())


def _text(el):
    return _clean(el.text_content())


def _is(el, cls):
    return isinstance(el.tag, str) and cls in (el.get("class") or "").split()


class _Reader:
    def __init__(self, name):
        self.file = name
        self.section, self.heading = "", ""
        self.last_work = ""
        self.out = []

    def block(self, el):
        """One block element: its own inline content is a run of pieces; blocks inside are read separately."""
        if el.tag in ("h1", "h2", "h3", "h4"):
            self.heading = _text(el)
            return
        pieces = []                     # ("L", text, focus) | ("G", text) | ("T", text) | ("BR",)
        self._inline(el, pieces, top=True)
        self._examples(pieces)

    def _inline(self, el, pieces, top=False):
        if not top:
            if not isinstance(el.tag, str):
                return
            if el.tag in BLOCKS:
                self._examples(pieces)
                del pieces[:]
                self.block(el)
                return
            if el.tag == "br":
                pieces.append(("BR",))
                return
            if el.tag == "a" and el.get("id"):
                m = ANCHOR.match(el.get("id"))
                if m:
                    self.section = el.get("id")
            if el.tag == "strong":
                m = SECTION.match(_text(el))
                if m and not self.section.startswith(m.group(1) + ".") and self.section != m.group(1):
                    self.section = m.group(1)
            if _is(el, "foreign"):
                focus = [_text(u) for u in el.iter("span") if "underline" in (u.get("style") or "")]
                pieces.append(("L", _text(el), focus))
                return
            if _is(el, "gloss"):
                pieces.append(("G", _text(el)))
                return
        if el.text and el.text.strip():
            pieces.append(("T", _clean(el.text)))
        for ch in el:
            self._inline(ch, pieces)
            if ch.tail and ch.tail.strip():
                pieces.append(("T", _clean(ch.tail)))

    def _examples(self, pieces):
        i, n = 0, len(pieces)
        while i < n:
            if pieces[i][0] != "L":
                i += 1
                continue
            latin, focus = pieces[i][1], pieces[i][2]
            j, citation = i + 1, ""
            if j < n and pieces[j][0] == "T":
                m = CITATION.match(pieces[j][1])
                if m and pieces[j][1].strip() == m.group(0).strip():
                    citation, j = m.group(1), j + 1
                elif pieces[j][1].strip() in (".", ",", ";"):
                    j += 1
            if not (j < n and pieces[j][0] == "BR"):
                i += 1
                continue
            j += 1
            english = []
            while j < n and pieces[j][0] in ("G", "T"):
                english.append(pieces[j][1])
                j += 1
            if any(p[0] == "G" for p in pieces[i + 1:j]) and len(latin.split()) >= 2:
                self.out.append(Example(self.section, self.heading, latin, _clean(" ".join(english)),
                                        self._resolve(citation), focus, self.file))
            i = j

    def _resolve(self, citation):
        if not citation:
            return ""
        m = re.match(r"^(?:id\.|ib\.|ibid\.)\s*(.*)$", citation)
        if m:
            return (self.last_work + " " + m.group(1)).strip() if self.last_work else citation
        work = re.match(r"^(.*?)[\s.]*\d", citation)
        self.last_work = work.group(1).strip() if work and work.group(1).strip() else citation
        return citation


def read(root):
    """Yield every worked example in the grammar, in the order of the book's files."""
    for path in sorted(glob.glob(os.path.join(root, "*.htm"))):
        name = os.path.basename(path)
        if name in ("index.htm", "fullindex.htm", "glossary.htm", "credits.htm"):
            continue
        tree = html.parse(path)
        body = tree.getroot().find("body")
        if body is None:
            continue
        r = _Reader(name)
        r.block(body)
        yield from r.out


def headings(root):
    """{section number: heading above it}, for mapping curriculum units to the grammar."""
    out = {}
    for path in sorted(glob.glob(os.path.join(root, "*.htm"))):
        name = os.path.basename(path)
        if name in ("index.htm", "fullindex.htm", "glossary.htm", "credits.htm"):
            continue
        body = html.parse(path).getroot().find("body")
        if body is None:
            continue
        heading = ""
        for el in body.iter():
            if not isinstance(el.tag, str):
                continue
            if el.tag in ("h1", "h2", "h3", "h4"):
                heading = _text(el)
            elif el.tag == "strong":
                m = SECTION.match(_text(el))
                if m and int(m.group(1)) not in out:
                    out[int(m.group(1))] = (name, heading)
    return out
