package org.latinteacher.app.exercise

import org.latinteacher.app.model.Sentence

/** Decides whether an answer is right. */
object Checker {

    /**
     * Lower case, no punctuation, single spaces: so tiles compare with a written translation.
     * An apostrophe inside a word stays (don't); one at the edge of a word is a quotation mark and goes.
     */
    fun normalise(s: String): String =
        s.lowercase().replace(Regex("[^\\p{L}\\p{N}' -]"), " ")
            .replace(Regex("(?<![\\p{L}\\p{N}])'|'(?![\\p{L}\\p{N}])"), " ")
            .trim().replace(Regex("\\s+"), " ")

    fun tiles(ex: TilesExercise, chosen: List<String>): Boolean = translation(ex.sentence, chosen.joinToString(" "))

    /** Whether a translation is, word for word, one the course has. Anything else the learner judges. */
    fun translation(sentence: Sentence, written: String): Boolean {
        val given = normalise(written)
        return given.isNotEmpty() &&
            (given == normalise(sentence.translation) || sentence.alternatives.any { normalise(it) == given })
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

    /** A scanned line: every syllable that counts is marked 'L' or 'S' as the line has it. */
    fun scan(ex: ScanExercise, marks: List<Char?>): Boolean =
        ex.verse.syllables.withIndex().all { (i, s) -> !s.counted || marks.getOrNull(i) == (if (s.long) 'L' else 'S') }

    fun syllable(ex: SyllableExercise, picked: String?): Boolean = picked != null && picked in ex.answers
}
