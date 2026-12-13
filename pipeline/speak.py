"""The Latin of the course read aloud by a synthetic voice (roadmap R9, steps 2 and 3).

    python3 pipeline/speak.py voices                      the voices, and which can be run on this machine
    python3 pipeline/speak.py page   studies/voices       twenty sentences in every voice, and a page to hear them
    python3 pipeline/speak.py page   studies/voices --voice NAME ...
                                                          the same, but only these voices are made again: the
                                                          others keep the files and the measures they have
    python3 pipeline/speak.py course OUT [--voice NAME ...]
                                                          the sound of the whole course, one file for each
                                                          sentence and each line of a passage, in each voice
                                                          of the course (or in those named): OUT/NAME/
    python3 pipeline/speak.py course OUT --voice NAME --only TEXT ...
                                                          those files alone, to try something: nothing else
                                                          in OUT/NAME is touched, and no index is written

The voices of the course are one setting: `COURSE_VOICES` below, or --voice. Each has a folder of its own
with its own list, `index.json`, so that a pack may hold one voice or several and the app offers those
of its voices that it finds (extras/ReadAloud.kt).

The sound of the course is kept in app/packs/readAloud/readaloud, where every build that has the feature
readAloud takes it from (app/build.gradle.kts): that is OUT.

The tools and the models are not in the repository. `pipeline/fetch_voices.sh DIR course` fetches what the
voices of the course need, and with "all" in place of "course" it builds eSpeak NG and fetches the models of
every voice of the page into DIR; LATIN_VOICES names that directory. The neural voices also need the Python
packages that script installs, so this file is run with DIR/venv/bin/python. ffmpeg must be on the path. On
the page a voice whose tool is missing is left out and named; the course's sound is not made without its
voice.

What a voice is given: the sounds of the sentence from phonemes.py, which come from the vowel lengths of
lengths.py; or, for a voice that only reads text, the text. A sentence with a word whose lengths are not
known has no sounds and is left out: see `UNKNOWN`.
"""
import argparse
import hashlib
import io
import json
import os
import re
import shutil
import sqlite3
import struct
import subprocess
import sys
import wave

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import lengths
import phonemes

HERE = os.path.dirname(os.path.abspath(__file__))
DB = os.path.join(HERE, os.pardir, "app", "src", "main", "assets", "content.db")
TOOLS = os.environ.get("LATIN_VOICES", "")

#: the voices the course is spoken in, each in a folder of its name. The learner chooses between them in
#: the app, which reads in the first until then (docs/PLAN.md, decision 19)
COURSE_VOICES = ("kokoro-it", "kokoro-it-sara")
#: what is done with a sentence that has a word whose vowel lengths are not known: no sound is made for it,
#: so that the app shows no button there. Nothing else is offered: to say the word with every vowel short
#: would be a guess. The pack's list records this.
UNKNOWN = "leave out"
#: words a minute, for the voices that take a rate (eSpeak NG's own default is 175)
RATE = 140
#: the sound as it is stored: Opus in an Ogg file, one channel, this many bits a second
BITRATE = "20k"
#: a sample this large is at the limit of what a file holds: the sound was louder and is cut flat there
LIMIT = 32760
#: no text spoken by Kokoro is stored with a sample above this part of what a file holds: one that would be
#: is turned down as a whole (`levelled`), so that none comes near being cut flat. The other voices of the
#: page are stored as their tools give them
CEILING = 0.99
#: the version of eSpeak NG the sound is made with: another version may speak otherwise, and is refused
ESPEAK_VERSION = "1.52.0"
#: the version of kokoro-onnx that Kokoro is run with, for the same reason
KOKORO_ONNX_VERSION = "0.6.1"
#: Kokoro takes this many sounds in one go (its own count, kokoro-onnx's MAX_PHONEME_LENGTH). A longer text
#: would be cut into pieces by kokoro-onnx and each piece spoken by itself; no text of the course is as long,
#: and one that were is refused
KOKORO_LIMIT = 510
#: every letter this script gives Kokoro: the sounds as `ITALIAN` writes them, the stress, the length mark,
#: the space between words and the marks of punctuation. Kokoro leaves a letter it does not know out and
#: says nothing, so each of these is held against the model's own list when the model is loaded, and
#: everything the course gives it is held against these (tests/test_phonemes.py)
KOKORO_SOUNDS = frozenset(" !,.:;?abdefhijklmnoprstuwŋɔɛɡɾʊˈː")

