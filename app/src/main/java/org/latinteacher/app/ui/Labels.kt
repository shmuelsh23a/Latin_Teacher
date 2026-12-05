package org.latinteacher.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.latinteacher.app.R
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.FindKind
import org.latinteacher.app.exercise.ParseExercise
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
        "loc" -> R.string.case_loc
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
fun optionLabel(content: Content, kind: QuestionKind, key: String): String = when (kind) {
    QuestionKind.VOICE -> stringResource(
        when (key) {
            "pass" -> R.string.voice_pass
            "dep" -> R.string.voice_dep_option
            else -> R.string.voice_act
        }
    ).replaceFirstChar { it.uppercase() }
    QuestionKind.PARTICIPLE -> stringResource(R.string.participle_name, tenseName(key)).replaceFirstChar { it.uppercase() }
    QuestionKind.INFINITIVE -> stringResource(R.string.infinitive_name, tenseName(key)).replaceFirstChar { it.uppercase() }
    QuestionKind.DEGREE -> degreeName(key).replaceFirstChar { it.uppercase() }
    QuestionKind.COMPOUND -> stringResource(R.string.compound_tense, tenseLabel(key)).replaceFirstChar { it.uppercase() }
    QuestionKind.USE -> content.explanations["use.$key"]?.label ?: key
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
            "imp.fut" -> R.string.form_imp_fut
            "inf" -> R.string.form_inf
            "subj" -> R.string.form_subj
            else -> R.string.form_ind
        }
    )
    QuestionKind.TENSE -> tenseName(key).replaceFirstChar { it.uppercase() }
    QuestionKind.VERBAL -> stringResource(
        when (key) {
            "ger" -> R.string.verbal_ger
            "gdv" -> R.string.verbal_gdv
            "sup" -> R.string.verbal_sup
            else -> R.string.verbal_part
        }
    )
}

@Composable
fun tenseName(tense: String): String = stringResource(
    when (tense) {
        "impf" -> R.string.tense_impf
        "fut" -> R.string.tense_fut
        "perf" -> R.string.tense_perf
        "plup" -> R.string.tense_plup
        "futp" -> R.string.tense_futp
        else -> R.string.tense_pres
    }
)

@Composable
fun genderName(gender: String): String = stringResource(
    when (gender) {
        "m" -> R.string.gender_m
        "f" -> R.string.gender_f
        else -> R.string.gender_n
    }
)

@Composable
fun degreeName(degree: String): String = stringResource(
    when (degree) {
        "cmp" -> R.string.degree_cmp
        "sup" -> R.string.degree_sup
        else -> R.string.degree_pos
    }
)

/** The two words of a compound form in the order the author has them: "missus est", "est missus". */
fun compoundForm(ex: ParseExercise): String {
    val partner = ex.partner?.let(ex.sentence.tokens::getOrNull) ?: return ex.token.form
    return listOf(ex.token, partner).sortedBy { it.n }.joinToString(" ") { it.form }
}

@Composable
fun question(ex: ParseExercise): String = when (ex.kind) {
    QuestionKind.CASE -> stringResource(R.string.q_case, ex.token.form)
    QuestionKind.NUMBER -> stringResource(R.string.q_number, ex.token.form)
    QuestionKind.PERSON -> stringResource(R.string.q_person, ex.token.form)
    QuestionKind.VERB_FORM -> stringResource(R.string.q_verb_form, ex.token.form)
    QuestionKind.TENSE -> stringResource(R.string.q_tense, ex.token.form)
    QuestionKind.VOICE -> stringResource(if (ex.options.size > 2) R.string.q_voice_dep else R.string.q_voice, ex.token.form)
    QuestionKind.DEGREE -> stringResource(R.string.q_degree, ex.token.form)
    QuestionKind.COMPOUND -> stringResource(R.string.q_compound, compoundForm(ex))
    QuestionKind.PARTICIPLE -> stringResource(R.string.q_participle, ex.token.form)
    QuestionKind.INFINITIVE -> stringResource(R.string.q_infinitive, compoundForm(ex))
    QuestionKind.USE -> {
        val group = ex.answer.substringBefore(".")
        if (group in Forms.CASES) stringResource(R.string.q_use_case, ex.token.form, caseName(group))
        else if (group == "subj") stringResource(R.string.q_use_subjunctive, ex.token.form)
        else if (group == "cond") stringResource(R.string.q_use_condition, ex.token.form)
        else if (group == "gv") stringResource(R.string.q_use_verbal, ex.token.form)
        else stringResource(R.string.q_use_question)
    }
    QuestionKind.VERBAL -> stringResource(R.string.q_verbal, ex.token.form)
}

