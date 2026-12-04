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

    /**
     * Latin word order is free, so a built sentence is right when it uses exactly the author's words,
     * in whatever order.
     */
    fun build(ex: BuildExercise, chosen: List<String>): Boolean =
        chosen.map { it.lowercase() }.sorted() == ex.words.map { it.lowercase() }.sorted()

    fun find(ex: FindExercise, tapped: Int?): Boolean = tapped != null && tapped in ex.answers

    /** Cells are compared by spelling, so either of two identical forms fits either place. */
    fun table(ex: TableExercise, filled: List<String?>): Boolean =
        ex.blanks.indices.all { filled.getOrNull(it) == ex.answer(ex.blanks[it]) }

    fun pair(ex: PairsExercise, latin: String, english: String): Boolean = ex.pairs[latin] == english
}