# The neural voices that can be told a pace are told one that brings them near the three and a half syllables
# a second of eSpeak NG at `RATE`, so that the voices are compared like for like: "pace" in `VOICES` is how
# much longer than its own pace a Piper voice holds each sound, and the speed Kokoro is asked for. The
# figures were found by measuring the twenty sentences; MMS is left at its own pace. A Piper voice draws its
# rhythm and its colour by lot ("by_lot"): made again, its files and its measures are not the same.
#
# "level" is how loud a voice is stored, as a part of what its model gives. Kokoro's Sara comes out of the
# model louder than a file can hold: in sixteen of the twenty sentences of the page her loudest sample was
# over the limit (up to 1.21 times), and her speech was 4.8 decibels louder than Nicola's. At 0.57 of her
# level she is as loud as he is and reaches the limit nowhere in those twenty. Nicola is stored as the model
# gives him. In the whole course a text here and there is louder still, up to 1.8 times what a file holds as
# the model gives it: a text whose loudest sample would stand above `CEILING` is turned down further, as a
# whole (`levelled`), and the run that makes the course's sound names each one.

STOPS = ("p", "b", "t", "d", "k", "ɡ")
#: an Italian voice has seven vowels of one length, no y and no breath after a stop. A long vowel is asked for
#: with the length mark, which eSpeak NG's Italian writes on no vowel: these voices were trained on its
#: output and may never have met the mark
ITALIAN = {"i": "i", "u": "u", "y": "i", "y:": "iː", "ae": "ai", "oe": "ɔi", "eu": "eʊ", "ei": "ɛi", "ui": "ui",
           "ph": "p", "th": "t", "kh": "k"}
#: a Finnish voice has long and short vowels and consonants of its own, and no w: its v is the nearest sound
FINNISH = {"e": "e", "i": "i", "o": "o", "u": "u", "ae": "ai", "oe": "oi", "au": "au", "eu": "eu", "ei": "ei",
           "ui": "ui", "w": "v", "kw": "kv", "gw": "ɡv", "ph": "p", "th": "t", "kh": "k"}


def double(name, flap=False):
    """A double consonant as eSpeak NG writes one for these languages: a stop with the length mark, the
    others twice."""
    if name in STOPS:
        return name + "ː"
    return "rɾ" if name == "r" and flap else name + name


KOKORO = "Kokoro 1.0 (82 million parameters), run with kokoro-onnx " + KOKORO_ONNX_VERSION
KOKORO_LICENCE = "Apache 2.0 (the model and its voices); MIT (kokoro-onnx)"
KOKORO_OUTPUT = ("No restriction is known: the model and its voices are published under Apache 2.0, which asks "
                 "nothing of what the model speaks. Its makers say it was trained only on recordings that are "
                 "free to use or are no one's, and credit two sets under CC BY, neither of them Italian; they do "
                 "not name the recordings behind the two Italian voices.")

