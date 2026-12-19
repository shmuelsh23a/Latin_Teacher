package org.latinteacher.app.exercise

import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Paradigm
import org.latinteacher.app.model.Passage
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Token
import org.latinteacher.app.model.Word
import kotlin.random.Random

/**
 * Makes the exercises of a lesson from the unit's sentences, words and tables.
 *
 * Only forms the learner has met by this unit are asked about or offered as
 * answers; which unit teaches what comes from the content database.
 */
class LessonBuilder(private val content: Content, private val random: Random = Random.Default) {

    private enum class Kind { TILES, PARSE, FIND, GAP, BUILD, NAME, TRANSLATE }

    /** The unit from which a kind of form may be asked. Persons are met at once, with sum. */
    private fun unitOf(explainKey: String): Int =
        if (explainKey.startsWith("person.")) 0 else content.explanations[explainKey]?.unit ?: Int.MAX_VALUE
    private fun known(formKey: String, unit: Int): Boolean = unitOf(Forms.explainKey(formKey)) <= unit
    private fun focus(unit: Int): Set<String> = content.explanations.values.filter { it.unit == unit }.map { it.key }.toSet()

    fun build(unit: Int, lesson: Int): List<Exercise> {
        val own = content.lessonSentences(unit, lesson).shuffled(random)
        val review = content.sentences.filter { it.unit < unit && it.unit >= unit - 3 }.shuffled(random).take(2)
        val out = ArrayList<Exercise>()
        val done = HashMap<Int, MutableSet<Kind>>()
        val kinds = Kind.entries.size
        var turn = random.nextInt(kinds)

        fun add(s: Sentence): Boolean {
            val had = done.getOrPut(s.id) { HashSet() }
            for (step in 0 until kinds) {
                val kind = Kind.entries[(turn + step) % kinds]
                // a translation is asked for only before the course's own has been shown
                if (kind in had || ((kind == Kind.TILES || kind == Kind.TRANSLATE) && had.isNotEmpty())) continue
                if (kind == Kind.TRANSLATE && out.any { it is TranslateExercise }) continue      // one to a lesson: typing is slow
                val ex = when (kind) {
                    Kind.TILES -> tiles(s, unit)
                    Kind.PARSE -> parse(s, unit)
                    Kind.GAP -> gap(s, unit)
                    Kind.FIND -> find(s, unit)
                    Kind.BUILD -> buildLatin(s, unit)
                    Kind.NAME -> name(s, unit)
                    Kind.TRANSLATE -> translate(s, unit)
                } ?: continue
                out.add(ex)
                had.add(kind)
                turn = (turn + step + 1) % kinds
                return true
            }
            return false
        }

        own.forEach { add(it) }
        if (out.none { it is TilesExercise }) {
            // every lesson has one translation: it takes the place of a sentence's first exercise
            for ((i, s) in out.mapIndexedNotNull { i, ex -> sentenceOf(ex)?.let { i to it } }) {
                val ex = tiles(s, unit) ?: continue
                out[i] = ex
                done[s.id] = hashSetOf(Kind.TILES)
                break
            }
        }
        review.forEach { add(it) }
        var again = own.iterator()
        var idle = 0
        while (out.size < SENTENCE_EXERCISES && own.isNotEmpty() && idle < own.size) {
            if (!again.hasNext()) again = own.iterator()
            if (add(again.next())) idle = 0 else idle++
        }
        while (out.size > SENTENCE_EXERCISES) {
            // the lesson's one translation stays, wherever a long list of short sentences put it
            val tiles = out.count { it is TilesExercise }
            out.removeAt(out.indices.last { tiles > 1 || out[it] !is TilesExercise })
        }
        askAboutTheUnit(unit, own, out)
        askAboutVerse(unit, out)

        val tables = ArrayList<TableExercise>()
        repeat(2) { table(unit, tables.map { it.paradigm.id }.toSet())?.let(tables::add) }
        tables.getOrNull(0)?.let { out.add(minOf(1, out.size), it) }
        tables.getOrNull(1)?.let { out.add(minOf(7, out.size), it) }
        pairs(own, unit)?.let { out.add(0, it) }
        return out
    }

