package org.latinteacher.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.latinteacher.app.R
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Token

/** The words the app uses for grammatical terms. All of them come from the string resources. */
@Composable
fun caseName(case: String): String = stringResource(
    when (case) {
        "nom" -> R.string.case_nom
        "gen" -> R.string.case_gen
        "dat" -> R.string.case_dat
        "acc" -> R.string.case_acc
        "abl" -> R.string.case_abl
        else -> R.string.case_voc
    }
)

@Composable
fun numberName(number: String): String = stringResource(if (number == "sg") R.string.number_sg else R.string.number_pl)

@Composable
fun personName(key: String): String = stringResource(
    when (key) {
        "1sg" -> R.string.person_1sg
        "2sg" -> R.string.person_2sg
        "3sg" -> R.string.person_3sg
        "1pl" -> R.string.person_1pl
        "2pl" -> R.string.person_2pl
        else -> R.string.person_3pl
    }
)

/** The label of an answer button in a parse exercise. */
@Composable
fun optionLabel(kind: QuestionKind, key: String): String = when (kind) {
    QuestionKind.CASE -> caseName(key)
    QuestionKind.NUMBER -> numberName(key)
    QuestionKind.PERSON -> stringResource(
        when (key) {
            "1sg" -> R.string.subject_1sg
            "2sg" -> R.string.subject_2sg
            "3sg" -> R.string.subject_3sg
            "1pl" -> R.string.subject_1pl
            "2pl" -> R.string.subject_2pl
            else -> R.string.subject_3pl
        }
    )
    QuestionKind.VERB_FORM -> stringResource(
        when (key) {
            "imp" -> R.string.form_imp
            "inf" -> R.string.form_inf
            else -> R.string.form_ind
        }
    )
}

@Composable
fun question(kind: QuestionKind, form: String): String = stringResource(
    when (kind) {
        QuestionKind.CASE -> R.string.q_case
        QuestionKind.NUMBER -> R.string.q_number
        QuestionKind.PERSON -> R.string.q_person
        QuestionKind.VERB_FORM -> R.string.q_verb_form
    },
    form,
)

/** A sentence saying what form a word is: "*aquilas* is the accusative plural of *aquila* (eagle)." */
@Composable
fun describe(content: Content, t: Token): String {
    val key = t.formKey ?: return ""
    val word = content.words[t.lemma]
    val head = word?.simple ?: t.lemma
    val gloss = word?.shortGloss ?: ""
    return when {
        key == "inf" -> stringResource(R.string.desc_inf, t.form, head, gloss)
        key == "imp.sg" -> stringResource(R.string.desc_imp_sg, t.form, head, gloss)
        key == "imp.pl" -> stringResource(R.string.desc_imp_pl, t.form, head, gloss)
        Forms.isNominal(t) -> stringResource(R.string.desc_nominal, t.form,
            caseName(key.substringBefore(".")), numberName(key.substringAfter(".")), head, gloss)
        else -> stringResource(R.string.desc_person, t.form, personName(key), head, gloss)
    }
}

/** The key of the explanation that belongs to a parse question. */
fun explainKey(kind: QuestionKind, answer: String, t: Token): String = when (kind) {
    QuestionKind.CASE -> "case.$answer"
    QuestionKind.NUMBER -> "number.$answer"
    QuestionKind.PERSON -> "person.$answer"
    QuestionKind.VERB_FORM -> Forms.explainKey(t.formKey ?: answer)
}