VOICES = {
    "espeak": {
        "title": "eSpeak NG, Latin voice, given the sounds",
        "tool": "eSpeak NG " + ESPEAK_VERSION, "tool_licence": "GPL 3.0 or later",
        "output": "GPL 3.0 or later, by the owner's decision of 2026-12-10. eSpeak NG makes its vowels and m, n, l, w "
                  "and j (the v of vir and the i of iam) from tables of formants, but plays every stop and "
                  "fricative (p, b, t, d, k, g, f, s, h) and the r, wholly or in part, from short recordings in its "
                  "own data: about two thirds of the consonants spoken, in each of the twenty sentences of this "
                  "page. Whether that makes the files a work the GPL covers has not been read by anyone "
                  "qualified; they are offered under it so that the question does not have to be answered.",
        "restored": "Yes: its Latin voice follows Allen's Vox Latina, and here each sound, length and stress is "
                    "given to it from the course's vowel lengths.",
        "kind": "espeak", "input": "sounds"},
    "espeak-text": {
        "title": "eSpeak NG, Latin voice, reading the marked text by its own rules",
        "tool": "eSpeak NG " + ESPEAK_VERSION, "tool_licence": "GPL 3.0 or later",
        "output": "As above.",
        "restored": "Yes, by its own rules: it reads the macrons, and puts the stress by its own count of "
                    "syllables. It knows no elision and takes every i and u as the text prints them.",
        "kind": "espeak", "input": "marked"},
    "mms": {
        "title": "MMS, Latin (Meta, facebook/mms-tts-lat)",
        "tool": "VITS model of the Massively Multilingual Speech project, run with transformers",
        "tool_licence": "CC BY-NC 4.0 (the model); Apache 2.0 (transformers)",
        "output": "Non-commercial use only, with credit: the model's licence is taken to bind what is made with it.",
        "restored": "No. It reads the letters without marks of length, as it learned them from recordings of the "
                    "Bible read in Latin: it cannot be told a length or a stress.",
        "kind": "mms", "input": "plain", "model": "mms-tts-lat"},
    "piper-it": {
        "title": "Piper, Italian voice Paola, given the sounds",
        "tool": "Piper 1.9.0 with the voice it_IT-paola-medium",
        "tool_licence": "GPL 3.0 (Piper); MIT (the voice), trained on recordings under CC0 from a base model "
                        "trained on the Hi-Fi TTS recordings",
        "output": "No restriction is known for the voice and its own recordings. The base model's recordings "
                  "(Hi-Fi TTS) are believed to be under CC BY 4.0, which asks for credit; that was not checked here.",
        "restored": "In part: the sounds given are the restored ones, spoken by a voice that learned Italian. "
                    "Italian has no long vowels of its own, no h and no y.",
        "kind": "piper", "input": "sounds", "model": "it_IT-paola-medium", "names": ITALIAN, "flap": True,
        "pace": 1.95, "by_lot": True},
    "piper-fi": {
        "title": "Piper, Finnish voice Harri, given the sounds",
        "tool": "Piper 1.9.0 with the voice fi_FI-harri-medium",
        "tool_licence": "GPL 3.0 (Piper); MIT (the voice), trained on recordings under CC0 from a base model "
                        "trained on recordings under CC0",
        "output": "No restriction is known: the voice and its recordings are free for any use.",
        "restored": "In part: Finnish has long and short vowels and double consonants as Latin has, but its v is "
                    "not [w], it stresses every word on its first syllable, and b, g and f are rare in it.",
        "kind": "piper", "input": "sounds", "model": "fi_FI-harri-medium", "names": FINNISH, "flap": False,
        "pace": 1.25, "by_lot": True},
    "kokoro-it": {
        "title": "Kokoro, Italian voice Nicola (a man's), given the sounds",
        "tool": KOKORO, "tool_licence": KOKORO_LICENCE, "output": KOKORO_OUTPUT,
        "restored": "In part, as the other Italian voice.",
        "kind": "kokoro", "input": "sounds", "model": "im_nicola", "names": ITALIAN, "flap": True,
        "pace": 0.7},
    "kokoro-it-sara": {
        "title": "Kokoro, Italian voice Sara (a woman's), given the sounds",
        "tool": KOKORO, "tool_licence": KOKORO_LICENCE, "output": KOKORO_OUTPUT,
        "restored": "In part, as the other Italian voices.",
        "kind": "kokoro", "input": "sounds", "model": "if_sara", "names": ITALIAN, "flap": True,
        "pace": 0.7, "level": 0.57},
}


# ---------------------------------------------------------------- the tools

def espeak_binary():
    inside = os.path.join(TOOLS, "espeak", "bin", "espeak-ng")
    return inside if TOOLS and os.path.exists(inside) else shutil.which("espeak-ng")


def espeak_env():
    env = dict(os.environ)
    if TOOLS and os.path.isdir(os.path.join(TOOLS, "espeak", "lib")):
        env["LD_LIBRARY_PATH"] = os.path.join(TOOLS, "espeak", "lib") + os.pathsep + env.get("LD_LIBRARY_PATH", "")
    return env


def espeak_version():
    """What the program says of itself: its first line names the version."""
    done = subprocess.run([espeak_binary(), "--version"], env=espeak_env(), capture_output=True, text=True)
    return done.stdout.split("Data at")[0]