    /**
     * Which participle, which infinitive, deponent or not: a question of each kind the unit teaches is in
     * every lesson where one of its sentences allows it. Left to chance, a lesson on deponents asked for
     * one in a quarter of the cases. The question takes the place of another "parse the word" question,
     * on the same sentence if it can, so the lesson keeps its length and its mix.
     */
    private fun askAboutTheUnit(unit: Int, own: List<Sentence>, out: MutableList<Exercise>) {
        // an infinitive in two words, amatum esse, is asked for by itself: it is the rarer and the harder
        val wanted = kindsTaught(unit).flatMap { if (it == QuestionKind.INFINITIVE) listOf(it to true, it to false) else listOf(it to false) }
        for ((kind, two) in wanted) {
            if (out.any { it is ParseExercise && it.kind == kind && ofUnit(it, unit) && (!two || it.partner != null) }) continue
            fun ask(s: Sentence) = (if (kind == QuestionKind.USE) name(s, unit, ofUnit = true) else parse(s, unit, want = kind, two = two))
            val free = out.indices.filter { i -> out[i].let { it is ParseExercise && !ofUnit(it, unit) } }.shuffled(random)
            val same = free.firstNotNullOfOrNull { i -> ask((out[i] as ParseExercise).sentence)?.let { i to it } }
            if (same != null) {
                out[same.first] = same.second
                continue
            }
            val used = out.mapNotNull { sentenceOf(it)?.id }.toSet()
            val fresh = own.filter { it.id !in used }.firstNotNullOfOrNull(::ask) ?: continue
            val at = free.firstOrNull() ?: out.indices.lastOrNull { i ->
                out[i].let { it !is TilesExercise && it !is TranslateExercise && !(it is ParseExercise && ofUnit(it, unit)) }
            } ?: continue
            out[at] = fresh
        }
    }

    /** The kinds of question that belong to what this unit teaches and that only some sentences allow. */
    private fun kindsTaught(unit: Int): List<QuestionKind> {
        val topics = (focus(unit) + focus(unit - 1).filter { it.startsWith("inf.") }).map { it.substringBefore(".") }.toSet()
        return listOf("part" to QuestionKind.PARTICIPLE, "inf" to QuestionKind.INFINITIVE, "voice" to QuestionKind.VOICE,
            "compound" to QuestionKind.COMPOUND, "degree" to QuestionKind.DEGREE, "use" to QuestionKind.USE,
            "subj" to QuestionKind.VERB_FORM, "imp" to QuestionKind.VERB_FORM, "verbal" to QuestionKind.VERBAL)
            .filter { it.first in topics }.map { it.second }.distinct()
    }

    /**
     * Is this a question on what the unit itself teaches? The infinitives count for one unit more:
     * they are taught in one unit and mostly met in the next, in indirect statement.
     */
    private fun ofUnit(ex: ParseExercise, unit: Int): Boolean {
        val focus = focus(unit)
        return when (ex.kind) {
            QuestionKind.PARTICIPLE -> "part.${ex.answer}" in focus
            QuestionKind.INFINITIVE -> "inf.${ex.answer}" in focus || "inf.${ex.answer}" in focus(unit - 1)
            QuestionKind.VOICE -> ex.answer != "act" && "voice.${ex.answer}" in focus
            QuestionKind.COMPOUND -> "compound.${ex.answer}" in focus
            QuestionKind.DEGREE -> "degree.${ex.answer}" in focus
            QuestionKind.USE -> "use.${ex.answer}" in focus
            // which mood, asked of a subjunctive in the tense this unit teaches, or of an imperative it teaches
            QuestionKind.VERB_FORM -> ex.answer !in PLAIN_FORMS && ex.token.formKey?.let(Forms::explainKey) in focus
            QuestionKind.VERBAL -> "verbal.${ex.answer}" in focus
            else -> false
        }
    }

    private fun sentenceOf(ex: Exercise): Sentence? = when (ex) {
        is ParseExercise -> ex.sentence
        is GapExercise -> ex.sentence
        is TilesExercise -> ex.sentence
        is FindExercise -> ex.sentence
        is BuildExercise -> ex.sentence
        is TranslateExercise -> ex.sentence
        is ScanExercise -> ex.sentence
        is SyllableExercise -> ex.sentence
        else -> null
    }

    // ---------------------------------------------------------------- verse

    /**
     * Verse. A lesson of the unit that teaches long and short syllables has four questions on them; a lesson
     * of a unit that teaches a metre has three lines to scan and one syllable; any later lesson on verse has
     * one of each. Each takes the place of a question on a form, on the same sentence, so the lesson keeps
     * its length. A lesson with no verse in it is left as it is.
     */
    private fun askAboutVerse(unit: Int, out: MutableList<Exercise>) {
        if (out.none { sentenceOf(it)?.verse?.isNotEmpty() == true }) return
        val focus = focus(unit)
        var syllables = if (focus.any { it.startsWith("syll.") }) 4 else 1
        var scans = if (focus.any { it.startsWith("scan.") }) 3 else 1
        val free = out.indices.filter { i ->
            out[i].let { it is ParseExercise || it is GapExercise || it is FindExercise || it is BuildExercise } &&
                sentenceOf(out[i])!!.verse.isNotEmpty()
        }.shuffled(random)
        val scanned = HashSet<Int>()
        val asked = HashSet<Int>()
        for (i in free) {
            if (scans == 0 && syllables == 0) break
            val s = sentenceOf(out[i])!!
            val ex = (if (scans > 0 && s.id !in scanned) scan(s, unit)?.also { scans--; scanned += s.id } else null)
                ?: (if (syllables > 0 && s.id !in asked) syllable(s, unit)?.also { syllables--; asked += s.id } else null)
                ?: continue
            out[i] = ex
        }
    }

