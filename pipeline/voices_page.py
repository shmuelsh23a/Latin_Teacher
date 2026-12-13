"""Twenty sentences of the course in every candidate voice, and a page to hear them (roadmap R9, step 2).

    python3 pipeline/speak.py page studies/voices

writes the sound files, `index.html` and `measures.json` into that directory. The page loads nothing from
the network. Its files are MP3, which every browser plays; the app's own files are Opus (speak.py).

    python3 pipeline/speak.py page studies/voices --voice kokoro-it-sara

speaks only the voices named and keeps, for every other voice, the files that lie in the directory and what
`measures.json` there says of them: a voice that draws its rhythm by lot would not come out the same again,
and a voice somebody has listened to should stay the one that was heard.

What is measured of each file is what a machine can measure: how long it is, whether it clips, how much of
it is silence, and how fast it speaks. And of each voice, whether a long vowel is in fact longer in the
signal: pairs of words that differ in the length of one vowel are spoken alone and their durations compared.
Nothing here says how a voice sounds: nobody has heard them.
"""
import html
import json
import math
import os
import sqlite3
import struct
import subprocess
import sys

import lengths
import phonemes
import speak

#: the twenty: the name of the text in the course (see speak.texts_of), and what it is there to show
TWENTY = (
    ("s1483581361", "The same word short and long: <i>parva</i> the nominative, <i>parvā</i> the ablative."),
    ("s1005916582", "<i>illa</i> and <i>illā</i>, <i>hāc</i> and <i>haec</i> in one couplet; an elision (<i>illa est</i>)."),
    ("s689452112", "The ablative <i>nātūrā</i> beside the nominative <i>vīta</i>; v as [w]."),
    ("s784811857", "<i>puella</i>, nominative: the last a short, the double l held."),
    ("s39404816", "Two short vowels side by side are two syllables: <i>de-us</i>, not the diphthong of <i>heus</i>."),
    ("s896278560", "Stress by length: <i>pugnāre</i> on its long second syllable, <i>fugere</i> on its first."),
    ("s132758740", "Stress by length: <i>habēre</i>, <i>ēripitur</i>, <i>habuisse</i>."),
    ("s1863942105", "<i>vēnit</i>, he came: the e long."),
    ("s1558448864", "<i>venit</i>, it comes: the same letters, the e short."),
    ("s210893190", "Elision in verse, twice: <i>Conticuēr(e) omnēs, intentīqu(e) ōra</i>; the stress before -que."),
    ("s537787894", "<i>domuī</i>, three syllables, beside <i>huic</i>, one: u and i apart, and as a diphthong. "
                   "(The Italian and the Finnish voices have no such diphthong and are given u and i for both.)"),
    ("p-aeneid-1-proem-0", "The stress before -que (<i>virumque</i>); <i>Trōiae</i>, its i between vowels said double; qu."),
    ("p-catullus-85-0", "Elision in verse: <i>Ōd(ī) et amō</i>, <i>quār(ē) id</i>."),
    ("s1116797017", "qu, gn as [ŋn], au, and the stress before -ne."),
    ("s2001281237", "gn; c hard before ae (<i>Caesar</i>) and g hard before i (<i>intellegit</i>); h."),
    ("s1367378957", "g hard before e (<i>Ingeniō</i>), c hard before i (<i>faciēs, conciliante</i>)."),
    ("s878776311", "v as [w], three times; c hard before ī (<i>vincī</i>)."),
    ("p-phaedrus-1-13-1", "The diphthongs oe and ae (<i>poenās, paenitentiā</i>); a long final ā."),
    ("s117618409", "ch as k with a breath after it, and the Greek y."),
    ("r141361582", "A long sentence of Cicero's."),
)

#: pairs of words that differ in the length of one vowel, each as printed and with its lengths: the short one
#: first. They are spoken alone to measure a voice, and are in no sound of the course.
PAIRS = (
    (("malum", "-S-S-"), ("malum", "-L-S-")),             # an evil; an apple
    (("venit", "-S-S-"), ("venit", "-L-S-")),             # comes; came
    (("populus", "-S-S-S-"), ("populus", "-L-S-S-")),     # a people; a poplar
    (("levis", "-S-S-"), ("levis", "-L-S-")),             # light; smooth
    (("liber", "-S-S-"), ("liber", "-L-S-")),             # a book; free
    (("rosa", "-S-S"), ("rosa", "-S-L")),                 # nominative; ablative
    (("puella", "-SS--S"), ("puella", "-SS--L")),
    (("manus", "-S-S-"), ("manus", "-S-L-")),             # nominative singular; plural
)

