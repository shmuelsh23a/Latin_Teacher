"""Turn a Perseus TEI file (P4 "TEI.2" from the Hopper, or P5/EpiDoc from the
PerseusDL GitHub repositories) into a flat list of citable units.

A unit is the smallest citable piece of the edition: a verse line, or a prose
section/chapter. Each unit is {"ref": "1.2.3", "kind": "l"|"p", "text": "..."}.
Editorial apparatus (notes, speaker labels, stage directions, headings,
deleted text, variant readings) is left out; the reading text is kept.
"""
import re
from lxml import etree

# never part of the reading text
DROP = {
    "note", "speaker", "stage", "head", "label", "figure", "castList", "listPerson",
    "del", "rdg", "abbr", "sic", "orig", "bibl", "teiHeader", "front", "back",
    "argument", "docAuthor", "titlePage", "fw", "surplus", "desc", "index", "epigraph",
    "byline", "dateline", "listBibl", "table", "trailer",
}
# block-level: text on either side must not run together
BLOCK = {"p", "l", "lg", "sp", "div", "ab", "lb", "q", "quote", "item", "list", "opener", "closer", "seg", "cit"}
DIV = re.compile(r"^div[0-9]?$")
NON_CITABLE_DIV_TYPES = {"edition", "translation", "commentary"}
# milestone units that carry a citation, shallow -> deep
MILESTONE_RANK = {
    "book": 0, "act": 0, "volume": 0,
    "poem": 1, "letter": 1, "speech": 1, "scene": 1, "fragment": 1, "tale": 1,
    "chapter": 2, "section": 3, "subsection": 4,
}


def _local(el):
    tag = el.tag
    if not isinstance(tag, str):
        return None  # comment / processing instruction
    return tag.rsplit("}", 1)[-1]


def parse(path):
    parser = etree.XMLParser(recover=True, huge_tree=True, resolve_entities=False, load_dtd=False, no_network=True)
    return etree.parse(path, parser).getroot()


def header_info(root):
    """Best-effort title/author/editor from the TEI header, and the availability statement, the terms
    on which the publisher lets the text be passed on: they ask that it stay with the text."""
    info = {}
    for el in root.iter():
        if _local(el) == "availability":
            info["availability"] = " ".join("".join(el.itertext()).split())
            break
    for el in root.iter():
        name = _local(el)
        if name == "titleStmt":
            for ch in el:
                n = _local(ch)
                if n in ("title", "author", "editor") and n not in info:
                    txt = " ".join("".join(ch.itertext()).split())
                    if txt and not (n == "title" and ch.get("type") == "sub"):
                        info[n] = txt
            break
    return info


class _Walker:
    def __init__(self):
        self.units = []
        self.divs = []          # [(n, type)] of enclosing citable divisions
        self.miles = {}         # milestone unit -> n, valid inside current division
        self.line = None        # current verse line number
        self.lb_verse = False   # inside a <p> whose lines are marked by <lb n=.../>
        self.buf = []
        self.kind = "p"
        self.ref = ""

    def cur_ref(self):
        parts = [n for n, _ in self.divs]
        div_types = {t for _, t in self.divs}
        for unit in sorted(self.miles, key=MILESTONE_RANK.get):
            if unit not in div_types:
                parts.append(self.miles[unit])
        if self.line is not None:
            parts.append(self.line)
        return ".".join(p for p in parts if p)

    def flush(self):
        text = " ".join("".join(self.buf).split())
        self.buf = []
        if text:
            text = re.sub(r"\s+([,;:.!?])", r"\1", text)
            if self.units and self.units[-1]["ref"] == self.ref and self.units[-1]["kind"] == self.kind == "p":
                self.units[-1]["text"] += " " + text
            else:
                self.units.append({"ref": self.ref, "kind": self.kind, "text": text})

    def move(self, kind="p"):
        """Citation changed: close the running unit and start a new one."""
        self.flush()
        self.ref = self.cur_ref()
        self.kind = kind

    def walk(self, el):
        name = _local(el)
        if name is None:
            return
        if name in DROP:
            return
        if name == "gap":
            self.buf.append(" [...] ")
            return
        if name == "lb" and el.get("n") and "displayNum" in (el.get("rend") or ""):
            # older Hopper files mark verse lines with numbered line breaks inside <p>
            self.line = el.get("n").strip()
            self.lb_verse = True
            self.move("l")
            return
        if name == "milestone":
            unit = (el.get("unit") or "").lower()
            n = (el.get("n") or "").strip()
            if unit in MILESTONE_RANK and n:
                rank = MILESTONE_RANK[unit]
                self.miles = {u: v for u, v in self.miles.items() if MILESTONE_RANK[u] < rank}
                self.miles[unit] = n
                self.line = None
                self.move()
            return
        is_div = bool(DIV.match(name))
        dtype = (el.get("subtype") or el.get("type") or "").lower()
        citable = is_div and el.get("n") and dtype not in NON_CITABLE_DIV_TYPES
        saved = None
        if is_div:
            saved = (list(self.divs), dict(self.miles), self.line)
            if citable:
                self.divs.append((el.get("n").strip(), dtype))
            self.miles, self.line, self.lb_verse = {}, None, False
            self.move()
        elif name == "l":
            n = (el.get("n") or "").strip()
            if n:
                self.line = n
            elif self.line is not None:
                m = re.match(r"(\d+)(.*)$", self.line)
                self.line = str(int(m.group(1)) + 1) if m else self.line
            else:
                self.line = "1"
            self.move("l")
        if name in BLOCK:
            self.buf.append(" ")
        if el.text:
            self.buf.append(el.text)
        for ch in el:
            self.walk(ch)
            if ch.tail:
                self.buf.append(ch.tail)
        if name in BLOCK:
            self.buf.append(" ")
        if name == "p" and self.lb_verse:
            self.flush()
            self.line, self.lb_verse = None, False
            self.ref, self.kind = self.cur_ref(), "p"
        if is_div:
            self.flush()
            self.divs, self.miles, self.line = saved
            self.ref, self.kind = self.cur_ref(), "p"
        elif name == "l":
            self.flush()
            self.kind = "p"


def extract_units(root):
    body = None
    for el in root.iter():
        if _local(el) == "body":
            body = el
            break
    if body is None:
        return []
    w = _Walker()
    w.walk(body)
    w.flush()
    return w.units
