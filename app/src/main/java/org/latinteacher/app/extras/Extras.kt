package org.latinteacher.app.extras

import android.app.Activity
import android.content.Context
import android.media.AudioManager
import androidx.annotation.VisibleForTesting
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.latinteacher.app.BuildConfig
import org.latinteacher.app.R
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.Streak
import org.latinteacher.app.progress.StreakRule
import org.latinteacher.app.ui.Moment
import java.time.LocalDate

/**
 * The extras this build has. Each is named in the list `allFeatures` in app/build.gradle.kts and can be
 * left out there (PLAN.md, section 8: every extra is a module). The core asks here what is attached
 * and works the same when nothing is. A core screen says only where a text stands and whether it may
 * be heard yet; which extra answers, and whether any does, is decided here.
 */
object Extras {
    /** Whether this build has the streak freeze. The tests set it to run the app both ways. */
    @VisibleForTesting
    var streakFreeze: Boolean = BuildConfig.STREAK_FREEZE

    /** Whether this build has the sounds for an answer. The tests set it to run the app both ways. */
    @VisibleForTesting
    var sounds: Boolean = BuildConfig.SOUNDS

    /**
     * Whether this build can read the Latin aloud. It does so only where the sound of the course is on the
     * phone as well ([ReadAloud]). The tests set it to run the app both ways.
     */
    @VisibleForTesting
    var readAloud: Boolean = BuildConfig.READ_ALOUD

    /**
     * Whether this build has the companion: Catula, who keeps the learner company in the app, and her widget
     * for the home screen ([CompanionWidget]). The tests set it to run the app both ways. Whether the widget
     * is offered at all is settled when the app is built and cannot be set here.
     */
    @VisibleForTesting
    var companion: Boolean = BuildConfig.COMPANION

    /** The rule the streak is counted by: days in a row, unless the freeze is in the build and switched on. */
    fun streakRule(switchedOn: Boolean): StreakRule = if (streakFreeze && switchedOn) StreakFreeze::state else Streak.plain

    /**
     * What the extras ask of the screen the app is shown on. With the sounds or the reading aloud in the build,
     * the phone's volume keys set the media volume while the app is in front, which is the volume both are
     * played at. Android does this by itself from version 9; before that the keys set the ring volume while
     * nothing is sounding.
     */
    fun onScreen(activity: Activity) {
        if (sounds || readAloud) activity.volumeControlStream = AudioManager.STREAM_MUSIC
    }

    /** What this run of the app keeps for its extras, for the screens to ask: [Running.Shown] provides it. */
    private val here = staticCompositionLocalOf<Running?> { null }

    /**
     * Beside a sentence of the lessons that stands by itself: what the extras put there. With the reading
     * aloud, the button that speaks it, where its sound is on the phone. Otherwise nothing is drawn and no
     * room is kept. [id] is the sentence's number in the course.
     */
    @Composable
    fun BesideSentence(id: Int, modifier: Modifier = Modifier) {
        here.current?.Aloud(ReadAloud.sentence(id), labelled = true, modifier)
    }

    /** The same beside a sentence of a passage in prose; [labelled] where there is room for a word on the button. */
    @Composable
    fun BesidePassageSentence(id: Int, labelled: Boolean = false, modifier: Modifier = Modifier) {
        here.current?.Aloud(ReadAloud.passageSentence(id), labelled, modifier)
    }

    /** The same beside a line of a passage in verse; the lines are counted from 0 as the reader prints them. */
    @Composable
    fun BesidePassageLine(passage: String, line: Int, modifier: Modifier = Modifier) {
        here.current?.Aloud(ReadAloud.passageLine(passage, line), labelled = false, modifier, line = line + 1)
    }

    /**
     * Above a passage in verse: the switch of whatever the extras put beside its lines, which the reader keeps
     * in [on] and which is off at first, so that the poem keeps its shape. Nothing is drawn where the extras
     * have nothing for the lines of this passage.
     */
    @Composable
    fun PassageLinesSwitch(passage: String, on: MutableState<Boolean>) {
        here.current?.LinesSwitch(passage, on)
    }

    /**
     * Beside the app's name at the top of the path: who the extras put there to keep the learner company.
     * Nothing is drawn and no room is kept where nobody is.
     */
    @Composable
    fun OnPath(modifier: Modifier = Modifier) {
        here.current?.Company(CompanionPlace.PATH, modifier)
    }

    /** The same beside the bar of a lesson, where what happens in the lesson ([Running.mark]) can be answered. */
    @Composable
    fun InLesson(modifier: Modifier = Modifier) {
        here.current?.Company(CompanionPlace.LESSON, modifier)
    }

    /** The same above the words that end a lesson, a review, a drill or a reading. */
    @Composable
    fun AtTheEnd(modifier: Modifier = Modifier) {
        here.current?.Company(CompanionPlace.END, modifier)
    }

    /** The same where the placement test says where the learner begins: she is glad, and celebrates nothing. */
    @Composable
    fun WherePlaced(modifier: Modifier = Modifier) {
        here.current?.Company(CompanionPlace.PLACED, modifier)
    }