MP3 = "48k"
#: how the page prints a diphthong, so that it is told from two vowels side by side (huic, domui)
SHOWN = {d: phonemes.IPA[d] + "\u032f" for d in phonemes.DIPHTHONGS}


def write_mp3(path, samples, rate):
    raw = struct.pack("<%dh" % len(samples), *samples)
    subprocess.run(["ffmpeg", "-loglevel", "error", "-y", "-f", "s16le", "-ar", str(rate), "-ac", "1", "-i", "-",
                    "-c:a", "libmp3lame", "-b:a", MP3, "-map_metadata", "-1", "-fflags", "+bitexact",
                    "-flags:a", "+bitexact", "-write_xing", "0", "-id3v2_version", "0", path], input=raw, check=True)


def measure(samples, rate, syllables):
    """What can be measured of one file: seconds, samples at the limit, the loudest sample in decibels below
    the limit, the share of the time that is silence, and syllables a second."""
    frame = max(1, rate // 50)
    quiet = total = 0
    for at in range(0, len(samples) - frame + 1, frame):
        part = samples[at:at + frame]
        level = math.sqrt(sum(x * x for x in part) / frame)
        total += 1
        quiet += level < 32768 * 10 ** (-45 / 20)
    peak = max((abs(x) for x in samples), default=0)
    seconds = len(samples) / rate
    return {"seconds": round(seconds, 2), "clipped": sum(1 for x in samples if abs(x) >= speak.LIMIT),
            "peak_db": round(20 * math.log10(peak / 32768), 1) if peak else None,
            "silence": round(quiet / total, 2) if total else 0.0,
            "syllables_a_second": round(syllables / seconds, 2) if seconds else None}


def count_syllables(spoken):
    return sum(1 for kind, w in spoken if kind == "word" for s, _ in w.parts() if phonemes.is_vowel(s))


def alone(form, code):
    """One word by itself, as `phonemes.sentence` gives a text: its sounds, and the word as printed with its
    macrons, which is what a voice that reads text is given (with v where the word has it: lēvis)."""
    token = {"form": form, "lemma": form, "pos": "noun"}
    return phonemes.sentence(form, [token], [code]), phonemes.marked_text(form, [token], [code])


def pairs_of(speaker):
    """[(word, short ms, long ms)] for a voice that is given the lengths; empty for one that is not."""
    if speaker.voice["input"] == "plain":
        return []
    out = []
    for (key, short), (_, long_) in PAIRS:
        times = []
        for code in (short, long_):
            spoken, marked = alone(key, code)
            samples, rate = speaker.say(speaker.written(spoken, marked, key))
            times.append(round(1000 * len(speak.trimmed(samples, rate)) / rate))
        out.append((lengths.marked(key, long_), times[0], times[1]))
    return out


def build(out, db_path=speak.DB, say=print, only=None):
    """Make the page in `out`. With `only`, a list of voices, those alone are spoken: the others are kept as
    `out` has them, files and measures, and a voice that `out` does not have is refused."""
    os.makedirs(out, exist_ok=True)
    kept = {"voices": {}, "absent": {}, "sentences": []}
    if only:
        if not os.path.isfile(os.path.join(out, "measures.json")):
            sys.exit("%s has no page yet whose other voices could be kept: make the whole page first, without --voice" % out)
        with open(os.path.join(out, "measures.json"), encoding="utf-8") as f:
            kept = json.load(f)
    db = sqlite3.connect("file:%s?mode=ro" % db_path, uri=True)
    texts = {name: rest for name, *rest in speak.texts_of(db)}
    cited = dict(db.execute("select 's' || id, citation from sentence"))
    cited.update(db.execute("select 'r' || r.id, p.citation from reading r join passage p on p.id=r.passage"))
    passages = {i: c for i, c in db.execute("select id, citation from passage")}
    db.close()
    speakers = [speak.Speaker(name) for name in speak.VOICES]
    spoken_now = {s.name for s in speakers if not only or s.name in only}
    absent = {s.name: s.missing() for s in speakers if s.name in spoken_now and s.missing()}
    if only and absent:                 # a voice asked for by name is made or refused, not dropped from the page
        raise SystemExit("; ".join("%s cannot be run here: %s" % pair for pair in sorted(absent.items())))
    absent.update({s.name: kept["absent"][s.name] for s in speakers
                   if s.name not in spoken_now and s.name in kept["absent"]})
    speakers = [s for s in speakers if s.name not in absent]
    for s in speakers:
        if s.name not in spoken_now and s.name not in kept["voices"]:
            raise SystemExit("%s is not on the page in %s: it cannot be kept, only made" % (s.name, out))
    if only and [row["name"] for row in kept["sentences"]] != [name for name, _ in TWENTY]:
        raise SystemExit("the page in %s is not of these twenty sentences: make all of it again" % out)
    measures = {"voices": {}, "absent": absent, "sentences": []}
    blocks = []
    for n, (name, shows) in enumerate(TWENTY, 1):
        text, tokens, scansion, line_ends, translation = texts[name]
        spoken, marked = speak.spoken_of(text, tokens, scansion, line_ends)
        if spoken is None:
            raise SystemExit("%s has a word without lengths: choose another sentence" % name)
        citation = cited.get(name) or passages.get(name[2:name.rindex("-")], "")
        if name.startswith("p-"):       # a line of verse has no translation of its own
            translation = "(Of the sentence, or the two, that this line is part of:) " + (translation or "")
        shown = phonemes.ipa(spoken, SHOWN)
        row = {"name": name, "text": text, "marked": marked, "sounds": shown, "files": {}}
        buttons = []
        for s in speakers:
            file = "%02d-%s.mp3" % (n, s.name)
            if s.name in spoken_now:
                samples, rate = s.say(s.written(spoken, marked, text))
                samples = speak.trimmed(samples, rate)
                write_mp3(os.path.join(out, file), samples, rate)
                row["files"][s.name] = measure(samples, rate, count_syllables(spoken))
            else:                       # kept: the file that lies there, and what was measured of it
                if not os.path.isfile(os.path.join(out, file)):
                    raise SystemExit("%s is not in %s: it cannot be kept, only made" % (file, out))
                row["files"][s.name] = kept["sentences"][n - 1]["files"][s.name]
            buttons.append('<button type="button" data-sound="%s">%s</button>' % (file, html.escape(s.name)))
        measures["sentences"].append(row)
        blocks.append(
            '<section>\n<h3>%d. %s</h3>\n<p class="latin">%s</p>\n<p class="marked">%s</p>\n'
            '<p class="sounds">%s</p>\n<p class="english">%s <span class="cite">%s</span></p>\n<p>%s</p>\n</section>'
            % (n, shows, html.escape(text), html.escape(marked), html.escape(shown),
               html.escape(translation or ""), html.escape(citation), "\n".join(buttons)))
        say("%d %s" % (n, name))
    rows = []
    for s in speakers:
        files = [r["files"][s.name] for r in measures["sentences"]]
        if s.name in spoken_now:
            pairs = pairs_of(s)
            ratio = sum(b / a for _, a, b in pairs) / len(pairs) if pairs else None
            longer = sum(1 for _, a, b in pairs if b > a)
            m = {"seconds": round(sum(f["seconds"] for f in files), 1), "clipped": sum(f["clipped"] for f in files),
                 "peak_db": max(f["peak_db"] for f in files),
                 "silence": round(sum(f["silence"] for f in files) / len(files), 2),
                 "syllables_a_second": round(sum(f["syllables_a_second"] for f in files) / len(files), 2),
                 "pairs": pairs, "long_to_short": round(ratio, 2) if ratio else None, "pairs_longer": longer}
        else:
            m = kept["voices"][s.name]
            pairs, longer = m["pairs"], m["pairs_longer"]
        measures["voices"][s.name] = m
        v = s.voice
        rows.append(
            "<tr%s><td><strong>%s</strong><br>%s</td><td>%s<br>%s</td><td>%s</td><td>%s</td><td>%s</td></tr>"
            % (' class="used"' if s.name in speak.COURSE_VOICES else "", html.escape(s.name), html.escape(v["title"]),
               html.escape(v["tool"]), html.escape(v["tool_licence"]), html.escape(v["output"]),
               html.escape(v["restored"]),
               "%.1f s for the twenty; %.1f syllables a second; %d%% silence; loudest sample %.1f dB; %d clipped.<br>%s"
               % (m["seconds"], m["syllables_a_second"], round(100 * m["silence"]), m["peak_db"], m["clipped"],
                  ("A word with the long vowel is %.2f times as long as its twin with the short one, on average of "
                   "%d pairs; longer in %d of them." % (m["long_to_short"], len(pairs), longer)) if pairs
                  else "It cannot be given a length, so the pairs cannot be measured.")
                 + (" This voice draws its rhythm by lot: made again, its files and these figures are not the same."
                    if v.get("by_lot") else "")
                 + ((" Its sound is stored at %g of the loudness its model gives it, and so it is measured here: as "
                     "the model gives it, it is louder than a file can hold." % v["level"]) if "level" in v else "")))
    with open(os.path.join(out, "measures.json"), "w", encoding="utf-8") as f:
        json.dump(measures, f, ensure_ascii=False, indent=1)
        f.write("\n")
    with open(os.path.join(out, "index.html"), "w", encoding="utf-8") as f:
        f.write(PAGE % {"voices": " and ".join("<strong>%s</strong>" % html.escape(v) for v in speak.COURSE_VOICES), "mp3": MP3, "opus": speak.BITRATE, "rows": "\n".join(rows), "blocks": "\n".join(blocks),
                        "absent": ("<p>Not made here, because the tool was missing: %s.</p>"
                                   % html.escape(", ".join("%s (%s)" % kv for kv in sorted(absent.items())))) if absent else ""})
    return measures


PAGE = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Cicero: voices for the Latin read aloud</title>
<style>
  body { font-family: sans-serif; max-width: 52em; margin: 2em auto; padding: 0 1em; line-height: 1.5; color: #1c1b1f; background: #fffbfe; }
  h2 { margin-top: 1.6em; }
  h3 { font-size: 1em; font-weight: normal; margin: 1.8em 0 0.2em; }
  table { border-collapse: collapse; width: 100%%; font-size: 0.9em; }
  th, td { padding: 0.5em 0.6em; border-bottom: 1px solid #ddd; vertical-align: top; text-align: left; }
  tr.used td { background: #eef4e6; }
  button { font-size: 1em; padding: 0.5em 0.8em; margin: 0.15em 0.2em 0.15em 0; cursor: pointer; }
  .latin { font-size: 1.25em; margin: 0.2em 0; }
  .marked { font-size: 1.1em; margin: 0.2em 0; color: #33691e; }
  .sounds { font-family: monospace; margin: 0.2em 0; color: #555; }
  .english { margin: 0.2em 0; font-style: italic; }
  .cite { font-style: normal; color: #555; }
  #said { min-height: 1.5em; color: #8a1c1c; }
</style>
</head>
<body>
<h1>Cicero: voices for the Latin read aloud</h1>
<p>Twenty sentences of the course, each in every candidate voice (roadmap item R9). Under each sentence
stand the Latin as the app prints it, the same with the vowel lengths the course now holds for it (a
macron on each long vowel), its sounds in the International Phonetic Alphabet as
<code>pipeline/phonemes.py</code> works them out from those lengths, and the translation. A voice that is
given the sounds is given these in its own letters; one voice reads the marked text, and one the plain
text. Press a button to hear a voice.</p>
<p>The files beside this page are MP3 at %(mp3)s bits a second, which every browser plays. The app's own
files are Opus at %(opus)s bits a second, a different coding of the same sound: what is heard here is not
bit for bit what the phone plays.</p>
<p>The rows marked in green are the voices the app's sound is made in now: %(voices)s. The first of them
was chosen by the owner on hearing this page; the second is the same tool's voice of a woman, added to the
page afterwards, and nobody had heard it when its files were made. The learner chooses between the two in
the app. All the files were made by a script, <code>pipeline/speak.py</code>, in sessions that cannot
hear, and are measured, not listened to. To choose another voice, name it to a working session, or change
<code>COURSE_VOICES</code> in the script and run it. No Latinist has checked the vowel lengths or the
pronunciation.</p>
%(absent)s
<p id="said" role="status"></p>
<h2>The voices</h2>
<table>
<tr><th>Voice</th><th>Tool and its licence</th><th>May the app ship what it speaks?</th><th>Restored classical pronunciation?</th><th>Measured</th></tr>
%(rows)s
</table>
<h2>The twenty sentences</h2>
%(blocks)s
<script>
  // Each button plays the file named on it, which lies beside this page. Nothing is fetched from anywhere else.
  var said = document.getElementById("said");
  var playing = null;
  document.querySelectorAll("button[data-sound]").forEach(function (button) {
    var sound = new Audio(button.dataset.sound);
    sound.preload = "none";
    button.addEventListener("click", function () {
      said.textContent = "";
      if (playing) { playing.pause(); }
      playing = sound;
      sound.currentTime = 0;
      sound.play().catch(function () {
        said.textContent = "This browser could not play " + button.dataset.sound + ".";
      });
    });
  });
</script>
</body>
</html>
"""
