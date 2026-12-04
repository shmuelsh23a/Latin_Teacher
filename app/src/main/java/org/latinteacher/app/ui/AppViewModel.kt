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
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.model.Content
import org.latinteacher.app.progress.ProgressSnapshot
import org.latinteacher.app.progress.ProgressStore
import org.latinteacher.app.progress.Streak
import java.time.LocalDate

sealed interface Screen {
    data object Path : Screen
    data class UnitDetail(val unit: Int) : Screen
    data class Cards(val unit: Int) : Screen
    data object Lesson : Screen
    data class LessonDone(val unit: Int, val xp: Int, val mistakes: Int, val exercises: Int) : Screen
    data object Profile : Screen
}

/** A lesson in progress. A missed exercise goes to the back of the queue and returns until it is right. */
class LessonSession(val unit: Int, val lesson: Int, exercises: List<Exercise>, val firstTime: Boolean) {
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
    )

    fun open(screen: Screen) {
        stack.add(screen)
    }

    /** Goes back one screen. Returns false at the first screen, where back should leave the app. */
    fun back(): Boolean {
        if (stack.size <= 1) return false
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
        session = LessonSession(unit, lesson, exercises, firstTime = progress.times(unit, lesson) == 0)
        open(Screen.Lesson)
    }

    /** Records the answer to the current exercise. */
    fun answered(correct: Boolean) {
        val s = session ?: return
        val ex = s.current ?: return
        val sentence = when (ex) {
            is ParseExercise -> ex.sentence.id
            is GapExercise -> ex.sentence.id
            is TilesExercise -> ex.sentence.id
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
            val xp = Streak.lessonXp(s.firstTime, s.mistakes)
            store.finishLesson(s.unit, s.lesson, xp, LocalDate.now())
            progress = readProgress()
            session = null
            stack.removeAt(stack.size - 1)
            open(Screen.LessonDone(s.unit, xp, s.mistakes, s.total))
        }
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
