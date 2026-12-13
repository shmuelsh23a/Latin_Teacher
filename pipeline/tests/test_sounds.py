"""The app's sounds: the files in the repository are what tools/make_sounds.py makes, and they are short, small and mild."""
import io, os, re, sys, unittest, wave

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import make_sounds as M


def read(path):
    """A WAV file of the repository as (seconds, samples from -1 to 1)."""
    with open(os.path.join(ROOT, path), "rb") as f, wave.open(io.BytesIO(f.read())) as w:
        frames = w.readframes(w.getnframes())
        assert (w.getnchannels(), w.getsampwidth()) == (1, 2), path
        samples = [int.from_bytes(frames[i:i + 2], "little", signed=True) / 32767 for i in range(0, len(frames), 2)]
        return len(samples) / w.getframerate(), samples


class SoundsTest(unittest.TestCase):
    def test_the_files_are_what_the_script_makes(self):
        files = M.build()
        # eighteen candidates, the page, and the six files of the app
        self.assertEqual(len(files), 25)
        self.assertEqual(M.differing(files), [])

    def test_the_app_plays_the_chosen_candidate_of_each_kind(self):
        self.assertEqual(sorted(M.CHOSEN), ["goal", "lesson", "right", "stage", "unit", "wrong"])
        self.assertEqual(sorted(M.CHOSEN), sorted(kind for kind, _ in M.KINDS))
        for kind, name in M.CHOSEN.items():
            self.assertTrue(name.startswith(kind + "-"), name)
            with open(os.path.join(ROOT, M.CANDIDATES, name + ".wav"), "rb") as chosen, \
                    open(os.path.join(ROOT, M.APP, M.APP_FILES[kind]), "rb") as played:
                self.assertEqual(chosen.read(), played.read(), kind)
        # and nothing else lies beside them: the folder is the sounds' own
        self.assertEqual(sorted(os.listdir(os.path.join(ROOT, M.APP))), sorted(M.APP_FILES.values()))

    def test_every_candidate_is_short_and_does_not_click(self):
        longest = {"right": 0.4, "wrong": 0.4, "lesson": 1.0, "unit": 1.3, "goal": 0.8, "stage": 0.6}
        self.assertEqual(len(M.SOUNDS), 18)
        self.assertEqual({kind: 3 for kind in longest}, {kind: sum(1 for s in M.SOUNDS if s[1] == kind) for kind in longest})
        for name, kind, _, _ in M.SOUNDS:
            seconds, samples = read(f"{M.CANDIDATES}/{name}.wav")
            self.assertLess(seconds, longest[kind], name)
            self.assertGreater(seconds, 0.1, name)
            # it begins and ends in silence, and is never as loud as a file can hold
            self.assertEqual((samples[0], samples[-1]), (0.0, 0.0), name)
            self.assertAlmostEqual(max(abs(x) for x in samples), M.PEAK[kind], places=3, msg=name)
        # the wrong answer's sound is the mild one
        self.assertLess(M.PEAK["wrong"], M.PEAK["right"])

    def test_the_apps_six_files_are_small(self):
        # three were 39 KB together; the three added in 1.0-rc18 are longer sounds and bring it to 110,664 bytes
        size = sum(os.path.getsize(os.path.join(ROOT, M.APP, name)) for name in M.APP_FILES.values())
        self.assertLess(size, 120 * 1024)
        # and the two heard at every answer stay the shortest
        for often in ("right", "wrong"):
            self.assertLess(os.path.getsize(os.path.join(ROOT, M.APP, M.APP_FILES[often])), 10 * 1024)

    def test_the_page_names_every_candidate_and_loads_nothing_from_the_network(self):
        with open(os.path.join(ROOT, M.CANDIDATES, "index.html"), encoding="utf-8") as f:
            page = f.read()
        played = re.findall(r'data-sound="([^"]+)"', page)
        self.assertEqual(played, [name + ".wav" for name, _, _, _ in M.SOUNDS])
        for name in played:
            self.assertTrue(os.path.exists(os.path.join(ROOT, M.CANDIDATES, name)), name)
        # the one row marked as in the build, for each kind, is the chosen one
        marked = re.findall(r'<tr class=used><td><button type="button" data-sound="([^"]+)\.wav"', page)
        self.assertEqual(marked, [M.CHOSEN[kind] for kind, _ in M.KINDS])
        # no address of any kind, and nothing brought in from another file but the sounds
        self.assertNotRegex(page, r"(?i)https?:|//[a-z]|<link|<img|<iframe|@import|url\(|src=")


if __name__ == "__main__":
    unittest.main()