/** The question of a find-the-word exercise. */
@Composable
fun findQuestion(ex: FindExercise): String = when (ex.kind) {
    FindKind.AGREES -> stringResource(R.string.q_find_agrees, ex.sentence.tokens[ex.about!!].form)
    FindKind.OBJECT -> stringResource(R.string.q_find_object, ex.sentence.tokens[ex.about!!].form)
    FindKind.SUBJECT -> stringResource(R.string.q_find_subject, ex.sentence.tokens[ex.about!!].form)
    FindKind.CASE -> stringResource(R.string.q_find_case, caseName(ex.key!!))
    FindKind.TENSE -> stringResource(R.string.q_find_tense, tenseName(ex.key!!))
    FindKind.MOOD -> stringResource(R.string.q_find_subjunctive)
    FindKind.ANTECEDENT -> stringResource(R.string.q_find_antecedent, ex.sentence.tokens[ex.about!!].form)
}

/** "imperfect", or "imperfect subjunctive" for the key "subj.impf". */
@Composable
fun tenseLabel(key: String): String =
    if (key.startsWith("subj.")) stringResource(R.string.subjunctive_tense, tenseName(key.removePrefix("subj.")))
    else tenseName(key)

/** The tense of a finite form in words, with its mood where that is the subjunctive: "subj.impf.3sg" -> "imperfect subjunctive". */
@Composable
private fun tenseOf(formKey: String): String =
    tenseLabel((if (Forms.subjunctive(formKey)) "subj." else "") + (Forms.tense(formKey) ?: "pres"))

/** A sentence saying what form a word is: "*aquilas* is the accusative plural of *aquila* (eagle)." */
@Composable
fun describe(content: Content, t: Token): String {
    val word = content.words[t.lemma]
    val head = word?.simple ?: t.lemma
    val gloss = word?.shortGloss ?: ""
    if (t.vform == "sup") return stringResource(R.string.desc_supine, t.form, head, gloss)
    val key = t.formKey ?: return ""
    if (t.vform == "ger") return stringResource(R.string.desc_gerund, t.form, caseName(key.substringBefore(".")), head, gloss)
    if (t.vform == "gdv") return stringResource(R.string.desc_gerundive, t.form, caseName(key.substringBefore(".")),
        numberName(key.substringAfter(".")), head, gloss)
    if (key.startsWith("imp.pass.")) return stringResource(
        if (key.endsWith(".sg")) R.string.desc_imp_dep_sg else R.string.desc_imp_dep_pl, t.form, head, gloss)
    if (key.startsWith("imp.fut.")) return stringResource(
        if (key.endsWith(".sg")) R.string.desc_imp_fut_sg else R.string.desc_imp_fut_pl, t.form, head, gloss)
    val nominal = Forms.isNominal(t)
    val case = if (nominal) caseName(key.substringBefore(".")) else ""
    val number = if (nominal) numberName(key.substringAfter(".")) else ""
    return when {
        key == "inf.perf" -> stringResource(R.string.desc_inf_perf, t.form, head, gloss)
        key == "inf.pass" && t.voice == "dep" -> stringResource(R.string.desc_deponent_inf, t.form, head, gloss)
        key == "inf.pass" -> stringResource(R.string.desc_passive_inf, t.form, head, gloss)
        nominal && t.pos == "verb" -> stringResource(R.string.desc_participle, t.form, case, number, head, gloss,
            tenseName(t.tense ?: "perf"))
        t.voice == "dep" && Forms.person(key) != null -> stringResource(R.string.desc_deponent, t.form,
            tenseOf(key), personName(Forms.person(key) ?: key), head, gloss)
        nominal && t.degree != null -> stringResource(R.string.desc_degree, t.form, case, number, head, gloss, degreeName(t.degree))
        Forms.passive(key) -> stringResource(R.string.desc_tense, t.form,
            stringResource(R.string.compound_tense, tenseOf(key)), personName(Forms.person(key) ?: key), head, gloss)
        key == "inf" -> stringResource(R.string.desc_inf, t.form, head, gloss)
        key == "imp.sg" -> stringResource(R.string.desc_imp_sg, t.form, head, gloss)
        key == "imp.pl" -> stringResource(R.string.desc_imp_pl, t.form, head, gloss)
        Forms.isNominal(t) -> stringResource(R.string.desc_nominal, t.form,
            caseName(key.substringBefore(".")), numberName(key.substringAfter(".")), head, gloss)
        Forms.tense(key) == "pres" && !Forms.subjunctive(key) -> stringResource(R.string.desc_person, t.form, personName(key), head, gloss)
        else -> stringResource(R.string.desc_tense, t.form, tenseOf(key),
            personName(Forms.person(key) ?: key), head, gloss)
    }
}

