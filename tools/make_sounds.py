#!/usr/bin/env python3
"""Make the app's sounds: one for a right answer, one for a wrong answer, one for a finished lesson, and since
1.0-rc18 one for a finished unit, one for the day's goal reached and one for a stage passed in the placement test.

usage: make_sounds.py            write the candidates, the page to listen to, and the app's six files
       make_sounds.py --check    write nothing; say whether the files are what this script makes

Every sound is made here from sine waves and nothing else: no recording, no sample and no file from
anywhere is used, so the sounds are the app's own (LICENSE.md, "The sounds").

Three candidates are made for each of the six sounds and written to studies/sounds/ beside a page,
index.html, that plays each from a button. The owner listens and chooses; CHOSEN below names the
candidate of each kind that the build uses, and that one is copied to app/src/main/res/raw/. To change
the choice, change CHOSEN, run this script and commit what it wrote.

The files are WAV: 16-bit, one channel, 16,000 samples a second. Nothing here asks the machine for a
sine, a power or a random number, only for sums and products, so that every machine writes the same
bytes and a test can hold the files to this script (pipeline/tests/test_sounds.py).
"""
import html, io, math, os, sys, wave

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CANDIDATES = "studies/sounds"
APP = "app/src/main/res/raw"

RATE = 16000

#: The candidate of each kind that the build uses, and the name of its file in the app.
CHOSEN = {"right": "right-1", "wrong": "wrong-1", "lesson": "lesson-1",
          "unit": "unit-1", "goal": "goal-1", "stage": "stage-1"}
APP_FILES = {"right": "sound_right.wav", "wrong": "sound_wrong.wav", "lesson": "sound_lesson.wav",
             "unit": "sound_unit.wav", "goal": "sound_goal.wav", "stage": "sound_stage.wav"}

#: The notes used, in cycles a second (equal temperament, A4 = 440).
E4, F4, G4, A4 = 329.63, 349.23, 392.00, 440.00
C5, D5, E5, F5, G5, A5 = 523.25, 587.33, 659.25, 698.46, 783.99, 880.00
C6, E6 = 1046.50, 1318.51

#: How loud the loudest moment of a sound is, as a part of the loudest a file can hold. The wrong
#: answer's sound is the softest: it is to be mild.
PEAK = {"right": 0.5, "wrong": 0.35, "lesson": 0.5, "unit": 0.5, "goal": 0.5, "stage": 0.5}

#: The overtones of a note, as (multiple of its pitch, weight). A little of the second and third makes a
#: plain sine less thin, and lets a small speaker carry a low note.
PLAIN = ((1, 1.0), (2, 0.25))
BELL = ((1, 1.0), (2, 0.3), (3, 0.1))
LOW = ((1, 1.0), (2, 0.5), (3, 0.2))


def sine(turns):
    """The sine of a number of whole turns, by sums and products alone."""
    x = turns - math.floor(turns)
    if x > 0.5:
        x -= 1.0
    if x > 0.25:
        x = 0.5 - x
    elif x < -0.25:
        x = -0.5 - x
    a = 6.283185307179586 * x
    s = a * a
    return a * (1 - s / 6 * (1 - s / 20 * (1 - s / 42 * (1 - s / 72 * (1 - s / 110 * (1 - s / 156 * (1 - s / 210)))))))


def swell(t, length, attack, fall):
    """How loud a note is at time t: it rises smoothly for `attack` seconds and then dies away to
    nothing at `length`, the faster the higher `fall` is. It begins and ends at silence, so that
    nothing clicks."""
    if t < 0 or t >= length:
        return 0.0
    if t < attack:
        u = t / attack
        return u * u * (3 - 2 * u)
    v = 1 - (t - attack) / (length - attack)
    out = 1.0
    for _ in range(fall):
        out *= v
    return out


def note(samples, start, length, pitch, weight=1.0, overtones=PLAIN, attack=0.006, fall=2, to=None):
    """Adds one note to `samples`. With `to`, its pitch slides evenly from `pitch` to `to`."""
    first = round(start * RATE)
    count = round(length * RATE)
    while len(samples) < first + count:
        samples.append(0.0)
    turns = 0.0
    for n in range(count):
        t = n / RATE
        loud = weight * swell(t, length, attack, fall)
        height = 0.0
        for k, w in overtones:  # added one by one: Python's own sum() adds differently from version 3.12 on
            height += w * sine(turns * k)
        samples[first + n] += loud * height
        turns += (pitch if to is None else pitch + (to - pitch) * n / count) / RATE


def right_1(s):
    note(s, 0.00, 0.10, G5)
    note(s, 0.08, 0.14, C6)


def right_2(s):
    note(s, 0.00, 0.25, A5, overtones=BELL, fall=3)


def right_3(s):
    note(s, 0.00, 0.10, C5)
    note(s, 0.06, 0.10, E5)
    note(s, 0.12, 0.14, G5)


