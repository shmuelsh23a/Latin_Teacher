package org.latinteacher.app.ui

import org.json.JSONArray
import org.json.JSONObject
import org.latinteacher.app.exercise.BuildExercise
import org.latinteacher.app.exercise.CellRef
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.FindKind
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.PassageExercise
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.exercise.TranslateExercise
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Sentence

/**
 * A lesson in hand, written down as a short text and read back.
 *
 * Android may end the app while it is in the background and start it afresh when the learner comes back;
 * the learner may close it, or restart the phone, or an update may replace it. Nothing of the lesson
 * survives any of these but this text, which [AppViewModel] hands to Android to keep and writes to a file
 * of its own ([LessonFile]). Sentences, tables and passages are named by their ids. What an exercise was
 * made of by chance (its answers, its tiles, their order) is written out, so that the learner finds the
 * same exercise, with what they had entered.
 *
 * This is not the record of progress. A lesson is counted, and earns its points, once, when it is finished;
 * each answer is remembered for review as it is given, as it always was, whether the lesson is taken up
 * again or not. A note that cannot be read back makes [read] return null, and the app opens on the path as
 * it did before lessons were kept.
 *
 * The note outlives the version of the app that wrote it. Two things keep a later version from showing one
 * sentence under another's number, or an exercise with another's answer. The note names the course it was
 * begun in ([Content.stamp]) and is read in no other: an update that changed the course loses the lesson
 * in hand, once. And it names its [FORMAT]: **whoever changes what an exercise or an answer is made of,
 * what a field written here means, or how the course is read from an unchanged database (the order of a
 * sentence's words, a verse's lines and syllables, a table's rows and cells: the note counts in these),
 * raises it**, and the older notes are then left unread. A note that is read and then cannot be shown would
 * end the app; [AppViewModel] therefore tries a note from the phone once and takes it away first.
 */
internal object KeptLesson {
    /** Raised when what is written changes its meaning: an older note is then left unread. */
    private const val FORMAT = 2

    /**
     * No note is kept that is longer than this, in characters. Android gives an app about a megabyte for
     * all it keeps, and the note of a session as it starts is under three thousand characters; only a very
     * long lesson of misses or a very long translation typed in could come near.
     */
    const val LONGEST = 100_000

    class Kept(val stack: List<Screen>, val session: LessonSession)

    /**
     * [stack] ends with the lesson, and [course] is the stamp of the course it is a lesson of. Only what is
     * still to be answered is written: the exercises behind are done.
     */
    fun write(stack: List<Screen>, s: LessonSession, course: String): String = JSONObject().apply {
        put("format", FORMAT)
        put("course", course)
        put("stack", JSONArray(stack.mapNotNull(::screenName)))
        put("activity", s.activity.name)
        put("unit", s.unit)
        put("lesson", s.lesson)
        put("firstTime", s.firstTime)
        put("label", s.label)
        s.passage?.let { put("passage", it) }
        put("firstStage", s.firstStage)
        put("stage", s.stage)
        put("total", s.total)
        put("stageRight", s.stageRight)
        put("stageWrong", s.stageWrong)
        put("right", s.right)
        put("asked", s.asked)
        put("completed", s.completed)
        put("mistakes", s.mistakes)
        put("queue", JSONArray(s.queue.drop(s.position).map(::exercise)))
        s.entered?.let { put("answer", answer(it)) }
    }.toString()

    fun read(text: String, content: Content): Kept? = try {
        val o = JSONObject(text)
        // another course may have another sentence under the same number, or another answer to the same question
        require(o.getInt("format") == FORMAT && o.getString("course") == content.stamp)
        val exercises = o.getJSONArray("queue").objects().map { exercise(it, content) }
        require(exercises.isNotEmpty())
        val activity = Activity.valueOf(o.getString("activity"))
        val unit = o.getInt("unit")
        require(unit in content.units.indices)
        val lesson = o.getInt("lesson")
        require(activity != Activity.LESSON || lesson in 0 until content.units[unit].lessons)
        val session = LessonSession(
            activity, unit, lesson, exercises,
            firstTime = o.getBoolean("firstTime"),
            label = o.getString("label"),
            passage = if (o.has("passage")) o.getString("passage") else null,
            stage = o.getInt("stage"),
            total = o.getInt("total"),
            firstStage = o.getInt("firstStage"),
        )
        session.stageRight = o.getInt("stageRight")
        session.stageWrong = o.getInt("stageWrong")
        session.right = o.getInt("right")
        session.asked = o.getInt("asked")
        session.completed = o.getInt("completed")
        session.mistakes = o.getInt("mistakes")
        require(listOf(session.stageRight, session.stageWrong, session.right, session.asked, session.completed,
            session.mistakes).all { it >= 0 })
        if (o.has("answer")) session.enter(answer(o.getJSONObject("answer"), exercises.first()))
        Kept(stack(o.getJSONArray("stack"), content) ?: stackFor(activity, unit), session)
    } catch (e: Exception) {
        null    // not a note this version wrote, or the course no longer has what it names
    }