/** The key of the explanation that belongs to a parse question. */
fun explainKey(kind: QuestionKind, answer: String, t: Token): String = when (kind) {
    QuestionKind.CASE -> "case.$answer"
    QuestionKind.NUMBER -> "number.$answer"
    QuestionKind.PERSON -> "person.$answer"
    QuestionKind.VERB_FORM -> Forms.explainKey(t.formKey ?: answer)
    QuestionKind.TENSE -> if (t.formKey?.let(Forms::subjunctive) == true) "subj.$answer" else "tense.$answer"
    QuestionKind.VOICE -> "voice.$answer"
    QuestionKind.DEGREE -> "degree.$answer"
    QuestionKind.COMPOUND -> "compound.$answer"
    QuestionKind.USE -> "use.$answer"
    QuestionKind.PARTICIPLE -> "part.$answer"
    QuestionKind.INFINITIVE -> "inf.$answer"
    QuestionKind.VERBAL -> if (answer == "part") "part.${t.tense ?: "perf"}" else "verbal.$answer"
}

/** The Latin words that name a class of forms by themselves. */
private val LATIN_CLASS = mapOf(
    "is" to "is, ea, id", "hic" to "hic, haec, hoc", "ille" to "ille, illa, illud", "iste" to "iste, ista, istud",
    "ipse" to "ipse, ipsa, ipsum", "idem" to "idem, eadem, idem", "uos" to "vos", "ius" to "unus, solus, totus",
    "qui" to "qui, quae, quod", "quis" to "quis, quid",
    "uolo" to "volo, velle", "nolo" to "nolo, nolle", "malo" to "malo, malle", "eo" to "eo, ire", "fero" to "fero, ferre",
    "fio" to "fio, fieri",
)

/**
 * The name of a form the review remembers: "d1.acc.pl" -> "1st declension · accusative plural",
 * "c3.fut.3sg" -> "3rd conjugation · future, 3rd person singular", "is.acc.sg.f" -> "is, ea, id · accusative
 * singular feminine".
 */
@Composable
fun itemLabel(item: String): String {
    val cls = item.substringBefore(".")
    val form = item.substringAfter(".")
    val clsName = when (cls) {
        "d1" -> stringResource(R.string.class_d1)
        "d2" -> stringResource(R.string.class_d2)
        "d3" -> stringResource(R.string.class_d3)
        "d3i" -> stringResource(R.string.class_d3i)
        "a3" -> stringResource(R.string.class_a3)
        "c1" -> stringResource(R.string.class_c1)
        "c2" -> stringResource(R.string.class_c2)
        "c3" -> stringResource(R.string.class_c3)
        "c3io" -> stringResource(R.string.class_c3io)
        "c4" -> stringResource(R.string.class_c4)
        "v" -> stringResource(R.string.class_v)
        "d4" -> stringResource(R.string.class_d4)
        "d5" -> stringResource(R.string.class_d5)
        "cmp" -> stringResource(R.string.class_cmp)
        "ppa" -> stringResource(R.string.class_ppa)
        else -> LATIN_CLASS[cls] ?: cls               // sum, possum, ego: the Latin word itself
    }
    val tense = Forms.tense(form)
    val person = Forms.person(form)
    val formName = when {
        form == "inf.pass" -> stringResource(R.string.form_name_inf_pass)
        form == "inf.perf" -> stringResource(R.string.form_name_inf_perf)
        person != null && Forms.passive(form) ->
            stringResource(R.string.tense_person, stringResource(R.string.compound_tense, tenseOf(form)), personName(person))
        form == "inf" -> stringResource(R.string.form_name_inf)
        form == "imp.sg" -> stringResource(R.string.form_name_imp_sg)
        form == "imp.pl" -> stringResource(R.string.form_name_imp_pl)
        person != null && tense != null && (tense != "pres" || Forms.subjunctive(form)) ->
            stringResource(R.string.tense_person, tenseOf(form), personName(person))
        person != null -> personName(person)
        else -> {
            val parts = form.split(".")
            val caseNumber = stringResource(R.string.case_number, caseName(parts[0]), numberName(parts.getOrElse(1) { "sg" }))
            if (parts.size > 2) stringResource(R.string.case_number, caseNumber, genderName(parts[2])) else caseNumber
        }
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
    "dep" -> stringResource(R.string.voice_dep)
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
                // "gerundive" says passive already, and a gerund is active whatever the source calls it;
                // "sup" as a verb form is the supine, not the superlative
                val voice = term(t.voice).takeIf { t.vform != "gdv" && t.vform != "ger" && t.vform != "sup" }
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