class Speaker:
    """One voice, loaded when it is first asked to speak. `say` returns (samples, rate): the samples are
    whole numbers of 16 bits, one channel."""

    def __init__(self, name):
        self.name = name
        self.voice = VOICES[name]
        self._tool = None

    def missing(self):
        """Why this voice cannot be run here, or None."""
        kind = self.voice["kind"]
        if kind == "espeak":
            if not espeak_binary():
                return "eSpeak NG is not installed"
            exact = re.search(r"(?<![\w.])" + re.escape(ESPEAK_VERSION) + r"(?![\w.-])", espeak_version())
            return None if exact else "eSpeak NG here is not version " + ESPEAK_VERSION
        if not TOOLS:
            return "LATIN_VOICES is not set"
        paths = {"mms": os.path.join(TOOLS, "models", "mms-tts-lat", "config.json"),
                 "piper": os.path.join(TOOLS, "models", "piper", self.voice.get("model", "") + ".onnx"),
                 "kokoro": os.path.join(TOOLS, "models", "kokoro", "kokoro-v1.0.onnx")}
        if not os.path.exists(paths[kind]):
            return "the model is not in LATIN_VOICES"
        try:
            __import__({"mms": "transformers", "piper": "piper_tts", "kokoro": "kokoro_onnx"}[kind])
        except ImportError as e:
            return "a Python package is missing (%s)" % e.name
        if kind == "kokoro":
            import importlib.metadata
            if importlib.metadata.version("kokoro-onnx") != KOKORO_ONNX_VERSION:
                return "kokoro-onnx here is not version " + KOKORO_ONNX_VERSION
        return None

    def made_with(self):
        """The versions of what stands between the sounds and the file, as far as they can change its bytes:
        the pack's list records them, so that a file that comes out different elsewhere can be explained."""
        import importlib.metadata
        parts = []
        if self.voice["kind"] == "kokoro":
            parts.append("onnxruntime " + importlib.metadata.version("onnxruntime"))
        done = subprocess.run(["ffmpeg", "-version"], capture_output=True, text=True)
        parts.append(" ".join(done.stdout.split()[:3]))             # "ffmpeg version 6.1.1"
        return ", ".join(parts)

    def pace(self):
        """How fast the voice is told to speak, in the voice's own measure: eSpeak NG's words a minute, or
        the figure `VOICES` has for it; None for a voice that cannot be told."""
        return RATE if self.voice["kind"] == "espeak" else self.voice.get("pace")

    def written(self, spoken, marked, plain):
        """What the voice is given for a sentence."""
        v = self.voice
        if v["input"] == "marked":
            return marked
        if v["input"] == "plain":
            return plain
        if v["kind"] == "espeak":
            return phonemes.espeak(spoken)
        return phonemes.ipa(spoken, v["names"], lambda name: double(name, v["flap"]))

    def say(self, given):
        return getattr(self, "_" + self.voice["kind"])(given)

    def _espeak(self, given):
        done = subprocess.run([espeak_binary(), "-v", "la", "-s", str(RATE), "--stdout", given], env=espeak_env(),
                              capture_output=True, check=True)
        with wave.open(io.BytesIO(done.stdout)) as w:
            rate, frames = w.getframerate(), w.readframes(1 << 30)     # the header's own count is not to be trusted
        return list(struct.unpack("<%dh" % (len(frames) // 2), frames)), rate

    def _mms(self, given):
        import torch
        from transformers import AutoTokenizer, VitsModel
        if self._tool is None:
            path = os.path.join(TOOLS, "models", "mms-tts-lat")
            self._tool = AutoTokenizer.from_pretrained(path), VitsModel.from_pretrained(path)
        tokenizer, model = self._tool
        torch.manual_seed(1)                                # the model draws its rhythm by lot
        with torch.no_grad():
            wave_ = model(**tokenizer(given.lower(), return_tensors="pt")).waveform[0]
        return [int(max(-1.0, min(1.0, x)) * 32767) for x in wave_.tolist()], model.config.sampling_rate

    def _piper(self, given):
        from piper_tts import PiperVoice
        if self._tool is None:
            self._tool = PiperVoice.load(os.path.join(TOOLS, "models", "piper", self.voice["model"] + ".onnx"))
        from piper_tts import SynthesisConfig
        ids = self._tool.phonemes_to_ids(list(given))
        audio = self._tool.phoneme_ids_to_audio(ids, SynthesisConfig(length_scale=self.voice["pace"]))
        return [int(max(-1.0, min(1.0, float(x))) * 32767) for x in audio.reshape(-1)], self._tool.config.sample_rate

    def _kokoro(self, given):
        from kokoro_onnx import Kokoro
        if self._tool is None:
            base = os.path.join(TOOLS, "models", "kokoro")
            self._tool = Kokoro(os.path.join(base, "kokoro-v1.0.onnx"), os.path.join(base, "voices-v1.0.bin"))
            # the model's own list of the sounds it knows: it leaves any other out and says nothing
            strangers = KOKORO_SOUNDS - set(self._tool.tokenizer.vocab)
            if strangers:
                raise ValueError("this Kokoro does not know %s" % " ".join(sorted(strangers)))
            if self.voice["model"] not in self._tool.get_voices():
                raise ValueError("this Kokoro has no voice " + self.voice["model"])
        strangers = set(given) - KOKORO_SOUNDS
        if strangers:
            raise ValueError("%r has %s, which Kokoro is not known to know" % (given, " ".join(sorted(strangers))))
        if len(given) > KOKORO_LIMIT:
            raise ValueError("%r is longer than Kokoro takes in one go (%d sounds)" % (given, KOKORO_LIMIT))
        audio, rate = self._tool.create(given, voice=self.voice["model"], is_phonemes=True, speed=self.voice["pace"])
        samples, level = levelled(audio.reshape(-1), self.voice.get("level", 1.0))
        # for whoever makes the course's sound to say: this text is stored quieter than the voice's level
        self.stored_at = level if level != self.voice.get("level", 1.0) else None
        return samples, rate


def levelled(audio, level):
    """The sound of one text as it is stored: at `level` of what the model gives, or, where its loudest sample
    would then stand above `CEILING` of what a file holds, turned down as a whole until it stands there. No
    peak is cut flat, and the text keeps its shape. Returns the samples and the level they were stored at."""
    loudest = max((abs(float(x)) for x in audio), default=0.0) * level
    if loudest > CEILING:
        level = level * CEILING / loudest
    return [int(max(-1.0, min(1.0, float(x) * level)) * 32767) for x in audio], level


def trimmed(samples, rate, floor=200, keep=0.05):
    """The samples without the silence before and after the speech, but for a twentieth of a second."""
    loud = [i for i, x in enumerate(samples) if abs(x) > floor]
    if not loud:
        return samples
    pad = int(rate * keep)
    return samples[max(0, loud[0] - pad):loud[-1] + pad]


def write_ogg(path, samples, rate):
    """Store the sound as Opus in an Ogg file, which Android plays by itself from version 5."""
    raw = struct.pack("<%dh" % len(samples), *samples)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(rate), "-ac", "1", "-i", "-",
                    "-c:a", "libopus", "-b:a", BITRATE, "-application", "voip", "-map_metadata", "-1",
                    "-fflags", "+bitexact", "-flags:a", "+bitexact", path], input=raw, check=True)


# ---------------------------------------------------------------- the course

def rows(db, sql, *args):
    cursor = db.execute(sql, args)
    names = [d[0] for d in cursor.description]
    return [dict(zip(names, r)) for r in cursor]


def printed_lines(readings):
    """The lines of a passage in verse as the reader prints them: [[text, tokens]]. `readings` are its
    sentences in order, each a dict with its `text` and its `tokens`, rows of `reading_token`; a line begins
    at each word the course marks as beginning one (`line_start`), whatever the sentences do."""
    lines = []
    for r in readings:
        for n, t in enumerate(r["tokens"]):
            if not lines or t["line_start"]:
                lines.append(["", []])
            until = r["tokens"][n + 1]["start"] if n + 1 < len(r["tokens"]) else len(r["text"])
            lines[-1][0] = (lines[-1][0] + " " + r["text"][t["start"]:until].strip()).strip()
            lines[-1][1].append(t)
    return lines


def texts_of(db):
    """Everything of the course that is read aloud: (name, text, tokens, scansion, line ends, translation);
    the translation of a line of verse is that of the sentences it is part of.

    name is the file's name without its ending: s<id> for a sentence of the bank, r<id> for a sentence of a
    prose passage, and p-<passage>-<n> for line n of a passage in verse, counted from 0 as the reader counts
    the lines it prints: a new line begins at each word the course marks as beginning one. The app finds the
    file by the same rule (extras/ReadAloud.kt)."""
    out = []
    for s in rows(db, "select id, text, translation, verse from sentence order by id"):
        verse = json.loads(s["verse"] or "[]")
        tokens = rows(db, "select * from token where sentence=? order by n", s["id"])
        out.append(("s%d" % s["id"], s["text"], tokens, [x for line in verse for x in line["syllables"]],
                    [line["end"] for line in verse], s["translation"]))
    for p in rows(db, "select id, verse, lines from passage order by n"):
        readings = rows(db, "select id, text, translation from reading where passage=? order by n", p["id"])
        for r in readings:
            r["tokens"] = rows(db, "select * from reading_token where reading=? order by n", r["id"])
        if not p["verse"]:
            out += [("r%d" % r["id"], r["text"], r["tokens"], [], [], r["translation"]) for r in readings]
            continue
        scanned = {lengths.letters(x["text"]): x for x in json.loads(p["lines"] or "[]")}
        english = {r["id"]: r["translation"] for r in readings}
        for n, (text, tokens) in enumerate(printed_lines(readings)):
            known = scanned.get(lengths.letters(text))      # the line as the scansion prints it, and its syllables
            of = list(dict.fromkeys(t["reading"] for t in tokens))      # the sentences the line is part of
            out.append(("p-%s-%d" % (p["id"], n), known["text"] if known else text, tokens,
                        known.get("syllables", []) if known else [], [], " ".join(english[r] for r in of)))
    return out


def spoken_of(text, tokens, scansion, line_ends):
    """(sounds, marked text) of one text; the sounds are None where a word's lengths are not known (see `UNKNOWN`)."""
    codes = [t["lengths"] for t in tokens]
    return phonemes.sentence(text, tokens, codes, scansion, line_ends), phonemes.marked_text(text, tokens, codes)


def given_to(voice_name, db_path=DB):
    """What a voice is given for the course: [(name, what it is given)] for each text that has sounds. No
    tool is needed to say it."""
    speaker = Speaker(voice_name)
    db = sqlite3.connect("file:%s?mode=ro" % db_path, uri=True)
    out = []
    for name, text, tokens, scansion, line_ends, _ in texts_of(db):
        spoken, marked = spoken_of(text, tokens, scansion, line_ends)
        if spoken is not None:
            out.append((name, speaker.written(spoken, marked, text)))
    db.close()
    return out


def stamp(given):
    """A name for everything a voice was given, text by text: the list of a voice's sound records it, so that
    a sound made from something else is told, whichever file the difference comes from."""
    return hashlib.sha256("".join("%s\t%s\n" % pair for pair in given).encode("utf-8")).hexdigest()[:16]


def course(out, voice_name, db_path=DB, only=None, say=print):
    """Write the sound of the whole course in one voice into `out`, the voice's own folder, and `index.json`
    beside it: what was made, with which voice, and what was left out and why. With `only`, a list of names,
    those files alone are made: nothing else in `out` is touched and no index is written, since it would not
    be the course's."""
    speaker = Speaker(voice_name)
    if speaker.missing():
        sys.exit("the voice %s cannot be run here: %s" % (voice_name, speaker.missing()))
    os.makedirs(out, exist_ok=True)
    db = sqlite3.connect("file:%s?mode=ro" % db_path, uri=True)
    made, left, seconds, size, given, clipped, loudest, turned = [], [], 0.0, 0, [], 0, 0, []
    made_with = speaker.made_with()         # asked before the hours of work, not after them
    texts = texts_of(db)
    strangers = sorted(set(only or ()) - {name for name, *_ in texts})
    if strangers:
        sys.exit("not a text of the course: " + ", ".join(strangers))
    for name, text, tokens, scansion, line_ends, _ in texts:
        if only and name not in only:
            continue
        spoken, marked = spoken_of(text, tokens, scansion, line_ends)
        if spoken is None:
            left.append(name)
            continue
        given.append((name, speaker.written(spoken, marked, text)))
        samples, rate = speaker.say(given[-1][1])
        if getattr(speaker, "stored_at", None) is not None:
            turned.append(name)
            say("%s would stand above %g of what a file holds: it is stored at %.3f of what the model gives"
                % (name, CEILING, speaker.stored_at))
        samples = trimmed(samples, rate)
        path = os.path.join(out, name + ".ogg")
        write_ogg(path, samples, rate)
        made.append(name)
        clipped += sum(1 for x in samples if abs(x) >= LIMIT)
        loudest = max(loudest, max(abs(x) for x in samples))
        seconds += len(samples) / rate
        size += os.path.getsize(path)
        if len(made) % 500 == 0:
            say("%d files, %d samples at the limit, the loudest %d" % (len(made), clipped, loudest))
    db.close()
    if only:
        say("%d files, %d left out (a word without lengths); no index" % (len(made), len(left)))
        return None
    # what an earlier run made and this one did not is no longer the sound of the course
    for old in sorted(set(os.listdir(out)) - {name + ".ogg" for name in made} - {"index.json"}):
        if re.fullmatch(r"(s\d+|r\d+|p-.+-\d+)\.ogg", old):
            os.remove(os.path.join(out, old))
    # `names` is what the app reads: a text has a button if its name is here (extras/ReadAloud.kt)
    # `given` names everything the voice was given, `pace` how fast it was told to speak and `level` how loud
    # it is stored, as a part of what its model gives (a text turned down as a whole is stored lower still:
    # the run names each, the list does not); `clipped` counts the samples at the limit of what a file
    # holds, in all the files, and `loudest` is the loudest sample of any
    index = {"voice": voice_name, "tool": speaker.voice["tool"], "model": speaker.voice.get("model"),
             "format": "Ogg Opus, one channel, " + BITRATE, "pace": speaker.pace(),
             "level": speaker.voice.get("level", 1.0), "made_with": made_with, "unknown": UNKNOWN,
             "lengths": lengths.code_version(), "sounds": phonemes.code_version(), "given": stamp(given),
             "clipped": clipped, "loudest": loudest, "files": len(made), "left_out": len(left),
             "seconds": round(seconds), "bytes": size, "names": made}
    with open(os.path.join(out, "index.json"), "w", encoding="utf-8") as f:
        f.write(json.dumps(index, indent=1).replace(",\n  ", ", "))     # the names on few lines
        f.write("\n")
    say("%d files, %d left out (a word without lengths), %d turned down as a whole, %.1f hours, %.1f MB"
        % (len(made), len(left), len(turned), seconds / 3600, size / 1e6))
    return index


def main():
    parser = argparse.ArgumentParser(description=__doc__.split("\n")[0])
    parser.add_argument("what", choices=("voices", "page", "course"))
    parser.add_argument("out", nargs="?")
    parser.add_argument("--voice", nargs="+", choices=sorted(VOICES), metavar="NAME",
                        help="with course: these voices and not those of the course; with page: only these "
                             "are made again. One of: " + ", ".join(sorted(VOICES)))
    parser.add_argument("--db", default=DB)
    parser.add_argument("--only", nargs="+", metavar="TEXT", help="with course and one voice: these files "
                                                                  "alone, and no index")
    args = parser.parse_args()
    if args.what == "voices":
        for name in VOICES:
            print("%-14s %s: %s" % (name, VOICES[name]["title"], Speaker(name).missing() or "can be run here"))
        return
    if not args.out:
        parser.error("where is the sound to be written?")
    if args.only and (args.what != "course" or len(args.voice or ()) != 1):
        parser.error("--only goes with course and one --voice")
    if args.what == "course":
        for voice in args.voice or COURSE_VOICES:       # each voice in a folder of its name
            print(voice)
            course(os.path.join(args.out, voice), voice, args.db, args.only)
    else:
        import voices_page
        voices_page.build(args.out, args.db, only=args.voice)


if __name__ == "__main__":
    main()
