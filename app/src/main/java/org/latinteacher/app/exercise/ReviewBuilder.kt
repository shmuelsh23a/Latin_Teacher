package org.latinteacher.app.exercise

import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Paradigm
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Word
import org.latinteacher.app.srs.ReviewItem
import kotlin.random.Random

/**
 * Makes a review session: exercises on the words, forms and constructions that are due.
 *
 * A form is asked in a real sentence that contains it, the sentence the learner
 * has seen least; where no sentence has it, in its table. Words come back as
 * pairs and as sentences to translate. A construction (what a case or a subjunctive
 * is doing, a line to scan, a syllable to explain) is asked in a sentence where it
 * is marked. Constructions are an extra kind of item: a session made without them
 * is the session of words and forms.
 */
class ReviewBuilder(private val content: Content, private val random: Random = Random.Default) {
    private val lessons = LessonBuilder(content, random)

    /**
     * @param items what to ask about, the most urgent first
     * @param unit the furthest unit the learner has reached: nothing later is used
     * @param seen how often each sentence has been used in an exercise
     */
    fun build(items: List<ReviewItem>, unit: Int, seen: Map<Int, Int> = emptyMap(), size: Int = SIZE): List<Exercise> {
        val used = HashSet<Int>()
        // the constructions choose their sentences first: far fewer sentences have a marked use than have a given word
        val constructions = items.filter { it.isConstruction }.take(size)
            .mapNotNull { if (it.isUse) useExercise(it.name, unit, seen, used) else verseExercise(it.name, unit, seen, used) }
        val words = wordExercises(items.filter { it.isWord }.mapNotNull { content.words[it.name] }, unit, seen, used, size)
        val forms = formExercises(items.filter { it.isForm }.map { it.name }, unit, seen, used, size)
        // the words always get a few places and so do the constructions; forms take what they leave
        val constructionCount = minOf(constructions.size, maxOf(CONSTRUCTION_PLACES, size - words.size - forms.size))
        val wordCount = minOf(words.size, maxOf(WORD_PLACES, size - constructionCount - forms.size))
        val formCount = minOf(forms.size, size - constructionCount - wordCount)
        val (boards, others) = words.take(wordCount).partition { it is PairsExercise }
        return boards.take(1) +
            (boards.drop(1) + others + forms.take(formCount) + constructions.take(constructionCount)).shuffled(random)
    }

    private fun least(candidates: List<Sentence>, seen: Map<Int, Int>): Sentence? =
        candidates.shuffled(random).minByOrNull { seen[it.id] ?: 0 }

    private fun wordExercises(due: List<Word>, unit: Int, seen: Map<Int, Int>, used: MutableSet<Int>, size: Int): List<Exercise> {
        val out = ArrayList<Exercise>()
        val left = due.filter { !it.proper && !it.simple.startsWith("-") }.toMutableList()
        var boards = 0
        while (boards < MAX_BOARDS && left.size >= 4) {
            val board = lessons.pairsOf(left) ?: break
            out.add(board)
            left.removeAll { it.lemma in board.keys.values }
            boards++
        }
        while (out.size < size && left.isNotEmpty()) {
            val word = left.removeAt(0)
            val sentence = least(content.sentences.filter { s ->
                s.unit <= unit && s.id !in used && s.tiles.size >= 3 && s.tokens.any { it.lemma == word.lemma }
            }, seen) ?: continue
            val ex = lessons.tiles(sentence, unit) ?: continue
            used.add(sentence.id)
            out.add(ex)
            val covered = sentence.tokens.map { it.lemma }.toSet()
            left.removeAll { it.lemma in covered }
        }
        return out
    }