    /** On the screen of privacy: what the extras of this build show of the learner, and where. Without them, nothing. */
    @Composable
    fun Privacy(part: @Composable (String) -> Unit, paragraph: @Composable (String) -> Unit) {
        here.current?.Privacy(part, paragraph)
    }

    /**
     * On the screen of sources: what the extras have to credit, drawn with the screen's own headings,
     * paragraphs and addresses that open when tapped.
     */
    @Composable
    fun Sources(part: @Composable (String) -> Unit, paragraph: @Composable (String) -> Unit, address: @Composable (String) -> Unit) {
        here.current?.Sources(part, paragraph, address)
    }

    /**
     * What the extras keep while the app runs. The view model makes one, tells it what happens in a lesson
     * and closes it at the end. In a build without extras it holds nothing and does nothing.
     */
    class Running(context: Context) {
        private val app = context.applicationContext
        private var made: Sounds? = null
        private var readsAloud: ReadAloud? = null
        private var keepsCompany: Catula? = null

        /**
         * The sounds, if the build has them. They are made when first wanted, and the build is asked each
         * time: a test switches the extra on and off while the app runs.
         */
        private fun sounds(): Sounds? = if (!Extras.sounds) null else made ?: Sounds(app).also { made = it }

        /** What reads the Latin aloud, if the build has it: made when first wanted, like the sounds. */
        private fun aloud(): ReadAloud? = if (!Extras.readAloud) null else readsAloud ?: ReadAloud(app).also { readsAloud = it }

        /** Who keeps the learner company, if the build has her: made when first wanted, like the sounds. */
        private fun company(): Catula? = if (!Extras.companion) null else keepsCompany ?: Catula(app).also { keepsCompany = it }

        /** At the start of the app: whatever takes time to make ready is begun now. */
        fun start() {
            sounds()
            aloud()
        }

        /**
         * Something has happened in a lesson that an extra may mark: with the sounds, it is heard. The two
         * never sound together: what was being read aloud stops for the verdict, and a text asked for while
         * the sound of a verdict lasts is read when that has ended. With the companion, it is seen as well.
         */
        fun mark(moment: Moment) {
            company()?.mark(moment)
            aloud()?.quiet()
            val lasts = sounds()?.play(moment) ?: 0
            if (lasts > 0) aloud()?.after(lasts)
        }

        /**
         * Around the screens of the app: they can then ask for what the extras put beside a text, and whatever
         * is being read aloud stops when the app leaves the front of the phone. That is also when the widget
         * on the home screen is brought up to date: it is not seen before, and whatever the learner did in
         * the app (a lesson, another goal for the day) is recorded by then.
         */
        @Composable
        fun Shown(screens: @Composable () -> Unit) {
            val owner = LocalLifecycleOwner.current
            DisposableEffect(owner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_STOP) {
                        readsAloud?.quiet()
                        if (Extras.companion) CompanionWidget.refresh(app)
                    }
                }
                owner.lifecycle.addObserver(observer)
                onDispose { owner.lifecycle.removeObserver(observer) }
            }
            androidx.compose.runtime.CompositionLocalProvider(here provides this, content = screens)
        }

        @Composable
        internal fun Company(place: CompanionPlace, modifier: Modifier) {
            company()?.takeIf { it.on }?.let { CompanionFigure(it, place, modifier) }
        }

        @Composable
        internal fun Aloud(name: String, labelled: Boolean, modifier: Modifier, line: Int? = null) {
            aloud()?.let { AloudButton(it, name, labelled, modifier, line) }
        }

        @Composable
        internal fun LinesSwitch(passage: String, on: MutableState<Boolean>) {
            aloud()?.let { AloudLinesSwitch(it, passage, on) }
        }

        @Composable
        internal fun Sources(part: @Composable (String) -> Unit, paragraph: @Composable (String) -> Unit,
                             address: @Composable (String) -> Unit) {
            aloud()?.let { AloudSources(it, part, paragraph, address) }
        }

        /** The widget shows the streak and the day's points on the home screen: the screen of privacy says so. */
        @Composable
        internal fun Privacy(part: @Composable (String) -> Unit, paragraph: @Composable (String) -> Unit) {
            if (Extras.companion) {
                part(stringResource(R.string.privacy_widget))
                paragraph(stringResource(R.string.privacy_widget_text))
            }
        }

        /** The switches of the extras, for the settings on the profile screen. Without extras it draws nothing. */
        @Composable
        fun Settings(progress: ProgressSnapshot, today: LocalDate, setStreakFreeze: (Boolean) -> Unit) {
            if (streakFreeze) StreakFreezeSetting(progress, today, setStreakFreeze)
            sounds()?.let { SoundsSetting(it.on, it::switch) }
            aloud()?.let { AloudNote(it) }
            company()?.let { CompanionSetting(it.on, it::switch) }
        }

        fun close() {
            made?.close()
            made = null
            readsAloud?.close()
            readsAloud = null
            keepsCompany = null
        }
    }
}