    /** "Is this syllable short, or what makes it long?", once the unit on long and short syllables is reached. */
    fun syllable(s: Sentence, unit: Int, rule: String? = null): SyllableExercise? {
        if (s.verse.isEmpty() || unitOf("syll.pos") > unit) return null
        val all = s.verse.flatMapIndexed { l, line ->
            line.syllables.mapIndexedNotNull { i, syllable -> SYLLABLE_ANSWERS[syllable.code]?.let { Triple(l, i, it) } }
        }.filter { rule == null || it.third.first() == rule }           // the review asks for one rule
        if (all.isEmpty()) return null
        // the four answers come up about equally often, though most syllables are short or long by position
        val (l, i, answers) = all.groupBy { it.third.first() }.values.toList().random(random).random(random)
        return SyllableExercise(s, l, i, SYLLABLE_OPTIONS, answers)
    }

    /** "Scan the line", once its metre has been taught. In the unit on the pentameter it is mostly the pentameter. */
    fun scan(s: Sentence, unit: Int, metre: String? = null): ScanExercise? {
        val lines = s.verse.indices.filter { unitOf(if (s.verse[it].metre == "pentameter") "scan.pent" else "scan.hex") <= unit }
            .filter { metre == null || (s.verse[it].metre == "pentameter") == (metre == "pent") }    // the review asks for one metre
        if (lines.isEmpty()) return null
        val pentameters = lines.filter { s.verse[it].metre == "pentameter" }
        val line = if (pentameters.isNotEmpty() && "scan.pent" in focus(unit) && random.nextInt(3) > 0) pentameters.random(random)
            else lines.random(random)
        return ScanExercise(s, line)
    }

    // ---------------------------------------------------------------- translate freely

    /**
     * The learner writes the English. Not in Stage 1, where the tiles still carry the words, and not
     * for a sentence too long to type on a phone.
     */
    fun translate(s: Sentence, unit: Int): TranslateExercise? {
        val stage = content.units.getOrNull(unit)?.stage ?: return null
        if (stage < TRANSLATE_FROM_STAGE || s.tokens.size !in 3..TRANSLATE_WORDS) return null
        return TranslateExercise(s)
    }

    // ---------------------------------------------------------------- questions on a passage

    /** The questions on a passage, each with its answers in a fresh order. */
    fun passageQuestions(passage: Passage): List<PassageExercise> =
        passage.questions.map { PassageExercise(passage, it, it.options.shuffled(random)) }

    // ---------------------------------------------------------------- placement test

    /**
     * Questions on what one stage teaches, each from a different unit of it as far as they go round,
     * and each asking what that unit taught where its sentence allows. All are answered with one tap.
     */
    fun placement(stage: Int, count: Int = PLACEMENT_QUESTIONS): List<Exercise> {
        val units = content.units.filter { it.stage == stage }.shuffled(random)
        if (units.isEmpty()) return emptyList()
        val out = ArrayList<Exercise>()
        val used = HashSet<Int>()
        var tries = 0
        while (out.size < count && tries < count * 25) {
            val unit = units[tries % units.size].n
            tries++
            val s = content.sentences.filter { it.unit == unit && it.id !in used }.randomOrNull(random) ?: continue
            // of a line of verse the test asks what the stage teaches: its syllables and its scansion
            val ex = when (out.size % 3) {
                0 -> parse(s, unit)
                1 -> syllable(s, unit) ?: gap(s, unit) ?: parse(s, unit)
                else -> scan(s, unit) ?: name(s, unit) ?: find(s, unit) ?: parse(s, unit)
            } ?: continue
            used += s.id
            out += ex
        }
        return out
    }

    // ---------------------------------------------------------------- parse the word