    private fun formExercises(due: List<String>, unit: Int, seen: Map<Int, Int>, used: MutableSet<Int>, size: Int): List<Exercise> {
        val out = ArrayList<Exercise>()
        val left = due.toMutableList()

        // one table, when several of its cells are due together
        val tables = content.paradigms.values.map { p -> p to cellsOf(p, unit, left.toSet()) }
        tables.filter { it.second.map { c -> it.first.rows[c.row].cells[c.col].item }.distinct().size >= 2 }
            .maxByOrNull { it.second.size }
            ?.let { (p, cells) ->
                val ex = lessons.tableOf(p, cells, cells.shuffled(random).take(LessonBuilder.BLANKS))
                out.add(ex)
                left.removeAll(ex.blanks.mapNotNull { ex.item(it) })
            }

        for (item in left) {
            if (out.size >= size) break
            val ex = inSentence(item, unit, seen, used) ?: inTable(item, unit) ?: continue
            out.add(ex)
        }
        return out
    }

    private fun inSentence(item: String, unit: Int, seen: Map<Int, Int>, used: MutableSet<Int>): Exercise? {
        val candidates = content.sentences.filter { s -> s.unit <= unit && s.id !in used && s.tokens.any { it.item == item } }
        // a few tries: a sentence may offer no good question about this word
        for (sentence in candidates.shuffled(random).sortedBy { seen[it.id] ?: 0 }.take(4)) {
            val index = sentence.tokens.indices.filter { sentence.tokens[it].item == item }.random(random)
            val ex = if (random.nextBoolean()) {
                lessons.gap(sentence, unit, index) ?: lessons.parse(sentence, unit, index)
            } else {
                lessons.parse(sentence, unit, index) ?: lessons.gap(sentence, unit, index)
            }
            if (ex != null) {
                used.add(sentence.id)
                return ex
            }
        }
        return null
    }

    /** A use of a case ("ablative of the agent") in a sentence where it was marked. */
    private fun useExercise(use: String, unit: Int, seen: Map<Int, Int>, used: MutableSet<Int>): Exercise? {
        val candidates = content.sentences.filter { s -> s.unit <= unit && s.id !in used && s.tokens.any { it.use == use } }
        for (sentence in candidates.shuffled(random).sortedBy { seen[it.id] ?: 0 }.take(4)) {
            val index = sentence.tokens.indices.filter { sentence.tokens[it].use == use }.random(random)
            val ex = lessons.name(sentence, unit, index) ?: continue
            used.add(sentence.id)
            return ex
        }
        return null
    }

    /** A line to scan in the metre named (scan.hex, scan.pent), or a syllable to explain by the rule named (syll.pos). */
    private fun verseExercise(name: String, unit: Int, seen: Map<Int, Int>, used: MutableSet<Int>): Exercise? {
        val candidates = content.sentences.filter { s -> s.unit <= unit && s.id !in used && s.verse.isNotEmpty() }
        val what = name.substringAfter(".")
        for (sentence in candidates.shuffled(random).sortedBy { seen[it.id] ?: 0 }.take(8)) {
            val ex = (if (name.startsWith("scan.")) lessons.scan(sentence, unit, what) else lessons.syllable(sentence, unit, what))
                ?: continue
            used.add(sentence.id)
            return ex
        }
        return null
    }

    private fun inTable(item: String, unit: Int): Exercise? {
        val (p, cells) = content.paradigms.values.map { it to cellsOf(it, unit, setOf(item)) }
            .filter { it.second.isNotEmpty() }
            .randomOrNull(random) ?: return null
        val cell = cells.random(random)
        return TableExercise(p, listOf(cell), bank(p, cell))
    }

    private fun bank(p: Paradigm, cell: CellRef): List<String> {
        val answer = p.rows[cell.row].cells[cell.col].word
        val others = p.rows.flatMap { it.cells }.map { it.word }.distinct().filter { it != answer }
        return (others.shuffled(random).take(3) + answer).shuffled(random)
    }

    /** The cells of a table the learner can be asked for that hold one of these forms. */
    private fun cellsOf(p: Paradigm, unit: Int, items: Set<String>): List<CellRef> =
        lessons.drillable(p, unit).filter { p.rows[it.row].cells[it.col].item in items }

    companion object {
        const val SIZE = 10
        const val MAX_BOARDS = 2
        const val WORD_PLACES = 4
        const val CONSTRUCTION_PLACES = 3
    }
}
