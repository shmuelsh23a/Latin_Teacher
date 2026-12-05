package org.latinteacher.app.model

/** One unit of the path: a grammar topic with its cards, tables and lessons. */
data class CourseUnit(
    val n: Int,
    val id: String,
    val stage: Int,
    val title: String,
    val summary: String,
    val refs: String,
    val lessons: Int,
)

sealed interface Block {
    data class Para(val text: String) : Block
    data class Item(val text: String) : Block
    data class Table(val id: String) : Block
    data class Example(val latin: String, val english: String, val citation: String, val note: String) : Block
}

data class Card(val unit: Int, val n: Int, val title: String, val blocks: List<Block>)

/** A table cell: [form] has a middle dot between stem and ending (port·am). */
data class Cell(val form: String, val meaning: String, val item: String? = null) {
    val word: String get() = form.replace("·", "")
}

data class ParadigmRow(val label: String, val cells: List<Cell>)

data class Paradigm(
    val id: String,
    val unit: Int,
    val title: String,
    val caption: String,
    val cols: List<String>,
    val rows: List<ParadigmRow>,
)

data class Word(
    val lemma: String,
    val headword: String,
    val gloss: String,
    /** The unit that introduces the word; -1 for a word met only in the reading passages. */
    val unit: Int,
    val proper: Boolean,
) {
    /** The dictionary form alone: "video" from "video, videre". */
    val simple: String get() = headword.substringBefore(",").substringBefore(" (").trim()

    /** The first meaning: "favour, grace" from "favour, grace; gratitude". A ";" inside brackets does not end it. */
    val shortGloss: String get() {
        var depth = 0
        for ((i, c) in gloss.withIndex()) {
            if (c == '(') depth++ else if (c == ')') depth-- else if (c == ';' && depth == 0) return gloss.substring(0, i).trim()
        }
        return gloss.trim()
    }
}

/** A wrong answer for a gap: another form of the same word, and the unit from which the learner knows it. */
data class GapOption(val form: String, val key: String, val unit: Int)

data class Token(
    val n: Int,
    val start: Int,
    val end: Int,
    val form: String,
    val lemma: String,
    val pos: String,
    val case: String?,
    val number: String?,
    val gender: String?,
    val person: String?,
    val mood: String?,
    val vform: String?,
    /** "acc.pl", "3sg", "imp.sg", "inf"; null when the form is not one the course drills. */
    val formKey: String?,
    val enclitic: String?,
    val role: String,
    val options: List<GapOption>,
    val tense: String? = null,
    val voice: String? = null,
    val degree: String? = null,
    /** What the review remembers this form as: "d1.acc.pl", "c2.3sg", "sum.inf"; null when it is not drilled. */
    val item: String? = null,
    /** In verse: whether a new line starts at this word. */
    val lineStart: Boolean = false,
    /** A reader's note on this word in a passage. */
    val note: String? = null,
    /**
     * How this word hangs on another word of its sentence, where that is certain: "agr" (an adjective and
     * its noun), "obj" (a direct object and its verb), "subj" (a subject and its verb). [linkTo] is the other word.
     */
    val link: String? = null,
    val linkTo: Int? = null,
    /** What the word's case is doing here, where that was marked by hand: "abl.agent", "gen.part". */
    val use: String? = null,
)

data class Sentence(
    val id: Int,
    val unit: Int,
    val lesson: Int,
    val text: String,
    val translation: String,
    val alternatives: List<String>,
    val tiles: List<String>,
    val citation: String,
    val tokens: List<Token>,
)

/** A sentence of a reading passage. Its words carry the scholar's full analysis, and no exercise data. */
data class ReadingSentence(val id: Int, val text: String, val translation: String, val tokens: List<Token>)

/**
 * A question on a passage, answered by picking one of [options]; the first is the right one.
 * [sentences] are the sentences of the passage it is about, counted from 0.
 */
data class PassageQuestion(val n: Int, val text: String, val options: List<String>, val why: String, val sentences: List<Int>)

/** A continuous passage to read: it opens when [unit] is finished. */
data class Passage(
    val id: String,
    val n: Int,
    val unit: Int,
    val title: String,
    val citation: String,
    val intro: String,
    val verse: Boolean,
    val translator: String,
    val sentences: List<ReadingSentence>,
    val questions: List<PassageQuestion> = emptyList(),
) {
    val words: Int get() = sentences.sumOf { it.tokens.size }
}

/** [label] is the short name of a use of a case, shown as an answer to choose: "Agent (by whom)". */
data class Explanation(val key: String, val unit: Int, val text: String, val label: String? = null)

data class Credit(val title: String, val licence: String, val credit: String, val url: String)

class Content(
    val units: List<CourseUnit>,
    val cards: Map<Int, List<Card>>,
    val paradigms: Map<String, Paradigm>,
    val words: Map<String, Word>,
    val sentences: List<Sentence>,
    val explanations: Map<String, Explanation>,
    val credits: List<Credit>,
    val passages: List<Passage> = emptyList(),
) {
    val sentencesById: Map<Int, Sentence> = sentences.associateBy { it.id }

    fun lessonSentences(unit: Int, lesson: Int): List<Sentence> =
        sentences.filter { it.unit == unit && it.lesson == lesson }
}
