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
data class Cell(val form: String, val meaning: String) {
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
    val unit: Int,
    val proper: Boolean,
) {
    /** The dictionary form alone: "video" from "video, videre". */
    val simple: String get() = headword.substringBefore(",").substringBefore(" (").trim()

    /** The first meaning: "favour, grace" from "favour, grace; gratitude". */
    val shortGloss: String get() = gloss.substringBefore(";").trim()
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

data class Explanation(val key: String, val unit: Int, val text: String)

data class Credit(val title: String, val licence: String, val credit: String, val url: String)

class Content(
    val units: List<CourseUnit>,
    val cards: Map<Int, List<Card>>,
    val paradigms: Map<String, Paradigm>,
    val words: Map<String, Word>,
    val sentences: List<Sentence>,
    val explanations: Map<String, Explanation>,
    val credits: List<Credit>,
) {
    val sentencesById: Map<Int, Sentence> = sentences.associateBy { it.id }

    fun lessonSentences(unit: Int, lesson: Int): List<Sentence> =
        sentences.filter { it.unit == unit && it.lesson == lesson }
}
