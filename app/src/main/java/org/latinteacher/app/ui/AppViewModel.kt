package org.latinteacher.app.ui

import android.app.Application
import android.os.Bundle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.latinteacher.app.content.ContentStore
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.Grade
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.ReviewBuilder
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.model.Content
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.ProgressStore
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.progress.Streak
import org.latinteacher.app.srs.Scheduler
import java.time.LocalDate

sealed interface Screen {
    /** The four tabs. */
    data object Path : Screen
    data object Practice : Screen
    data object Library : Screen
    data object Reference : Screen

    data class UnitDetail(val unit: Int) : Screen
    data class Cards(val unit: Int) : Screen
    data object Lesson : Screen
    /**
     * [label]: the unit, table or passage that was finished; empty for a review. [unitDone]: this lesson was the
     * last of its unit still to be done, so the unit is finished.
     */
    data class LessonDone(val activity: Activity, val label: String, val xp: Int, val mistakes: Int,
                          val unitDone: Boolean = false) : Screen
    data object Profile : Screen
    /** Where the texts and analyses come from, and under which licences. */
    data object Sources : Screen
    data object Privacy : Screen
    data class Reader(val passage: String) : Screen
    /** One grammar card, opened from the reference. */
    data class RefCard(val unit: Int, val card: Int) : Screen

    /** What the placement test is, before it starts. */
    data object Placement : Screen
    /** [stages]: how many stages are now open through the test; [start]: the unit to begin at, null when all are open. */
    data class PlacementDone(val stages: Int, val start: Int?, val right: Int, val asked: Int) : Screen

    val isTab: Boolean get() = this == Path || this == Practice || this == Library || this == Reference
}

enum class Activity { LESSON, REVIEW, DRILL, READING, PLACEMENT }

/**
 * What has just happened in a lesson. The core says it to the extras ([Extras.Running.mark]) so that one of
 * them may mark it, with a sound for one, and does nothing else with it.
 *
 * The end of a lesson, a review, a drill or a reading is one moment and never two: [UNIT_DONE] when the lesson
 * was the last of its unit still to be done, else [GOAL_REACHED] when its points brought the day to its goal,
 * else [LESSON_DONE]. [STAGE_PASSED] is said in the placement test, each time enough of a stage is right.
 */
enum class Moment { RIGHT, WRONG, LESSON_DONE, UNIT_DONE, GOAL_REACHED, STAGE_PASSED }

/**
 * A lesson, review or drill in progress. A missed exercise goes to the back of the queue
 * and returns until it is right.
 */
class LessonSession(
    val activity: Activity,
    val unit: Int,
    val lesson: Int,
    exercises: List<Exercise>,
    val firstTime: Boolean,
    val label: String,
    /** The passage whose questions these are. */
    val passage: String? = null,
    /** A placement test: the stage its questions are on. A stage's questions are added when the one before is passed. */
    stage: Int = 0,
    /** How many answers fill the bar. */
    val total: Int = exercises.size,
    /** A placement test: the stage it began with. */
    val firstStage: Int = stage,
) {
    val queue = mutableStateListOf<Exercise>().apply { addAll(exercises) }
    var stage by mutableIntStateOf(stage)
    /** A placement test: right and wrong answers on the stage in hand, and on the whole test. */
    var stageRight = 0
    var stageWrong = 0
    var right = 0
    var asked = 0
    var position by mutableIntStateOf(0)
    var completed by mutableIntStateOf(0)
    var mistakes by mutableIntStateOf(0)

    val current: Exercise? get() = queue.getOrNull(position)

    private var held: Pair<Int, AnswerState>? = null

    /**
     * What the learner has entered for the exercise in hand, and how it was judged. It is kept here and
     * not in the screen: Android builds the screen again when the phone is turned, and an answer half
     * given must not go with it.
     */
    val answer: AnswerState?
        get() {
            val ex = current ?: return null
            held?.let { (at, state) -> if (at == position) return state }
            return AnswerState(ex).also { held = position to it }
        }

    /** What has been entered for the exercise in hand, if anything has: it goes into the note Android keeps ([KeptLesson]). */
    val entered: AnswerState? get() = held?.takeIf { it.first == position }?.second

    /** Puts back what was entered for the exercise in hand, when a lesson is taken up again. */
    fun enter(state: AnswerState) {
        held = position to state
    }
    val fraction: Float get() = if (total == 0) 1f else completed.toFloat() / total
    val finished: Boolean get() = position >= queue.size
}

