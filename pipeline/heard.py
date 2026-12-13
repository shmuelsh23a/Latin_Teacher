"""Roadmap R9: what a recogniser of sounds hears in the sound of the course, held against what each voice
was given to say.

The sessions that make the sound cannot hear it. This is the nearest thing to an ear that a script has: a
model that writes down the sounds of speech (wav2vec 2.0, `facebook/wav2vec2-lv-60-espeak-cv-ft`, Apache 2.0,
trained on recordings in many languages, Italian among them and Latin not). Each file is given to it, and
what it writes is laid beside what the voice was given, sound for sound. It answers two questions that a
measure of loudness cannot: whether a voice leaves sounds out, and whether the end of a text is spoken.

It is not a listener and not a Latinist. It mishears, it knows no long vowel from a short one that can be
relied on, and it was never taught the restored pronunciation: so sounds that are near each other are counted
as one (`FOLD`), length and stress are left out of the count, and a figure here says how far the voice and
the recogniser agree, which is a floor under how much the voice spoke and not a mark for how well.

usage: heard.py MODEL PACK OUT.json [--every N]
    MODEL   the folder of the recogniser (pipeline/fetch_voices.sh DIR all puts it in DIR/models/wav2vec2-espeak)
    PACK    app/packs/readAloud/readaloud: a folder for each voice of the course
    OUT     where the figures are written; studies/voices/heard.json is the one the report quotes
    Every text of fewer than SHORT sounds and marks is heard, and of the others one in N (5 unless told).
    The listening page's twenty sentences are heard as well, in each of its voices, to say what the figures
    are worth: a voice the owner called very robotic is among them.

Needs torch, transformers, numpy and ffmpeg; run it with the Python of fetch_voices.sh. Nothing of it or of
the recogniser is in the app."""
import argparse, json, os, re, subprocess, sys

import speak
import voices_page

#: a text of fewer sounds and marks than this is short: Kokoro's makers say their model is weak below ten
#: to twenty of them
SHORT = 20

#: the recogniser, and the revision of it that the figures were made with
RECOGNISER = "facebook/wav2vec2-lv-60-espeak-cv-ft"
REVISION = "ae45363bf3413b374fecd9dc8bc1df0e24c3b7f4"

#: Sounds counted as one. The recogniser writes what it knows from other languages, and a voice that learned
#: Italian speaks the open and the close e and o as it pleases: an e is an e here, a w heard as v is a w, and
#: the marks of length and stress are dropped before this is used.
FOLD = {"ɛ": "e", "ɔ": "o", "ɾ": "r", "ʊ": "u", "ɪ": "i", "ɑ": "a", "æ": "a", "ɐ": "a", "ə": "e", "ʌ": "a",
        "ɒ": "o", "ɡ": "g", "ɹ": "r", "ʁ": "r", "y": "i", "ʲ": "", "v": "w", "β": "w", "x": "h", "ç": "h",
        "ð": "d", "θ": "t", "ɲ": "n", "ʎ": "l", "ɕ": "s", "ʃ": "s", "z": "s", "ʒ": "s", "ɣ": "g", "q": "k",
        "c": "k", "ɟ": "g", "ʔ": "", "ɫ": "l", "ʋ": "w", "ɸ": "f", "ʈ": "t", "ɖ": "d", "ɳ": "n", "ɽ": "r",
        "ɨ": "i", "ʉ": "u", "χ": "h"}


def folded(written):
    """The sounds of something written in the phonetic alphabet, one letter each, without length, stress,
    pauses and the figures the recogniser puts on some of its names."""
    return [FOLD.get(c, c) for c in re.sub(r"[ˈˌː\d !,.:;?]", "", written) if FOLD.get(c, c)]


def matched(given, heard):
    """For each sound given, whether it was heard: the two rows are laid side by side with as few sounds
    added, dropped and changed as will do, and a sound counts where its like stands across from it."""
    n, m = len(given), len(heard)
    d = [[0] * (m + 1) for _ in range(n + 1)]
    for i in range(n + 1):
        d[i][0] = i
    for j in range(m + 1):
        d[0][j] = j
    for i in range(1, n + 1):
        for j in range(1, m + 1):
            d[i][j] = min(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + (given[i - 1] != heard[j - 1]))
    hit, i, j = [False] * n, n, m
    while i > 0 and j > 0:
        if d[i][j] == d[i - 1][j - 1] + (given[i - 1] != heard[j - 1]):
            hit[i - 1] = given[i - 1] == heard[j - 1]
            i, j = i - 1, j - 1
        elif d[i][j] == d[i - 1][j] + 1:
            i -= 1
        else:
            j -= 1
    return hit