    // ---- the screens under the lesson ------------------------------------------------------------

    private fun screenName(s: Screen): String? = when (s) {
        Screen.Path -> "path"
        Screen.Practice -> "practice"
        Screen.Library -> "library"
        Screen.Reference -> "reference"
        is Screen.UnitDetail -> "unit:${s.unit}"
        is Screen.Cards -> "cards:${s.unit}"
        Screen.Lesson -> "lesson"
        Screen.Profile -> "profile"
        Screen.Sources -> "sources"
        Screen.Privacy -> "privacy"
        is Screen.Reader -> "reader:${s.passage}"
        is Screen.RefCard -> "refcard:${s.unit}:${s.card}"
        Screen.Placement -> "placement"
        // the end of a lesson or a test: a lesson is never opened from one
        is Screen.LessonDone, is Screen.PlacementDone -> null
    }

    /** The screens as they lay, or null when one of them cannot be shown any more. */
    private fun stack(names: JSONArray, content: Content): List<Screen>? {
        val out = ArrayList<Screen>()
        for (name in names.strings()) {
            val rest = name.substringAfter(':', "")
            out += when (name.substringBefore(':')) {
                "path" -> Screen.Path
                "practice" -> Screen.Practice
                "library" -> Screen.Library
                "reference" -> Screen.Reference
                "unit" -> Screen.UnitDetail(rest.toIntOrNull()?.takeIf { it in content.units.indices } ?: return null)
                "cards" -> Screen.Cards(rest.toIntOrNull()?.takeIf { it in content.units.indices } ?: return null)
                "lesson" -> Screen.Lesson
                "profile" -> Screen.Profile
                "sources" -> Screen.Sources
                "privacy" -> Screen.Privacy
                "reader" -> Screen.Reader(rest.takeIf { id -> content.passages.any { it.id == id } } ?: return null)
                "refcard" -> {
                    val unit = rest.substringBefore(':').toIntOrNull() ?: return null
                    val card = rest.substringAfter(':').toIntOrNull() ?: return null
                    if (card !in content.cards[unit].orEmpty().indices) return null
                    Screen.RefCard(unit, card)
                }
                "placement" -> Screen.Placement
                else -> return null
            }
        }
        // a tab at the bottom, the lesson on top and nowhere else
        if (out.size < 2 || !out.first().isTab || out.last() != Screen.Lesson) return null
        if (out.dropLast(1).any { it == Screen.Lesson }) return null
        return out
    }

    /** Where each kind of lesson is started from, for a note whose screens cannot be read. */
    private fun stackFor(activity: Activity, unit: Int): List<Screen> = when (activity) {
        Activity.LESSON -> listOf(Screen.Path, Screen.UnitDetail(unit), Screen.Lesson)
        Activity.REVIEW, Activity.DRILL -> listOf(Screen.Practice, Screen.Lesson)
        Activity.READING -> listOf(Screen.Library, Screen.Lesson)
        Activity.PLACEMENT -> listOf(Screen.Path, Screen.Lesson)
    }

    // ---- the exercises ---------------------------------------------------------------------------

