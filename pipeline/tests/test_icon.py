"""The app's icon: the launcher's drawing in the repository is what tools/make_icon.py makes, and it fits every
shape of icon. (The store's picture is not held to the script here: it needs Pillow, which the build has not.)"""
import math, os, re, sys, unittest

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, os.path.join(ROOT, "tools"))
import make_icon as M

NUMBER = re.compile(r"-?\d+(?:\.\d+)?")


def skeleton(text):
    """A drawing with its numbers taken out, and the numbers."""
    return NUMBER.sub("#", text), [float(n) for n in NUMBER.findall(text)]


class IconTest(unittest.TestCase):
    def test_the_drawing_in_the_app_is_what_the_script_makes(self):
        with open(os.path.join(ROOT, M.VECTOR), encoding="utf-8") as f:
            kept, kept_numbers = skeleton(f.read())
        made, made_numbers = skeleton(M.vector())
        self.assertEqual(kept, made)
        # the numbers are written to a hundredth, and a sine may differ in its last place from one
        # machine to another: a number or two may fall on the other side of a rounding, and no
        # further. A length changed in the script moves dozens of them.
        self.assertEqual(len(kept_numbers), len(made_numbers))
        differing = [(a, b) for a, b in zip(kept_numbers, made_numbers) if a != b]
        self.assertLessEqual(len(differing), 3, differing[:10])
        for a, b in differing:
            self.assertAlmostEqual(a, b, delta=0.0101)

    def test_everything_lies_in_the_circle_that_every_icon_shows(self):
        # Android shows at least the circle of radius 33 about the middle of the 108 units
        shapes = M.wreath() + M.letters()
        farthest = max(math.hypot(x - M.MID, y - M.MID) for shape in shapes for x, y in shape)
        self.assertLess(farthest, 33.0)
        self.assertGreater(farthest, 28.0)                   # and it is not a speck in the middle

    def test_no_shape_is_drawn_twice_and_none_is_empty(self):
        for shapes in (M.wreath(), M.letters()):
            written = [M.outline(shape) for shape in shapes]
            self.assertEqual(len(written), len(set(written)))
            for shape in shapes:
                self.assertGreaterEqual(len(shape), 4)
                self.assertGreater(abs(M.area(shape)), 0.01)

    def test_no_path_is_too_long_for_android(self):
        # Android's lint warns of a path of more than 800 characters
        for line in M.vector().splitlines():
            self.assertLess(len(line), 800, line[:60])

    def test_the_ground_is_the_colour_the_app_gives_the_icon(self):
        with open(os.path.join(ROOT, "app/src/main/res/values/colors.xml"), encoding="utf-8") as f:
            self.assertIn('<color name="ic_launcher_background">%s</color>' % M.GROUND, f.read())


if __name__ == "__main__":
    unittest.main()
