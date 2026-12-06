package org.latinteacher.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.latinteacher.app.exercise.CellRef
import org.latinteacher.app.exercise.Checker
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.Grade
import org.latinteacher.app.exercise.Grader
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.exercise.ReviewBuilder
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.progress.ProgressSnapshot
import java.time.LocalDate
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.srs.ReviewItem
import kotlin.random.Random

/** The review session and the grading that feeds it, on the real course. */
class ReviewTest {
    private val content = TestContent.content
    private val last = content.units.size - 1

    private fun item(key: String) = ReviewItem(key, 1.0, 5.0, 0, 0, 1, 0, true)

    /** The form or the words an exercise asks about, as review keys. */
    private fun asked(ex: Exercise): Set<String> = when (ex) {
        is ParseExercise -> setOfNotNull(ex.token.item?.let { "f:$it" })
        is GapExercise -> setOfNotNull(ex.token.item?.let { "f:$it" })
        is TableExercise -> ex.blanks.mapNotNull { ex.item(it) }.map { "f:$it" }.toSet()
        is PairsExercise -> ex.keys.values.map { "w:$it" }.toSet()
        is TilesExercise -> ex.sentence.tokens.map { "w:" + it.lemma }.toSet()
        is org.latinteacher.app.exercise.FindExercise -> setOfNotNull(ex.token.item?.let { "f:$it" })
        is org.latinteacher.app.exercise.BuildExercise -> ex.traps.values.mapNotNull { ex.sentence.tokens[it].item }.map { "f:$it" }.toSet()
        else -> emptySet()                                      // not made for a review
    }

    private val sentenceForms = content.sentences.flatMap { it.tokens }.mapNotNull { it.item }.toSet()
    private val tableForms = content.paradigms.values.flatMap { it.rows }.flatMap { it.cells }.mapNotNull { it.item }.toSet()

    @Test
    fun everyFormCanBeAskedOnItsOwn() {
        assertTrue(sentenceForms.size > 40)
        for (seed in 1..5) {
            val builder = ReviewBuilder(content, Random(seed))
            for (form in sentenceForms + tableForms) {
                val exercises = builder.build(listOf(item("f:$form")), last)
                assertEquals("one exercise for $form", 1, exercises.size)
                assertTrue("$form is what is asked", "f:$form" in asked(exercises[0]))
                val ex = exercises[0]
                if (ex is ParseExercise) assertTrue(ex.answer in ex.options)
                if (ex is GapExercise) assertEquals(1, ex.options.count { it == ex.answer })
            }
        }
    }

    @Test
    fun aFormFoundInNoSentenceIsAskedInItsTable() {
        val onlyInTables = tableForms - sentenceForms
        assertTrue("the imperative of sum is such a form", "sum.imp.sg" in onlyInTables)
        for (form in onlyInTables) {
            val ex = ReviewBuilder(content, Random(1)).build(listOf(item("f:$form")), last).single() as TableExercise
            assertEquals(form, ex.item(ex.blanks.single()))
            assertTrue(ex.answer(ex.blanks.single()) in ex.bank)
        }
    }

    @Test
    fun everyLessonWordCanBeAsked() {
        val words = content.words.values.filter { it.unit >= 0 && !it.proper && !it.simple.startsWith("-") }
        val builder = ReviewBuilder(content, Random(3))
        for (w in words) {
            val exercises = builder.build(listOf(item("w:" + w.lemma)), last)
            // a word may occur only in sentences too short to translate with tiles; most do not
            if (exercises.isNotEmpty()) assertTrue(w.lemma, "w:" + w.lemma in asked(exercises[0]))
        }
        val askable = words.count { builder.build(listOf(item("w:" + it.lemma)), last).isNotEmpty() }
        assertTrue("$askable of ${words.size} words can be asked", askable >= words.size * 9 / 10)
    }

    /** The construction an exercise asks about, as a review key; null for an exercise on a word or a form. */
    private fun construction(ex: Exercise): String? = when (ex) {
        is ParseExercise -> if (ex.kind == QuestionKind.USE) Grader.use(ex, true).single().key else null
        is ScanExercise -> Grader.scan(ex, true).single().key
        is SyllableExercise -> Grader.syllable(ex, true).single().key
        else -> null
    }