    private fun exercise(ex: Exercise): JSONObject = JSONObject().apply {
        when (ex) {
            is ParseExercise -> {
                put("is", "parse"); put("sentence", ex.sentence.id); put("token", ex.tokenIndex)
                put("kind", ex.kind.name); put("options", JSONArray(ex.options)); put("answer", ex.answer)
                ex.partner?.let { put("partner", it) }
            }
            is GapExercise -> {
                put("is", "gap"); put("sentence", ex.sentence.id); put("token", ex.tokenIndex)
                put("options", JSONArray(ex.options)); put("answer", ex.answer)
            }
            is TilesExercise -> { put("is", "tiles"); put("sentence", ex.sentence.id); put("bank", JSONArray(ex.bank)) }
            is TranslateExercise -> { put("is", "translate"); put("sentence", ex.sentence.id) }
            is PassageExercise -> {
                put("is", "passage"); put("passage", ex.passage.id); put("question", ex.question.n)
                put("options", JSONArray(ex.options))
            }
            is PairsExercise -> {
                put("is", "pairs"); put("latin", JSONArray(ex.latin)); put("english", JSONArray(ex.english))
                put("pairs", JSONObject(ex.pairs)); put("keys", JSONObject(ex.keys))
            }
            is FindExercise -> {
                put("is", "find"); put("sentence", ex.sentence.id); put("kind", ex.kind.name)
                ex.about?.let { put("about", it) }
                ex.key?.let { put("key", it) }
                put("answers", JSONArray(ex.answers.sorted()))
            }
            is BuildExercise -> {
                put("is", "build"); put("sentence", ex.sentence.id); put("words", JSONArray(ex.words))
                put("bank", JSONArray(ex.bank)); put("traps", JSONObject(ex.traps))
            }
            is ScanExercise -> { put("is", "scan"); put("sentence", ex.sentence.id); put("line", ex.line) }
            is SyllableExercise -> {
                put("is", "syllable"); put("sentence", ex.sentence.id); put("line", ex.line); put("syllable", ex.syllable)
                put("options", JSONArray(ex.options)); put("answers", JSONArray(ex.answers.sorted()))
            }
            is TableExercise -> {
                put("is", "table"); put("table", ex.paradigm.id)
                put("blanks", JSONArray(ex.blanks.map { JSONArray(listOf(it.row, it.col)) }))
                put("bank", JSONArray(ex.bank))
            }
        }
    }

    /** Throws when the course no longer has the sentence, the word, the line, the table or the question. */
    private fun exercise(o: JSONObject, content: Content): Exercise {
        fun sentence(): Sentence = content.sentencesById.getValue(o.getInt("sentence"))
        fun token(s: Sentence, key: String = "token"): Int = o.getInt(key).also { require(it in s.tokens.indices) }
        fun line(s: Sentence): Int = o.getInt("line").also { require(it in s.verse.indices) }
        return when (o.getString("is")) {
            "parse" -> sentence().let { s ->
                ParseExercise(s, token(s), QuestionKind.valueOf(o.getString("kind")), o.getJSONArray("options").strings(),
                    o.getString("answer"), if (o.has("partner")) token(s, "partner") else null)
            }
            "gap" -> sentence().let { s -> GapExercise(s, token(s), o.getJSONArray("options").strings(), o.getString("answer")) }
            "tiles" -> TilesExercise(sentence(), o.getJSONArray("bank").strings())
            "translate" -> TranslateExercise(sentence())
            "passage" -> {
                val passage = content.passages.first { it.id == o.getString("passage") }
                PassageExercise(passage, passage.questions.first { it.n == o.getInt("question") }, o.getJSONArray("options").strings())
            }
            "pairs" -> PairsExercise(o.getJSONArray("latin").strings(), o.getJSONArray("english").strings(),
                o.getJSONObject("pairs").strings(), o.getJSONObject("keys").strings())
            "find" -> sentence().let { s ->
                val answers = o.getJSONArray("answers").ints().toSet()
                require(answers.isNotEmpty() && answers.all { it in s.tokens.indices })
                val kind = FindKind.valueOf(o.getString("kind"))
                val about = if (o.has("about")) token(s, "about") else null
                val key = if (o.has("key")) o.getString("key") else null
                // the question names a word, or a case or a tense: without it the screen cannot ask
                require(when (kind) {
                    FindKind.AGREES, FindKind.OBJECT, FindKind.SUBJECT, FindKind.ANTECEDENT -> about != null
                    FindKind.CASE, FindKind.TENSE -> key != null
                    FindKind.MOOD -> true
                })
                FindExercise(s, kind, about, key, answers)
            }
            "build" -> {
                val s = sentence()
                val traps = o.getJSONObject("traps")
                BuildExercise(s, o.getJSONArray("words").strings(), o.getJSONArray("bank").strings(),
                    traps.keys().asSequence().associateWith { trap -> traps.getInt(trap).also { require(it in s.tokens.indices) } })
            }
            "scan" -> sentence().let { s -> ScanExercise(s, line(s)) }
            "syllable" -> sentence().let { s ->
                val line = line(s)
                val syllable = o.getInt("syllable").also { require(it in s.verse[line].syllables.indices) }
                val options = o.getJSONArray("options").strings()
                val answers = o.getJSONArray("answers").strings().toSet()
                require(answers.any { it in options })
                SyllableExercise(s, line, syllable, options, answers)
            }
            "table" -> {
                val paradigm = content.paradigms.getValue(o.getString("table"))
                val blanks = o.getJSONArray("blanks").arrays().map { CellRef(it.getInt(0), it.getInt(1)) }
                require(blanks.all { it.row in paradigm.rows.indices && it.col in paradigm.rows[it.row].cells.indices })
                TableExercise(paradigm, blanks, o.getJSONArray("bank").strings())
            }
            else -> throw IllegalArgumentException()
        }
    }

