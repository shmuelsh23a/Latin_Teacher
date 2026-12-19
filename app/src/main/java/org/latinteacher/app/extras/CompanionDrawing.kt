package org.latinteacher.app.extras

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.sin

/*
 * Catula, the wolf cub who keeps the learner company (docs/PLAN.md, decision 30): how she is drawn. The owner
 * chose her from four candidates on studies/avatar/index.html, and this is that drawing, shape for shape, in
 * the same space of 200 by 200. She is drawn by the app, from circles, curves and a few leaves: there is no
 * picture file of her, so she is sharp at any size, and the widget is drawn from this same code.
 */

internal enum class Eyes { OPEN, GLAD, SHUT }
internal enum class Mouth { SMILE, GRIN, HMM, ASLEEP }

/** Which of her is drawn: all, or the two layers the widget lays over each other so that the eyes can blink. */
internal enum class Part { ALL, WITHOUT_OPEN_EYES, OPEN_EYES }

/**
 * How she stands at one moment. Lengths are in the drawing's own units (she is 200 high), angles in degrees.
 * The four effects are drawn while their number is 0 or more: for the sparkles, the question and the sleep
 * it runs from 0 to 1, for the leaves it is the time in seconds since they began to fall.
 */
internal data class Pose(
    val eyes: Eyes = Eyes.OPEN,
    val mouth: Mouth = Mouth.SMILE,
    /** How far the open eyes are open: 1 wide open, near 0 in a blink. */
    val blink: Float = 1f,
    /** How far she is off the ground. */
    val lift: Float = 0f,
    val wide: Float = 1f,
    val tall: Float = 1f,
    val head: Float = 0f,
    val armLeft: Float = 0f,
    val armRight: Float = 0f,
    val tail: Float = 0f,
    val sparkles: Float = NONE,
    val question: Float = NONE,
    val leaves: Float = NONE,
    val sleep: Float = NONE,
) {
    /**
     * The same pose, alive: she breathes, blinks and wags her tail. Each of the three runs from 0 to 1 and
     * begins again, at its own pace.
     */
    fun alive(breath: Float, blinking: Float, wag: Float): Pose {
        val full = sin(PI * breath).pow(2).toFloat()
        val open = when {
            blinking < 0.91f -> 1f
            blinking < 0.94f -> 1f - (blinking - 0.91f) / 0.03f * (1f - SHUT)
            else -> SHUT + (blinking - 0.94f) / 0.06f * (1f - SHUT)
        }
        return copy(wide = wide * (1f - 0.01f * full), tall = tall * (1f + 0.025f * full), blink = open,
            tail = tail + 1f - 8f * cos(2 * PI * wag).toFloat())
    }

    companion object {
        const val NONE = -1f

        /** How far the eyes stay open at the middle of a blink. */
        const val SHUT = 0.08f
    }
}

/** Her poses. The ones that move take how far the movement has come, from 0 to 1. */
internal object Poses {
    /** On the path and through a lesson. */
    val waiting = Pose()

    /** After a lesson's end, and in the widget once the day's goal is reached. */
    val glad = Pose(eyes = Eyes.GLAD, mouth = Mouth.GRIN)

    /** The widget's picture of a day whose goal is reached: glad, the arms up, the sparkles at their fullest. */
    val cheering = glad.copy(armLeft = ARMS_UP, armRight = -ARMS_UP, sparkles = 0.45f)

    /** The widget's picture of a day with nothing done yet. */
    val asleep = Pose(eyes = Eyes.SHUT, mouth = Mouth.ASLEEP, head = 6f, sleep = 0.2f)