    private val markedUses = content.sentences.flatMap { it.tokens }.mapNotNull { it.use }.toSet()
    private val verseItems = listOf("scan.hex", "scan.pent", "syll.short", "syll.diph", "syll.pos", "syll.nat")

    @Test
    fun everyConstructionCanBeAskedOnItsOwn() {
        assertTrue("${markedUses.size} uses are marked", markedUses.size >= 40)
        // a use is a fair question when its group has another answer to offer: a lesson asks it then, and so must the review
        val lessons = LessonBuilder(content, Random(1))
        val askable = markedUses.filter { use ->
            content.sentences.any { s -> s.tokens.indices.any { i -> s.tokens[i].use == use && lessons.name(s, last, i) != null } }
        }
        assertTrue("${markedUses - askable.toSet()} cannot be asked at all", askable.size >= markedUses.size - 2)
        for (seed in 1..5) {
            val builder = ReviewBuilder(content, Random(seed))
            for (use in askable) {
                val exercises = builder.build(listOf(item("u:$use")), last)
                assertEquals("one exercise for $use", 1, exercises.size)
                val ex = exercises[0] as ParseExercise
                assertEquals(QuestionKind.USE, ex.kind)
                assertEquals(use, ex.answer)
                assertEquals(use, ex.token.use)
                assertTrue(ex.answer in ex.options && ex.options.size >= 2)
                assertEquals("what is asked is what is graded", "u:$use", construction(ex))
            }
            for (name in verseItems) {
                val exercises = builder.build(listOf(item("s:$name")), last)
                assertEquals("one exercise for $name", 1, exercises.size)
                val ex = exercises[0]
                assertEquals("what is asked is what is graded", "s:$name", construction(ex))
                if (ex is ScanExercise) assertEquals(name == "scan.pent", ex.verse.metre == "pentameter")
                if (ex is SyllableExercise) assertTrue(name.substringAfter(".") in ex.answers)
            }
        }
    }

    @Test
    fun constructionsHaveTheirPlacesBesideWordsAndForms() {
        for (unit in listOf(content.units.first { it.id == "3.04" }.n, content.units.first { it.id == "5.04" }.n, last)) {
            for (seed in 1..6) {
                val random = Random(seed * 100 + unit)
                val known = content.sentences.filter { it.unit <= unit }
                val forms = known.flatMap { it.tokens }.mapNotNull { it.item }.distinct().shuffled(random).take(12)
                val words = known.flatMap { it.tokens }.map { it.lemma }.distinct().shuffled(random).take(12)
                val uses = known.flatMap { it.tokens }.mapNotNull { it.use }.distinct().shuffled(random).take(6)
                val verse = if (unit == last) verseItems.shuffled(random).take(2) else emptyList()
                val plain = (forms.map { "f:$it" } + words.map { "w:$it" }).shuffled(random)
                val all = (plain + uses.map { "u:$it" } + verse.map { "s:$it" }).shuffled(random)

                // with many words and forms due, the constructions still get their places, and no more
                val exercises = ReviewBuilder(content, Random(seed)).build(all.map(::item), unit)
                assertEquals(ReviewBuilder.SIZE, exercises.size)
                val asked = exercises.mapNotNull(::construction)
                assertEquals("unit $unit: $asked", ReviewBuilder.CONSTRUCTION_PLACES, asked.size)
                assertTrue("only what is due: $asked", all.containsAll(asked))
                assertEquals("no construction twice", asked.size, asked.toSet().size)
                assertTrue("words are asked", exercises.any { it is PairsExercise || it is TilesExercise })
                assertTrue("forms are asked", exercises.any { construction(it) == null && (it is ParseExercise || it is GapExercise || it is TableExercise) })
                for (ex in exercises.filterIsInstance<ParseExercise>().filter { it.kind == QuestionKind.USE }) {
                    assertTrue(ex.sentence.unit <= unit)
                    for (option in ex.options) assertTrue("$option in unit $unit", content.explanations.getValue("use.$option").unit <= unit)
                }
                val sentences = exercises.mapNotNull { ex ->
                    when (ex) {
                        is ParseExercise -> ex.sentence.id
                        is GapExercise -> ex.sentence.id
                        is TilesExercise -> ex.sentence.id
                        is ScanExercise -> ex.sentence.id
                        is SyllableExercise -> ex.sentence.id
                        else -> null
                    }
                }
                assertEquals("no sentence twice", sentences.size, sentences.toSet().size)

                // without them the session is one of words and forms, as it was before there were constructions
                val without = ReviewBuilder(content, Random(seed)).build(plain.map(::item), unit)
                assertTrue(without.none { construction(it) != null })
                assertTrue(without.size in 5..ReviewBuilder.SIZE)

                // and when nothing else is due, they fill the session
                val only = ReviewBuilder(content, Random(seed)).build((uses.map { "u:$it" } + verse.map { "s:$it" }).map(::item), unit)
                assertTrue(only.isNotEmpty() && only.all { construction(it) != null })
            }
        }
    }