/**
 * [saved] is what Android keeps for the app while it is in the background, and hands back if it has ended
 * the app in the meantime and the learner returns to it. The lesson in hand is put there ([KeptLesson]).
 */
class AppViewModel(app: Application, private val saved: SavedStateHandle) : AndroidViewModel(app) {
    private val store = ProgressStore(app)
    private val scheduler = Scheduler()

    /**
     * A lesson that was kept and handed back, until the course is loaded and it can be read: by Android, or,
     * when Android kept nothing, by the file on the phone.
     */
    private var kept: String? = (saved.get<Any>(KEPT) as? Bundle)?.getString(KEPT)

    /** The same note on the phone itself, which outlasts the app being closed, a restart and an update. */
    private val lessonFile = LessonFile(app)

    /**
     * Whether the file has been looked at in this run of the app. Until then it is left as it lies: an app that
     * is left again before the course is loaded has no lesson in hand yet, and must not take away the one that
     * waits there. Once looked at, the file is taken away, and written again when the app next leaves the
     * screen: a note is tried once, so that one that is read and then cannot be shown does not end the app at
     * every start. (What Android keeps is dropped by Android itself after such an end.)
     */
    private var fileRead = false

    /**
     * Whether the app left the screen before the file was looked at. Android was then handed nothing, and will
     * not ask again while the app stays in the background: the lesson taken up from the file is nowhere but in
     * this run of the app, so the file is left where it lies. (A note that cannot be shown then ends the app
     * twice, not once: the next start has the app in front, and takes the file away.)
     */
    private var askedEarly = false

    /**
     * This run of the app. The screens in hand live here and are gone when Android starts the app afresh, all
     * but a lesson and the screens under it ([KeptLesson]); what a screen saves for itself is marked with this
     * number, so that it goes with them ([rememberOnScreen]).
     */
    val life = System.nanoTime()

    /** Today's date. The tests move it forward to see what comes up for review. */
    var clock by mutableStateOf<() -> LocalDate>({ LocalDate.now() })

    var content by mutableStateOf<Content?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf(ProgressSnapshot())
        private set
    private val sessionInHand = mutableStateOf<LessonSession?>(null)

    /** The lesson in hand. When it ends, finished or left, the note of it on the phone goes with it. */
    var session: LessonSession?
        get() = sessionInHand.value
        private set(value) {
            val ended = value == null && sessionInHand.value != null
            sessionInHand.value = value
            if (ended && fileRead) lessonFile.write(null)
        }
    val stack = mutableStateListOf<Screen>(Screen.Path)

    val screen: Screen get() = stack.last()

    /** What the extras of this build keep while the app runs: in a build without them, nothing. */
    val extras = Extras.Running(app)

    init {
        extras.start()
        // Android asks for this each time the app leaves the screen: the note goes to Android and to the file
        saved.setSavedStateProvider(KEPT) {
            val note = lessonToKeep()
            if (fileRead) lessonFile.write(note) else askedEarly = true
            Bundle().apply { note?.let { putString(KEPT, it) } }
        }
        viewModelScope.launch {
            try {
                val (loaded, snapshot) = withContext(Dispatchers.IO) { ContentStore.load(getApplication()) to readProgress() }
                val onPhone = withContext(Dispatchers.IO) { lessonFile.read() }
                progress = snapshot
                // the two are written together; when Android handed its own back, that is the one taken
                if (kept == null) kept = onPhone
                // read or not, the note on the phone is tried this once, and is gone before the lesson is shown
                // (nothing is shown until the course is set, below), unless the app was asked what to keep
                // before this: the note may then be all that holds the lesson
                fileRead = true
                if (onPhone != null && !askedEarly) lessonFile.write(null)
                takeUpLesson(loaded)
                if (onPhone != null && askedEarly && session == null) lessonFile.write(null)
                content = loaded
            } catch (e: Exception) {
                loadError = e.message ?: e.toString()
            }
        }
    }

