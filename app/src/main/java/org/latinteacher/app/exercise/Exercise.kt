package org.latinteacher.app.exercise

import org.latinteacher.app.model.Paradigm
import org.latinteacher.app.model.Passage
import org.latinteacher.app.model.PassageQuestion
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Token
import org.latinteacher.app.model.VerseLine

/**
 * What a parse question asks for. COMPOUND is the tense of a participle with a form of sum (missus est);
 * USE is what a case is doing in the sentence ("ablative of the agent"), or what answer a question expects.
 * PARTICIPLE is which participle a word is (present, perfect, future); INFINITIVE which infinitive, in one word
 * (amavisse) or two (amatum esse, amaturum esse). VERB_FORM is the mood: indicative, imperative, subjunctive, or
 * the infinitive. TENSE of a subjunctive is asked among the four tenses the subjunctive has.
 */
enum class QuestionKind { CASE, NUMBER, PERSON, VERB_FORM, TENSE, VOICE, DEGREE, COMPOUND, USE, PARTICIPLE, INFINITIVE, VERBAL }

sealed interface Exercise

/** A word is marked in a real sentence; the learner says what form it is. */
data class ParseExercise(
    val sentence: Sentence,
    val tokenIndex: Int,
    val kind: QuestionKind,
    /**
     * Answer keys in display order: "nom", "acc"; "sg", "pl"; "1sg".."3pl"; "ind", "imp", "inf"; "pres", "impf";
     * "act", "pass"; "pos", "cmp", "sup"; uses such as "abl.agent".
     */
    val options: List<String>,
    val answer: String,
    /** A second word that belongs to the question: the form of sum beside a participle. */
    val partner: Int? = null,
) : Exercise {
    val token: Token get() = sentence.tokens[tokenIndex]
}

/** One word is taken out; the learner picks the form the author wrote. */
data class GapExercise(
    val sentence: Sentence,
    val tokenIndex: Int,
    val options: List<String>,
    val answer: String,
) : Exercise {
    val token: Token get() = sentence.tokens[tokenIndex]
}

/** The learner arranges English tiles to translate the sentence. */
data class TilesExercise(val sentence: Sentence, val bank: List<String>) : Exercise

/**
 * The learner writes a translation of their own, compares it with the course's, and says whether
 * they had the sense. Nothing is marked by machine unless the words are the same as the course's.
 */
data class TranslateExercise(val sentence: Sentence) : Exercise

/** A question on a passage that has just been read, with the answers in the order shown. */
data class PassageExercise(
    val passage: Passage,
    val question: PassageQuestion,
    val options: List<String>,
) : Exercise {
    val answer: String get() = question.options.first()
}

/** Latin words on one side, meanings on the other. [keys] gives the dictionary key of each Latin word. */
data class PairsExercise(
    val latin: List<String>,
    val english: List<String>,
    val pairs: Map<String, String>,
    val keys: Map<String, String> = emptyMap(),
) : Exercise

enum class FindKind { AGREES, OBJECT, SUBJECT, CASE, TENSE, MOOD, ANTECEDENT }

/**
 * The learner taps the word of the sentence that is asked for: the noun an adjective agrees with,
 * the object or subject of a verb, a word in a given case, the verb in a given tense, the word a
 * relative pronoun stands for.
 */
data class FindExercise(
    val sentence: Sentence,
    val kind: FindKind,
    /** The word the question names (the adjective, the verb); it cannot be tapped. Null for CASE and TENSE. */
    val about: Int?,
    /** The case or tense asked for; null for the other kinds. */
    val key: String?,
    /** Every word that is a right answer. */
    val answers: Set<Int>,
) : Exercise {
    /** The word whose form the question turns on: the adjective or the pronoun, otherwise the first right answer. */
    val token: Token get() =
        sentence.tokens[if (kind == FindKind.AGREES || kind == FindKind.ANTECEDENT) about!! else answers.min()]
}

/**
 * The learner sees the translation and puts the Latin sentence together from tiles.
 * Among the tiles are wrong forms of some of its words: [traps] maps each to the word it is a wrong form of.
 */
data class BuildExercise(
    val sentence: Sentence,
    /** The author's words in order, as shown on the tiles. */
    val words: List<String>,
    val bank: List<String>,
    val traps: Map<String, Int>,
) : Exercise

/**
 * A line of verse is shown cut into syllables; the learner marks each one long or short.
 * Elided syllables are not counted, and the last syllable of a line may be either: neither is marked.
 */
data class ScanExercise(val sentence: Sentence, val line: Int) : Exercise {
    val verse: VerseLine get() = sentence.verse[line]
}

/**
 * One syllable of a line of verse is marked; the learner says that it is short, or what makes it long.
 * [options] and [answers] are "short", "diph", "pos", "nat". A syllable that is long by position and has a
 * long vowel as well has two right answers.
 */
data class SyllableExercise(
    val sentence: Sentence,
    val line: Int,
    val syllable: Int,
    val options: List<String>,
    val answers: Set<String>,
) : Exercise {
    val verse: VerseLine get() = sentence.verse[line]
    /** The rule the question is about: the first of its right answers, in the order of the options. */
    val rule: String get() = options.first { it in answers }
}

