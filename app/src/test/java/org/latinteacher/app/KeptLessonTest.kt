package org.latinteacher.app

import android.app.Application
import android.os.Bundle
import android.os.Looper
import androidx.lifecycle.SavedStateHandle
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.content.ContentStore
import org.latinteacher.app.exercise.BuildExercise
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.FindKind
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.PassageExercise
import org.latinteacher.app.exercise.ReviewBuilder
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.exercise.TranslateExercise
import org.latinteacher.app.extras.PhoneSounds
import org.latinteacher.app.extras.Sound
import org.latinteacher.app.extras.SoundPlayer
import org.latinteacher.app.extras.Sounds
import org.latinteacher.app.srs.ReviewItem
import org.latinteacher.app.ui.Activity
import org.latinteacher.app.ui.AnswerState
import org.latinteacher.app.ui.AppViewModel
import org.latinteacher.app.ui.KeptLesson
import org.latinteacher.app.ui.LessonSession
import org.latinteacher.app.ui.Screen
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

/** Everything an [AnswerState] holds that is kept, for comparing two of them. */
internal fun AnswerState.told(): List<Any?> = listOf(result, selected, chosen.toList(), filled.toList(), activeBlank,
    matched.toList(), pickedLatin, pickedEnglish, mistaken.toSortedSet(), marks.toList(), typed, comparing)

/** Everything of a lesson in hand that must be there again when it is taken up: what is left of it, and the count so far. */
internal fun LessonSession.told(): List<Any?> = listOf(activity, unit, lesson, firstTime, label, passage, firstStage, stage,
    total, stageRight, stageWrong, right, asked, completed, mistakes, queue.drop(position), entered?.told())