    /**
     * [only]: ask about this word and no other. [want]: only a question of this kind on what the unit
     * teaches; with [two], only about a form in two words.
     */
    fun parse(s: Sentence, unit: Int, only: Int? = null, want: QuestionKind? = null, two: Boolean = false): ParseExercise? {
        val focus = focus(unit) + focus(unit - 1).filter { it.startsWith("inf.") }
        val knownCases = Forms.CASES.filter { unitOf("case.$it") <= unit }
        val formsTaught = unitOf("mood.imp") <= unit
        val knownTenses = Forms.TENSES.filter { it == "pres" || unitOf("tense.$it") <= unit }
        val candidates = ArrayList<Pair<ParseExercise, Int>>()
        val degreesTaught = unitOf("degree.cmp") <= unit
        for ((i, t) in s.tokens.withIndex()) {
            if (only != null && i != only) continue
            if (degreesTaught && t.degree != null && (t.pos == "adj" || t.pos == "adv")) {
                candidates += ParseExercise(s, i, QuestionKind.DEGREE, DEGREES, t.degree) to
                    (3 + if ("degree.${t.degree}" in focus) 4 else 0)
            } else if (degreesTaught && t.pos == "adj" && t.item?.substringBefore(".") in PLAIN_ADJECTIVES) {
                // a positive now and then, and only one whose form the tables confirm
                candidates += ParseExercise(s, i, QuestionKind.DEGREE, DEGREES, "pos") to 1
            }
            if (t.vform in VERBALS && unitOf("verbal.ger") <= unit) {
                // amandi, amandus, amatum, amatu: which of the forms made from a verb. A participle is asked now
                // and then, so that "participle" is not always the wrong answer
                val options = VERBALS.filter { it == "part" || unitOf("verbal.$it") <= unit }
                if (t.vform in options) {
                    candidates += ParseExercise(s, i, QuestionKind.VERBAL, options, t.vform!!) to
                        (if (t.vform == "part") 1 else 3 + if ("verbal.${t.vform}" in focus) 4 else 0)
                }
            }
            val key = t.formKey ?: continue
            if (!known(key, unit)) continue
            val partner = t.linkTo?.takeIf { t.link == "aux" }?.let(s.tokens::getOrNull)
            val compound = partner?.formKey?.let(Forms::compound)
            if (compound != null && unitOf("compound.$compound") <= unit) {
                // missus est: what the two words are together. missus sit: asked beside the indicative it looks like
                val options = if (compound.startsWith("subj.")) SUBJUNCTIVE_COMPOUNDS else COMPOUNDS
                candidates += ParseExercise(s, i, QuestionKind.COMPOUND, options, compound, partner.n) to
                    (4 + if ("compound.$compound" in focus) 5 else 0)
            }
            if (t.vform == "part" && t.tense in PARTICIPLES && unitOf("part.pres") <= unit) {
                // amans, amatus, amaturus: which participle
                val options = PARTICIPLES.filter { unitOf("part.$it") <= unit }
                if (t.tense in options && options.size >= 2) {
                    candidates += ParseExercise(s, i, QuestionKind.PARTICIPLE, options, t.tense!!) to
                        (3 + if ("part.${t.tense}" in focus) 4 else 0)
                }
                if (partner?.formKey == "inf" && unitOf("inf.perf") <= unit) {
                    // missum esse, missurum esse: an infinitive in two words
                    val answer = if (t.tense == "fut") "fut" else "perf"
                    candidates += ParseExercise(s, i, QuestionKind.INFINITIVE, INFINITIVES, answer, partner.n) to
                        (4 + if ("inf.$answer" in focus) 5 else 0)
                }
            }
            if (Forms.isNominal(t)) {
                val case = key.substringBefore(".")
                val number = key.substringAfter(".")
                if (knownCases.size >= 2 && case in knownCases) {
                    val others = knownCases.filter { it != case }.shuffled(random).take(3)
                    val options = Forms.CASES.filter { it == case || it in others }
                    candidates += ParseExercise(s, i, QuestionKind.CASE, options, case) to
                        (2 + if ("case.$case" in focus) 4 else 0)
                }
                // a gerund has no plural: there is nothing to ask
                if (t.vform != "ger") {
                    candidates += ParseExercise(s, i, QuestionKind.NUMBER, listOf("sg", "pl"), number) to
                        (1 + if ("number.$number" in focus) 2 else 0)
                }
            } else {
                val form = Forms.verbForm(key)
                val person = Forms.person(key)
                val tense = Forms.tense(key)
                if ((form == "ind" || form == "subj") && person != null && tense != null) {
                    candidates += ParseExercise(s, i, QuestionKind.PERSON, Forms.PERSONS, person) to
                        (2 + if ("person.$person" in focus) 3 else 0)
                    // est beside a participle is half of a perfect: its own tense is not asked
                    val auxiliary = s.tokens.any { it.link == "aux" && it.linkTo == i }
                    if (form == "subj") {
                        // amet, amaret, amaverit, amavisset: among the tenses the subjunctive has
                        val tenses = Forms.SUBJUNCTIVE_TENSES.filter { unitOf("subj.$it") <= unit }
                        if (tenses.size >= 2 && !auxiliary) {
                            candidates += ParseExercise(s, i, QuestionKind.TENSE, tenses, tense) to
                                (2 + if ("subj.$tense" in focus) 5 else 0)
                        }
                    } else if (knownTenses.size >= 2 && !auxiliary) {
                        candidates += ParseExercise(s, i, QuestionKind.TENSE, knownTenses, tense) to
                            (2 + (if ("tense.$tense" in focus) 5 else 0) + (if (focus.any { it.startsWith("tense.") }) 1 else 0))
                    }
                    if (unitOf("voice.pass") <= unit && t.lemma !in NO_VOICE) {
                        // sequitur has the endings of the passive and the meaning of the active: a third answer
                        val deponents = unitOf("voice.dep") <= unit
                        val voice = if (t.voice == "dep") "dep" else if (Forms.passive(key)) "pass" else "act"
                        if (voice != "dep" || deponents) {
                            val options = if (deponents) listOf("act", "pass", "dep") else listOf("act", "pass")
                            candidates += ParseExercise(s, i, QuestionKind.VOICE, options, voice) to
                                (1 + (if (voice != "act") 2 else 0) + (if ("voice.$voice" in focus) 4 else 0))
                        }
                    }
                }
                val auxiliaryInfinitive = s.tokens.any { it.link == "aux" && it.linkTo == i }
                if (form == "inf" && unitOf("inf.perf") <= unit && !auxiliaryInfinitive) {
                    // amare, amari or amavisse: which infinitive
                    val answer = if (key == "inf.perf") "perf" else "pres"
                    candidates += ParseExercise(s, i, QuestionKind.INFINITIVE, INFINITIVES, answer) to
                        (2 + if ("inf.$answer" in focus) 4 else 0)
                }
                if (formsTaught) {
                    val moods = unitOf("subj.pres") <= unit
                    val options = listOf("ind", "subj", "imp", "imp.fut", "inf")
                        .filter { (it != "inf" || unitOf("vform.inf") <= unit) && (it != "subj" || moods) &&
                            (it != "imp.fut" || unitOf("imp.fut") <= unit) }
                    // once the subjunctive is known, telling it from the indicative is asked of both
                    candidates += ParseExercise(s, i, QuestionKind.VERB_FORM, options, form) to
                        (1 + (if (Forms.explainKey(key) in focus) 5 else 0) + (if (moods && form in MOODS) 1 else 0))
                }
            }
        }
        return weighted(if (want == null) candidates else candidates.filter {
            it.first.kind == want && ofUnit(it.first, unit) && (!two || it.first.partner != null)
        })
    }

