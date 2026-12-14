#!/usr/bin/env python3
"""Draw the app's icon: the letters SPQR inside a laurel wreath.

usage: make_icon.py            write the launcher icon's drawing and the store's 512 px picture
       make_icon.py PREVIEW    also write PREVIEW, a picture of the icon large, round and small

Nothing is taken from anywhere: no font, no picture and no file. The four capitals are drawn here as
a broad pen or a flat brush would write them, held at a slant so that upright strokes come out thick
and level ones thin; it is commonly held that the letters of Roman inscriptions were painted so
before they were cut. The wreath is two branches of leaves. So the icon is the app's own.

It writes app/src/main/res/drawable/ic_launcher_foreground.xml, the drawing Android puts over the
red ground of the icon, and docs/store/graphics/icon-512.png, the same drawing on that ground for
the store. The second needs Pillow (`py -m pip install pillow`); the first needs nothing.

The drawing is 108 units square, as Android asks, and everything stays inside the circle of radius
33 about the middle, which is what every shape of icon shows. A test holds both the circle and the
drawing in the app to this script (pipeline/tests/test_icon.py).
"""
import math, os, sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
VECTOR = "app/src/main/res/drawable/ic_launcher_foreground.xml"
STORE = "docs/store/graphics/icon-512.png"

GROUND = "#8E2F23"   # the same red as ic_launcher_background in colors.xml
GOLD = "#E6BC62"
CREAM = "#FFF8F3"

SIZE = 108.0
MID = SIZE / 2

# ---------------------------------------------------------------- the pen

#: The pen: an ellipse, long across its edge and short through it, turned so that its edge rises
#: to the right. Lengths are parts of the height of a capital.
PEN_ALONG, PEN_ACROSS, PEN_TURN = 0.082, 0.026, math.radians(-22)


def pen_reach(nx, ny):
    """How far the pen's edge reaches from its middle, on the side that faces (nx, ny)."""
    c, s = math.cos(PEN_TURN), math.sin(PEN_TURN)
    u, v = (c * nx + s * ny) * PEN_ALONG, (-s * nx + c * ny) * PEN_ACROSS
    size = math.hypot(u, v) or 1.0
    u, v = u * PEN_ALONG / size, v * PEN_ACROSS / size
    return c * u - s * v, s * u + c * v


def pen_mark():
    """The mark the pen leaves standing still."""
    return [pen_reach(math.cos(t), math.sin(t)) for t in (2 * math.pi * i / 16 for i in range(16))]


def bezier(p0, p1, p2, p3, steps=14):
    out = []
    for i in range(steps + 1):
        t = i / steps
        a, b, c, d = (1 - t) ** 3, 3 * t * (1 - t) ** 2, 3 * t * t * (1 - t), t ** 3
        out.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))
    return out


def curve(*points):
    """A line through cubic curves: the first point, then three more for each curve."""
    out = [points[0]]
    for i in range(1, len(points), 3):
        out += bezier(points[i - 1], points[i], points[i + 1], points[i + 2])[1:]
    return out


def line(a, b):
    return [a, ((a[0] + b[0]) / 2, (a[1] + b[1]) / 2), b]


def stroke(spine, closed=False):
    """The shapes a pen leaves along a line: its two edges joined a stretch at a time, each stretch
    lying over the end of the one before so that no seam shows, and its mark at each end."""
    left, right = [], []
    n = len(spine)
    for i, (x, y) in enumerate(spine):
        ax, ay = spine[(i - 1) % n] if closed or i > 0 else spine[i]
        bx, by = spine[(i + 1) % n] if closed or i < n - 1 else spine[i]
        dx, dy = bx - ax, by - ay
        size = math.hypot(dx, dy) or 1.0
        ox, oy = pen_reach(dy / size, -dx / size)
        left.append((x + ox, y + oy))
        right.append((x - ox, y - oy))
    if closed:
        left, right = left + left[:2], right + right[:2]
    shapes, start, stretch = [], 0, 12
    while start < len(left) - 1:
        end = min(start + stretch, len(left) - 1)
        shapes.append(left[start:end + 1] + right[start:end + 1][::-1])
        start = end - 1 if end < len(left) - 1 else end
    if not closed:
        mark = pen_mark()
        shapes += [[(x + mx, y + my) for mx, my in mark] for x, y in (spine[0], spine[-1])]
    return shapes


def ellipse(cx, cy, rx, ry, steps=40):
    return [(cx + rx * math.cos(2 * math.pi * i / steps), cy + ry * math.sin(2 * math.pi * i / steps))
            for i in range(steps)]


# ---------------------------------------------------------------- the letters

# Each letter is the lines its pen follows, in a square where 0 is the top of a capital and 1 the
# line it stands on, and how wide it is. A serif is a short level stroke.