/**
 * The note Android keeps of a lesson in hand ([KeptLesson]): every exercise the course can build is written
 * and read back as it was, with what a learner had entered; and a note that does not fit the course is refused.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class KeptLessonTest {
    /** The view models made here play nothing: no player of sounds is started, so none is left running. */
    @Before
    fun quiet() {
        Sounds.makePlayer = {
            object : SoundPlayer {
                override fun play(sound: Sound) = Unit
                override fun close() = Unit
            }
        }
    }

    @After
    fun normal() {
        Sounds.makePlayer = { PhoneSounds(it) }
    }

    /** The course as the app reads it. (The tests that run without Android read it another way, which does not work here.) */
    private val content by lazy { ContentStore.load(ApplicationProvider.getApplicationContext<Application>()) }

    /** Enters something into [a], as a learner half way through [ex] would have. */
    private fun enter(ex: Exercise, a: AnswerState, judged: Boolean) {
        when (ex) {
            is ParseExercise -> a.selected = ex.options.last()
            is GapExercise -> a.selected = ex.options.last()
            is PassageExercise -> a.selected = ex.options.last()
            is SyllableExercise -> a.selected = ex.options.last()
            is FindExercise -> a.selected = ex.answers.first().toString()
            is TilesExercise -> a.chosen.addAll(ex.bank.indices.reversed().take(2))
            is BuildExercise -> a.chosen.addAll(ex.bank.indices.reversed().take(2))
            is TableExercise -> {
                a.filled[a.filled.lastIndex] = ex.bank.lastIndex
                a.activeBlank = a.filled.lastIndex
            }
            is PairsExercise -> {
                a.matched.add(ex.latin.first())
                a.mistaken.add(ex.latin.last())
                a.pickedLatin = ex.latin.last()
                a.pickedEnglish = ex.english.first()
            }
            is ScanExercise -> {
                a.marks[0] = 'L'
                a.marks[a.marks.lastIndex] = 'S'
            }
            is TranslateExercise -> {
                a.typed = "I do not \"know\"\nyet"
                a.comparing = true
            }
        }
        if (judged && ex !is PairsExercise) a.result = ex.hashCode() % 2 == 0
    }

    /**
     * Every list of exercises the app can start: each lesson, a drill on each table, each stage of the placement
     * test, each passage, and reviews of everything that can come up for review, ten things at a time.
     */
    private fun everySession(seed: Int): List<Pair<Activity, List<Exercise>>> {
        val builder = LessonBuilder(content, Random(seed))
        val out = ArrayList<Pair<Activity, List<Exercise>>>()
        for (unit in content.units) for (lesson in 0 until unit.lessons) out += Activity.LESSON to builder.build(unit.n, lesson)
        for (p in content.paradigms.values) out += Activity.DRILL to builder.drill(p, content.units.last().n)
        for (stage in content.units.map { it.stage }.distinct()) out += Activity.PLACEMENT to builder.placement(stage)
        for (passage in content.passages) out += Activity.READING to builder.passageQuestions(passage)
        val tokens = content.sentences.flatMap { it.tokens }
        val forms = tokens.mapNotNull { it.item } + content.paradigms.values.flatMap { it.rows }.flatMap { it.cells }.mapNotNull { it.item }
        val due = content.words.keys.map { "w:$it" } + forms.distinct().map { "f:$it" } +
            tokens.mapNotNull { it.use }.distinct().map { "u:$it" } + listOf("s:scan.hex", "s:scan.pent", "s:syll.short", "s:syll.diph", "s:syll.pos", "s:syll.nat")
        val reviews = ReviewBuilder(content, Random(seed))
        for (ten in due.shuffled(Random(seed)).chunked(10)) {
            out += Activity.REVIEW to reviews.build(ten.map { ReviewItem(it, 1.0, 5.0, 0, 0, 1, 0, true) }, content.units.last().n)
        }
        return out.filter { it.second.isNotEmpty() }
    }

    @Test
    fun everyExerciseIsReadBackAsItWasWithWhatWasEntered() {
        val kinds = HashSet<String>()
        var notes = 0
        var longest = 0
        // every screen a note can name, so that none is read back as another; a learner's own are shorter
        val card = content.cards.entries.first { it.value.isNotEmpty() }.key
        val stack = listOf(Screen.Practice, Screen.Path, Screen.Library, Screen.Reference, Screen.UnitDetail(3), Screen.Cards(3),
            Screen.Profile, Screen.Sources, Screen.Privacy, Screen.Reader(content.passages.first().id), Screen.RefCard(card, 0),
            Screen.Placement, Screen.Lesson)
        val sessions = everySession(seed = 5)
        assertEquals("every way a lesson is started", Activity.values().toSet(), sessions.map { it.first }.toSet())
        for ((activity, exercises) in sessions) {
            for (at in exercises.indices) {
                val session = LessonSession(activity, unit = 3, lesson = 1, exercises = exercises, firstTime = at % 2 == 0,
                    label = "Second declension", passage = if (activity == Activity.READING) "a-passage" else null,
                    stage = 2, total = 40, firstStage = 1)
                session.position = at
                session.completed = at
                session.mistakes = 2
                session.stageRight = 3
                session.stageWrong = 1
                session.right = 9
                session.asked = 11
                val ex = exercises[at]
                enter(ex, session.answer!!, judged = at % 3 == 0)
                val note = KeptLesson.write(stack, session, content.stamp)
                val back = KeptLesson.read(note, content)
                assertNotNull("${ex::class.simpleName} of $activity is read back: $note", back)
                assertEquals(session.told(), back!!.session.told())
                assertEquals("the exercise in hand is the first of what is left", ex, back.session.current)
                assertEquals(session.entered!!.told(), back.session.answer!!.told())
                assertEquals(stack, back.stack)
                kinds += ex::class.simpleName!!
                notes++
                longest = maxOf(longest, note.length)
            }
        }
        assertEquals("every kind of exercise the app has was written and read",
            setOf("ParseExercise", "GapExercise", "TilesExercise", "TranslateExercise", "PassageExercise", "PairsExercise",
                "FindExercise", "BuildExercise", "ScanExercise", "SyllableExercise", "TableExercise"), kinds)
        assertTrue("thousands of exercises were tried: $notes", notes > 4000)
        // Android gives an app about a megabyte for all it keeps. A lesson as it is started is a small part of
        // that; one that has grown past KeptLesson.LONGEST is not kept at all, which another test shows.
        assertTrue("the longest note is $longest characters", longest < 5_000)
    }

    @Test
    fun aNoteThatDoesNotFitTheCourseIsRefused() {
        val exercises = LessonBuilder(content, Random(2)).build(0, 0)
        val gap = exercises.indexOfFirst { it is GapExercise }
        val tiles = exercises.indexOfFirst { it is TilesExercise }
        assertTrue("the first lesson has a gap and tiles", gap >= 0 && tiles >= 0)
        fun note(at: Int, stack: List<Screen> = listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson)): String {
            val session = LessonSession(Activity.LESSON, 0, 0, exercises, firstTime = true, label = "x")
            session.position = at
            enter(exercises[at], session.answer!!, judged = false)
            return KeptLesson.write(stack, session, content.stamp)
        }
        fun refused(what: String, good: String, old: String, new: String) {
            assertNotNull("as written, the note is read ($what)", KeptLesson.read(good, content))
            assertTrue("the note has $old to change ($what)", old in good)
            assertNull(what, KeptLesson.read(good.replaceFirst(old, new), content))
        }
        val id = (exercises[gap] as GapExercise).sentence.id
        val word = (exercises[gap] as GapExercise).tokenIndex
        val high = (exercises[tiles] as TilesExercise).bank.lastIndex
        refused("a sentence the course does not have", note(gap), "\"sentence\":$id,", "\"sentence\":987654321,")
        refused("a word the sentence does not have", note(gap), "\"token\":$word,", "\"token\":500,")
        refused("a tile the exercise does not have", note(tiles), "\"chosen\":[$high,", "\"chosen\":[${high + 1},")
        refused("the same tile twice", note(tiles), "\"chosen\":[$high,${high - 1}]", "\"chosen\":[$high,$high]")
        refused("a kind of exercise there is not", note(gap), "\"is\":\"gap\"", "\"is\":\"riddle\"")
        refused("a note of another form", note(gap), "\"format\":2", "\"format\":3")
        refused("a note of the form before", note(gap), "\"format\":2", "\"format\":1")
        refused("a note of another course", note(gap), "\"course\":\"${content.stamp}\"", "\"course\":\"${"0".repeat(32)}\"")
        refused("a note that names no course", note(gap), "\"course\":\"${content.stamp}\",", "")
        refused("a lesson the unit does not have", note(gap), "\"lesson\":0,", "\"lesson\":99,")
        refused("a count below nothing", note(gap), "\"mistakes\":0", "\"mistakes\":-1")
        assertNull("nothing left to answer",
            KeptLesson.read(org.json.JSONObject(note(gap)).put("queue", org.json.JSONArray()).toString(), content))
        assertNull("not a note at all", KeptLesson.read("lesson", content))

        // an exercise that would be read and could not be shown
        fun changed(ex: Exercise, change: (org.json.JSONObject) -> Unit): KeptLesson.Kept? {
            val good = KeptLesson.write(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson),
                LessonSession(Activity.LESSON, 0, 0, listOf(ex), firstTime = true, label = "x"), content.stamp)
            assertNotNull("as written, the note is read", KeptLesson.read(good, content))
            val o = org.json.JSONObject(good)
            change(o.getJSONArray("queue").getJSONObject(0))
            return KeptLesson.read(o.toString(), content)
        }
        val all = everySession(seed = 3).flatMap { it.second }
        assertNull("a question about a word, and no word",
            changed(all.first { it is FindExercise && it.about != null }) { it.remove("about") })
        assertNull("a question about a case or a tense, and none named",
            changed(all.first { it is FindExercise && (it.kind == FindKind.CASE || it.kind == FindKind.TENSE) }) { it.remove("key") })
        assertNull("a wrong form of a word the sentence does not have",
            changed(all.first { it is BuildExercise && it.traps.isNotEmpty() }) { q -> q.getJSONObject("traps").let { it.put(it.keys().next(), 500) } })
        assertNull("an empty note", KeptLesson.read("", content))

        // screens that cannot be shown any more are replaced by the place a lesson is started from
        val lost = KeptLesson.read(note(gap, listOf(Screen.Library, Screen.Reader("no-such-passage"), Screen.Lesson)), content)
        assertEquals(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), lost!!.stack)
        val twice = KeptLesson.read(note(gap, listOf(Screen.Path, Screen.Lesson, Screen.Lesson)), content)
        assertEquals(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), twice!!.stack)
        val profile = listOf(Screen.Path, Screen.Profile, Screen.Lesson)
        assertEquals("screens that can be shown are kept as they lay", profile, KeptLesson.read(note(gap, profile), content)!!.stack)
    }

    private fun handle(note: String?) = SavedStateHandle(
        if (note == null) emptyMap() else mapOf("lesson" to Bundle().apply { putString("lesson", note) }))

    /** What [handle] would give Android to keep, read as the next start of the app would read it. */
    private fun keptBy(handle: SavedStateHandle): String? =
        SavedStateHandle.createHandle(handle.savedStateProvider().saveState(), null).get<Bundle>("lesson")?.getString("lesson")

    private fun loaded(vm: AppViewModel): AppViewModel {
        val end = System.currentTimeMillis() + 30_000
        while (vm.content == null && vm.loadError == null && System.currentTimeMillis() < end) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
        assertNotNull("the course is loaded (${vm.loadError})", vm.content)
        return vm
    }

    @Test
    fun theAppKeepsTheNoteUntilItHasReadItAndDropsOneItCannotRead() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val exercises = LessonBuilder(content, Random(4)).build(0, 0)
        val session = LessonSession(Activity.LESSON, 0, 0, exercises, firstTime = true, label = content.units[0].title)
        session.position = 2
        session.completed = 2
        val note = KeptLesson.write(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), session, content.stamp)

        // Android asks again before the course is loaded: the note goes back as it came
        val early = handle(note)
        val vm = AppViewModel(app, early)
        assertNull("the course is not loaded yet", vm.content)
        assertEquals(note, keptBy(early))
        loaded(vm)
        assertEquals(Screen.Lesson, vm.screen)
        assertEquals(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), vm.stack.toList())
        assertEquals(session.told(), vm.session!!.told())
        assertEquals("from then on the note is the lesson as it stands", session.told(),
            KeptLesson.read(keptBy(early)!!, content)!!.session.told())

        // a note grown too long for Android to keep is not kept, and is kept again when it is shorter
        vm.session!!.answer!!.typed = "x".repeat(KeptLesson.LONGEST)
        assertNull(keptBy(early))
        vm.session!!.answer!!.typed = ""
        assertEquals(vm.session!!.told(), KeptLesson.read(keptBy(early)!!, content)!!.session.told())

        // leaving the lesson leaves nothing to keep
        vm.back()
        assertEquals(Screen.UnitDetail(0), vm.screen)
        assertNull(keptBy(early))

        // a note that cannot be read: the app opens on the path, as it did before lessons were kept
        val bad = handle("{\"format\":1}")
        val other = loaded(AppViewModel(app, bad))
        assertNull(other.session)
        assertEquals(listOf<Screen>(Screen.Path), other.stack.toList())
        assertNull(keptBy(bad))

        // something that is not a note where the note should be: the app starts, on the path
        val text = loaded(AppViewModel(app, SavedStateHandle(mapOf("lesson" to "x"))))
        assertNull(text.session)
        assertEquals(listOf<Screen>(Screen.Path), text.stack.toList())

        // no note: nothing is taken up
        val none = loaded(AppViewModel(app, handle(null)))
        assertNull(none.session)
        assertEquals(listOf<Screen>(Screen.Path), none.stack.toList())
    }

    private val app: Application get() = ApplicationProvider.getApplicationContext()

    /** The note of the lesson in hand on the phone itself. */
    private fun onPhone() = File(app.noBackupFilesDir, "lesson.json")

    /** What Android does each time the app leaves the screen: it asks the app what to keep. */
    private fun leaveTheScreen(handle: SavedStateHandle) {
        handle.savedStateProvider().saveState()
    }

    /**
     * The owner's decision 26: a lesson half done is still there after the app was closed from the recent apps,
     * after the phone was restarted and after the app was updated. In all three Android hands nothing back, and
     * the note on the phone itself is what brings the lesson back. It goes when the lesson is finished or left.
     */
    @Test
    fun aLessonIsKeptOnThePhoneItselfUntilItIsFinishedOrLeft() {
        val first = handle(null)
        val vm = loaded(AppViewModel(app, first))
        leaveTheScreen(first)
        assertFalse("no lesson in hand, no note", onPhone().exists())
        vm.startLesson(0, 0)
        val session = vm.session!!
        vm.answered(true)
        vm.next()
        vm.answered(false)
        vm.next()
        enter(session.current!!, session.answer!!, judged = false)
        val before = session.told()
        assertFalse("nothing is written while the app is in front", onPhone().exists())

        // the app leaves the screen: the note is on the phone, outside the record of progress and outside the backup
        leaveTheScreen(first)
        assertTrue(onPhone().exists())
        val notes = app.dataDir.walkTopDown().filter { it.isFile && it.name.startsWith("lesson.json") }.toList()
        assertEquals("one note, in the folder that Android does not back up", listOf(onPhone()), notes)
        assertEquals(before, KeptLesson.read(onPhone().readText(), content)!!.session.told())
        assertEquals("a lesson is not counted before it is finished", 0, vm.progress.lessonsCompleted)

        // closed from the recent apps, or the phone restarted: a new run of the app, and Android hands nothing back
        val second = handle(null)
        val again = loaded(AppViewModel(app, second))
        assertEquals(listOf(Screen.Path, Screen.Lesson), again.stack.toList())
        assertEquals("the lesson as it stood, with what was entered", before, again.session!!.told())
        // A note is tried once: it is gone from the phone before the lesson is shown, so that one that could
        // be read and not shown does not end the app at every start. It is written again as the app leaves.
        assertFalse(onPhone().exists())
        leaveTheScreen(second)
        assertEquals(before, KeptLesson.read(onPhone().readText(), content)!!.session.told())
        val third = handle(null)
        val vm3 = loaded(AppViewModel(app, third))
        assertEquals(before, vm3.session!!.told())

        // the lesson goes on, and the app leaves the screen again: the note is the lesson as it stands now
        vm3.answered(true)
        vm3.next()
        val later = vm3.session!!.told()
        assertTrue("the lesson has moved on", later != before)
        leaveTheScreen(third)
        assertEquals(later, KeptLesson.read(onPhone().readText(), content)!!.session.told())

        // finished, the lesson takes its note with it, at once and not only when the app next leaves the screen
        while (vm3.session != null) {
            vm3.answered(true)
            vm3.next()
        }
        assertTrue(vm3.screen is Screen.LessonDone)
        assertFalse("a finished lesson leaves no note", onPhone().exists())
        val after = loaded(AppViewModel(app, handle(null)))
        assertNull(after.session)
        assertEquals(listOf<Screen>(Screen.Path), after.stack.toList())
        assertEquals("the lesson was recorded once", 1, after.progress.times(0, 0))

        // left by the learner, a lesson takes its note with it too
        val fifth = handle(null)
        val vm5 = loaded(AppViewModel(app, fifth))
        vm5.startLesson(0, 1)
        leaveTheScreen(fifth)
        assertTrue(onPhone().exists())
        vm5.back()
        assertNull(vm5.session)
        assertFalse("a lesson that was left leaves no note", onPhone().exists())
    }

    /**
     * The note on the phone outlives the version of the app that wrote it, so it says which course it was begun
     * in, and is read in no other: after an update that changed the course the app opens on the path, and the
     * note is taken away. An app that is left again before it has looked at the note leaves it where it lies.
     */
    @Test
    fun theNoteOnThePhoneIsReadOnlyInTheCourseItWasBegunIn() {
        val exercises = LessonBuilder(content, Random(4)).build(0, 0)
        val session = LessonSession(Activity.LESSON, 0, 0, exercises, firstTime = true, label = content.units[0].title)
        session.position = 3
        session.completed = 3
        val stack = listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson)
        val note = KeptLesson.write(stack, session, content.stamp)
        assertTrue("the course says which course it is", Regex("[0-9a-f]{32}").matches(content.stamp))
        assertEquals("and says the same each time it is read", content.stamp, ContentStore.load(app).stamp)

        // an update that left the course as it was: the note is read, whatever version of the app wrote it
        assertFalse("the note does not name the version of the app", "\"app\"" in note)
        onPhone().writeText(note)
        val early = handle(null)
        val vm = AppViewModel(app, early)
        // the app is left again before the course is loaded: the note that waits is not taken away
        assertNull(vm.content)
        leaveTheScreen(early)
        assertEquals(note, onPhone().readText())
        loaded(vm)
        assertEquals(stack, vm.stack.toList())
        assertEquals(session.told(), vm.session!!.told())
        // The course was loaded behind the learner's back. Android was handed nothing and does not ask again,
        // so the note on the phone is all that holds the lesson if the app is now ended: it still lies there.
        assertEquals("the lesson is not lost by a look at the app that was too short", note, onPhone().readText())
        val ended = loaded(AppViewModel(app, handle(null)))
        assertEquals(session.told(), ended.session!!.told())
        assertFalse("read with the app in front, the note is taken away until the app next leaves the screen", onPhone().exists())
        vm.back()

        // an update that changed the course: the lesson is lost, once, and the note is taken away
        val other = KeptLesson.write(stack, session, "0".repeat(32))
        assertNull(KeptLesson.read(other, content))
        onPhone().writeText(other)
        val changed = loaded(AppViewModel(app, handle(null)))
        assertNull(changed.session)
        assertEquals(listOf<Screen>(Screen.Path), changed.stack.toList())
        assertFalse("a note that cannot be read is not tried again at every start", onPhone().exists())

        // a note written before the course was named in it (until 1.0-rc18), and a file that is no note at all
        for (old in listOf(note.replaceFirst("\"format\":2", "\"format\":1"), "{\"format\":1,\"app\":28}", "x", "")) {
            assertNull(old, KeptLesson.read(old, content))
            onPhone().writeText(old)
            val vmOld = loaded(AppViewModel(app, handle(null)))
            assertNull(old, vmOld.session)
            assertFalse(old, onPhone().exists())
        }

        // what Android hands back is taken before what is on the phone: the two are written together, and
        // Android hands its own back only to the run of the app that follows the one that wrote it
        val older = LessonSession(Activity.LESSON, 0, 0, exercises, firstTime = true, label = content.units[0].title)
        older.position = 1
        older.completed = 1
        onPhone().writeText(KeptLesson.write(stack, older, content.stamp))
        val both = loaded(AppViewModel(app, handle(note)))
        assertEquals(session.told(), both.session!!.told())
    }
}