    /** A right answer: one happy hop. */
    fun right(at: Float): Pose {
        val arm = keys(at, 0f to 0f, 0.08f to 0f, 0.30f to 70f, 0.50f to 70f, 0.70f to 0f, 1f to 0f)
        return glad.copy(
            lift = keys(at, 0f to 0f, 0.08f to 0f, 0.30f to 20f, 0.52f to 0f, 1f to 0f),
            wide = keys(at, 0f to 1f, 0.08f to 1.06f, 0.30f to 0.96f, 0.52f to 1.07f, 0.68f to 1f, 1f to 1f),
            tall = keys(at, 0f to 1f, 0.08f to 0.94f, 0.30f to 1.05f, 0.52f to 0.93f, 0.68f to 1f, 1f to 1f),
            armLeft = arm, armRight = -arm, sparkles = at,
        )
    }

    /** A right answer where the phone is set to show no movement: glad, and the sparkles. */
    val rightStill = glad.copy(sparkles = 0.45f)

    /** A wrong answer: she tilts her head and thinks. She is never sad, and nothing is taken away. */
    fun wrong(at: Float): Pose =
        Pose(mouth = Mouth.HMM, head = keys(at, 0f to 0f, 0.15f to -9f, 0.80f to -9f, 1f to 0f), question = at)

    /** A wrong answer without movement. */
    val wrongStill = Pose(mouth = Mouth.HMM, head = -9f, question = 0.5f)

    /** How long the three jumps at a lesson's end last, and how long until the last leaf has fallen, in seconds. */
    const val JUMPS = 3f
    const val DONE_LASTS = 4.3f

    /** A lesson, a unit or the day's goal done: three jumps with the arms up, under falling laurel leaves. */
    fun done(seconds: Float): Pose {
        if (seconds >= JUMPS) {
            val down = keys((seconds - JUMPS) / 0.3f, 0f to ARMS_OUT, 1f to 0f)
            return glad.copy(armLeft = down, armRight = -down, leaves = seconds)
        }
        val at = seconds % 1f
        val arm = keys(at, 0f to ARMS_OUT, 0.06f to ARMS_OUT, 0.28f to ARMS_UP, 0.52f to ARMS_UP, 0.70f to ARMS_OUT, 1f to ARMS_OUT)
        return glad.copy(
            lift = keys(at, 0f to 0f, 0.06f to 0f, 0.28f to 34f, 0.52f to 0f, 1f to 0f),
            wide = keys(at, 0f to 1f, 0.06f to 1.08f, 0.28f to 0.95f, 0.52f to 1.08f, 0.64f to 1f, 1f to 1f),
            tall = keys(at, 0f to 1f, 0.06f to 0.92f, 0.28f to 1.06f, 0.52f to 0.92f, 0.64f to 1f, 1f to 1f),
            armLeft = arm, armRight = -arm, leaves = seconds,
        )
    }

    private const val ARMS_UP = 118f
    private const val ARMS_OUT = 20f
}

/**
 * The value at [at] of something that is [stops] at given moments, moving gently from each to the next.
 * The moments rise; before the first and after the last it keeps the value there.
 */
internal fun keys(at: Float, vararg stops: Pair<Float, Float>): Float {
    if (at <= stops.first().first) return stops.first().second
    for (i in 1 until stops.size) {
        val (t0, v0) = stops[i - 1]
        val (t1, v1) = stops[i]
        if (at <= t1) {
            val part = if (t1 > t0) (at - t0) / (t1 - t0) else 1f
            return v0 + (v1 - v0) * part * part * (3f - 2f * part)
        }
    }
    return stops.last().second
}

private val OUTLINE = Color(0xFF4A3328)
private val FUR = Color(0xFFA08572)
private val SHADE = Color(0xFF7E6656)
private val CREAM = Color(0xFFF6E9D7)
private val EAR = Color(0xFFE8A99A)
private val NOSE = Color(0xFF3B2A24)
private val INK = Color(0xFF2B1D18)
private val BLUSH = Color(0xFFF2A2A0)
private val MOUTH = Color(0xFF7A2E2A)
private val TONGUE = Color(0xFFF08F8A)
private val GOLD = Color(0xFFE9BC5C)
private val GOLD_EDGE = Color(0xFFB88A2E)
private val RED = Color(0xFF8E2F23)
private val RED_LEAF = Color(0xFFC9503F)

