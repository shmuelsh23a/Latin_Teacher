package org.latinteacher.app.srs

/**
 * One thing the learner is asked to remember, and when to ask again.
 * [key] is "w:" and a dictionary form's lemma, "f:" and a form such as d1.acc.pl, "u:" and what a case
 * or a subjunctive is doing, such as abl.agent, or "s:" and a thing done with verse, such as scan.hex.
 * Days are counted from 1970-01-01 (LocalDate.toEpochDay).
 */
data class ReviewItem(
    val key: String,
    val stability: Double,
    val difficulty: Double,
    val last: Long,
    val due: Long,
    val reps: Int,
    val lapses: Int,
    /** Whether the last answer on day [last] was right. */
    val lastRight: Boolean,
) {
    val isWord: Boolean get() = key.startsWith("w:")
    /** "u:" and a use of a case or of the subjunctive, such as abl.agent or subj.purpose. */
    val isUse: Boolean get() = key.startsWith("u:")
    /** "s:" and scan.hex or scan.pent, a line to scan, or syll.pos and the like, a syllable to explain. */
    val isVerse: Boolean get() = key.startsWith("s:")
    /** Syntax and scansion: the review brings them back only where the learner has left that switched on. */
    val isConstruction: Boolean get() = isUse || isVerse
    val isForm: Boolean get() = key.startsWith("f:")
    val name: String get() = key.substring(2)
}

/** Applies answers to review items. A right answer counts as "good", a wrong one as "forgot". */
class Scheduler(private val fsrs: Fsrs = Fsrs()) {

    /**
     * The item after an answer given on [today]. Several answers on one day count once:
     * a right answer after a right one changes nothing, and so does a second wrong one;
     * a wrong answer after a right one the same day counts as forgetting.
     */
    fun answer(item: ReviewItem?, key: String, right: Boolean, today: Long): ReviewItem {
        if (item == null) {
            val m = fsrs.first(if (right) Fsrs.GOOD else Fsrs.AGAIN)
            return ReviewItem(key, m.stability, m.difficulty, today, today + fsrs.interval(m.stability), 1, 0, right)
        }
        if (item.last == today && (right || !item.lastRight)) return item
        val elapsed = (today - item.last).coerceAtLeast(0).toInt()
        val m = fsrs.next(Memory(item.stability, item.difficulty), elapsed, if (right) Fsrs.GOOD else Fsrs.AGAIN)
        return item.copy(
            stability = m.stability, difficulty = m.difficulty, last = today,
            due = today + fsrs.interval(m.stability), reps = item.reps + 1,
            lapses = item.lapses + if (right) 0 else 1, lastRight = right,
        )
    }

    /** The chance that the learner still knows it today. */
    fun strength(item: ReviewItem, today: Long): Double =
        fsrs.retrievability((today - item.last).coerceAtLeast(0).toInt(), item.stability)
}