    /** The lesson in hand as a note to keep; null when there is none. */
    private fun lessonToKeep(): String? {
        kept?.let { return it }     // handed back and not yet read: it is passed on as it came
        val s = session ?: return null
        val course = content ?: return null
        if (screen != Screen.Lesson || s.finished) return null
        // a note too long to keep is not kept: the lesson is then lost, as every lesson was before
        return KeptLesson.write(stack, s, course.stamp).takeIf { it.length <= KeptLesson.LONGEST }
    }

    /** After the app was ended, by Android or by the learner, and started afresh: the lesson that was in hand, where it stood. */
    private fun takeUpLesson(content: Content) {
        val note = kept ?: return
        kept = null
        val lesson = KeptLesson.read(note, content) ?: return
        session = lesson.session
        stack.clear()
        stack.addAll(lesson.stack)
    }

    private fun readProgress() = ProgressSnapshot(
        lessonsDone = store.lessonsDone(),
        cardsRead = store.cardsRead(),
        days = store.days(),
        dailyGoal = store.setting("daily_goal", "20").toIntOrNull() ?: 20,
        unlockAll = store.setting("unlock_all", "0") == "1",
        items = store.items(),
        passagesRead = store.passagesRead(),
        placed = store.setting("placed", "0").toIntOrNull() ?: 0,
        reviewConstructions = store.setting("review_constructions", "1") == "1",
        streakRule = Extras.streakRule(store.setting("streak_freeze", "1") == "1"),
        streakFreeze = store.setting("streak_freeze", "1") == "1",
    )

    fun open(screen: Screen) {
        stack.add(screen)
    }

    /** Shows one of the four tabs. */
    fun tab(root: Screen) {
        session = null
        stack.clear()
        stack.add(root)
    }

    /** Goes back one screen. Returns false at the path, where back should leave the app. */
    fun back(): Boolean {
        if (stack.size <= 1) {
            if (screen == Screen.Path) return false
            tab(Screen.Path)
            return true
        }
        if (screen == Screen.Lesson) session = null
        stack.removeAt(stack.size - 1)
        return true
    }

    fun cardsFinished(unit: Int) {
        store.markCardsRead(unit)
        progress = readProgress()
        back()
    }

    fun startLesson(unit: Int, lesson: Int) {
        val c = content ?: return
        val exercises = LessonBuilder(c).build(unit, lesson)
        if (exercises.isEmpty()) return
        session = LessonSession(Activity.LESSON, unit, lesson, exercises,
            firstTime = progress.times(unit, lesson) == 0, label = c.units[unit].title)
        open(Screen.Lesson)
    }

    /**
     * Starts a review of what is due today. With [anyway], when nothing is due,
     * it takes what the learner is closest to forgetting.
     */
    fun startReview(anyway: Boolean = false) {
        val c = content ?: return
        val today = clock().toEpochDay()
        var items = progress.reviewItems.filter { it.due <= today }.sortedBy { scheduler.strength(it, today) }
        if (items.isEmpty() && anyway) items = progress.reviewItems.sortedBy { scheduler.strength(it, today) }
        val unit = maxOf(progress.reached, 0)
        val exercises = ReviewBuilder(c).build(items, unit, store.sentencesSeen())
        if (exercises.isEmpty()) return
        session = LessonSession(Activity.REVIEW, unit, 0, exercises, firstTime = true, label = "")
        open(Screen.Lesson)
    }

    /** Starts a drill on one table. */
    fun startDrill(table: String) {
        val c = content ?: return
        val paradigm = c.paradigms[table] ?: return
        val exercises = LessonBuilder(c).drill(paradigm, progress.reached)
        if (exercises.isEmpty()) return
        session = LessonSession(Activity.DRILL, paradigm.unit, 0, exercises, firstTime = false, label = paradigm.title)
        open(Screen.Lesson)
    }