def letter_s():
    return 0.50, [curve((0.445, 0.19), (0.40, 0.07), (0.31, 0.045), (0.24, 0.045),
                        (0.13, 0.045), (0.055, 0.13), (0.055, 0.25),
                        (0.055, 0.43), (0.455, 0.50), (0.455, 0.735),
                        (0.455, 0.87), (0.37, 0.955), (0.24, 0.955),
                        (0.15, 0.955), (0.07, 0.92), (0.035, 0.80))]


def letter_p():
    return 0.56, [line((0.12, 0.05), (0.12, 0.95)),
                  curve((0.12, 0.05), (0.36, 0.03), (0.545, 0.09), (0.545, 0.27),
                        (0.545, 0.44), (0.38, 0.52), (0.16, 0.51)),
                  line((0.0, 0.965), (0.27, 0.965)), line((0.0, 0.04), (0.12, 0.04))]


def letter_q():
    return 0.98, [("closed", ellipse(0.49, 0.50, 0.435, 0.455)),
                  curve((0.50, 0.93), (0.60, 1.03), (0.72, 1.17), (0.99, 1.15))]


def letter_r():
    return 0.70, [line((0.12, 0.05), (0.12, 0.95)),
                  curve((0.12, 0.05), (0.34, 0.03), (0.51, 0.08), (0.51, 0.25),
                        (0.51, 0.41), (0.37, 0.49), (0.16, 0.48)),
                  curve((0.30, 0.47), (0.42, 0.64), (0.53, 0.86), (0.72, 0.955)),
                  line((0.0, 0.965), (0.27, 0.965)), line((0.0, 0.04), (0.12, 0.04))]


LETTERS = [letter_s, letter_p, letter_q, letter_r]
GAPS = [0.17, 0.13, 0.15]          # the room between one letter and the next
CAPITAL = 11.4                     # the height of a capital, in the drawing's units


def letters():
    widths = [make()[0] for make in LETTERS]
    total = sum(widths) + sum(GAPS)
    x = MID - total * CAPITAL / 2
    top = MID - CAPITAL / 2 - 0.3  # a little high: the tail of the Q hangs under the line
    shapes = []
    for i, make in enumerate(LETTERS):
        width, spines = make()
        for spine in spines:
            closed = spine[0] == "closed"
            for shape in stroke(spine[1] if closed else spine, closed):
                shape = [(x + px * CAPITAL, top + py * CAPITAL) for px, py in shape]
                if shape not in shapes:                      # two strokes that begin at one point leave one mark
                    shapes.append(shape)
        x += (width + (GAPS[i] if i < len(GAPS) else 0)) * CAPITAL
    return shapes


# ---------------------------------------------------------------- the wreath

RADIUS = 25.0                      # of the circle the two stems follow
LEAF_LONG, LEAF_WIDE, LEAF_OUT = 8.6, 3.5, math.radians(33)


def leaf(x, y, dx, dy):
    """A leaf from (x, y) towards (dx, dy): two bows that meet in a point at each end."""
    nx, ny = -dy, dx

    def point(t, side):
        along, bulge = t * LEAF_LONG, side * LEAF_WIDE / 2 * math.sin(math.pi * t ** 0.8)
        return x + dx * along + nx * bulge, y + dy * along + ny * bulge

    return [point(i / 9, 1) for i in range(9)] + [point(1 - i / 9, -1) for i in range(9)]


def branch(mirror):
    """One branch: a stem up the left side from the foot of the circle, with leaves out and in."""
    def at(angle, radius=RADIUS):
        x, y = MID - radius * math.sin(angle), MID + radius * math.cos(angle)
        return (SIZE - x if mirror else x), y

    def towards(angle, turn):
        dx, dy = -math.cos(angle), -math.sin(angle)          # the way the stem runs
        ox, oy = -math.sin(angle), math.cos(angle)           # away from the middle
        dx, dy = dx * math.cos(turn) + ox * math.sin(turn), dy * math.cos(turn) + oy * math.sin(turn)
        return (-dx if mirror else dx), dy

    shapes = []
    first, last, pairs = math.radians(9), math.radians(152), 8
    stem = [math.radians(-3) + (last - math.radians(-3)) * i / 40 for i in range(41)]
    for part in (stem[:22], stem[20:]):                      # in two lengths, to keep each path short
        shapes.append([at(a, RADIUS + 0.45) for a in part] + [at(a, RADIUS - 0.45) for a in reversed(part)])
    step = (last - first) / pairs
    for i in range(pairs):
        outer, inner = first + step * i, first + step * (i + 0.5)
        shapes.append(leaf(*at(outer), *towards(outer, LEAF_OUT)))
        shapes.append(leaf(*at(inner), *towards(inner, -LEAF_OUT)))
    shapes.append(leaf(*at(last), *towards(last, 0.0)))
    return shapes