    // ---------------------------------------------------------------- name the use

    /**
     * "What is the ablative doing here?": asked of a word whose use was marked by hand. The other answers
     * are uses of the same case the learner has been taught.
     */
    fun name(s: Sentence, unit: Int, only: Int? = null, ofUnit: Boolean = false): ParseExercise? {
        val candidates = ArrayList<Pair<ParseExercise, Int>>()
        for ((i, t) in s.tokens.withIndex()) {
            if (only != null && i != only) continue
            val use = t.use ?: continue
            if (unitOf("use.$use") > unit) continue
            val group = use.substringBefore(".")
            val others = content.explanations.values
                .filter { it.key.startsWith("use.$group.") && it.unit <= unit && it.key != "use.$use" }
                .map { it.key.removePrefix("use.") }
            if (others.isEmpty()) continue
            val options = (others.shuffled(random).take(3) + use).sorted()
            candidates += ParseExercise(s, i, QuestionKind.USE, options, use) to (1 + if ("use.$use" in focus(unit)) 3 else 0)
        }
        return weighted(if (ofUnit) candidates.filter { ofUnit(it.first, unit) } else candidates)
    }

    // ---------------------------------------------------------------- fill the gap

    fun gap(s: Sentence, unit: Int, only: Int? = null): GapExercise? {
        val focus = focus(unit)
        val candidates = ArrayList<Pair<GapExercise, Int>>()
        for ((i, t) in s.tokens.withIndex()) {
            if (only != null && i != only) continue
            val key = t.formKey ?: continue
            if (!known(key, unit)) continue
            val wrong = t.options.filter { it.unit <= unit && it.form != t.form }.distinctBy { it.form }
            if (wrong.size < 2) continue
            // A verb has dozens of forms: two of the wrong ones differ from the answer in one thing only.
            val (near, far) = wrong.shuffled(random).partition { Forms.isNominal(t) || Forms.near(it.key, key) }
            val picked = (near.take(2) + far + near.drop(2)).take(3).map { it.form }
            val options = (picked + t.form).shuffled(random)
            candidates += GapExercise(s, i, options, t.form) to (1 + if (Forms.explainKey(key) in focus) 4 else 0)
        }
        return weighted(candidates)
    }