/** The line about every shape of her. */
private const val EDGE = 3f

/** Where her parts turn or are squeezed about: her feet, her neck, her shoulders, the root of her tail, her eyes. */
private val FEET = Offset(100f, 193f)
private val NECK = Offset(100f, 124f)
private val SHOULDER_LEFT = Offset(68f, 137.7f)
private val SHOULDER_RIGHT = Offset(132f, 137.7f)
private val TAIL_ROOT = Offset(130f, 168f)
private val EYE_LINE = Offset(100f, 90f)

private fun path(d: String): Path = PathParser().parsePathString(d).toPath()

/** Her shapes that are not circles, read once from the same lines the page of candidates draws. */
private object Shapes {
    val tail = path("M134 168 C164 168 182 140 174 108 C168 128 152 140 130 146 Z")
    val tailTip = path("M174 108 C176 118 173 126 168 131 C165 123 168 114 174 108 Z")
    val earLeft = path("M56 76 L58 24 L96 54 Z")
    val earLeftInside = path("M63 64 L64 37 L84 54 Z")
    val earRight = path("M144 76 L142 24 L104 54 Z")
    val earRightInside = path("M137 64 L136 37 L116 54 Z")
    val jowl = path("M60 112 Q70 128 100 132 Q130 128 140 112 Q120 120 100 120 Q80 120 60 112 Z")
    val eyesGlad = listOf(path("M70 92 Q78 81 86 92"), path("M114 92 Q122 81 130 92"))
    val eyesShut = listOf(path("M70 89 Q78 96 86 89"), path("M114 89 Q122 96 130 89"))
    val smile = path("M92 113 Q96 118 100 113 Q104 118 108 113")
    val grin = path("M90 112 Q100 128 110 112 Z")
    val hmm = path("M92 115 Q96 111 100 115 Q104 119 108 115")
    val wreath = wreath(100f, 94f, 50f, 41f, from = 203f, pairs = 3)

    /** The effects, each about the point (0, 0): a star with four points, a question mark, a letter z. */
    val star = path("M0 -1 Q0.2 -0.2 1 0 Q0.2 0.2 0 1 Q-0.2 0.2 -1 0 Q-0.2 -0.2 0 -1 Z")
    val questionMark = path("M-6 -5 Q-6 -12 0 -12 Q7 -12 7 -6 Q7 -1 0 2 L0 5")
    val z = path("M-4 -5 L4 -5 L-4 5 L4 5")
}

/*
 * A laurel wreath built as the icon's is (tools/make_icon.py): two branches that rise from the sides and meet
 * at the brow; on each, leaves of one size in pairs, one turned out from the stem and one turned in by the same
 * angle, and a single leaf at the tip. The leaf is the icon's too: two bows that meet in a point at each end.
 */
private const val LEAF_LONG = 17f
private const val LEAF_WIDE = 7.4f
private const val LEAF_OUT = 33.0 * PI / 180

private class Wreath(val stems: List<Path>, val leaves: List<Path>)

private fun leaf(x: Float, y: Float, dx: Float, dy: Float): Path {
    val nx = -dy
    val ny = dx
    fun point(t: Float, side: Int): Offset {
        val along = t * LEAF_LONG
        val bulge = side * LEAF_WIDE / 2 * sin(PI * t.toDouble().pow(0.8)).toFloat()
        return Offset(x + dx * along + nx * bulge, y + dy * along + ny * bulge)
    }
    val points = (0 until 9).map { point(it / 9f, 1) } + (0 until 9).map { point(1 - it / 9f, -1) }
    return Path().apply {
        moveTo(points[0].x, points[0].y)
        for (p in points.drop(1)) lineTo(p.x, p.y)
        close()
    }
}