def wreath():
    knot = [ellipse(MID, MID + RADIUS, 1.9, 1.3, 16)]
    return branch(False) + branch(True) + knot


# ---------------------------------------------------------------- writing it down

def area(points):
    return sum(points[i][0] * points[(i + 1) % len(points)][1] - points[(i + 1) % len(points)][0] * points[i][1]
               for i in range(len(points))) / 2


def thinned(points, within=0.025):
    """The same outline with the points left out that it does not need."""
    if len(points) < 3:
        return points
    (ax, ay), (bx, by) = points[0], points[-1]
    size = math.hypot(bx - ax, by - ay)
    far, where = 0.0, 0
    for i in range(1, len(points) - 1):
        px, py = points[i]
        d = (abs((bx - ax) * (ay - py) - (ax - px) * (by - ay)) / size) if size else math.hypot(px - ax, py - ay)
        if d > far:
            far, where = d, i
    if far <= within:
        return [points[0], points[-1]]
    return thinned(points[:where + 1], within)[:-1] + thinned(points[where:], within)


def outline(points):
    """One shape as Android writes a path, each a path of its own. Where the inner edge of a tight
    turn folds back over itself (the S does, by a hair) the fold is filled all the same, because
    Android fills whatever a path goes round, however many times (its rule "nonZero")."""
    half = len(points) // 2
    points = thinned(points[:half + 1])[:-1] + thinned(points[half:] + points[:1])[:-1]
    if area(points) < 0:                                     # all one way round: it changes nothing on the
        points = points[::-1]                                # screen, and keeps the file's lines alike
    return "M" + "L".join("%s,%s" % (number(x), number(y)) for x, y in points) + "Z"


def number(value):
    return ("%.2f" % value).rstrip("0").rstrip(".")


def vector():
    lines = ['<?xml version="1.0" encoding="utf-8"?>',
             "<!-- SPQR in a laurel wreath. Written by tools/make_icon.py: change that and run it, not this. -->",
             '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
             '    android:width="108dp"', '    android:height="108dp"',
             '    android:viewportWidth="108"', '    android:viewportHeight="108">']
    for colour, shapes in ((GOLD, wreath()), (CREAM, letters())):
        for shape in shapes:
            lines.append('    <path android:fillColor="%s" android:pathData="%s" />' % (colour, outline(shape)))
    lines.append("</vector>")
    return "\n".join(lines) + "\n"


def picture(pixels, shown=72.0, round_mask=False):
    """The icon as a picture: the middle `shown` units of the drawing on the red ground. (Pillow leaves
    unpainted what an outline goes round twice, so the two folds of the S, a sixth of a dot between
    them at 512, are not in this picture; nobody can see that.)"""
    from PIL import Image, ImageDraw
    over = 4
    scale = pixels * over / shown
    edge = (SIZE - shown) / 2
    image = Image.new("RGB", (pixels * over, pixels * over), GROUND)
    draw = ImageDraw.Draw(image)

    def place(points):
        return [((x - edge) * scale, (y - edge) * scale) for x, y in points]

    for colour, shapes in ((GOLD, wreath()), (CREAM, letters())):
        for shape in shapes:
            draw.polygon(place(shape), fill=colour)
    image = image.resize((pixels, pixels), Image.LANCZOS)
    if round_mask:
        mask = Image.new("L", (pixels * over, pixels * over), 0)
        ImageDraw.Draw(mask).ellipse((0, 0, pixels * over - 1, pixels * over - 1), fill=255)
        back = Image.new("RGB", (pixels, pixels), "#FFFFFF")
        back.paste(image, mask=mask.resize((pixels, pixels), Image.LANCZOS))
        image = back
    return image


def preview(path):
    from PIL import Image
    sheet = Image.new("RGB", (512 + 256 + 96 + 60, 532), "#FFFFFF")
    sheet.paste(picture(512), (10, 10))
    sheet.paste(picture(256, round_mask=True), (532, 10))
    sheet.paste(picture(96, round_mask=True), (532, 286))
    sheet.paste(picture(48, round_mask=True), (648, 286))
    sheet.save(path)


def main(argv):
    with open(os.path.join(ROOT, VECTOR), "w", encoding="utf-8", newline="\n") as out:
        out.write(vector())
    print("wrote", VECTOR)
    try:
        picture(512).save(os.path.join(ROOT, STORE), optimize=True)
        print("wrote", STORE)
        if len(argv) > 1:
            preview(argv[1])
            print("wrote", argv[1])
    except ImportError:
        print("Pillow is not installed, so %s was not written" % STORE)
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