    // ---------------------------------------------------------------- find the word

    /**
     * A question answered by tapping a word. Only asked where no other word of the sentence could be
     * meant: every accusative is an object, every word in the case asked for is one the course drills.
     */
    fun find(s: Sentence, unit: Int): FindExercise? {
        val tokens = s.tokens
        if (tokens.size < 3) return null
        val focus = focus(unit)
        fun usable(t: Token): Boolean = t.formKey?.let { known(it, unit) } == true
        val candidates = ArrayList<Pair<FindExercise, Int>>()

        for (t in tokens) {
            val noun = t.linkTo?.let(tokens::getOrNull) ?: continue
            if (t.link == "agr" && usable(t) && usable(noun)) {
                candidates += FindExercise(s, FindKind.AGREES, t.n, null, setOf(noun.n)) to
                    (3 + if (Forms.explainKey(t.formKey!!) in focus) 2 else 0)
            }
        }
        for (t in tokens) {
            val antecedent = t.linkTo?.takeIf { t.link == "ant" }?.let(tokens::getOrNull) ?: continue
            if (usable(antecedent)) candidates += FindExercise(s, FindKind.ANTECEDENT, t.n, null, setOf(antecedent.n)) to 5
        }
        for ((link, kind, case) in listOf(Triple("obj", FindKind.OBJECT, "acc"), Triple("subj", FindKind.SUBJECT, "nom"))) {
            val byVerb = tokens.filter { it.link == link && it.linkTo != null && usable(it) }.groupBy { it.linkTo!! }
            if (byVerb.size != 1) continue
            val (verb, heads) = byVerb.entries.first()
            val answers = heads.map { it.n }.toMutableSet()
            answers += tokens.filter { it.link == "agr" && it.linkTo in answers }.map { it.n }   // its adjective is part of it
            if (tokens.any { it.case == case && it.n !in answers }) continue
            candidates += FindExercise(s, kind, verb, null, answers) to (3 + if ("case.$case" in focus) 3 else 0)
        }

        val nominal = tokens.filter { Forms.isNominal(it) && usable(it) }
        val byCase = nominal.groupBy { it.formKey!!.substringBefore(".") }
        if (byCase.size >= 2) {
            for ((case, words) in byCase) {
                if (tokens.any { it.case == case && it !in words }) continue
                candidates += FindExercise(s, FindKind.CASE, null, case, words.map { it.n }.toSet()) to
                    (1 + if ("case.$case" in focus) 4 else 0)
            }
        }

        val finite = tokens.filter { it.pos == "verb" && it.vform == "fin" }
        val verbs = finite.filter { t -> usable(t) && Forms.person(t.formKey!!) != null }
        val byTense = verbs.groupBy { Forms.tense(it.formKey!!)!! }
        val subjunctive = verbs.filter { Forms.subjunctive(it.formKey!!) }
        val plain = verbs.size == finite.size && tokens.none { it.link == "aux" }
        // "the imperfect" is the indicative: a sentence with a subjunctive is asked for its subjunctive instead
        if (byTense.size >= 2 && plain && subjunctive.isEmpty()) {
            for ((tense, words) in byTense) {
                candidates += FindExercise(s, FindKind.TENSE, null, tense, words.map { it.n }.toSet()) to
                    (2 + if ("tense.$tense" in focus) 5 else 0)
            }
        }
        if (plain && subjunctive.isNotEmpty() && subjunctive.size < verbs.size) {
            candidates += FindExercise(s, FindKind.MOOD, null, "subj", subjunctive.map { it.n }.toSet()) to
                (2 + if (subjunctive.any { Forms.explainKey(it.formKey!!) in focus }) 5 else 0)
        }
        // The word asked about cannot be tapped. Where every other word is right ("nuptias specto novas",
        // asked for the object of "specto"), no answer would be wrong and the question would ask nothing.
        candidates.removeAll { (ex, _) -> tokens.all { it.n in ex.answers || it.n == ex.about } }
        return weighted(candidates)
    }

    // ---------------------------------------------------------------- build the Latin