    @Test
    fun theSwitchLeavesConstructionsOutAndKeepsThemInMemory() {
        val today = LocalDate.of(2026, 1, 10)
        val items = listOf("w:puella", "f:d1.acc.sg", "u:abl.agent", "s:scan.hex").map(::item).associateBy { it.key }
        val on = ProgressSnapshot(items = items)
        assertEquals(4, on.due(today).size)
        val off = on.copy(reviewConstructions = false)
        assertEquals(setOf("w:puella", "f:d1.acc.sg"), off.due(today).map { it.key }.toSet())
        assertEquals(setOf("w:puella", "f:d1.acc.sg"), off.reviewItems.map { it.key }.toSet())
        assertEquals("nothing is forgotten by switching it off", 4, off.items.size)
        assertEquals(null, ProgressSnapshot(items = items.filterKeys { it.startsWith("u:") }, reviewConstructions = false).nextDue())
    }

    @Test
    fun aLineScannedAndASyllableExplainedAreGraded() {
        val lessons = LessonBuilder(content, Random(3))
        val verse = content.sentences.filter { it.verse.isNotEmpty() }
        assertTrue(verse.size >= 150)
        val keys = HashSet<String>()
        for (s in verse) {
            lessons.scan(s, last)?.let { keys += Grader.scan(it, true).single().key }
            lessons.syllable(s, last)?.let { ex ->
                val grade = Grader.syllable(ex, false).single()
                assertTrue(!grade.right && grade.key.removePrefix("s:syll.") in ex.answers)
                keys += grade.key
            }
        }
        assertEquals(verseItems.map { "s:$it" }.toSet(), keys)
    }

    @Test
    fun aSessionAsksAboutWhatIsDueAndNothingLater() {
        for (unit in 0..last) {
            for (seed in 1..6) {
                val random = Random(seed * 100 + unit)
                val known = content.sentences.filter { it.unit <= unit }
                val forms = known.flatMap { it.tokens }.mapNotNull { it.item }.distinct().shuffled(random).take(12)
                val words = known.flatMap { it.tokens }.map { it.lemma }.distinct().shuffled(random).take(12)
                val due = (forms.map { "f:$it" } + words.map { "w:$it" }).shuffled(random)
                val exercises = ReviewBuilder(content, random).build(due.map(::item), unit)

                assertTrue("unit $unit: ${exercises.size} exercises", exercises.size in 5..ReviewBuilder.SIZE)
                val sentences = ArrayList<Int>()
                for (ex in exercises) {
                    assertTrue("something due is asked", asked(ex).any { it in due })
                    val s = when (ex) {
                        is ParseExercise -> ex.sentence
                        is GapExercise -> ex.sentence
                        is TilesExercise -> ex.sentence
                        else -> null
                    }
                    if (s != null) {
                        assertTrue("${s.text} is from unit ${s.unit + 1}, the learner is in ${unit + 1}", s.unit <= unit)
                        sentences += s.id
                    }
                    if (ex is TableExercise) assertTrue(ex.paradigm.unit <= unit)
                    if (ex is TilesExercise) assertTrue(Checker.tiles(ex, ex.sentence.tiles))
                }
                assertEquals("no sentence twice", sentences.size, sentences.toSet().size)
                assertTrue("forms are asked", exercises.any { it is ParseExercise || it is GapExercise || it is TableExercise })
                assertTrue("words are asked", exercises.any { it is PairsExercise || it is TilesExercise })
            }
        }
    }

