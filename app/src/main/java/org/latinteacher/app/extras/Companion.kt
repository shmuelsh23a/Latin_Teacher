package org.latinteacher.app.extras

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay
import org.latinteacher.app.R
import org.latinteacher.app.ui.Moment

/**
 * Catula, the wolf cub who keeps the learner company (docs/PLAN.md, decision 30): what is kept of her while
 * the app runs. She waits beside the app's name on the path, sits beside the bar of a lesson and answers what
 * happens in it, and is glad at its end. She is a picture and no more: she says nothing, nothing can be done
 * with her, and a screen reader passes her by, since the screen already says in words what she shows.
 *
 * The learner's switch is kept in a small file of its own and not in the record of progress, like the switch
 * of the sounds: the record is the same with this extra and without it.
 */
internal class Catula(context: Context) {
    private val kept = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    /** The learner's switch: on, until it is switched off. */
    var on by mutableStateOf(kept.getBoolean(ON, true))
        private set

    fun switch(on: Boolean) {
        this.on = on
        kept.edit().putBoolean(ON, on).apply()
    }

    /** What last happened in a lesson, and the how-manieth thing it was since the app began. */
    data class Happened(val moment: Moment, val count: Int)

    var happened by mutableStateOf<Happened?>(null)
        private set

    fun mark(moment: Moment) {
        happened = Happened(moment, (happened?.count ?: 0) + 1)
    }

    companion object {
        /** The file the switch is kept in, and its name there. */
        const val FILE = "companion"
        const val ON = "on"
    }
}

/**
 * Where she is drawn, and how large: she is as high as the place is [wide]. At a lesson's end the place is
 * [high]er than she is, which is the room she jumps into and the leaves fall through.
 */
internal enum class CompanionPlace(val tag: String, val wide: Dp, val high: Dp = wide) {
    PATH("companion-path", 56.dp),
    LESSON("companion-lesson", 48.dp),
    END("companion-end", 120.dp, 152.dp),
    /** Where the placement test says where the learner begins: she stands and is glad, whatever it says. */
    PLACED("companion-placed", 120.dp),
}

/**
 * What she is doing, for the tests to ask: "waiting", "right", "wrong", "cheering" or "glad". A screen reader
 * is told nothing of it.
 */
internal val CompanionMood = SemanticsPropertyKey<String>("CompanionMood")

/** How long her answer to a right and to a wrong answer lasts, in thousandths of a second. */
private const val RIGHT_LASTS = 900
private const val WRONG_LASTS = 2000

/**
 * Whether the phone shows movement. Where it is set to show no animations (Settings, Accessibility, "Remove
 * animations") she stands still: her face still changes with what happens, and nothing hops or falls.
 */
internal fun moving(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f

/**
 * Whether she may move, asked when she comes on screen and again each time the app comes back to the front:
 * the setting is changed outside the app.
 */
@Composable
private fun movement(): Boolean {
    val context = LocalContext.current
    var moves by remember { mutableStateOf(moving(context)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_START) moves = moving(context) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    return moves
}

/** What makes a pose alive: she breathes, blinks and wags her tail for as long as she is on screen. */
@Composable
private fun alive(moves: Boolean): (Pose) -> Pose {
    if (!moves) return { it }
    val always = rememberInfiniteTransition(label = "companion")
    fun every(millis: Int) = infiniteRepeatable<Float>(tween(millis, easing = LinearEasing), RepeatMode.Restart)
    val breath = always.animateFloat(0f, 1f, every(3000), label = "breath")
    val blink = always.animateFloat(0f, 1f, every(4200), label = "blink")
    val wag = always.animateFloat(0f, 1f, every(1600), label = "wag")
    // read where she is drawn, so that a breath draws her again and builds nothing again
    return { it.alive(breath.value, blink.value, wag.value) }
}

@Composable
internal fun CompanionFigure(catula: Catula, place: CompanionPlace, modifier: Modifier = Modifier) {
    val moves = movement()
    val alive = alive(moves)
    val pose: () -> Pose
    val mood: String
    when (place) {
        CompanionPlace.PATH -> {
            pose = { Poses.waiting }
            mood = "waiting"
        }
        CompanionPlace.LESSON -> {
            // what happened before this lesson was opened is not answered again
            val seen = remember { catula.happened?.count ?: 0 }
            var answering by remember { mutableStateOf<Moment?>(null) }
            val far = remember { Animatable(0f) }
            val happened = catula.happened
            LaunchedEffect(happened?.count) {
                val lasts = when (happened?.takeIf { it.count > seen }?.moment) {
                    Moment.RIGHT, Moment.STAGE_PASSED -> RIGHT_LASTS
                    Moment.WRONG -> WRONG_LASTS
                    // the end of a lesson is answered on the screen that ends it
                    Moment.LESSON_DONE, Moment.UNIT_DONE, Moment.GOAL_REACHED, null -> 0
                }
                if (happened != null && lasts > 0) {
                    far.snapTo(0f)
                    answering = happened.moment
                    if (moves) far.animateTo(1f, tween(lasts, easing = LinearEasing)) else delay(lasts.toLong())
                }
                // also where the next thing happened before she had done: she never stays in the middle of an answer
                answering = null
            }
            pose = {
                when (answering) {
                    null -> Poses.waiting
                    Moment.WRONG -> if (moves) Poses.wrong(far.value) else Poses.wrongStill
                    else -> if (moves) Poses.right(far.value) else Poses.rightStill
                }
            }
            mood = when (answering) {
                null -> "waiting"
                Moment.WRONG -> "wrong"
                else -> "right"
            }
        }
        CompanionPlace.END -> {
            val seconds = remember { Animatable(0f) }
            // begun anew where movement is switched on while she stands here: she is never left in the middle
            LaunchedEffect(moves) {
                if (moves) {
                    seconds.snapTo(0f)
                    seconds.animateTo(Poses.DONE_LASTS, tween((Poses.DONE_LASTS * 1000).toInt(), easing = LinearEasing))
                }
            }
            // read here, it changes once, when the last leaf has fallen: the screen is not built anew at each step
            val cheering by remember(moves) { derivedStateOf { moves && seconds.value < Poses.DONE_LASTS } }
            pose = { if (cheering) Poses.done(seconds.value) else Poses.glad }
            mood = if (cheering) "cheering" else "glad"
        }
        CompanionPlace.PLACED -> {
            // no jumps and no leaves: the test may have put the learner at the very beginning
            pose = { Poses.glad }
            mood = "glad"
        }
    }
    // She is a layer of her own: a breath draws her again and nothing about her. The leaves fall from above
    // the place to under it, and are not to be seen outside it.
    val room = modifier.size(place.wide, place.high).graphicsLayer()
        .let { if (place == CompanionPlace.END) it.clipToBounds() else it }
    Canvas(
        room.clearAndSetSemantics {
            testTag = place.tag
            this[CompanionMood] = mood
        }
    ) {
        catula(alive(pose()))
    }
}

/** The learner's switch for her, in Profile. */
@Composable
internal fun CompanionSetting(on: Boolean, onChange: (Boolean) -> Unit) {
    // the whole row is the switch: its label is read with it, and all of it can be tapped
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 12.dp)
            .toggleable(on, role = Role.Switch, onValueChange = onChange)
            .testTag("companion")) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.companion), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.companion_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = on, onCheckedChange = null)
    }
}
