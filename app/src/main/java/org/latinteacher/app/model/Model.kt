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
    /** A sentence quoted on a card; [sentence] is its number in the course, where the card names it. */
    data class Example(val latin: String, val english: String, val citation: String, val note: String,
                       val sentence: Int? = null) : Block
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
    /** For verse: each line of the sentence with its syllables. Empty for prose. */
    val verse: List<VerseLine> = emptyList(),
)

/**
 * One syllable of a line of verse: where it stands in the sentence's text, and what makes it long or short.
 * [code] is 'D' long by a diphthong, 'P' long by position, 'B' long by position with a long vowel as well,
 * 'G' long by position where the length of the vowel is hidden or disputed (never asked),
 * 'L' long before a stop and l or r, 'N' long by its vowel, 'S' short, 'M' short before a stop and l or r,
 * 'E' elided, 'X' the last syllable of the line, which may be either.
 */
data class Syllable(val start: Int, val end: Int, val code: Char) {
    val elided: Boolean get() = code == 'E'
    val last: Boolean get() = code == 'X'
    val long: Boolean get() = code in "DPBGLN"
    /** Is the learner asked to mark it? Not when it is elided, and not the last of the line. */
    val counted: Boolean get() = !elided && !last
}

/** A line of verse inside a sentence: its metre, its place in the text, the size of each foot, its syllables. */
data class VerseLine(val metre: String, val start: Int, val end: Int, val feet: List<Int>, val syllables: List<Syllable>) {
    /** The syllable that begins each foot after the first: where a bar is drawn. */
    val bars: Set<Int> get() {
        val out = HashSet<Int>()
        var foot = 0
        var left = feet.firstOrNull() ?: return out
        for ((i, s) in syllables.withIndex()) {
            if (s.elided) continue
            if (left == 0) {
                foot++
                left = feet.getOrNull(foot) ?: return out
                out.add(i)
            }
            left--
        }
        return out
    }

    /**
     * The syllable at which the line is best broken in two: the beginning of the word that stands nearest
     * the middle of the third foot. In a pentameter that is always the break between its halves.
     */
    fun halfway(text: String): Int {
        val target = feet.take(2).sum() + 1
        var heard = 0
        var best = syllables.size
        var distance = Int.MAX_VALUE
        val starts = pieces(text)
        for ((i, s) in syllables.withIndex()) {
            if (i > 0 && starts[i].second && kotlin.math.abs(heard - target) < distance) {
                best = i
                distance = kotlin.math.abs(heard - target)
            }
            if (!s.elided) heard++
        }
        return best
    }

    /**
     * What is printed for each syllable, and whether it begins a word: its letters, with any punctuation
     * that stands beside them in [text], the sentence the line belongs to.
     */
    fun pieces(text: String): List<Pair<String, Boolean>> = syllables.mapIndexed { i, s ->
        val before = text.substring(if (i == 0) start else syllables[i - 1].end, s.start)
        val after = text.substring(s.end, if (i == syllables.lastIndex) end else syllables[i + 1].start)
        val lead = if (i == 0) before else if (' ' in before) before.substringAfterLast(' ') else ""
        // "bello — veniam": the dash stays with the word before it; "fastus (experto": the bracket with the next;
        // the last syllable takes all that ends the line: "amori —"
        val trail = if (i == syllables.lastIndex) after else if (' ' in after) after.substringBeforeLast(' ') else after
        (lead + text.substring(s.start, s.end) + trail) to (i == 0 || before.isNotEmpty())
    }

    /** The line divided into feet: "Tantae | molis e | rat Ro | manam | condere | gentem"; elided syllables in brackets. */
    fun feetText(text: String): String {
        val bars = bars
        val out = StringBuilder()
        for ((i, s) in syllables.withIndex()) {
            val word = i == 0 || s.start != syllables[i - 1].end
            if (i in bars) out.append(" | ") else if (word && i > 0) out.append(' ')
            val letters = text.substring(s.start, s.end)
            out.append(if (s.elided) "($letters)" else letters)
        }
        return out.toString()
    }
}

/** A sentence of a reading passage. Its words carry the scholar's full analysis, and no exercise data. */
data class ReadingSentence(val id: Int, val text: String, val translation: String, val tokens: List<Token>)

/**
 * A question on a passage, answered by picking one of [options]; the first is the right one.
 * [sentences] are the sentences of the passage it is about, counted from 0.
 */
data class PassageQuestion(val n: Int, val text: String, val options: List<String>, val why: String, val sentences: List<Int>)

/** A line of a verse passage as the edition prints it, with its scansion when the line passes every check. */
data class ReadLine(val text: String, val verse: VerseLine?)

/**
 * A continuous passage to read: it opens when [unit] is finished. [pack] is the author it is listed under.
 * [lines] are the lines of a verse passage in a metre the course teaches, for showing its scansion.
 */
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
    val pack: String = "",
    val lines: List<ReadLine> = emptyList(),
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
    /**
     * Which course this is: a mark of the database it was read from, the same for the same file and another for
     * any other. A lesson kept on the phone names its sentences by number, and is taken up again only in the
     * course it was begun in ([org.latinteacher.app.ui.KeptLesson]). Empty where no file was read.
     */
    val stamp: String = "",
) {
    val sentencesById: Map<Int, Sentence> = sentences.associateBy { it.id }

    fun lessonSentences(unit: Int, lesson: Int): List<Sentence> =
        sentences.filter { it.unit == unit && it.lesson == lesson }
}
