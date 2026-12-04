package org.latinteacher.app.exercise

/** Decides whether an answer is right. */
object Checker {

    /** Lower case, no punctuation, single spaces: so tiles compare with a written translation. */
    fun normalise(s: String): String =
        s.lowercase().replace(Regex("[^\\p{L}\\p{N}' -]"), " ").trim().replace(Regex("\\s+"), " ")

    fun tiles(ex: TilesExercise, chosen: List<String>): Boolean {
        val given = normalise(chosen.joinToString(" "))
        return given == normalise(ex.sentence.translation) || ex.sentence.alternatives.any { normalise(it) == given }
    }

    /** Cells are compared by spelling, so either of two identical forms fits either place. */
    fun table(ex: TableExercise, filled: List<String?>): Boolean =
        ex.blanks.indices.all { filled.getOrNull(it) == ex.answer(ex.blanks[it]) }

    fun pair(ex: PairsExercise, latin: String, english: String): Boolean = ex.pairs[latin] == english
}