def wrong_1(s):
    note(s, 0.00, 0.12, A4, overtones=LOW, attack=0.012)
    note(s, 0.10, 0.16, F4, overtones=LOW, attack=0.012)


def wrong_2(s):
    note(s, 0.00, 0.22, E4, overtones=LOW, attack=0.015)


def wrong_3(s):
    note(s, 0.00, 0.24, A4, overtones=LOW, attack=0.015, to=E4)


def lesson_1(s):
    note(s, 0.00, 0.22, C5)
    note(s, 0.11, 0.22, E5)
    note(s, 0.22, 0.22, G5)
    note(s, 0.33, 0.42, C6, overtones=BELL)


def lesson_2(s):
    note(s, 0.00, 0.14, G5)
    note(s, 0.12, 0.14, C6)
    for pitch in (C5, E5, G5, C6):
        note(s, 0.26, 0.54, pitch, weight=0.5)


def lesson_3(s):
    note(s, 0.00, 0.20, C5)
    note(s, 0.15, 0.50, G5, overtones=BELL)


def unit_1(s):
    for n, pitch in enumerate((C5, E5, G5, C6)):
        note(s, 0.09 * n, 0.16, pitch)
    for pitch, weight in ((C5, 0.5), (E5, 0.5), (G5, 0.5), (C6, 0.7)):
        note(s, 0.40, 0.72, pitch, weight=weight, overtones=BELL)


def unit_2(s):
    for n, pitch in enumerate((G4, C5, E5, G5, C6)):
        note(s, 0.10 * n, 0.18, pitch)
    note(s, 0.50, 0.60, E6, overtones=BELL, fall=3)


def unit_3(s):
    for pitch in (F4, A4, C5):
        note(s, 0.00, 0.42, pitch, weight=0.6, attack=0.02)
    for pitch, weight in ((C5, 0.5), (E5, 0.5), (G5, 0.5), (C6, 0.6)):
        note(s, 0.38, 0.70, pitch, weight=weight, attack=0.02)


def goal_1(s):
    note(s, 0.00, 0.12, G5)
    note(s, 0.10, 0.12, A5)
    note(s, 0.20, 0.42, C6, overtones=BELL, fall=3)


def goal_2(s):
    note(s, 0.00, 0.20, E5, weight=0.7)
    note(s, 0.00, 0.20, G5, weight=0.7)
    note(s, 0.16, 0.40, C6, overtones=BELL)


def goal_3(s):
    note(s, 0.00, 0.30, C6, overtones=BELL, fall=3)
    note(s, 0.18, 0.40, E6, weight=0.8, overtones=BELL, fall=3)


def stage_1(s):
    note(s, 0.00, 0.14, C5)
    note(s, 0.12, 0.36, G5, overtones=BELL)


def stage_2(s):
    note(s, 0.00, 0.14, D5)
    note(s, 0.10, 0.14, F5)
    note(s, 0.20, 0.30, A5)


def stage_3(s):
    note(s, 0.00, 0.18, C5, to=G5)
    note(s, 0.16, 0.30, C6, overtones=BELL, fall=3)


#: Every candidate: its name, its kind, what it is in a few words, and how it is made.
SOUNDS = [
    ("right-1", "right", "Two notes rising", right_1),
    ("right-2", "right", "One note, like a small bell", right_2),
    ("right-3", "right", "Three quick notes rising", right_3),
    ("wrong-1", "wrong", "Two low notes falling", wrong_1),
    ("wrong-2", "wrong", "One low, soft note", wrong_2),
    ("wrong-3", "wrong", "One note sliding down", wrong_3),
    ("lesson-1", "lesson", "Four notes climbing, the last one held", lesson_1),
    ("lesson-2", "lesson", "Two notes, then a chord", lesson_2),
    ("lesson-3", "lesson", "Two notes, the second held", lesson_3),
    ("unit-1", "unit", "Four quick notes climbing into a held chord", unit_1),
    ("unit-2", "unit", "Five notes climbing, then one high bell", unit_2),
    ("unit-3", "unit", "Two chords, the second brighter", unit_3),
    ("goal-1", "goal", "Two short notes and a bell above them", goal_1),
    ("goal-2", "goal", "Two notes together, then a high one", goal_2),
    ("goal-3", "goal", "Two small bells, the second higher", goal_3),
    ("stage-1", "stage", "Two notes, a wide step up, the second ringing", stage_1),
    ("stage-2", "stage", "Three notes rising", stage_2),
    ("stage-3", "stage", "A slide up, then a bell", stage_3),
]

KINDS = [("right", "A right answer"), ("wrong", "A wrong answer"), ("lesson", "A finished lesson"),
         ("unit", "A finished unit"), ("goal", "The day's goal reached"),
         ("stage", "A stage passed in the placement test")]


def samples_of(name):
    """The sound as whole numbers from -32767 to 32767, its loudest moment at the peak of its kind."""
    _, kind, _, make = next(s for s in SOUNDS if s[0] == name)
    samples = []
    make(samples)
    loudest = max(abs(x) for x in samples)
    return [round(x / loudest * PEAK[kind] * 32767) for x in samples]