/**
 * The sentence of an exercise that may be heard only once the answer has been given, in a build that reads
 * the Latin aloud. Hearing it sooner would answer the question, or help to: a word left out or to be put in
 * its place is spoken, and so is the length of every vowel, which tells the ablative *puellā* from the
 * nominative *puella* and is what a line of verse is scanned by. Null where there is no sentence to hear, or
 * where its meaning is what is asked (the tiles, the translation) and it may be heard from the first.
 */
val Exercise.heardAfterAnswer: Sentence?
    get() = when (this) {
        is ParseExercise -> sentence
        is GapExercise -> sentence
        is FindExercise -> sentence
        is BuildExercise -> sentence
        is ScanExercise -> sentence
        is SyllableExercise -> sentence
        is TilesExercise, is TranslateExercise, is PassageExercise, is PairsExercise, is TableExercise -> null
    }

data class CellRef(val row: Int, val col: Int)

/** A declension or conjugation table with some cells left empty. */
data class TableExercise(val paradigm: Paradigm, val blanks: List<CellRef>, val bank: List<String>) : Exercise {
    fun answer(ref: CellRef): String = paradigm.rows[ref.row].cells[ref.col].word
    fun item(ref: CellRef): String? = paradigm.rows[ref.row].cells[ref.col].item
}

/**
 * What the grammar of the course says about forms: which key explains which form.
 *
 * A form key is "acc.pl" for a noun, adjective, pronoun or participle; for a verb "3sg", "impf.3sg",
 * "pass.3sg", "impf.pass.3sg", "imp.sg", "inf", "inf.pass"; in the subjunctive "subj.3sg", "subj.impf.pass.3sg".
 */
object Forms {
    val CASES = listOf("nom", "gen", "dat", "acc", "abl", "voc", "loc")
    val PERSONS = listOf("1sg", "2sg", "3sg", "1pl", "2pl", "3pl")

    val TENSES = listOf("pres", "impf", "fut", "perf", "plup", "futp")

    /** The tenses the subjunctive has. */
    val SUBJUNCTIVE_TENSES = listOf("pres", "impf", "perf", "plup")

    fun subjunctive(formKey: String): Boolean = formKey.startsWith("subj.")

    /** Whether a form key is a finite verb's with its tense in front: "impf.3sg". The present has none: "3sg". */
    private fun hasTense(formKey: String): Boolean = formKey.removePrefix("subj.").substringBefore(".") in TENSES

    fun isVerbKey(formKey: String): Boolean =
        formKey == "inf" || formKey == "inf.pass" || formKey == "inf.perf" || formKey.startsWith("imp.") || person(formKey) != null

    fun passive(formKey: String): Boolean = "pass" in formKey.split(".")

    /** The tense of a finite verb form: "impf.3sg" -> "impf", "3sg" and "pass.3sg" -> "pres"; null for other forms. */
    fun tense(formKey: String): String? = when {
        person(formKey) == null -> null
        hasTense(formKey) -> formKey.removePrefix("subj.").substringBefore(".")
        else -> "pres"
    }

    /** The person of a finite verb form: "impf.3sg" -> "3sg"; null for other forms. */
    fun person(formKey: String): String? = formKey.substringAfterLast(".").takeIf { it in PERSONS }

    /**
     * The key of the explanation for a form, which is also the last thing a learner must have been taught to
     * know it: "acc.pl" -> "case.acc", "3sg" -> "person.3sg", "impf.3sg" -> "tense.impf", "pass.3sg" -> "voice.pass",
     * "subj.impf.3sg" -> "subj.impf".
     */
    fun explainKey(formKey: String): String = when {
        subjunctive(formKey) -> "subj." + tense(formKey)
        formKey == "inf.perf" -> "inf.perf"
        formKey.startsWith("imp.pass.") -> "imp.pass"      // sequere: the imperative of a deponent verb
        formKey.startsWith("imp.fut.") -> "imp.fut"        // esto, memento
        passive(formKey) -> "voice.pass"
        formKey == "inf" -> "vform.inf"
        formKey.startsWith("imp.") -> "mood.imp"
        person(formKey) == null -> "case." + formKey.substringBefore(".")
        hasTense(formKey) -> "tense." + formKey.substringBefore(".")
        else -> "person.$formKey"
    }

    fun verbForm(formKey: String): String = when {
        formKey == "inf" || formKey == "inf.pass" || formKey == "inf.perf" -> "inf"
        formKey.startsWith("imp.fut.") -> "imp.fut"
        formKey.startsWith("imp.") -> "imp"
        subjunctive(formKey) -> "subj"
        else -> "ind"
    }

    fun isNominal(t: Token): Boolean = t.formKey != null && !isVerbKey(t.formKey)
    fun isVerb(t: Token): Boolean = t.formKey != null && isVerbKey(t.formKey)

    /** Two forms of one verb that differ in one thing only: the same tense, or the same person. */
    fun near(a: String, b: String): Boolean = tense(a) == tense(b) || person(a) == person(b)

    /**
     * The tense a perfect participle makes with a form of sum: est -> perfect, erat -> pluperfect, erit -> future
     * perfect; sit -> "subj.perf", esset -> "subj.plup".
     */
    fun compound(auxiliary: String): String? = when (tense(auxiliary)) {
        "pres" -> "perf"
        "impf" -> "plup"
        "fut" -> "futp"
        else -> null
    }?.let { if (subjunctive(auxiliary)) "subj.$it" else it }
}