/**
 * The stems follow an ellipse about ([cx], [cy]). [from] is where the left branch begins, in degrees (180 is
 * the left, 270 the top), and the right branch mirrors it. Each has [pairs] pairs of leaves and ends [gap]
 * degrees short of the top, where the two leaves at the tips meet.
 */
private fun wreath(cx: Float, cy: Float, rx: Float, ry: Float, from: Float, pairs: Int, gap: Float = 21f): Wreath {
    val stems = ArrayList<Path>()
    val leaves = ArrayList<Path>()
    for (mirror in listOf(false, true)) {
        fun at(degrees: Float): Offset {
            val t = degrees * PI / 180
            val x = cx + rx * cos(t).toFloat()
            return Offset(if (mirror) 2 * cx - x else x, cy + ry * sin(t).toFloat())
        }
        fun towards(degrees: Float, turn: Double): Offset {
            val t = degrees * PI / 180
            var dx = -rx * sin(t)                       // the way the stem runs
            var dy = ry * cos(t)
            val length = hypot(dx, dy)
            dx /= length
            dy /= length
            val x = dx * cos(turn) + dy * sin(turn)     // turned away from the middle, or towards it
            val y = dy * cos(turn) - dx * sin(turn)
            return Offset((if (mirror) -x else x).toFloat(), y.toFloat())
        }
        val last = 270f - gap
        val step = (last - from) / pairs
        stems += Path().apply {
            for (i in 0..12) {
                val p = at(from + (last - from) * i / 12)
                if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
            }
        }
        fun leafAt(degrees: Float, turn: Double) {
            val p = at(degrees)
            val d = towards(degrees, turn)
            leaves += leaf(p.x, p.y, d.x, d.y)
        }
        for (i in 0 until pairs) {
            leafAt(from + step * i, LEAF_OUT)
            leafAt(from + step * (i + 0.5f), -LEAF_OUT)
        }
        leafAt(last, 0.0)
    }
    return Wreath(stems, leaves)
}

private fun DrawScope.oval(cx: Float, cy: Float, rx: Float, ry: Float, fill: Color, edge: Float = 0f, alpha: Float = 1f) {
    val corner = Offset(cx - rx, cy - ry)
    val box = Size(rx * 2, ry * 2)
    drawOval(fill, corner, box, alpha = alpha)
    if (edge > 0f) drawOval(OUTLINE, corner, box, alpha = alpha, style = Stroke(edge))
}

private fun DrawScope.shape(path: Path, fill: Color, edge: Float = 0f, edgeColor: Color = OUTLINE, alpha: Float = 1f) {
    drawPath(path, fill, alpha = alpha)
    if (edge > 0f) drawPath(path, edgeColor, alpha = alpha, style = Stroke(edge, join = StrokeJoin.Round))
}

private fun DrawScope.line(path: Path, color: Color, width: Float, alpha: Float = 1f) =
    drawPath(path, color, alpha = alpha, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))

/**
 * Draws her as large as the room there is allows, in the middle of its width and on its floor. Room that is
 * higher than she is stays free above her: for her jumps, and for the leaves, which fall from its top.
 */
internal fun DrawScope.catula(pose: Pose, part: Part = Part.ALL) {
    val unit = size.minDimension / 200f
    val above = size.height / unit - 200f
    withTransform({
        translate((size.width - 200f * unit) / 2f, above * unit)
        scale(unit, unit, pivot = Offset.Zero)
    }) {
        val whole = part != Part.OPEN_EYES
        // her shadow stays on the ground, and is smaller while she is in the air
        if (whole) oval(100f, 190f, 48f * (1f - pose.lift / 120f), 6f, Color.Black, alpha = 0.13f)
        withTransform({
            translate(0f, -pose.lift)
            scale(pose.wide, pose.tall, FEET)
        }) {
            if (whole) body(pose)
            withTransform({ rotate(pose.head, NECK) }) {
                if (whole) head(pose)
                if (pose.eyes == Eyes.OPEN && part != Part.WITHOUT_OPEN_EYES) {
                    withTransform({ scale(1f, pose.blink, EYE_LINE) }) { openEyes() }
                }
                if (whole) wreath()
            }
        }
        if (whole) {
            if (pose.sparkles >= 0f) sparkles(pose.sparkles)
            if (pose.question >= 0f) question(pose.question)
            if (pose.leaves >= 0f) leaves(pose.leaves, top = -above)
            if (pose.sleep >= 0f) sleep(pose.sleep)
        }
    }
}

