package org.latinteacher.app.ui

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.latinteacher.app.content.ContentStore
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.Grade
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.ReviewBuilder
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.model.Content
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.ProgressStore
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
    /** [label]: the unit, table or passage that was finished; empty for a review. */
    data class LessonDone(val activity: Activity, val label: String, val xp: Int, val mistakes: Int) : Screen
    data object Profile : Screen
    data class Reader(val passage: String) : Screen
    /** One grammar card, opened from the reference. */
    data class RefCard(val unit: Int, val card: Int) : Screen

    val isTab: Boolean get() = this == Path || this == Practice || this == Library || this == Reference
}

enum class Activity { LESSON, REVIEW, DRILL, READING }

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
) {
    val queue = mutableStateListOf<Exercise>().apply { addAll(exercises) }
    val total = exercises.size
    var position by mutableIntStateOf(0)
    var completed by mutableIntStateOf(0)
    var mistakes by mutableIntStateOf(0)

    val current: Exercise? get() = queue.getOrNull(position)
    val fraction: Float get() = if (total == 0) 1f else completed.toFloat() / total
    val finished: Boolean get() = position >= queue.size
}

class AppViewModel(app: Application) : AndroidViewModel(app) {
    private val store = ProgressStore(app)
    private val scheduler = Scheduler()

    /** Today's date. The tests move it forward to see what comes up for review. */
    var clock by mutableStateOf<() -> LocalDate>({ LocalDate.now() })

    var content by mutableStateOf<Content?>(null)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var progress by mutableStateOf(ProgressSnapshot())
        private set
    var session by mutableStateOf<LessonSession?>(null)
        private set
    val stack = mutableStateListOf<Screen>(Screen.Path)

    val screen: Screen get() = stack.last()

    init {
        viewModelScope.launch {
            try {
                val (loaded, snapshot) = withContext(Dispatchers.IO) { ContentStore.load(getApplication()) to readProgress() }
                progress = snapshot
                content = loaded
            } catch (e: Exception) {
                loadError = e.message ?: e.toString()
            }
        }
    }

    private fun readProgress() = ProgressSnapshot(
        lessonsDone = store.lessonsDone(),
        cardsRead = store.cardsRead(),
        days = store.days(),
        dailyGoal = store.setting("daily_goal", "20").toIntOrNull() ?: 20,
        unlockAll = store.setting("unlock_all", "0") == "1",
        items = store.items(),
        passagesRead = store.passagesRead(),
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
        var items = progress.items.values.filter { it.due <= today }.sortedBy { scheduler.strength(it, today) }
        if (items.isEmpty() && anyway) items = progress.items.values.sortedBy { scheduler.strength(it, today) }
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

    /** Moves to the next exercise, or ends the lesson. */
    fun next() {
        val s = session ?: return
        s.position++
        if (s.finished) {
            val today = clock()
            val xp = when (s.activity) {
                Activity.REVIEW -> Streak.reviewXp(s.mistakes)
                Activity.DRILL -> Streak.drillXp(s.mistakes)
                else -> Streak.lessonXp(s.firstTime, s.mistakes)
            }
            if (s.activity == Activity.LESSON) store.finishLesson(s.unit, s.lesson, xp, today) else store.addXp(xp, today)
            progress = readProgress()
            session = null
            stack.removeAt(stack.size - 1)
            open(Screen.LessonDone(s.activity, s.label, xp, s.mistakes))
        }
    }

    /** The learner has read a passage to the end. */
    fun finishPassage(id: String) {
        val passage = content?.passages?.firstOrNull { it.id == id } ?: return
        val xp = Streak.readingXp(firstTime = progress.timesRead(passage) == 0)
        store.finishPassage(id, xp, clock())
        progress = readProgress()
        stack.removeAt(stack.size - 1)
        open(Screen.LessonDone(Activity.READING, passage.title, xp, 0))
    }

    fun setDailyGoal(goal: Int) {
        store.setSetting("daily_goal", goal.toString())
        progress = readProgress()
    }

    fun setUnlockAll(on: Boolean) {
        store.setSetting("unlock_all", if (on) "1" else "0")
        progress = readProgress()
    }

    override fun onCleared() {
        store.close()
    }
}
