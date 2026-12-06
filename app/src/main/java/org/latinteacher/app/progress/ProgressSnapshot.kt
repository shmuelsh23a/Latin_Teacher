package org.latinteacher.app.progress

import org.latinteacher.app.model.CourseUnit
import org.latinteacher.app.model.Passage
import org.latinteacher.app.srs.ReviewItem
import java.time.LocalDate

/** The learner's progress at one moment, as the screens need it. */
data class ProgressSnapshot(
    val lessonsDone: Map<Pair<Int, Int>, Int> = emptyMap(),
    val cardsRead: Set<Int> = emptySet(),
    val days: Map<LocalDate, Int> = emptyMap(),
    val dailyGoal: Int = 20,
    val unlockAll: Boolean = false,
    val items: Map<String, ReviewItem> = emptyMap(),
    val passagesRead: Map<String, Int> = emptyMap(),
    /** How many units, counted from the first, a placement test has opened: the learner knew them already. */
    val placed: Int = 0,
    /** Whether the review brings back constructions and scansion as well as words and forms. */
    val reviewConstructions: Boolean = true,
    /** How the streak is counted: days in a row, unless an extra has attached another rule. */
    val streakRule: StreakRule = Streak.plain,
    /** The learner's switch for the streak freeze, where the build has it. */
    val streakFreeze: Boolean = true,
) {
    /** What the review keeps: everything remembered, or only the words and forms. */
    val reviewItems: Collection<ReviewItem>
        get() = if (reviewConstructions) items.values else items.values.filter { !it.isConstruction }

    val totalXp: Int get() = days.values.sum()
    val lessonsCompleted: Int get() = lessonsDone.values.sum()

    fun xpOn(day: LocalDate): Int = days[day] ?: 0
    fun streakState(today: LocalDate): StreakState = streakRule(days.filterValues { it > 0 }.keys, today)
    fun streak(today: LocalDate): Int = streakState(today).length

    fun times(unit: Int, lesson: Int): Int = lessonsDone[unit to lesson] ?: 0
    fun lessonsDoneIn(unit: CourseUnit): Int = (0 until unit.lessons).count { times(unit.n, it) > 0 }
    fun complete(unit: CourseUnit): Boolean = lessonsDoneIn(unit) == unit.lessons

    /** Whether a placement test showed that the learner knows what this unit teaches. */
    fun placedOut(unit: CourseUnit): Boolean = unit.n < placed

    /** A unit opens when the one before it is finished, or when a placement test reached it. */
    fun unlocked(unit: CourseUnit, units: List<CourseUnit>): Boolean =
        unlockAll || unit.n == 0 || unit.n <= placed || units.getOrNull(unit.n - 1)?.let(::complete) == true

    /**
     * The furthest unit whose grammar the learner has met: in a lesson, or before the course began,
     * as a placement test showed. -1 before the first lesson.
     */
    val reached: Int get() = maxOf(lessonsDone.keys.maxOfOrNull { it.first } ?: -1, placed - 1)

    /** A passage opens when the unit it follows is finished. */
    fun unlocked(passage: Passage, units: List<CourseUnit>): Boolean =
        unlockAll || passage.unit < placed || units.getOrNull(passage.unit)?.let(::complete) == true

    fun timesRead(passage: Passage): Int = passagesRead[passage.id] ?: 0

    /** What the review would ask today. */
    fun due(today: LocalDate): List<ReviewItem> = reviewItems.filter { it.due <= today.toEpochDay() }

    /** The first day on which something comes up for review, or null when nothing is waiting. */
    fun nextDue(): LocalDate? = reviewItems.minOfOrNull { it.due }?.let(LocalDate::ofEpochDay)

    /** The first lesson of the unit not yet done, or null when all are. */
    fun nextLesson(unit: CourseUnit): Int? = (0 until unit.lessons).firstOrNull { times(unit.n, it) == 0 }
}