    /**
     * The sentence as tiles, with a wrong form of one or two of its words among them.
     * None is made when no wrong form can be offered: putting the right words in order proves little,
     * since Latin order is free.
     */
    fun buildLatin(s: Sentence, unit: Int): BuildExercise? {
        val tokens = s.tokens
        if (tokens.size !in 3..7) return null
        fun tile(form: String, t: Token): String =
            if (t.n == 0 && content.words[t.lemma]?.proper != true) form.lowercase() else form
        val words = tokens.map { tile(it.form, it) }
        val taken = words.map { it.lowercase() }.toMutableSet()
        val focus = focus(unit)
        val traps = LinkedHashMap<String, Int>()
        val order = tokens.filter { t -> t.formKey?.let { known(it, unit) } == true }
            .shuffled(random)
            .sortedByDescending { Forms.explainKey(it.formKey!!) in focus }
        for (t in order) {
            if (traps.size == TRAPS) break
            val wrong = t.options.filter { it.unit <= unit && it.form.lowercase() !in taken }
            if (wrong.isEmpty()) continue
            val near = wrong.filter { Forms.isNominal(t) || Forms.near(it.key, t.formKey!!) }
            val pick = tile(near.ifEmpty { wrong }.random(random).form, t)
            traps[pick] = t.n
            taken += pick.lowercase()
        }
        if (traps.isEmpty()) return null
        return BuildExercise(s, words, (words + traps.keys).shuffled(random), traps)
    }

    // ---------------------------------------------------------------- build the translation

    fun tiles(s: Sentence, unit: Int): TilesExercise? {
        if (s.tiles.size < 3) return null
        val have = s.tiles.map { it.lowercase() }.toSet()
        val pool = content.sentences.asSequence()
            .filter { it.unit <= unit && it.id != s.id }
            .flatMap { it.tiles }
            .filter { it.lowercase() !in have }
            .distinctBy { it.lowercase() }
            .toList()
        val extra = pool.shuffled(random).take(if (s.tiles.size <= 4) 4 else 3)
        return TilesExercise(s, (s.tiles + extra).shuffled(random))
    }

    // ---------------------------------------------------------------- match pairs

    fun pairs(sentences: List<Sentence>, unit: Int): PairsExercise? {
        val words = sentences.asSequence()
            .flatMap { it.tokens }
            .mapNotNull { content.words[it.lemma] }
            .filter { !it.proper && !it.simple.startsWith("-") }
            .distinctBy { it.lemma }
            .toList()
            .shuffled(random)
            .sortedByDescending { it.unit == unit }          // this unit's new words first
        return pairsOf(words)
    }

    /** A board from the first of these words that can share one. */
    fun pairsOf(words: List<Word>): PairsExercise? {
        val chosen = ArrayList<Word>()
        for (w in words) {
            // No two meanings on the board may share a word ("now" and "now, already"): either would fit.
            val meanings = meanings(w)
            if (chosen.none { it.simple == w.simple || meanings(it).any { m -> m in meanings } }) chosen.add(w)
            if (chosen.size == PAIRS) break
        }
        if (chosen.size < 4) return null
        val pairs = chosen.associate { it.simple to it.shortGloss }
        return PairsExercise(pairs.keys.shuffled(random), pairs.values.shuffled(random), pairs,
            chosen.associate { it.simple to it.lemma })
    }

    private fun meanings(w: Word): Set<String> =
        w.shortGloss.lowercase().split(",").map { it.trim().removePrefix("to ").removePrefix("a ").removePrefix("the ") }.toSet()

    // ---------------------------------------------------------------- paradigm table

    /** The cells of a table the learner can be asked for at this unit. */
    fun drillable(p: Paradigm, unit: Int): List<CellRef> {
        if (p.unit > unit) return emptyList()
        val out = ArrayList<CellRef>()
        for ((r, row) in p.rows.withIndex()) {
            val case = rowCase(row.label)
            if (case != null && unitOf("case.$case") > unit) continue
            for (c in row.cells.indices) out.add(CellRef(r, c))
        }
        return out
    }

    private fun rowCase(label: String): String? {
        val low = label.lowercase()
        return CASE_NAMES.entries.firstOrNull { low.startsWith(it.key) }?.value
    }