private fun DrawScope.body(pose: Pose) {
    withTransform({ rotate(pose.tail, TAIL_ROOT) }) {
        shape(Shapes.tail, FUR, EDGE)
        shape(Shapes.tailTip, CREAM)
    }
    oval(100f, 153f, 44f, 34f, FUR, EDGE)
    oval(100f, 160f, 25f, 21f, CREAM)
    oval(80f, 185f, 15f, 8f, FUR, EDGE)
    oval(120f, 185f, 15f, 8f, FUR, EDGE)
    withTransform({ rotate(pose.armLeft, SHOULDER_LEFT) }) { oval(68f, 152f, 10f, 17f, FUR, EDGE) }
    withTransform({ rotate(pose.armRight, SHOULDER_RIGHT) }) { oval(132f, 152f, 10f, 17f, FUR, EDGE) }
}

/** Her head but for the open eyes and the wreath, which are drawn over it. */
private fun DrawScope.head(pose: Pose) {
    shape(Shapes.earLeft, FUR, EDGE)
    shape(Shapes.earLeftInside, EAR)
    shape(Shapes.earRight, FUR, EDGE)
    shape(Shapes.earRightInside, EAR)
    oval(100f, 94f, 57f, 48f, FUR, EDGE)
    shape(Shapes.jowl, SHADE, alpha = 0.25f)
    oval(100f, 113f, 26f, 19f, CREAM)
    oval(100f, 103f, 8.5f, 5.8f, NOSE)
    oval(66f, 108f, 8f, 5f, BLUSH, alpha = 0.65f)
    oval(134f, 108f, 8f, 5f, BLUSH, alpha = 0.65f)
    when (pose.eyes) {
        Eyes.OPEN -> Unit
        Eyes.GLAD -> for (eye in Shapes.eyesGlad) line(eye, INK, 4f)
        Eyes.SHUT -> for (eye in Shapes.eyesShut) line(eye, INK, 3.5f)
    }
    when (pose.mouth) {
        Mouth.SMILE -> line(Shapes.smile, INK, 2.6f)
        Mouth.GRIN -> {
            shape(Shapes.grin, MOUTH, 2.2f, INK)
            oval(100f, 120f, 4.5f, 2.6f, TONGUE)
        }
        Mouth.HMM -> line(Shapes.hmm, INK, 2.6f)
        Mouth.ASLEEP -> oval(100f, 115f, 3f, 3.6f, INK)
    }
}

private fun DrawScope.openEyes() {
    for (x in listOf(78f, 122f)) {
        oval(x, 90f, 6.5f, 8.5f, INK)
        oval(x + 2.3f, 86.6f, 2.5f, 2.5f, Color.White)
        oval(x - 2f, 93f, 1f, 1f, Color.White)
    }
}

private fun DrawScope.wreath() {
    for (stem in Shapes.wreath.stems) line(stem, OUTLINE, 2.4f)
    for (leaf in Shapes.wreath.leaves) shape(leaf, GOLD, 1.8f)
}

/** One of the effects' small shapes, drawn about a point at a size. */
private fun DrawScope.placed(x: Float, y: Float, size: Float, turn: Float = 0f, draw: DrawScope.() -> Unit) =
    withTransform({
        translate(x, y)
        rotate(turn, Offset.Zero)
        scale(size, size, Offset.Zero)
    }, draw)