    // ---- what the learner has entered ------------------------------------------------------------

    private fun answer(a: AnswerState): JSONObject = JSONObject().apply {
        a.result?.let { put("result", it) }
        a.selected?.let { put("selected", it) }
        put("chosen", JSONArray(a.chosen.toList()))
        put("filled", JSONArray(a.filled.map { it ?: -1 }))
        put("activeBlank", a.activeBlank)
        put("matched", JSONArray(a.matched.toList()))
        a.pickedLatin?.let { put("pickedLatin", it) }
        a.pickedEnglish?.let { put("pickedEnglish", it) }
        put("mistaken", JSONArray(a.mistaken.sorted()))
        put("marks", a.marks.joinToString("") { (it ?: '-').toString() })
        put("typed", a.typed)
        put("comparing", a.comparing)
        // a wrong pair is shown for a moment only, and is not kept
    }

    /** Throws when what was entered does not fit the exercise: a tile the bank does not have, a mark too many. */
    private fun answer(o: JSONObject, ex: Exercise): AnswerState = AnswerState(ex).apply {
        if (o.has("result")) result = o.getBoolean("result")
        if (o.has("selected")) selected = o.getString("selected")
        val bank = when (ex) {
            is TilesExercise -> ex.bank.size
            is BuildExercise -> ex.bank.size
            is TableExercise -> ex.bank.size
            else -> 0
        }
        val picked = o.getJSONArray("chosen").ints()
        require(picked.all { it in 0 until bank } && picked.toSet().size == picked.size)
        chosen.addAll(picked)
        val cells = o.getJSONArray("filled").ints().map { it.takeIf { i -> i >= 0 } }
        require(cells.size == filled.size && cells.all { it == null || it < bank })
        for ((i, cell) in cells.withIndex()) filled[i] = cell
        activeBlank = o.getInt("activeBlank")
        require(filled.isEmpty() || activeBlank in filled.indices)
        val pairs = (ex as? PairsExercise)?.pairs.orEmpty()
        val done = o.getJSONArray("matched").strings()
        require(done.all { it in pairs })
        matched.addAll(done)
        if (o.has("pickedLatin")) pickedLatin = o.getString("pickedLatin").also { require(it in pairs) }
        if (o.has("pickedEnglish")) pickedEnglish = o.getString("pickedEnglish").also { require(it in pairs.values) }
        mistaken.addAll(o.getJSONArray("mistaken").strings())
        val marked = o.getString("marks")
        require(marked.length == marks.size && marked.all { it in "LS-" })
        for ((i, mark) in marked.withIndex()) marks[i] = mark.takeIf { it != '-' }
        typed = o.getString("typed")
        comparing = o.getBoolean("comparing")
    }

    // ---- reading lists ---------------------------------------------------------------------------

    private fun JSONArray.strings(): List<String> = List(length()) { getString(it) }
    private fun JSONArray.ints(): List<Int> = List(length()) { getInt(it) }
    private fun JSONArray.objects(): List<JSONObject> = List(length()) { getJSONObject(it) }
    private fun JSONArray.arrays(): List<JSONArray> = List(length()) { getJSONArray(it) }
    private fun JSONObject.strings(): Map<String, String> = keys().asSequence().associateWith { getString(it) }
}