def wav(samples):
    """The bytes of a WAV file holding these samples."""
    out = io.BytesIO()
    with wave.open(out, "wb") as w:
        w.setnchannels(1)
        w.setsampwidth(2)
        w.setframerate(RATE)
        w.writeframes(b"".join(x.to_bytes(2, "little", signed=True) for x in samples))
    return out.getvalue()


def page(files):
    """The page the owner listens to. It stands beside the candidates and loads nothing else."""
    rows = []
    for kind, title in KINDS:
        rows.append(f"<h2>{html.escape(title)}</h2>\n<table>")
        for name, its_kind, what, _ in SOUNDS:
            if its_kind != kind:
                continue
            data = files[f"{CANDIDATES}/{name}.wav"]
            seconds = (len(data) - 44) / 2 / RATE
            used = name == CHOSEN[kind]
            mark = '<strong class="used">in the build now</strong>' if used else ""
            rows.append(
                f'<tr{" class=used" if used else ""}><td><button type="button" data-sound="{name}.wav">Play {name}</button></td>'
                f"<td>{html.escape(what)}</td><td>{seconds:.2f} s, {len(data) / 1024:.1f} KB</td><td>{mark}</td></tr>")
        rows.append("</table>")
    return f"""<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>Cicero: the sounds for an answer</title>
<style>
  body {{ font-family: sans-serif; max-width: 46em; margin: 2em auto; padding: 0 1em; line-height: 1.5; color: #1c1b1f; background: #fffbfe; }}
  h2 {{ margin-top: 1.6em; }}
  table {{ border-collapse: collapse; width: 100%; }}
  td {{ padding: 0.5em 0.6em; border-bottom: 1px solid #ddd; vertical-align: middle; }}
  tr.used td {{ background: #eef4e6; }}
  button {{ font-size: 1em; padding: 0.5em 1em; min-width: 9em; cursor: pointer; }}
  .used {{ white-space: nowrap; }}
  #said {{ min-height: 1.5em; color: #8a1c1c; }}
</style>
</head>
<body>
<h1>Cicero: the sounds for an answer</h1>
<p>Three candidates for each of the app's six sounds (roadmap item R8). Press a button to hear one.
The row marked <strong>in the build now</strong> is the one the app plays today. All were made by a
script, <code>tools/make_sounds.py</code>, in a session that cannot hear, and are measured, not listened
to. The first three kinds (a right answer, a wrong answer, a finished lesson) the owner heard in the app
on a phone on 2026-12-13 and kept. The other three kinds were added that day at the owner's wish for more
moments with a sound, and <strong>nobody has heard them</strong>: the row in the build was chosen without
hearing. The choice is yours.</p>
<p>To choose another, name it to a working session, or change <code>CHOSEN</code> in the script and run
it: it writes the app's six files and this page again. Listen on the phone's own speaker as well as
here, since a small speaker carries low notes poorly.</p>
<p id="said" role="status"></p>
{chr(10).join(rows)}
<script>
  // Each button plays the file named on it, which lies beside this page. Nothing is fetched from anywhere else.
  var said = document.getElementById("said");
  document.querySelectorAll("button[data-sound]").forEach(function (button) {{
    var sound = new Audio(button.dataset.sound);
    sound.preload = "auto";
    button.addEventListener("click", function () {{
      said.textContent = "";
      sound.currentTime = 0;
      sound.play().catch(function (e) {{ said.textContent = "Could not play " + button.dataset.sound + ": " + e.message; }});
    }});
  }});
</script>
</body>
</html>
"""


def build():
    """Everything this script writes: path from the root of the repository -> bytes."""
    files = {}
    for name, kind, _, _ in SOUNDS:
        data = wav(samples_of(name))
        files[f"{CANDIDATES}/{name}.wav"] = data
        if CHOSEN[kind] == name:
            files[f"{APP}/{APP_FILES[kind]}"] = data
    files[f"{CANDIDATES}/index.html"] = page(files).encode("utf-8")
    return files


def differing(files):
    """The paths whose file is missing or is not what this script makes."""
    out = []
    for path, data in sorted(files.items()):
        try:
            with open(os.path.join(ROOT, path), "rb") as f:
                same = f.read() == data
        except OSError:
            same = False
        if not same:
            out.append(path)
    return out


def main(args):
    files = build()
    if args == ["--check"]:
        wrong = differing(files)
        for path in wrong:
            print(f"{path} is not what this script makes")
        print("The sounds are what this script makes." if not wrong else "Run tools/make_sounds.py and commit what it writes.")
        return 1 if wrong else 0
    if args:
        print(__doc__)
        return 2
    for path, data in sorted(files.items()):
        full = os.path.join(ROOT, path)
        os.makedirs(os.path.dirname(full), exist_ok=True)
        with open(full, "wb") as f:
            f.write(data)
        print(f"{len(data):6d} bytes  {path}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