/** Three sparkles that come and go one after another. */
private fun DrawScope.sparkles(at: Float) {
    val stars = listOf(Triple(40f, 50f, 9f), Triple(164f, 40f, 7f), Triple(160f, 92f, 5f))
    for ((i, star) in stars.withIndex()) {
        val size = keys((at - 0.12f * i) / 0.6f, 0f to 0f, 0.4f to 1f, 0.75f to 1f, 1f to 0f)
        if (size <= 0f) continue
        placed(star.first, star.second, star.third * size) {
            drawPath(Shapes.star, GOLD)
            drawPath(Shapes.star, GOLD_EDGE, style = Stroke(1f / (star.third * size), join = StrokeJoin.Round))
        }
    }
}

/** A thought with a question mark in it, which comes, stays a while and goes. */
private fun DrawScope.question(at: Float) {
    val alpha = keys(at, 0f to 0f, 0.10f to 0f, 0.25f to 1f, 0.72f to 1f, 0.88f to 0f, 1f to 0f)
    if (alpha <= 0f) return
    val rise = keys(at, 0f to 6f, 0.25f to 0f, 0.72f to 0f, 0.88f to -4f, 1f to -4f)
    val size = keys(at, 0f to 0.6f, 0.25f to 1f, 0.72f to 1f, 0.88f to 0.9f, 1f to 0.9f)
    placed(164f, 70f + rise, size) {
        oval(0f, -26f, 17f, 17f, Color.White, alpha = alpha)
        drawOval(OUTLINE, Offset(-17f, -43f), Size(34f, 34f), alpha = alpha, style = Stroke(2.5f))
        oval(-16f, -4f, 4f, 4f, Color.White, alpha = alpha)
        drawOval(OUTLINE, Offset(-20f, -8f), Size(8f, 8f), alpha = alpha, style = Stroke(2f))
        placed(0f, -24f, 1f) {
            line(Shapes.questionMark, RED, 3.4f, alpha)
            oval(0f, 11f, 2.3f, 2.3f, RED, alpha = alpha)
        }
    }
}

/**
 * Twelve laurel leaves, gold and red, that fall once past her, from above the [top] of the room to under the
 * ground; [seconds] since the first began.
 */
private fun DrawScope.leaves(seconds: Float, top: Float) {
    var seed = 7
    fun chance(): Float {
        seed = (seed * 9301 + 49297) % 233280
        return seed / 233280f
    }
    for (i in 0 until 12) {
        val x = 12f + chance() * 176f
        val lasts = 1.6f + chance() * 1.1f
        val begins = chance() * 1.5f
        val turned = chance() * 180f
        val at = (seconds - begins) / lasts
        if (at < 0f || at > 1f) continue
        val alpha = if (at > 0.85f) (1f - at) / 0.15f else 1f
        placed(x, top - 10f + (220f - top) * at, 1f, turned + 320f * at) {
            oval(0f, 0f, 6f, 2.8f, if (i % 3 != 0) GOLD else RED_LEAF, alpha = alpha)
            drawOval(if (i % 3 != 0) GOLD_EDGE else RED, Offset(-6f, -2.8f), Size(12f, 5.6f), alpha = alpha, style = Stroke(1f))
        }
    }
}

/**
 * Three letters z that rise from her, growing and fading, one behind the other. Each is light with a dark line
 * about it, as she is, so that it shows on the light ground of the widget and on the dark one.
 */
private fun DrawScope.sleep(at: Float) {
    for (i in 0 until 3) {
        val own = (at + i / 3f) % 1f
        val alpha = minOf(own / 0.15f, 1f) * (1f - 0.5f * own) * minOf((1f - own) / 0.1f, 1f)
        placed(152f + 34f * own, 54f - 50f * own, 0.7f + 0.6f * own) {
            line(Shapes.z, OUTLINE, 5f, alpha)
            line(Shapes.z, CREAM, 2f, alpha)
        }
    }
}