    /**
     * Records the answer to the current exercise, and what it shows about
     * the words and forms in it.
     */
    fun answered(correct: Boolean, grades: List<Grade> = emptyList()) {
        val s = session ?: return
        val ex = s.current ?: return
        // A verdict the screen now shows is said to the extras. Two answers bring none with them: the board of
        // pairs has given its verdicts pair by pair ([paired]), and a translation that the learner compared
        // and judged was not judged by the app.
        if (s.entered?.result != null) extras.mark(if (correct) Moment.RIGHT else Moment.WRONG)
        if (s.activity == Activity.PLACEMENT) {
            // a test of what is known already: nothing is remembered for review, and nothing comes back
            s.asked++
            if (correct) { s.stageRight++; s.right++ } else { s.stageWrong++; s.mistakes++ }
            s.completed++
            return
        }
        if (grades.isNotEmpty()) {
            val today = clock().toEpochDay()
            val changed = grades.map { g -> scheduler.answer(progress.items[g.key], g.key, g.right, today) }
            store.saveItems(changed)
            progress = progress.copy(items = progress.items + changed.associateBy { it.key })
        }
        val sentence = when (ex) {
            is ParseExercise -> ex.sentence.id
            is GapExercise -> ex.sentence.id
            is TilesExercise -> ex.sentence.id
            is org.latinteacher.app.exercise.FindExercise -> ex.sentence.id
            is org.latinteacher.app.exercise.BuildExercise -> ex.sentence.id
            is org.latinteacher.app.exercise.TranslateExercise -> ex.sentence.id
            is org.latinteacher.app.exercise.ScanExercise -> ex.sentence.id
            is org.latinteacher.app.exercise.SyllableExercise -> ex.sentence.id
            else -> null
        }
        if (sentence != null) store.recordSentence(sentence, correct)
        if (correct) {
            s.completed++
        } else {
            s.mistakes++
            s.queue.add(ex)
        }
    }

    /**
     * The board of pairs judges each pair as it is made, before the board as a whole is answered: each of
     * those verdicts is said to the extras here.
     */
    fun paired(right: Boolean) {
        if (session?.current is PairsExercise) extras.mark(if (right) Moment.RIGHT else Moment.WRONG)
    }

    /**
     * Shows the screen that ends a lesson, a review, a drill or a reading, and says to the extras that it has
     * ended, and what its end brought ([Moment]). [before] is the progress as it stood before this end was
     * recorded, and [progress] holds it already.
     */
    private fun finished(done: Screen.LessonDone, before: ProgressSnapshot, today: LocalDate) {
        open(done)
        val goal = progress.dailyGoal
        extras.mark(when {
            done.unitDone -> Moment.UNIT_DONE
            before.xpOn(today) < goal && progress.xpOn(today) >= goal -> Moment.GOAL_REACHED
            else -> Moment.LESSON_DONE
        })
    }

    /** Moves to the next exercise, or ends the lesson. */
    fun next() {
        val s = session ?: return
        s.position++
        if (s.activity == Activity.PLACEMENT) {
            placementNext(s)
            return
        }
        if (s.finished) {
            // The note on the phone goes before the lesson is recorded. An app ended between the two has then
            // lost the end of a lesson; the other way round, the lesson would come back and be recorded twice.
            if (fileRead) lessonFile.write(null)
            val today = clock()
            val xp = when (s.activity) {
                Activity.REVIEW -> Streak.reviewXp(s.mistakes)
                Activity.DRILL -> Streak.drillXp(s.mistakes)
                Activity.READING -> Streak.readingXp(s.firstTime)
                else -> Streak.lessonXp(s.firstTime, s.mistakes)
            }
            when {
                s.activity == Activity.LESSON -> store.finishLesson(s.unit, s.lesson, xp, today)
                s.passage != null -> store.finishPassage(s.passage, xp, today)
                else -> store.addXp(xp, today)
            }
            val before = progress
            progress = readProgress()
            session = null
            stack.removeAt(stack.size - 1)
            // the unit is finished by this lesson, and was not before
            val unitDone = s.activity == Activity.LESSON &&
                content?.units?.getOrNull(s.unit)?.let { !before.complete(it) && progress.complete(it) } == true
            finished(Screen.LessonDone(s.activity, s.label, xp, s.mistakes, unitDone), before, today)
        }
    }

