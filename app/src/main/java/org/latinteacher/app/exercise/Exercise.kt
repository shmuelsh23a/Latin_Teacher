package org.latinteacher.app.exercise

import org.latinteacher.app.model.Paradigm
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Token

enum class QuestionKind { CASE, NUMBER, PERSON, VERB_FORM, TENSE }

sealed interface Exercise

/** A word is marked in a real sentence; the learner says what form it is. */
data class ParseExercise(
    val sentence: Sentence,
    val tokenIndex: Int,
    val kind: QuestionKind,
    /** Answer keys in display order: "nom", "acc"; "sg", "pl"; "1sg".."3pl"; "ind", "imp", "inf"; "pres", "impf". */
    val options: List<String>,
    val answer: String,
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

/** Latin words on one side, meanings on the other. [keys] gives the dictionary key of each Latin word. */
data class PairsExercise(
    val latin: List<String>,
    val english: List<String>,
    val pairs: Map<String, String>,
    val keys: Map<String, String> = emptyMap(),
) : Exercise

data class CellRef(val row: Int, val col: Int)

/** A declension or conjugation table with some cells left empty. */
data class TableExercise(val paradigm: Paradigm, val blanks: List<CellRef>, val bank: List<String>) : Exercise {
    fun answer(ref: CellRef): String = paradigm.rows[ref.row].cells[ref.col].word
    fun item(ref: CellRef): String? = paradigm.rows[ref.row].cells[ref.col].item
}

/** What the grammar of the course says about forms: which key explains which form. */
object Forms {
    val CASES = listOf("nom", "gen", "dat", "acc", "abl", "voc")
    val PERSONS = listOf("1sg", "2sg", "3sg", "1pl", "2pl", "3pl")

    val TENSES = listOf("pres", "impf", "fut", "perf", "plup", "futp")

    /** Whether a form key is a finite verb's with its tense in front: "impf.3sg". The present has none: "3sg". */
    private fun hasTense(formKey: String): Boolean = formKey.substringBefore(".") in TENSES

    /** The tense of a finite verb form: "impf.3sg" -> "impf", "3sg" -> "pres"; null for other forms. */
    fun tense(formKey: String): String? = when {
        hasTense(formKey) -> formKey.substringBefore(".")
        formKey in PERSONS -> "pres"
        else -> null
    }

    /** The person of a finite verb form: "impf.3sg" -> "3sg"; null for other forms. */
    fun person(formKey: String): String? = formKey.substringAfterLast(".").takeIf { it in PERSONS }

    /**
     * The key of the explanation for a form:
     * "acc.pl" -> "case.acc", "3sg" -> "person.3sg", "impf.3sg" -> "tense.impf".
     */
    fun explainKey(formKey: String): String = when {
        formKey == "inf" -> "vform.inf"
        formKey.startsWith("imp.") -> "mood.imp"
        hasTense(formKey) -> "tense." + formKey.substringBefore(".")
        "." in formKey -> "case." + formKey.substringBefore(".")
        else -> "person.$formKey"
    }

    fun verbForm(formKey: String): String = when {
        formKey == "inf" -> "inf"
        formKey.startsWith("imp.") -> "imp"
        else -> "ind"
    }

    fun isNominal(t: Token): Boolean =
        t.formKey != null && "." in t.formKey && !t.formKey.startsWith("imp.") && !hasTense(t.formKey)
    fun isVerb(t: Token): Boolean = t.formKey != null && !isNominal(t)

    /** Two forms of one verb that differ in one thing only: the same tense, or the same person. */
    fun near(a: String, b: String): Boolean = tense(a) == tense(b) || person(a) == person(b)
}