def summed(rows):
    """The figures of a set of files: [(name, sounds given, of them heard, the first heard, the last heard)]."""
    sounds = sum(n for _, n, *_ in rows)
    if not rows:
        return {"files": 0, "sounds": 0}
    return {"files": len(rows), "sounds": sounds,
            "heard": round(100 * sum(h for _, _, h, *_ in rows) / sounds, 1),
            "first_sound_heard": round(100 * sum(first for *_, first, _ in rows) / len(rows), 1),
            "last_sound_heard": round(100 * sum(last for *_, last in rows) / len(rows), 1)}


class Recogniser:
    def __init__(self, folder):
        import torch
        from transformers import Wav2Vec2ForCTC
        self.torch = torch
        with open(os.path.join(folder, "vocab.json"), encoding="utf-8") as f:
            vocab = json.load(f)
        self.names = {number: name for name, number in vocab.items()}
        self.blank = vocab["<pad>"]
        self.model = Wav2Vec2ForCTC.from_pretrained(folder).eval()

    def hear(self, path):
        """The sounds it writes for a file, in its own names."""
        import numpy
        raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-f", "f32le", "-ac", "1", "-ar", "16000", "-"],
                             capture_output=True, check=True).stdout
        x = numpy.frombuffer(raw, dtype=numpy.float32)
        x = (x - x.mean()) / (x.std() + 1e-7)
        with self.torch.no_grad():
            numbers = self.model(self.torch.from_numpy(x.copy())[None]).logits[0].argmax(-1).tolist()
        out, last = [], None
        for number in numbers:          # one name for each run of the same name; the blank parts two runs
            # and its names that are no sound ("<s>", "<unk>") are left out
            if number != last and number != self.blank and not self.names[number].startswith("<"):
                out.append(self.names[number])
            last = number
        return out

    def row(self, name, path, given):
        want, got = folded(given), folded("".join(self.hear(path)))
        hit = matched(want, got)
        return name, len(want), sum(hit), hit[0], hit[-1]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("model")
    ap.add_argument("pack")
    ap.add_argument("out")
    ap.add_argument("--every", type=int, default=5)
    args = ap.parse_args()
    ears = Recogniser(args.model)
    out = {"recogniser": RECOGNISER, "revision": REVISION, "short": SHORT, "every": args.every,
           "course": {}, "page": {}}
    for voice in speak.COURSE_VOICES:
        given = speak.given_to(voice)
        short = [(name, written) for name, written in given if len(written) < SHORT]
        others = [pair for pair in given if len(pair[1]) >= SHORT][::args.every]
        rows = {}
        for kind, texts in (("short", short), ("others", others)):
            rows[kind] = [ears.row(name, os.path.join(args.pack, voice, name + ".ogg"), written)
                          for name, written in texts]
            print(voice, kind, len(rows[kind]), flush=True)
        # the texts of which least was heard, for a person to listen to first
        least = sorted(rows["short"] + rows["others"], key=lambda r: (r[2] / r[1], r[0]))[:20]
        out["course"][voice] = {"short": summed(rows["short"]), "others": summed(rows["others"]),
                                "ends_not_heard": sorted(r[0] for r in rows["short"] + rows["others"] if not r[4]),
                                "least_heard": [[r[0], r[1], r[2]] for r in least]}
    # the twenty of the listening page in each voice: what every voice was to say is what Nicola was given
    said = dict(speak.given_to(speak.COURSE_VOICES[0]))
    page = os.path.join(os.path.dirname(os.path.abspath(__file__)), os.pardir, "studies", "voices")
    for voice in speak.VOICES:
        out["page"][voice] = summed([ears.row(name, os.path.join(page, "%02d-%s.mp3" % (n, voice)), said[name])
                                     for n, (name, _) in enumerate(voices_page.TWENTY, 1)])
        print("page", voice, flush=True)
    with open(args.out, "w", encoding="utf-8") as f:
        json.dump(out, f, ensure_ascii=False, indent=1)
        f.write("\n")


if __name__ == "__main__":
    sys.exit(main())