    fun table(unit: Int, exclude: Set<String> = emptySet()): TableExercise? {
        val focusCases = focus(unit).filter { it.startsWith("case.") }.map { it.substringAfter(".") }
        val candidates = content.paradigms.values
            .filter { it.id !in exclude }
            .map { it to drillable(it, unit) }
            .filter { (p, cells) -> cells.map { p.rows[it.row].cells[it.col].word }.distinct().size >= 2 }
            .map { (p, cells) ->
                val hasFocus = cells.any { rowCase(p.rows[it.row].label) in focusCases }
                (p to cells) to when {
                    p.unit == unit -> 12
                    hasFocus -> 4
                    p.unit >= unit - 2 -> 2
                    else -> 1
                }
            }
        val (p, cells) = weighted(candidates) ?: return null
        val focusCells = cells.filter { rowCase(p.rows[it.row].label) in focusCases }
        return tableOf(p, cells, listOfNotNull(focusCells.shuffled(random).firstOrNull()))
    }

    /** A table exercise that blanks [must] and fills up to three blanks from [cells]. */
    fun tableOf(p: Paradigm, cells: List<CellRef>, must: List<CellRef> = emptyList()): TableExercise {
        val blanks = ArrayList(must.take(BLANKS))
        for (c in cells.shuffled(random)) {
            if (blanks.size == BLANKS) break
            if (c !in blanks) blanks.add(c)
        }
        blanks.sortWith(compareBy({ it.col }, { it.row }))
        val answers = blanks.map { p.rows[it.row].cells[it.col].word }
        val others = p.rows.flatMap { it.cells }.map { it.word }.distinct().filter { it !in answers }
        val bank = (answers + others.shuffled(random).take(2)).shuffled(random)
        return TableExercise(p, blanks, bank)
    }

    /** Several rounds on one table, for the table drill. */
    fun drill(p: Paradigm, unit: Int, rounds: Int = DRILL_ROUNDS): List<TableExercise> {
        val cells = drillable(p, maxOf(unit, p.unit))
        if (cells.isEmpty()) return emptyList()
        val out = ArrayList<TableExercise>()
        var waiting = cells.shuffled(random)
        repeat(rounds) {
            // every cell is asked once before any is asked twice
            if (waiting.isEmpty()) waiting = cells.shuffled(random)
            val must = waiting.take(BLANKS)
            waiting = waiting.drop(BLANKS)
            out.add(tableOf(p, cells, must))
        }
        return out
    }

    private fun <T> weighted(candidates: List<Pair<T, Int>>): T? {
        val total = candidates.sumOf { it.second }
        if (total <= 0) return null
        var roll = random.nextInt(total)
        for ((value, weight) in candidates) {
            roll -= weight
            if (roll < 0) return value
        }
        return candidates.last().first
    }

    companion object {
        const val SENTENCE_EXERCISES = 9
        const val PAIRS = 5
        const val BLANKS = 3
        const val TRAPS = 2
        const val DRILL_ROUNDS = 5
        const val TRANSLATE_FROM_STAGE = 2
        const val TRANSLATE_WORDS = 9
        /** The placement test: this many questions on a stage, and this many right to pass it. */
        const val PLACEMENT_QUESTIONS = 8
        const val PLACEMENT_PASS = 6
        val DEGREES = listOf("pos", "cmp", "sup")
        private val PLAIN_ADJECTIVES = setOf("d1", "d2", "a3")
        /** The tenses offered for a participle with a form of sum; "pres" is the tempting wrong answer for missus est. */
        val COMPOUNDS = listOf("pres", "perf", "plup", "futp")
        val SUBJUNCTIVE_COMPOUNDS = listOf("perf", "subj.perf", "plup", "subj.plup")
        val MOODS = listOf("ind", "subj")
        /** The verb forms every learner knows before the subjunctive: a question on one of them belongs to no unit. */
        val PLAIN_FORMS = listOf("ind", "inf")
        /** The forms made from a verb that decline or stand as nouns: gerund, gerundive, participle, supine. */
        val VERBALS = listOf("ger", "gdv", "part", "sup")
        val PARTICIPLES = listOf("pres", "perf", "fut")
        val INFINITIVES = listOf("pres", "perf", "fut")
        /** What can be said of a syllable: it is short, or long by a diphthong, by position, or by its vowel. */
        val SYLLABLE_OPTIONS = listOf("short", "diph", "pos", "nat")
        /** The right answers for each kind of syllable the content marks; the other kinds are not asked about. */
        private val SYLLABLE_ANSWERS = mapOf('S' to setOf("short"), 'D' to setOf("diph"), 'P' to setOf("pos"),
            'B' to setOf("pos", "nat"), 'N' to setOf("nat"))
        /** Verbs of which "active or passive?" is not a fair question. */
        private val NO_VOICE = setOf("sum", "possum", "fio")
        private val CASE_NAMES = mapOf(
            "nominative" to "nom", "genitive" to "gen", "dative" to "dat",
            "accusative" to "acc", "ablative" to "abl", "vocative" to "voc", "locative" to "loc",
        )
    }
}