    @Test
    fun theSentenceSeenLeastIsChosen() {
        val form = "d1.acc.sg"
        val all = content.sentences.filter { s -> s.tokens.any { it.item == form } }
        assertTrue(all.size > 5)
        val fresh = all[3]
        val seen = all.filter { it.id != fresh.id }.associate { it.id to 2 }
        repeat(5) { seed ->
            val ex = ReviewBuilder(content, Random(seed)).build(listOf(item("f:$form")), last, seen).single()
            val sentence = (ex as? ParseExercise)?.sentence ?: (ex as GapExercise).sentence
            assertEquals(fresh.id, sentence.id)
        }
    }

    @Test
    fun aTableIsGradedCellByCell() {
        val porta = content.paradigms.getValue("decl1.porta")
        val blanks = listOf(CellRef(0, 0), CellRef(3, 0), CellRef(3, 1))       // porta, portam, portas
        val ex = TableExercise(porta, blanks, emptyList())
        val right = blanks.map { ex.answer(it) }
        assertEquals("porta", right[0])
        assertEquals(
            setOf(Grade("f:d1.nom.sg", true), Grade("f:d1.acc.sg", false), Grade("f:d1.acc.pl", true)),
            Grader.table(ex, listOf(right[0], "portis", right[2])).toSet(),
        )
    }

    @Test
    fun pairsAndTranslationsGradeWords() {
        val words = content.words.values.filter { it.unit == 0 && !it.proper }.take(5)
        val board = LessonBuilder(content, Random(1)).pairsOf(words)!!
        val missed = board.latin.first()
        val grades = Grader.pairs(board, setOf(missed))
        assertEquals(board.latin.size, grades.size)
        assertEquals(listOf(Grade("w:" + board.keys.getValue(missed), false)), grades.filter { !it.right })

        val sentence = content.sentences.first { it.tiles.size >= 3 }
        val tiles = TilesExercise(sentence, sentence.tiles)
        assertTrue(Grader.tiles(content, tiles, right = false).isEmpty())
        val right = Grader.tiles(content, tiles, right = true)
        assertTrue(right.isNotEmpty() && right.all { it.right && it.key.startsWith("w:") })
        assertTrue("names are not vocabulary", right.none { content.words.getValue(it.key.substring(2)).proper })
    }

    @Test
    fun twoAnswersAboutOneFormCountAsWrongIfEitherIs() {
        assertEquals(listOf(Grade("f:x", false), Grade("f:y", true)),
            Grader.merge(listOf(Grade("f:x", true), Grade("f:x", false), Grade("f:y", true))))
    }

    @Test
    fun aDrillAsksEveryCellOfItsTable() {
        val builder = LessonBuilder(content, Random(7))
        for (p in content.paradigms.values) {
            val cells = builder.drillable(p, last)
            if (cells.isEmpty()) continue
            val rounds = builder.drill(p, last)
            assertEquals(LessonBuilder.DRILL_ROUNDS, rounds.size)
            val asked = rounds.flatMap { it.blanks }.toSet()
            val expected = minOf(cells.size, LessonBuilder.DRILL_ROUNDS * LessonBuilder.BLANKS)
            assertTrue("${p.id}: ${asked.size} of ${cells.size} cells", asked.size >= minOf(expected, cells.size))
            for (ex in rounds) assertTrue(Checker.table(ex, ex.blanks.map { ex.answer(it) }))
        }
    }

    @Test
    fun readingPassagesAreWholeAndGlossed() {
        assertTrue(content.passages.size >= 5)
        for (p in content.passages) {
            assertTrue(p.id, p.unit in content.units.indices && p.sentences.isNotEmpty())
            for (s in p.sentences) {
                assertTrue(s.translation.isNotBlank())
                for (t in s.tokens) {
                    assertEquals("${p.id}: ${t.form}", t.form, s.text.substring(t.start, t.end))
                    assertTrue("${p.id}: ${t.lemma} has a dictionary entry", t.lemma in content.words)
                }
            }
            if (p.verse) assertTrue("${p.id} has lines", p.sentences.flatMap { it.tokens }.count { it.lineStart } >= 2)
            assertTrue("${p.id} begins a line or a paragraph", p.sentences.first().tokens.first().lineStart || !p.verse)
        }
    }
}
