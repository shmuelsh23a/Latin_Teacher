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

/** The name of a form the review remembers: "d1.acc.pl" -> "1st declension · accusative plural". */
@Composable
fun itemLabel(item: String): String {
    val cls = item.substringBefore(".")
    val form = item.substringAfter(".")
    val clsName = when (cls) {
        "d1" -> stringResource(R.string.class_d1)
        "d2" -> stringResource(R.string.class_d2)
        "c1" -> stringResource(R.string.class_c1)
        "c2" -> stringResource(R.string.class_c2)
        else -> cls                                   // sum, possum: the Latin word itself
    }
    val formName = when {
        form == "inf" -> stringResource(R.string.form_name_inf)
        form == "imp.sg" -> stringResource(R.string.form_name_imp_sg)
        form == "imp.pl" -> stringResource(R.string.form_name_imp_pl)
        "." in form -> stringResource(R.string.case_number, caseName(form.substringBefore(".")),
            numberName(form.substringAfter(".")))
        else -> personName(form)
    }
    return stringResource(R.string.item_form, clsName, formName)
}

@Composable
private fun posName(pos: String): String = stringResource(
    when (pos) {
        "noun" -> R.string.pos_noun
        "propn" -> R.string.pos_name
        "verb" -> R.string.pos_verb
        "adj" -> R.string.pos_adj
        "pron", "det" -> R.string.pos_pron
        "adv" -> R.string.pos_adv
        "adp" -> R.string.pos_adp
        "cconj", "sconj" -> R.string.pos_conj
        "num" -> R.string.pos_num
        "intj" -> R.string.pos_intj
        else -> R.string.pos_part
    }
)

@Composable
private fun term(value: String?): String? = when (value) {
    null -> null
    "m" -> stringResource(R.string.gender_m)
    "f" -> stringResource(R.string.gender_f)
    "n" -> stringResource(R.string.gender_n)
    "pres" -> stringResource(R.string.tense_pres)
    "impf" -> stringResource(R.string.tense_impf)
    "fut" -> stringResource(R.string.tense_fut)
    "perf" -> stringResource(R.string.tense_perf)
    "plup" -> stringResource(R.string.tense_plup)
    "futp" -> stringResource(R.string.tense_futp)
    "ind" -> stringResource(R.string.mood_ind)
    "subj" -> stringResource(R.string.mood_subj)
    "imp" -> stringResource(R.string.mood_imp)
    "act" -> stringResource(R.string.voice_act)
    "pass" -> stringResource(R.string.voice_pass)
    "inf" -> stringResource(R.string.vform_inf)
    "part" -> stringResource(R.string.vform_part)
    "ger" -> stringResource(R.string.vform_ger)
    "gdv" -> stringResource(R.string.vform_gdv)
    "sup" -> stringResource(R.string.vform_sup)
    else -> null                                      // a combined gender such as "mf": better unsaid than wrong
}

/**
 * The scholar's analysis of a word in words: "noun · ablative singular neuter",
 * "verb · 3rd person plural · perfect indicative active".
 */
@Composable
fun parseText(t: Token): String {
    val parts = ArrayList<String>()
    parts += posName(t.pos)
    val nominal = listOfNotNull(
        t.case?.let { caseName(it) },
        t.number?.takeIf { t.case != null }?.let { numberName(it) },
        term(t.gender),
    ).joinToString(" ")
    val degree = when (t.degree) {
        "cmp" -> stringResource(R.string.degree_cmp)
        "sup" -> stringResource(R.string.degree_sup)
        else -> null
    }
    if (t.pos == "verb") {
        when (t.vform) {
            "fin" -> {
                val person = when (t.person) {
                    "1" -> stringResource(R.string.number_person_1)
                    "2" -> stringResource(R.string.number_person_2)
                    "3" -> stringResource(R.string.number_person_3)
                    else -> null
                }
                parts += listOfNotNull(person, t.number?.let { numberName(it) }).joinToString(" ")
                parts += listOfNotNull(term(t.tense), term(t.mood), term(t.voice)).joinToString(" ")
            }
            null -> Unit
            else -> {
                // "gerundive" says passive already; "sup" as a verb form is the supine, not the superlative
                val voice = term(t.voice).takeIf { t.vform != "gdv" }
                parts += listOfNotNull(term(t.tense), voice, term(t.vform)).joinToString(" ")
                parts += nominal
            }
        }
    } else {
        if (degree != null) parts += degree
        parts += nominal
    }
    return parts.filter { it.isNotEmpty() }.joinToString(" · ")
}
