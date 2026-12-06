package org.latinteacher.app.exercise

import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Token

/** What one answer shows about one thing the learner should remember. */
data class Grade(val key: String, val right: Boolean)

/**
 * Works out, from an answer, which words and forms the learner knew.
 * Keys are those of the review: "w:" and a word, "f:" and a form, "u:" and a use of a case or of the
 * subjunctive, "s:" and a line to scan or a syllable to explain.
 */
object Grader {

    /** Parse and gap: the form of the word asked about. */
    fun choice(token: Token, right: Boolean): List<Grade> =
        listOfNotNull(token.item?.let { Grade("f:$it", right) })

    /** What a case is doing in the sentence: the use itself is what is remembered. */
    fun use(ex: ParseExercise, right: Boolean): List<Grade> = listOf(Grade("u:${ex.answer}", right))

    /** A line scanned: what is remembered is how to scan a line of that metre. */
    fun scan(ex: ScanExercise, right: Boolean): List<Grade> =
        listOf(Grade("s:scan." + (if (ex.verse.metre == "pentameter") "pent" else "hex"), right))

    /** A syllable explained: what is remembered is the rule that makes such a syllable long or short. */
    fun syllable(ex: SyllableExercise, right: Boolean): List<Grade> = listOf(Grade("s:syll." + ex.rule, right))

    /** A table: each blank on its own, so two right cells count even when the third is wrong. */
    fun table(ex: TableExercise, filled: List<String?>): List<Grade> = merge(
        ex.blanks.mapIndexedNotNull { i, ref ->
            ex.item(ref)?.let { Grade("f:$it", filled.getOrNull(i) == ex.answer(ref)) }
        }
    )

    /** Pairs: a word is known when it was matched without being part of a wrong try. */
    fun pairs(ex: PairsExercise, mistaken: Set<String>): List<Grade> =
        ex.latin.mapNotNull { la -> ex.keys[la]?.let { Grade("w:$it", la !in mistaken) } }

    /**
     * A translation: when it is right, every word of the sentence was understood.
     * A wrong one says nothing about any single word.
     */
    fun tiles(content: Content, ex: TilesExercise, right: Boolean): List<Grade> = translation(content, ex.sentence, right)

    fun translation(content: Content, sentence: Sentence, right: Boolean): List<Grade> =
        if (!right) emptyList()
        else sentence.tokens.map { it.lemma }.distinct()
            .filter { content.words[it]?.proper == false }
            .map { Grade("w:$it", true) }

    /**
     * A built sentence: the words that had a wrong form among the tiles. Right when the sentence was right;
     * wrong for each wrong form that was used.
     */
    fun build(ex: BuildExercise, chosen: List<String>, right: Boolean): List<Grade> = merge(
        ex.traps.entries.mapNotNull { (wrong, n) ->
            val item = ex.sentence.tokens[n].item ?: return@mapNotNull null
            when {
                right -> Grade("f:$item", true)
                wrong in chosen -> Grade("f:$item", false)
                else -> null
            }
        }
    )

    /** One grade for each key; wrong if any answer about it was wrong. */
    fun merge(grades: List<Grade>): List<Grade> =
        grades.groupBy { it.key }.map { (key, all) -> Grade(key, all.all { it.right }) }
}