    /**
     * The placement test, from the first stage it has not yet opened. Each stage has
     * [LessonBuilder.PLACEMENT_QUESTIONS] questions; the next stage follows when enough are right.
     */
    fun startPlacement() {
        val c = content ?: return
        val stage = c.units.getOrNull(progress.placed)?.stage ?: return      // every unit is open already
        val exercises = LessonBuilder(c).placement(stage)
        if (exercises.isEmpty()) return
        val stages = c.units.maxOf { it.stage } - stage + 1
        session = LessonSession(Activity.PLACEMENT, c.units.first { it.stage == stage }.n, 0, exercises, firstTime = true,
            label = "", stage = stage, total = stages * LessonBuilder.PLACEMENT_QUESTIONS)
        if (screen == Screen.Placement) stack.removeAt(stack.size - 1)
        open(Screen.Lesson)
    }

    /** After an answer in the placement test: the same stage, the next one, or the end. */
    private fun placementNext(s: LessonSession) {
        val c = content ?: return
        val passed = s.stageRight >= LessonBuilder.PLACEMENT_PASS
        val failed = s.stageWrong > LessonBuilder.PLACEMENT_QUESTIONS - LessonBuilder.PLACEMENT_PASS
        if (!passed && !failed && !s.finished) return
        if (passed) {
            // said for every stage passed, the last one too, where the test ends with it
            extras.mark(Moment.STAGE_PASSED)
            val more = LessonBuilder(c).placement(s.stage + 1)
            if (more.isNotEmpty()) {
                // what is left of this stage's questions is not needed
                while (s.queue.size > s.position) s.queue.removeAt(s.queue.size - 1)
                s.queue.addAll(more)
                s.stage++
                s.stageRight = 0
                s.stageWrong = 0
                s.completed = (s.stage - s.firstStage) * LessonBuilder.PLACEMENT_QUESTIONS
                return
            }
        }
        val stages = if (passed) s.stage else s.stage - 1
        val placed = maxOf(progress.placed, c.units.count { it.stage <= stages })
        store.setSetting("placed", placed.toString())
        progress = readProgress()
        session = null
        stack.removeAt(stack.size - 1)
        open(Screen.PlacementDone(stages, c.units.getOrNull(placed)?.n, s.right, s.asked))
    }

    /** The learner has read a passage to the end: its questions follow, and then it counts as read. */
    fun finishPassage(id: String) {
        val c = content ?: return
        val passage = c.passages.firstOrNull { it.id == id } ?: return
        val questions = LessonBuilder(c).passageQuestions(passage)
        if (questions.isNotEmpty()) {
            session = LessonSession(Activity.READING, passage.unit, 0, questions,
                firstTime = progress.timesRead(passage) == 0, label = passage.title, passage = passage.id)
            stack.removeAt(stack.size - 1)
            open(Screen.Lesson)
            return
        }
        val xp = Streak.readingXp(firstTime = progress.timesRead(passage) == 0)
        val today = clock()
        val before = progress
        store.finishPassage(id, xp, today)
        progress = readProgress()
        stack.removeAt(stack.size - 1)
        finished(Screen.LessonDone(Activity.READING, passage.title, xp, 0), before, today)
    }

    fun setDailyGoal(goal: Int) {
        store.setSetting("daily_goal", goal.toString())
        progress = readProgress()
    }

    fun setUnlockAll(on: Boolean) {
        store.setSetting("unlock_all", if (on) "1" else "0")
        progress = readProgress()
    }

    /**
     * Whether the review asks about constructions and scansion. Switched off, they are still remembered
     * from the lessons and are only left out of the review, so nothing is lost by switching it on again.
     */
    fun setReviewConstructions(on: Boolean) {
        store.setSetting("review_constructions", if (on) "1" else "0")
        progress = readProgress()
    }

    /**
     * Whether a freeze may pass over a missed day. Nothing is stored for the freezes themselves: they are
     * counted from the days of practice, so the streak is whole again whichever way the switch stands.
     */
    fun setStreakFreeze(on: Boolean) {
        store.setSetting("streak_freeze", if (on) "1" else "0")
        progress = readProgress()
    }

    override fun onCleared() {
        extras.close()
        store.close()
    }

    private companion object {
        /** The name under which Android keeps the lesson in hand. */
        const val KEPT = "lesson"
    }
}
