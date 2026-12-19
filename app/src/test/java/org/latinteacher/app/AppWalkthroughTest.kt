package org.latinteacher.app

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.isHeading
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import org.junit.rules.ExternalResource
import org.latinteacher.app.ui.Activity
import java.time.LocalDate
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.lifecycle.ViewModelProvider
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.unit.dp
import org.latinteacher.app.exercise.ReviewBuilder
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.FindKind
import org.latinteacher.app.exercise.Forms
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.exercise.PassageExercise
import org.latinteacher.app.exercise.TranslateExercise
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.extras.Catula
import org.latinteacher.app.extras.CompanionMood
import org.latinteacher.app.extras.CompanionWidget
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Block
import org.latinteacher.app.exercise.heardAfterAnswer
import org.latinteacher.app.extras.PhoneSounds
import org.latinteacher.app.extras.PhoneVoice
import org.latinteacher.app.extras.ReadAloud
import org.latinteacher.app.extras.Reader
import org.latinteacher.app.extras.Voice
import org.latinteacher.app.extras.Sound
import org.latinteacher.app.extras.SoundPlayer
import org.latinteacher.app.extras.Sounds
import org.latinteacher.app.progress.ProgressStore
import org.latinteacher.app.ui.AppViewModel
import org.latinteacher.app.ui.Screen
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Runs the real app on the JVM and plays it like a learner: reads the cards of
 * the first unit, answers a whole lesson (one answer wrong on purpose), and
 * checks that XP and progress are recorded. Saves a picture of each screen
 * under build/outputs/screens.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class AppWalkthroughTest {
    /**
     * Every test starts as a new install. Android keeps one view-model factory for the whole
     * process, holding the first test's application and so its files; a phone has one
     * application per process, a test run has one per test.
     */
    @get:Rule(order = 0)
    val fresh = object : ExternalResource() {
        override fun before() {
            val field = ViewModelProvider.AndroidViewModelFactory::class.java.getDeclaredField("_instance")
            field.isAccessible = true
            field.set(null, null)
        }
    }

    /** The tour in large text sets the system's font size before the app starts. */
    @get:Rule(order = 0)
    val textSize = org.junit.rules.TestRule { base, description ->
        object : org.junit.runners.model.Statement() {
            override fun evaluate() {
                org.robolectric.RuntimeEnvironment.setFontScale(if ("LargeText" in description.methodName) 1.5f else 1f)
                base.evaluate()
            }
        }
    }

    /** What the app has asked to hear, in order. A list stands in the place of the phone's player of sounds. */
    private val heard = ArrayList<Sound>()

    /** How many sounds the app has asked for since the test began. */
    private var askedToHear = 0

    /** The learner's switch for the sounds, as the test last left it. */
    private var soundsOn = true

    /** The texts the app has asked to have read aloud, in order, each with the time it was not to begin before. */
    private val read = ArrayList<Pair<String, Long>>()

    /** The voice each of them was asked for in, in the same order; never cleared. */
    private val readBy = ArrayList<Reader>()

    /** How often the app has asked for the reading to stop. */
    private var silenced = 0

    /**
     * The texts whose sound is on the phone in each voice, as the test says, which stands in the place of the
     * pack the app carries. None at first: a test runs the app without a pack unless it puts one on the phone,
     * as the tests of the reading aloud and the tour for the store's pictures do.
     */
    private var pack: Map<Reader, Set<String>> = emptyMap()
    private var tellPack: ((Map<Reader, Set<String>>) -> Unit)? = null

    /** The texts that have a button: those of the pack on the phone, which the tests give each of its voices alike. */
    private val withSound: Set<String> get() = pack.values.firstOrNull() ?: emptySet()

    /** Puts a pack on the phone, or takes it away, while the app runs: these texts in both voices, as the course's pack has them. */
    private fun onPhone(names: Set<String>) = onPhone(if (names.isEmpty()) emptyMap() else Reader.entries.associateWith { names })

    /** Puts a pack on the phone that holds these voices. */
    private fun onPhone(held: Map<Reader, Set<String>>) {
        pack = held
        rule.runOnUiThread { tellPack?.invoke(held) }
        rule.waitForIdle()
    }

    @get:Rule(order = 0)
    val ears = object : ExternalResource() {
        override fun before() {
            Sounds.makePlayer = {
                object : SoundPlayer {
                    override fun play(sound: Sound) { heard += sound; askedToHear++ }
                    override fun close() = Unit
                }
            }
            // a list stands in the place of the phone's voice as well, and the test in the place of the pack
            ReadAloud.makeVoice = { _, found ->
                tellPack = found
                found(pack)
                object : Voice {
                    override fun speak(reader: Reader, name: String, notBefore: Long) { read += name to notBefore; readBy += reader }
                    override fun stop() { silenced++ }
                    override fun close() = Unit
                }
            }
        }
        override fun after() {
            Sounds.makePlayer = { PhoneSounds(it) }
            ReadAloud.makeVoice = { context, found -> PhoneVoice(context, found = found) }
            ReadAloud.clock = { android.os.SystemClock.uptimeMillis() }
        }
    }

    @get:Rule(order = 1)
    val rule = createAndroidComposeRule<MainActivity>()

    /**
     * What the app has asked to hear since this was last looked at: [sounds], in a build that has the sounds
     * and with the learner's switch on; otherwise nothing at all.
     */
    private fun assertHeard(vararg sounds: Sound) {
        rule.waitForIdle()
        assertEquals(if (Extras.sounds && soundsOn) sounds.toList() else emptyList(), heard.toList())
        heard.clear()
    }

    /**
     * The sound of the end that is on screen, where a test is not about that sound: the one for a finished unit
     * when the screen says the unit is finished, the one for the day's goal when this end brought the day to
     * it ([before] is the progress before the last "Continue"), and otherwise the one for a finished lesson.
     * The test of the moments themselves names each sound outright.
     */
    private fun soundOfTheEnd(vm: AppViewModel, before: org.latinteacher.app.progress.ProgressSnapshot): Sound {
        val today = vm.clock()
        val done = vm.screen as Screen.LessonDone
        assertTrue("only a lesson of the path finishes a unit", !done.unitDone || done.activity == Activity.LESSON)
        return when {
            done.unitDone -> Sound.UNIT
            before.xpOn(today) < before.dailyGoal && vm.progress.xpOn(today) >= before.dailyGoal -> Sound.GOAL
            else -> Sound.LESSON
        }
    }

    /**
     * The verdict on [ex], answered through [answer] and checked: one sound for the answer, or one for each
     * pair of a board. A translation in the learner's own words is judged by the learner, and makes no sound.
     */
    private fun assertVerdictHeard(ex: Exercise, correctly: Boolean) = when {
        ex is PairsExercise -> assertHeard(*Array(ex.latin.size) { Sound.RIGHT })
        ex is TranslateExercise && !correctly -> assertHeard()
        else -> assertHeard(if (correctly) Sound.RIGHT else Sound.WRONG)
    }

    /** The buttons that read a text aloud, wherever they stand. */
    private val aloudButtons = androidx.compose.ui.test.SemanticsMatcher("reads a text aloud") {
        it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("aloud-") == true
    }

    /** The texts that have a button on the screen now, by the names of their files. */
    private fun aloudShown(): List<String> {
        rule.waitForIdle()
        return rule.onAllNodes(aloudButtons).fetchSemanticsNodes()
            .map { it.config[SemanticsProperties.TestTag].removePrefix("aloud-") }.filter { it != "lines" }
    }

    /** The list of one voice of the course's pack, as pipeline/speak.py wrote it. */
    private fun packList(reader: Reader) =
        org.json.JSONObject(java.io.File("packs/readAloud/readaloud/${reader.folder}/index.json").readText())

    /**
     * The sound of the course as the repository has it (app/packs/readAloud, made by pipeline/speak.py): the
     * names of the texts that have a file, which are the same in each voice. The tests put this list on the
     * phone, so that the names the app asks for are held against the names the files were given.
     */
    private fun packOfTheCourse(): Set<String> {
        val lists = Reader.entries.map { reader ->
            val index = packList(reader)
            val names = index.getJSONArray("names")
            assertEquals(reader.folder, index.getInt("files"), names.length())
            (0 until names.length()).mapTo(LinkedHashSet<String>()) { names.getString(it) }
        }
        for (list in lists) assertEquals("each voice has the same texts", lists.first(), list)
        return lists.first()
    }

    /**
     * The rule of the reading aloud in a lesson (roadmap R9), held against the screen of [ex]: the sentence has
     * its button only in a build that reads aloud, only if its sound is on the phone, and where hearing it
     * would answer the question only once the answer is [answered]. Returns the name of the text that has one.
     */
    private fun assertAloud(ex: Exercise, answered: Boolean): String? {
        val sentence = when {
            ex.heardAfterAnswer != null -> ex.heardAfterAnswer.takeIf { answered }
            ex is TilesExercise -> ex.sentence
            ex is TranslateExercise -> ex.sentence
            else -> null
        }
        val want = sentence?.let { ReadAloud.sentence(it.id) }?.takeIf { Extras.readAloud && it in withSound }
        assertEquals("${ex::class.simpleName}, answered: $answered", listOfNotNull(want), aloudShown())
        return want
    }

    private val seen = HashSet<String>()

    /** Units whose cards and exercises are pictured: 2.03, 2.07, 2.10, 2.12, and 3.01, 3.05, 3.08. */
    private val STAGE_TWO_SHOTS = setOf(13, 17, 20, 22, 24, 28, 31, 34, 37, 38, 40)

    private fun shot(name: String) {
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("build/outputs/screens/$name.png")
        audit(name)
    }

    /**
     * The accessibility check, run on every screen that is pictured. Whatever can be tapped must be large
     * enough to hit (48 dp; 24 dp for a word or a syllable inside a line of text, as WCAG 2.2 allows), and
     * must say what it is to a screen reader.
     */
    private fun audit(screen: String) {
        val density = rule.activity.resources.displayMetrics.density
        for (node in rule.onAllNodes(hasClickAction()).fetchSemanticsNodes()) {
            if (node.config.contains(SemanticsProperties.Disabled)) continue
            val tag = node.config.getOrNull(SemanticsProperties.TestTag) ?: "(no tag)"
            val kind = tag.substringBefore('-')
            val box = node.touchBoundsInRoot
            if (box.width <= 0f || box.height <= 0f) continue
            // half scrolled off the screen: it is measured when it is wholly in view
            if (node.boundsInRoot.width < node.size.width - 1 || node.boundsInRoot.height < node.size.height - 1) continue
            val w = (box.width / density).toInt()
            val h = (box.height / density).toInt()
            val least = if (kind in INLINE) 24 else 48
            if (w < least || h < least) faults.merge("$kind: smaller than $least dp", "$w x $h dp, $tag on $screen") { a, _ -> a }
            val said = node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text } +
                node.config.getOrNull(SemanticsProperties.ContentDescription).orEmpty().joinToString(" ")
            // a symbol alone, such as a cross, is no name
            if (said.none { it.isLetterOrDigit() }) faults.merge("$kind: says nothing", "$tag on $screen") { a, _ -> a }
        }
        // one heading at least, so that a screen reader can jump to the top of the screen
        if (rule.onAllNodes(isHeading()).fetchSemanticsNodes().isEmpty()) {
            faults.merge("no heading: " + screen.substringBefore('-') + "-" + screen.substringAfter('-').substringBefore('-'), screen) { a, _ -> a }
        }
    }

    companion object {
        /** What is tapped inside running text or a table, where a 48 dp target cannot be had. */
        private val INLINE = setOf("word", "syl", "blank", "cell")
        private val faults = java.util.TreeMap<String, String>()

        @JvmStatic
        @org.junit.AfterClass
        fun everyScreenPassesTheAccessibilityCheck() {
            val report = java.io.File("build/outputs/accessibility.txt")
            report.parentFile.mkdirs()
            report.writeText(faults.entries.joinToString("\n") { "${it.key} (${it.value})" } + "\n")
            if (System.getProperty("a11y.strict", "true") == "true") {
                assertTrue("accessibility faults:\n" + report.readText(), faults.isEmpty())
            }
        }
    }

    /** Which volume the phone's volume keys set while the app is in front. */
    private fun volumeKeys(): Int {
        var stream = 0
        rule.activityRule.scenario.onActivity { stream = it.volumeControlStream }
        return stream
    }

    private fun vm(): AppViewModel {
        var vm: AppViewModel? = null
        rule.activityRule.scenario.onActivity { vm = ViewModelProvider(it)[AppViewModel::class.java] }
        return vm!!
    }

    private fun waitForTag(tag: String) {
        rule.waitUntil(20_000) { rule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }
    }

    /** Taps the tiles with these labels in order; a label used twice takes the next free tile. */
    private fun tapTiles(labels: List<String>) {
        val used = HashMap<String, Int>()
        for (label in labels) {
            val k = used.getOrDefault(label, 0)
            rule.onAllNodesWithTag("tile-$label")[k].performScrollTo().performClick()
            used[label] = k + 1
        }
    }

    private fun answer(ex: Exercise, correctly: Boolean) {
        when (ex) {
            is ParseExercise -> {
                val pick = if (correctly) ex.answer else ex.options.first { it != ex.answer }
                rule.onNodeWithTag("option-$pick").performScrollTo().performClick()
            }
            is GapExercise -> {
                val pick = if (correctly) ex.answer else ex.options.first { it != ex.answer }
                rule.onNodeWithTag("option-$pick").performScrollTo().performClick()
            }
            is TilesExercise -> tapTiles(if (correctly) ex.sentence.tiles else ex.sentence.tiles.reversed())
            is org.latinteacher.app.exercise.FindExercise -> {
                val pick = if (correctly) ex.answers.first()
                else ex.sentence.tokens.indices.first { it !in ex.answers && it != ex.about }
                rule.onNodeWithTag("word-$pick").performScrollTo().performClick()
            }
            is org.latinteacher.app.exercise.BuildExercise -> {
                val (wrong, n) = ex.traps.entries.first()
                tapTiles(if (correctly) ex.words else ex.words.toMutableList().also { it[n] = wrong })
            }
            is TableExercise -> {
                val answers = ex.blanks.map { ex.answer(it) }
                tapTiles(if (correctly) answers else answers.reversed())
            }
            is PairsExercise -> for (la in ex.latin) {
                rule.onNodeWithTag("latin-$la").performScrollTo().performClick()
                rule.onNodeWithTag("english-${ex.pairs.getValue(la)}").performScrollTo().performClick()
            }
            // the course's own words are marked right without asking; anything else goes to the learner
            is TranslateExercise -> rule.onNodeWithTag("translation-input").performScrollTo()
                .performTextInput(if (correctly) ex.sentence.translation else "I do not know")
            is PassageExercise -> {
                val pick = if (correctly) ex.answer else ex.options.first { it != ex.answer }
                rule.onNodeWithTag("answer-${ex.options.indexOf(pick)}").performScrollTo().performClick()
            }
            is ScanExercise -> {
                // once for long, twice for short; a wrong answer has the first syllable the other way
                var first = true
                for ((i, syllable) in ex.verse.syllables.withIndex()) {
                    if (!syllable.counted) continue
                    val long = if (first && !correctly) !syllable.long else syllable.long
                    first = false
                    repeat(if (long) 1 else 2) { rule.onNodeWithTag("syl-$i").performScrollTo().performClick() }
                }
            }
            is SyllableExercise -> {
                val pick = if (correctly) ex.answers.first() else ex.options.first { it !in ex.answers }
                rule.onNodeWithTag("option-$pick").performScrollTo().performClick()
            }
        }
    }

    /**
     * The main screens, pictured under [name]: the path, a card, the tabs, a poem scanned, an exercise and its
     * feedback. With [sound] the sound of the course is on the phone, as every build that reads aloud carries it.
     */
    private fun tour(name: String, sound: Boolean = false) {
        waitForTag("path")
        val vm = vm()
        if (sound) onPhone(packOfTheCourse())
        rule.runOnUiThread { vm.setUnlockAll(true) }
        shot("$name-path")
        rule.onNodeWithTag("profile").performClick()
        shot("$name-profile")
        // the switch of the sounds stands further down than a small screen with large text shows at first
        if (Extras.sounds) {
            rule.onNodeWithTag("sounds").performScrollTo().assertIsDisplayed()
            shot("$name-profile-sounds")
        }
        if (Extras.companion) {
            rule.onNodeWithTag("companion").performScrollTo().assertIsDisplayed()
            shot("$name-profile-companion")
        }
        rule.onNodeWithTag("sources-open").performScrollTo().performClick()
        rule.onNodeWithTag("sources-title").assertIsDisplayed()
        rule.onNodeWithTag("makers").assertIsDisplayed()
        for (i in vm.content!!.credits.indices) rule.onNodeWithTag("link-$i").assertExists()
        shot("$name-sources")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("privacy-open").performScrollTo().performClick()
        rule.onNodeWithTag("privacy-title").assertIsDisplayed()
        // a build with the widget says that it shows the streak on the home screen; a build without says nothing of it
        rule.onAllNodesWithText("The widget on the home screen").assertCountEquals(if (Extras.companion) 1 else 0)
        shot("$name-privacy")
        rule.runOnUiThread { vm.back() }
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("tab-practice").performClick()
        shot("$name-practice")
        rule.onNodeWithTag("tab-library").performClick()
        shot("$name-library")
        rule.onNodeWithTag("passage-amores-1-1a").performScrollTo().performClick()
        shot("$name-reader")
        rule.onNodeWithTag("word-0-0").performScrollTo().performClick()
        shot("$name-reader-word")
        rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
        shot("$name-reader-scanned")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("tab-reference").performClick()
        shot("$name-reference")
        rule.onNodeWithTag("section-tables").performClick()
        shot("$name-tables")
        rule.onNodeWithTag("tab-path").performClick()
        rule.onNodeWithTag("unit-0").performClick()
        shot("$name-unit")
        rule.onNodeWithTag("learn").performClick()
        shot("$name-card")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("start-lesson").performScrollTo().performClick()
        rule.waitForIdle()
        var wrong = false
        var steps = 0
        val kinds = HashSet<String>()
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            if (kinds.add(kind)) shot("$name-exercise-$kind")
            val miss = !wrong && (ex is ParseExercise || ex is GapExercise)
            answer(ex, correctly = !miss)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                if (miss) {
                    wrong = true
                    shot("$name-feedback-wrong")
                } else if (kinds.add("right")) {
                    shot("$name-feedback-right")
                }
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            assertTrue(++steps < 40)
        }
        shot("$name-lesson-done")
    }

    /** With the system's text at one and a half times its size, nothing is cut off and everything can still be reached. */
    @Test
    fun theMainScreensInLargeText() = tour("a11y-large")

    @Test
    @Config(qualifiers = "+night")
    fun theMainScreensInTheDark() = tour("a11y-dark")

    /**
     * The same tour at 1080 by 1920 pixels, the shape the Play Store asks for in its pictures, and with the
     * sound of the course on the phone: the store's pictures show the app as it is installed, with its
     * buttons to listen (docs/store/listing.md says which picture is which).
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp-480dpi")
    fun theMainScreensAtStoreSize() = tour("store", sound = Extras.readAloud)

    /**
     * On the board of pairs nothing moves when a pair is matched or refused: the tick or the cross has its
     * place from the start. Device test 2 saw a matched meaning grow by a line on a phone 360 dp wide, and
     * push the meanings under it down. The board is played at 320 dp: there its longest meaning fits one line
     * and its mark does not, so that the meaning grows if the place is not kept. (At 360 dp the mark, which
     * is narrower than it was, fits after it, and the test would pass without the place.)
     */
    @Test
    @Config(qualifiers = "w320dp-h640dp-480dpi")
    fun aPairMatchedOrRefusedMovesNothingOnTheBoard() {
        waitForTag("path")
        val vm = vm()
        // The board is drawn by chance from the words of the lesson, and only a long meaning ever needed a
        // second line. So the longest meaning the board can hold is found over many draws, and the lesson is
        // started again until its board holds it.
        val builder = LessonBuilder(vm.content!!)
        val longest = (1..40).flatMap { (builder.build(0, 0).first() as PairsExercise).english }.maxBy { it.length }
        // The meaning that fits a line of this board without its mark and not with it: AnswerMarkTest
        // measures it so. Should the words of the lesson change, another such meaning has to be found.
        assertEquals("buffoon, joker", longest)
        rule.onNodeWithTag("unit-0").performClick()
        var ex: PairsExercise? = null
        var tries = 0
        while (ex == null || longest !in ex.english) {
            assertTrue("no board of the lesson holds '$longest'", tries++ < 60)
            rule.runOnUiThread {
                if (vm.session != null) vm.back()
                vm.startLesson(0, 0)
            }
            rule.waitForIdle()
            ex = vm.session!!.current as PairsExercise
        }

        val tags = ex.latin.map { "latin-$it" } + ex.english.map { "english-$it" }
        fun node(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode()
        fun places() = tags.associateWith { tag -> node(tag).let { it.positionInRoot to it.size } }
        val before = places()

        // A wrong pair first, with the long meaning in it: the cross stands for a moment, and is measured
        // while it stands. The clock is held so that the moment does not pass; a tap is only taken in once
        // the app is idle.
        val la = ex.latin.first { ex.pairs.getValue(it) != longest }
        rule.onNodeWithTag("latin-$la").performClick()
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
        rule.onNodeWithTag("english-$longest").performClick()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(100)
        rule.waitForIdle()
        assertTrue("the cross is shown", node("english-$longest").config.contains(SemanticsProperties.StateDescription))
        assertEquals("with a cross on a wrong pair", before, places())
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()

        for (word in ex.latin) {
            rule.onNodeWithTag("latin-$word").performClick()
            rule.onNodeWithTag("english-${ex.pairs.getValue(word)}").performClick()
            rule.waitForIdle()
            assertTrue("$word is matched", node("latin-$word").config.contains(SemanticsProperties.Disabled))
            assertEquals("after $word was matched", before, places())
        }
    }

    /**
     * In a list of answers too, the verdict moves nothing: an answer keeps its size when the tick or the
     * cross is set after it. The answers to the questions on the passages are the longest the app shows, and
     * many fill their last line; every question of every passage is asked once.
     */
    @Test
    @Config(qualifiers = "w360dp-h640dp-480dpi")
    fun theVerdictDoesNotResizeAnAnswerInAList() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        rule.onNodeWithTag("tab-library").performClick()
        var onTwoLines = 0
        var asked = 0
        for (passage in vm.content!!.passages) {
            rule.onNodeWithTag("passage-${passage.id}").performScrollTo().performClick()
            rule.onNodeWithTag("finish-reading").performClick()
            rule.waitForIdle()
            // each question once: one that was missed comes back at the end, and need not be seen again
            repeat(passage.questions.size) { n ->
                val ex = vm.session!!.current as PassageExercise
                fun sizes() = ex.options.indices.map { rule.onNodeWithTag("answer-$it").fetchSemanticsNode().size }
                val before = sizes()
                onTwoLines += before.count { it.height > before.minOf { size -> size.height } }
                heard.clear()
                answer(ex, correctly = false)
                rule.onNodeWithTag("check").performClick()
                rule.waitForIdle()
                assertVerdictHeard(ex, correctly = false)
                val marked = ex.options.indices.count {
                    rule.onNodeWithTag("answer-$it").fetchSemanticsNode().config.contains(SemanticsProperties.StateDescription)
                }
                assertEquals("the right answer and the wrong pick are marked", 2, marked)
                assertEquals("question ${n + 1} of ${passage.id}", before, sizes())
                asked++
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }
            rule.runOnUiThread {
                var steps = 0
                while (vm.screen != Screen.Library && steps++ < 5) vm.back()
            }
            rule.waitForIdle()
            assertEquals(Screen.Library, vm.screen)
        }
        assertEquals("every question of every passage was asked", vm.content!!.passages.sumOf { it.questions.size }, asked)
        assertTrue("answers of more than one line were among them", onTwoLines > 0)
    }

    @Test
    fun aLearnerCanReadTheCardsAndFinishALesson() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        shot("01-path")

        rule.onNodeWithTag("unit-0").performClick()
        shot("02-unit")

        rule.onNodeWithTag("learn").performClick()
        val cards = content.cards.getValue(0)
        for (i in cards.indices) {
            rule.onNodeWithText(cards[i].title).assertIsDisplayed()
            shot("03-card-${i + 1}")
            rule.onNodeWithTag("card-next").performClick()
        }
        rule.waitForIdle()
        assertTrue(0 in vm.progress.cardsRead)

        rule.onNodeWithTag("start-lesson").performScrollTo().performClick()
        rule.waitForIdle()
        val session = vm.session
        assertNotNull(session)
        val planned = session!!.total
        var missed = false
        var steps = 0
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            // the first parse or gap exercise is answered wrongly, to see the explanation and the repeat
            val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
            if (seen.add(kind)) shot("04-exercise-$kind")
            answer(ex, correctly = !wrong)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
                if (wrong) {
                    missed = true
                    shot("05-feedback-wrong")
                } else if (seen.add("right-$kind")) {
                    shot("05-feedback-right-$kind")
                }
            } else {
                shot("05-pairs-done")
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            steps++
            assertTrue("the lesson does not end", steps < 40)
        }
        assertTrue(missed)
        assertEquals("the missed exercise came back once", planned + 1, steps)

        val done = vm.screen as Screen.LessonDone
        assertEquals(10, done.xp)                      // first time, one mistake: no bonus
        assertEquals(1, done.mistakes)
        shot("06-lesson-done")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(1, vm.progress.times(0, 0))
        assertEquals(10, vm.progress.totalXp)
        shot("07-unit-after")
    }

    @Test
    fun everyUnitOpensAndItsLessonsStart() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.runOnUiThread { vm.setUnlockAll(true) }
        val before = vm.progress.lessonsCompleted
        val kindsHeard = HashSet<String>()
        // the sound of the course is on the phone: in a build that reads aloud every sentence that has a file
        // has its button, when it may; in a build that does not, nothing changes
        onPhone(packOfTheCourse())
        val kindsRead = HashSet<String>()
        var withoutSound = 0
        var cardsQuoted = 0
        for (unit in content.units) {
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            for ((i, card) in content.cards.getValue(unit.n).withIndex()) {
                rule.onNodeWithTag("card-title").assertTextEquals(card.title)
                if (unit.n in STAGE_TWO_SHOTS) shot("12-unit${unit.n + 1}-card-${i + 1}")
                // a sentence quoted on a card has its button, where its sound is on the phone
                val quoted = card.blocks.filterIsInstance<Block.Example>().map { ReadAloud.sentence(it.sentence!!) }
                    .filter { Extras.readAloud && it in withSound }
                assertEquals("card ${i + 1} of unit ${unit.n + 1}", quoted, aloudShown())
                cardsQuoted += quoted.size
                val quiet = silenced
                if (quoted.isNotEmpty() && unit.n % 10 == 0) {
                    rule.onNodeWithTag("aloud-${quoted[0]}").performScrollTo().performClick()
                    assertEquals(quoted[0], read.last().first)
                }
                rule.onNodeWithTag("card-next").performClick()
                if (quoted.isNotEmpty() && unit.n % 10 == 0) {
                    rule.waitForIdle()
                    assertTrue("the reading stops when the card is left", silenced > quiet)
                }
            }
            rule.waitForIdle()
            rule.runOnUiThread { vm.startLesson(unit.n, unit.lessons - 1) }
            rule.waitForIdle()
            var steps = 0
            while (vm.session != null) {
                val ex = vm.session!!.current!!
                val pictured = unit.n in setOf(5, 8, 10) + STAGE_TWO_SHOTS && seen.add("${unit.n}-${ex::class.simpleName}")
                if (pictured) shot("10-unit${unit.n + 1}-${ex::class.simpleName}")
                heard.clear()
                assertAloud(ex, answered = false)
                answer(ex, correctly = true)
                if (ex !is PairsExercise) {
                    rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag("feedback-right").assertIsDisplayed()
                    if (pictured && unit.n in STAGE_TWO_SHOTS) shot("10-unit${unit.n + 1}-${ex::class.simpleName}-checked")
                }
                assertVerdictHeard(ex, correctly = true)
                kindsHeard += ex::class.simpleName!!
                // asked for, the sentence is read; going on from it stops the reading
                val name = assertAloud(ex, answered = true)
                if (name != null) {
                    rule.onNodeWithTag("aloud-$name").performScrollTo().performClick()
                    assertEquals(name, read.last().first)
                    kindsRead += ex::class.simpleName!!
                } else if ((ex.heardAfterAnswer ?: (ex as? TilesExercise)?.sentence ?: (ex as? TranslateExercise)?.sentence) != null) {
                    withoutSound++
                }
                val quiet = silenced
                val progressBefore = vm.progress
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
                if (name != null) assertTrue("the reading stops when the learner goes on", silenced > quiet)
                if (vm.session == null) assertHeard(soundOfTheEnd(vm, progressBefore)) else assertHeard()
                steps++
                assertTrue(steps < 40)
            }
            rule.onNodeWithTag("xp-earned").assertIsDisplayed()
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        assertEquals(before + content.units.size, vm.progress.lessonsCompleted)
        // the verdict was listened for on every kind of exercise a lesson can hold: all but the questions on a
        // passage, which are heard where the passages are read
        assertEquals(setOf("PairsExercise", "ParseExercise", "GapExercise", "TilesExercise", "FindExercise", "BuildExercise",
            "TableExercise", "TranslateExercise", "ScanExercise", "SyllableExercise"), kindsHeard)
        // and a sentence was read aloud in every kind of exercise that has one, in a build that reads aloud;
        // some sentences have no sound (a word whose vowel lengths are not known), and those had no button
        assertEquals(if (Extras.readAloud) kindsHeard - setOf("PairsExercise", "TableExercise") else emptySet<String>(), kindsRead)
        if (Extras.readAloud) assertTrue("a sentence without sound was met", withoutSound > 0) else assertEquals(0, read.size)
        if (Extras.readAloud) assertTrue("most sentences quoted on the cards can be heard", cardsQuoted > 1000) else assertEquals(0, cardsQuoted)
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-2"))
        rule.onNodeWithTag("stage-2").assertIsDisplayed()
        shot("13-path-stage2")
        rule.runOnUiThread { vm.open(Screen.Profile) }
        shot("11-profile")
    }

    /**
     * The questions that are new in Stage 3: active or passive, the tense a participle makes with sum,
     * the degree of an adjective, what a case is doing, what answer a question expects, and the word a
     * relative refers to. Each is found in a lesson, pictured, answered and pictured again.
     */
    @Test
    fun theNewQuestionsOfStageThreeAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = ""): (Exercise) -> Boolean =
            { it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) }
        val wanted = listOf(
            Triple("voice", "3.01", parse(QuestionKind.VOICE)),
            Triple("compound", "3.02", parse(QuestionKind.COMPOUND)),
            Triple("antecedent", "3.05", { ex: Exercise -> ex is FindExercise && ex.kind == FindKind.ANTECEDENT }),
            Triple("use-question", "3.06", parse(QuestionKind.USE, "q.")),
            Triple("use-ablative", "3.08", parse(QuestionKind.USE, "abl.")),
            Triple("degree", "3.08", parse(QuestionKind.DEGREE)),
        )
        showQuestions(vm, "14-stage3", wanted, missed = setOf("voice", "use-ablative"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-3"))
        rule.onNodeWithTag("stage-3").assertIsDisplayed()
        shot("13-path-stage3")
    }

    /**
     * The questions that are new in Stage 4: which participle, which infinitive (in one word and in two),
     * the ablative absolute, the accusative that is the subject of an infinitive, and the deponent.
     */
    @Test
    fun theNewQuestionsOfStageFourAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = "", two: Boolean? = null): (Exercise) -> Boolean =
            { it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) && (two == null || (it.partner != null) == two) }
        val wanted = listOf(
            Triple("participle", "4.01", parse(QuestionKind.PARTICIPLE)),
            Triple("ablative-absolute", "4.02", parse(QuestionKind.USE, "abl.absolute")),
            Triple("infinitive", "4.03", parse(QuestionKind.INFINITIVE, "perf", two = false)),
            Triple("infinitive-two-words", "4.04", parse(QuestionKind.INFINITIVE, two = true)),
            Triple("accusative-subject", "4.04", parse(QuestionKind.USE, "acc.subject")),
            Triple("deponent", "4.05", parse(QuestionKind.VOICE, "dep")),
        )
        showQuestions(vm, "15-stage4", wanted, missed = setOf("deponent", "accusative-subject"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-4"))
        rule.onNodeWithTag("stage-4").assertIsDisplayed()
        shot("13-path-stage4")
    }

    /**
     * The questions that are new in Stage 5: indicative or subjunctive, the tense of a subjunctive, the
     * verb in the subjunctive to be tapped, and why a verb is in the subjunctive, once for each unit.
     */
    @Test
    fun theNewQuestionsOfStageFiveAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = "", subjunctive: Boolean? = null): (Exercise) -> Boolean = {
            it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) &&
                (subjunctive == null || Forms.subjunctive(it.token.formKey ?: "") == subjunctive)
        }
        val unit = vm.content!!.units.first { it.id == "5.01" }
        rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
        rule.waitForIdle()
        shot("18-stage5-card")
        rule.runOnUiThread { vm.back() }
        rule.waitForIdle()
        val wanted = listOf(
            Triple("mood", "5.01", parse(QuestionKind.VERB_FORM, "subj")),
            Triple("why-main-clause", "5.01", parse(QuestionKind.USE, "subj.")),
            Triple("find-subjunctive", "5.01", { ex: Exercise -> ex is FindExercise && ex.kind == FindKind.MOOD }),
            Triple("tense", "5.02", parse(QuestionKind.TENSE, subjunctive = true)),
            Triple("why-purpose-or-result", "5.02", parse(QuestionKind.USE, "subj.")),
            Triple("why-cum", "5.03", parse(QuestionKind.USE, "subj.cum")),
            Triple("why-reported-question", "5.04", parse(QuestionKind.USE, "subj.question")),
        )
        showQuestions(vm, "18-stage5", wanted, missed = setOf("why-purpose-or-result", "tense"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-5"))
        rule.onNodeWithTag("stage-5").assertIsDisplayed()
        rule.onNodeWithText("Stage 5 · The subjunctive").assertIsDisplayed()
        shot("13-path-stage5")
    }

    /**
     * The questions that are new in Stage 6: how a condition is meant, why the main clause of one is in
     * the subjunctive, gerund or gerundive and what it is doing, the supine, and the two imperatives.
     */
    @Test
    fun theNewQuestionsOfStageSixAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        fun parse(kind: QuestionKind, answer: String = "", key: String = ""): (Exercise) -> Boolean = {
            it is ParseExercise && it.kind == kind && it.answer.startsWith(answer) && (it.token.formKey ?: "").startsWith(key)
        }
        for ((id, name) in listOf("6.01" to "conditions", "6.02" to "gerund", "6.03" to "supine")) {
            val unit = vm.content!!.units.first { it.id == id }
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            rule.waitForIdle()
            shot("19-stage6-card-$name")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        val wanted = listOf(
            Triple("condition", "6.01", parse(QuestionKind.USE, "cond.")),
            Triple("condition-unreal", "6.01", parse(QuestionKind.USE, "cond.unreal")),
            Triple("why-would", "6.01", parse(QuestionKind.USE, "subj.would")),
            Triple("which-verbal", "6.02", parse(QuestionKind.VERBAL, "ger")),
            Triple("gerundive-doing", "6.02", parse(QuestionKind.USE, "gv.must")),
            Triple("gerund-doing", "6.02", parse(QuestionKind.USE, "gv.noun")),
            Triple("supine", "6.03", parse(QuestionKind.VERBAL, "sup")),
            Triple("deponent-order", "6.03", parse(QuestionKind.VERB_FORM, "imp", "imp.pass.")),
            Triple("future-order", "6.03", parse(QuestionKind.VERB_FORM, "imp.fut")),
        )
        showQuestions(vm, "19-stage6", wanted, missed = setOf("condition-unreal", "which-verbal", "future-order"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-6"))
        rule.onNodeWithTag("stage-6").assertIsDisplayed()
        rule.onNodeWithText("Stage 6 · Conditions, gerund and supine").assertIsDisplayed()
        shot("13-path-stage6")
    }

    /** Stage 7: what makes a syllable long or short, and a hexameter and a pentameter to scan. */
    @Test
    fun theVerseQuestionsOfStageSevenAreShown() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.setUnlockAll(true) }
        for ((id, name) in listOf("7.01" to "syllables", "7.02" to "hexameter", "7.03" to "couplet", "7.04" to "poets")) {
            val unit = vm.content!!.units.first { it.id == id }
            rule.runOnUiThread { vm.open(Screen.Cards(unit.n)) }
            rule.waitForIdle()
            shot("20-stage7-card-$name")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        fun scan(metre: String, elision: Boolean = false): (Exercise) -> Boolean = {
            it is ScanExercise && it.verse.metre == metre && (!elision || it.verse.syllables.any { s -> s.elided })
        }
        val wanted = listOf(
            Triple("syllable", "7.01", { ex: Exercise -> ex is SyllableExercise && "pos" in ex.answers }),
            Triple("syllable-short", "7.01", { ex: Exercise -> ex is SyllableExercise && "short" in ex.answers }),
            Triple("scan-hexameter", "7.02", scan("hexameter")),
            Triple("scan-elision", "7.02", scan("hexameter", elision = true)),
            Triple("scan-pentameter", "7.03", scan("pentameter")),
            Triple("scan-couplet", "7.03", { ex: Exercise -> ex is ScanExercise && ex.line == 0 && ex.sentence.verse.size == 2 }),
        )
        showQuestions(vm, "20-stage7", wanted, missed = setOf("syllable-short", "scan-elision", "scan-couplet"))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        waitForTag("path")
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("stage-7"))
        rule.onNodeWithTag("stage-7").assertIsDisplayed()
        rule.onNodeWithText("Stage 7 · Verse").assertIsDisplayed()
        shot("13-path-stage7")
    }

    /**
     * Finds each wanted question in a lesson of its unit, pictures it, answers it (wrongly for the
     * names in [missed], to show what a miss looks like) and pictures it again.
     */
    private fun showQuestions(
        vm: AppViewModel,
        shots: String,
        wanted: List<Triple<String, String, (Exercise) -> Boolean>>,
        missed: Set<String>,
    ) {
        for ((name, id, isWanted) in wanted) {
            val unit = vm.content!!.units.first { it.id == id }
            var found = false
            var tries = 0
            while (!found) {
                assertTrue("no lesson of $id asks about $name", tries < 60)
                rule.runOnUiThread { vm.startLesson(unit.n, tries % unit.lessons) }
                rule.waitForIdle()
                tries++
                val at = vm.session!!.queue.indexOfFirst(isWanted)
                if (at >= 0) {
                    repeat(at) {
                        val ex = vm.session!!.current!!
                        answer(ex, correctly = true)
                        if (ex !is PairsExercise) rule.onNodeWithTag("check").performClick()
                        rule.onNodeWithTag("continue").performClick()
                        rule.waitForIdle()
                    }
                    val ex = vm.session!!.current!!
                    assertTrue(isWanted(ex))
                    shot("$shots-$name")
                    val wrong = name in missed
                    answer(ex, correctly = !wrong)
                    rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
                    shot("$shots-$name-checked")
                    found = true
                }
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
            }
        }
    }

    /**
     * Writing a translation: the learner's own words are set beside the course's and the learner says
     * whether they had the sense; the course's own words are marked right at once.
     */
    @Test
    fun aTranslationIsWrittenAndCompared() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.runOnUiThread { vm.setUnlockAll(true) }
        val unit = content.units.first { it.id == "2.05" }
        fun open(): TranslateExercise {
            repeat(60) { tries ->
                rule.runOnUiThread { vm.startLesson(unit.n, tries % unit.lessons) }
                rule.waitForIdle()
                val at = vm.session!!.queue.indexOfFirst { it is TranslateExercise }
                // not the last exercise: answering that one ends the lesson, and there is no session left to look at
                if (at >= 0 && at < vm.session!!.queue.size - 1) {
                    repeat(at) {
                        val ex = vm.session!!.current!!
                        answer(ex, correctly = true)
                        if (ex !is PairsExercise) rule.onNodeWithTag("check").performClick()
                        rule.onNodeWithTag("continue").performClick()
                        rule.waitForIdle()
                    }
                    return vm.session!!.current as TranslateExercise
                }
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
            }
            throw AssertionError("no lesson of ${unit.id} asks for a translation")
        }

        // other words than the course's: compare, and judge
        var ex = open()
        shot("16-translate")
        rule.onNodeWithTag("check").assertIsNotEnabled()
        heard.clear()
        rule.onNodeWithTag("translation-input").performTextInput("Something of my own")
        rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("reference").assertTextEquals(ex.sentence.translation)
        shot("16-translate-compared")
        val before = vm.session!!.completed
        rule.onNodeWithTag("rate-right").performClick()
        rule.waitForIdle()
        // the learner judged it, not the app: nothing is heard, for "I had it" or for "I missed it"
        assertHeard()
        assertEquals(before + 1, vm.session!!.completed)
        assertEquals(0, vm.session!!.mistakes)
        rule.runOnUiThread { vm.back() }
        rule.waitForIdle()

        // "I missed it": the sentence comes back at the end, like any missed exercise
        ex = open()
        heard.clear()
        rule.onNodeWithTag("translation-input").performTextInput("No idea")
        rule.onNodeWithTag("check").performClick()
        val queued = vm.session!!.queue.size
        rule.onNodeWithTag("rate-wrong").performClick()
        rule.waitForIdle()
        assertHeard()
        assertEquals(1, vm.session!!.mistakes)
        assertEquals(queued + 1, vm.session!!.queue.size)
        assertEquals(ex, vm.session!!.queue.last())
        rule.runOnUiThread { vm.back() }
        rule.waitForIdle()

        // the course's own words, whatever the capitals and stops
        ex = open()
        rule.onNodeWithTag("translation-input").performTextInput(ex.sentence.translation.uppercase().trimEnd('.', ':', '?', '!'))
        heard.clear()
        rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("feedback-right").assertIsDisplayed()
        assertHeard(Sound.RIGHT)
        shot("16-translate-same")
    }

    /**
     * The placement test: offered before the first lesson; two stages passed and the third failed
     * opens the units of the first two.
     */
    @Test
    fun thePlacementTestOpensTheStagesThatArePassed() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.onNodeWithTag("placement-card").assertIsDisplayed()
        shot("17-path-placement-offer")
        rule.onNodeWithTag("placement-card").performClick()
        rule.onNodeWithTag("placement-title").assertIsDisplayed()
        shot("17-placement-intro")
        rule.onNodeWithTag("placement-begin").performClick()
        rule.waitForIdle()
        val session = vm.session!!
        assertEquals(Activity.PLACEMENT, session.activity)
        assertEquals(content.units.maxOf { it.stage } * LessonBuilder.PLACEMENT_QUESTIONS, session.total)
        var asked = 0
        var stagesHeard = 0
        var pictured = false
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val stage = vm.session!!.stage
            val sentence = when (ex) {
                is ParseExercise -> ex.sentence
                is GapExercise -> ex.sentence
                is FindExercise -> ex.sentence
                is ScanExercise -> ex.sentence
                is SyllableExercise -> ex.sentence
                else -> throw AssertionError("not a question on one sentence: $ex")
            }
            assertEquals(stage, content.units[sentence.unit].stage)
            if (stage == 3 && !pictured) {
                shot("17-placement-question")
                pictured = true
            }
            // the first two stages are known; the third is not
            heard.clear()
            answer(ex, correctly = stage < 3)
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag(if (stage < 3) "feedback-right" else "feedback-wrong").assertIsDisplayed()
            assertVerdictHeard(ex, correctly = stage < 3)
            // the sixth right answer of a stage passes it, and going on from it is heard as that
            val passes = vm.session!!.stageRight == LessonBuilder.PLACEMENT_PASS
            assertEquals("stage $stage, question ${asked + 1}", stage < 3 && (asked + 1) % LessonBuilder.PLACEMENT_PASS == 0, passes)
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            // the end of the test is not a lesson finished: a test that ends on a stage not passed ends in silence
            if (passes) assertHeard(Sound.STAGE) else assertHeard()
            if (passes) stagesHeard++
            asked++
            assertTrue(asked < 56)
        }
        assertEquals("two stages were passed, and each was heard once", 2, stagesHeard)
        // six right answers pass a stage; the third wrong one ends the test
        assertEquals(2 * LessonBuilder.PLACEMENT_PASS + 3, asked)
        val done = vm.screen as Screen.PlacementDone
        assertEquals(2, done.stages)
        assertEquals(24, done.start)
        assertEquals(12, done.right)
        rule.onNodeWithTag("placement-result").assertTextEquals("Start at Unit 25")
        // in a build that has her, Catula stands here and is glad; she does not cheer as at a lesson's end
        if (Extras.companion) {
            assertEquals("glad", rule.onNodeWithTag("companion-placed").fetchSemanticsNode().config[CompanionMood])
        } else {
            rule.onAllNodesWithTag("companion-placed").assertCountEquals(0)
        }
        rule.onAllNodesWithTag("companion-end").assertCountEquals(0)
        shot("17-placement-done")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Path, vm.screen)

        val progress = vm.progress
        assertEquals(24, progress.placed)
        assertEquals(23, progress.reached)
        assertEquals(0, progress.totalXp)
        assertTrue(progress.items.isEmpty())                                   // nothing was learnt, so nothing to review
        assertTrue(progress.unlocked(content.units[24], content.units))
        assertFalse(progress.unlocked(content.units[25], content.units))
        assertTrue(content.passages.filter { it.unit < 24 }.all { progress.unlocked(it, content.units) })
        rule.onAllNodesWithTag("placement-card").assertCountEquals(0)
        rule.onNodeWithTag("path").performScrollToNode(hasTestTag("unit-25"))
        rule.onNodeWithTag("unit-24").assertIsDisplayed()
        shot("17-path-after-placement")

        // taken again, it starts at the third stage; passing that and the fourth opens everything
        rule.runOnUiThread { vm.open(Screen.Profile) }
        rule.onNodeWithTag("placement-open").performScrollTo().performClick()
        rule.onNodeWithTag("placement-begin").performClick()
        rule.waitForIdle()
        assertEquals(3, vm.session!!.stage)
        val last = content.units.maxOf { it.stage }
        heard.clear()
        while (vm.session != null) {
            answer(vm.session!!.current!!, correctly = true)
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        // every stage passed is heard, the last one too, with which the test ends
        rule.waitForIdle()
        assertEquals(if (Extras.sounds && soundsOn) last - 2 else 0, heard.count { it == Sound.STAGE })
        assertEquals(emptyList<Sound>(), heard.filter { it != Sound.STAGE && it != Sound.RIGHT })
        assertEquals(null, (vm.screen as Screen.PlacementDone).start)
        assertEquals(content.units.size, vm.progress.placed)
        shot("17-placement-all")
    }

    /**
     * Turning the phone makes Android build the screen again. On the emulator that emptied the exercise in hand:
     * pairs already matched and tiles already placed were gone. What was entered stays, and so does the verdict on it.
     */
    @Test
    fun turningThePhoneKeepsTheAnswerInHand() {
        waitForTag("path")
        val vm = vm()
        rule.runOnUiThread { vm.startLesson(0, 0) }
        rule.waitForIdle()
        val kinds = HashSet<String>()
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            answer(ex, correctly = true)
            if (kinds.add(ex::class.simpleName!!)) {
                // entered and not yet checked
                rule.activityRule.scenario.recreate()
                rule.waitForIdle()
                assertSame("the exercise is the one that was on screen", ex, vm().session?.current)
                rule.onNodeWithTag(if (ex is PairsExercise) "continue" else "check").assertIsEnabled()
                if (ex !is PairsExercise) {
                    rule.onNodeWithTag("check").performClick()
                    rule.activityRule.scenario.recreate()
                    rule.waitForIdle()
                    rule.onNodeWithTag("feedback-right").assertIsDisplayed()
                }
            } else if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        assertTrue("several kinds of exercise were turned: $kinds", kinds.size >= 3)
        assertEquals("nothing was marked wrong for being turned", 0, (vm.screen as Screen.LessonDone).mistakes)
    }

    /**
     * Opened from the home screen when it was first opened some other way (an installer's "Open" button), Android
     * starts a second copy of the screen on top of the first. The second steps aside; the first, the root, stays.
     */
    @Test
    fun aSecondCopyOfTheAppStepsAside() {
        waitForTag("path")
        val fromHome = android.content.Intent(android.content.Intent.ACTION_MAIN)
            .addCategory(android.content.Intent.CATEGORY_LAUNCHER)
        val second = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, fromHome)
        org.robolectric.Shadows.shadowOf(second.get()).setIsTaskRoot(false)
        second.create()
        assertTrue("the copy on top closes itself", second.get().isFinishing)
        second.destroy()
        // opened on top for some other reason than the home screen's icon, a copy is left alone
        val other = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, android.content.Intent())
        org.robolectric.Shadows.shadowOf(other.get()).setIsTaskRoot(false)
        other.create()
        assertFalse("only the home screen's request is turned away", other.get().isFinishing)
        other.destroy()
        assertFalse("the first stays", rule.activity.isFinishing)
        rule.onNodeWithTag("path").assertIsDisplayed()
    }

    /** The card in hand is kept when the screen is built again, and so is the question whether to leave a lesson. */
    @Test
    fun turningThePhoneKeepsTheCardAndTheQuestion() {
        waitForTag("path")
        val vm = vm()
        rule.onNodeWithTag("unit-0").performClick()
        rule.onNodeWithTag("learn").performClick()
        rule.onNodeWithTag("card-next").performClick()
        val cards = vm.content!!.cards.getValue(0).size
        rule.onNodeWithText("2 / $cards").assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText("2 / $cards").assertIsDisplayed()
        rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
        rule.waitForIdle()
        rule.onNodeWithTag("quit").performClick()
        rule.onNodeWithText(rule.activity.getString(R.string.quit_title)).assertIsDisplayed()
        rule.activityRule.scenario.recreate()
        rule.waitForIdle()
        rule.onNodeWithText(rule.activity.getString(R.string.quit_title)).assertIsDisplayed()
    }

    /** The screen in front: the one the test began with, until Android has ended the app and started it afresh. */
    private var afresh: org.robolectric.android.controller.ActivityController<MainActivity>? = null

    /**
     * What Android does to an app left in the background when it wants the memory: it asks the app what to
     * keep, ends it, and when the learner comes back builds everything anew and hands the note back. Nothing
     * else is carried over: the view model is a new one. Returns the new view model.
     */
    private fun endTheAppAndComeBack(): AppViewModel {
        val note = android.os.Bundle()
        val old = afresh
        if (old == null) {
            rule.activityRule.scenario.onActivity {
                androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(it, note)
            }
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.DESTROYED)
        } else {
            old.saveInstanceState(note).pause().stop().destroy()
        }
        val next = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup(note)
        afresh = next
        rule.waitForIdle()
        return ViewModelProvider(next.get())[AppViewModel::class.java]
    }

    /**
     * Left in the background in the middle of a lesson, the app may be ended by Android. Coming back, the
     * learner finds the same exercise with what they had entered, checked or not, and the lesson ends with
     * the same count as if nothing had happened: once done, one mistake. The same holds when the learner
     * closes the app from the recent apps or restarts the phone, where Android hands nothing back and the
     * note on the phone itself brings the lesson back (docs/PLAN.md, decision 26).
     */
    @Test
    fun aLessonIsTakenUpAgainAfterAndroidEndsTheApp() {
        waitForTag("path")
        var vm = vm()
        rule.onNodeWithTag("unit-0").performClick()
        rule.onNodeWithTag("start-lesson").performClick()
        rule.waitForIdle()
        val kinds = HashSet<String>()
        var missed = false
        heard.clear()
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
            if (wrong) missed = true
            answer(ex, correctly = !wrong)
            // the first of each kind, and the one answered wrongly
            if (kinds.add(ex::class.simpleName!!) || wrong) {
                // entered and not yet checked
                var before = vm.session!!.told()
                val first = vm
                vm = endTheAppAndComeBack()
                waitForTag("quit")
                assertTrue("it is another run of the app", vm !== first && vm.life != first.life)
                assertEquals(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), vm.stack.toList())
                assertEquals("the lesson as it stood, with what was entered", before, vm.session!!.told())
                assertEquals(ex, vm.session!!.current)
                rule.onNodeWithTag(if (ex is PairsExercise) "continue" else "check").assertIsEnabled()
                // a board's pairs were heard as they were made; the lesson coming back makes no sound
                if (ex is PairsExercise) assertVerdictHeard(ex, correctly = true) else assertHeard()
                if (ex !is PairsExercise) {
                    // checked, and the verdict on screen
                    rule.onNodeWithTag("check").performClick()
                    rule.waitForIdle()
                    assertVerdictHeard(ex, correctly = !wrong)
                    before = vm.session!!.told()
                    vm = endTheAppAndComeBack()
                    waitForTag("continue")
                    assertEquals("the lesson with its verdict", before, vm.session!!.told())
                    rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
                    // the verdict is shown again, and is not heard again
                    assertHeard()
                }
            } else {
                if (ex !is PairsExercise) rule.onNodeWithTag("check").performClick()
                assertVerdictHeard(ex, correctly = !wrong)
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            // the first lesson of the day and not the last of its unit: the lesson's own sound
            if (vm.session == null) assertHeard(Sound.LESSON) else assertHeard()
        }
        assertTrue("several kinds of exercise were in hand when the app was ended: $kinds", kinds.size >= 3)
        assertTrue("one was answered wrongly", missed)
        val done = vm.screen as Screen.LessonDone
        assertEquals("the one mistake was counted once", 1, done.mistakes)
        assertEquals(org.latinteacher.app.progress.Streak.lessonXp(firstTime = true, mistakes = 1), done.xp)
        assertEquals("the lesson is done once", 1, vm.progress.times(0, 0))
        assertEquals("and earned its XP once", done.xp, vm.progress.days.values.sum())
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals("from the end of the lesson, back to its unit", Screen.UnitDetail(0), vm.screen)

        // Closed from the recent apps in the middle of the next lesson, or the phone restarted: the app left the
        // screen first, which is when Android asks what to keep, and then hands nothing back to the new run.
        val onPhone = java.io.File(vm.getApplication<android.app.Application>().noBackupFilesDir, "lesson.json")
        assertFalse("a finished lesson leaves no note on the phone", onPhone.exists())
        rule.runOnUiThread { vm.startLesson(0, 1) }
        rule.waitForIdle()
        answer(vm.session!!.current!!, correctly = true)
        if (vm.session!!.current !is PairsExercise) rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        answer(vm.session!!.current!!, correctly = true)
        val entered = vm.session!!.told()
        val closed = vm
        afresh!!.saveInstanceState(android.os.Bundle()).pause().stop().destroy()
        assertTrue("the note is on the phone", onPhone.exists())
        afresh = org.robolectric.Robolectric.buildActivity(MainActivity::class.java).setup()
        waitForTag("quit")
        vm = ViewModelProvider(afresh!!.get())[AppViewModel::class.java]
        assertTrue("it is another run of the app", vm !== closed && vm.life != closed.life)
        assertEquals(listOf(Screen.Path, Screen.UnitDetail(0), Screen.Lesson), vm.stack.toList())
        assertEquals("the second exercise, with what was entered", entered, vm.session!!.told())
        assertEquals("the lesson is not counted yet", 0, vm.progress.times(0, 1))
        // taken up, the note was tried and is gone from the phone; it is there again once the app leaves the screen
        assertFalse(onPhone.exists())
        afresh!!.pause().saveInstanceState(android.os.Bundle()).stop()
        assertTrue("left again, the note is on the phone again", onPhone.exists())
        afresh!!.restart().resume()
        rule.waitForIdle()
        assertEquals("back in front in the same run of the app, the lesson as it was", entered, vm.session!!.told())
        val left = vm.session!!.queue.size - vm.session!!.position
        if (vm.session!!.current !is PairsExercise) rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals("the rest of the lesson, and no more", left - 1, play(vm))
        assertEquals("the lesson is done once", 1, vm.progress.times(0, 1))
        assertFalse("and its note is gone", onPhone.exists())
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()

        // ended while it was in front, a lesson in hand that was never written anywhere: the path, and no lesson
        rule.runOnUiThread { vm.startLesson(0, 1) }
        rule.waitForIdle()
        assertEquals("a lesson is in hand", Screen.Lesson, vm.screen)
        val note = org.latinteacher.app.ui.KeptLesson.write(vm.stack.toList(), vm.session!!, vm.content!!.stamp)
        assertTrue("and its note can be read", org.latinteacher.app.ui.KeptLesson.read(note, vm.content!!) != null)
        // then with that very note sent from outside, in the intent that opens the app, as any app can send it:
        // as Android keeps it, and as plain text. Only what Android kept is taken up.
        val starts = listOf<(android.content.Intent) -> Unit>(
            { },
            { it.putExtra("lesson", android.os.Bundle().apply { putString("lesson", note) }) },
            { it.putExtra("lesson", note) },
        )
        for (extras in starts) {
            afresh!!.pause().stop().destroy()
            val intent = android.content.Intent(vm.getApplication<android.app.Application>(), MainActivity::class.java).also(extras)
            val plain = org.robolectric.Robolectric.buildActivity(MainActivity::class.java, intent).setup()
            afresh = plain
            waitForTag("path")
            val last = ViewModelProvider(plain.get())[AppViewModel::class.java]
            assertEquals(null, last.session)
            assertEquals(listOf<Screen>(Screen.Path), last.stack.toList())
        }
    }

    /** The languages marked on the text of the node with this tag, as a screen reader is given them. */
    private fun languagesOf(tag: String): Set<String> =
        rule.onAllNodesWithTag(tag)[0].fetchSemanticsNode().config.getOrNull(SemanticsProperties.Text).orEmpty()
            .flatMap { text -> text.spanStyles.mapNotNull { it.item.localeList } }
            .flatMap { list -> list.map { it.toLanguageTag() } }.toSet()

    /** The pieces of this text that are marked as Latin. */
    private fun latinIn(text: androidx.compose.ui.text.AnnotatedString): List<String> = text.spanStyles
        .filter { span -> span.item.localeList?.map { it.toLanguageTag() } == listOf("la") }
        .map { text.text.substring(it.start, it.end) }

    /**
     * Latin on screen carries its language, so that a screen reader or a braille display can treat it as
     * Latin; the English beside it carries none. Seen in the markup of the course's own texts, in the
     * app's sentences that name a Latin word, and on every exercise of a first lesson.
     */
    @Test
    fun latinIsMarkedAsLatin() {
        val markup = { text: String -> org.latinteacher.app.ui.markup(text) }
        val marked = markup("The ending *-am* marks the **object** of *amat*.")
        assertEquals(listOf("-am", "amat"), latinIn(marked))
        assertEquals("no other language is named", 2, marked.spanStyles.count { it.item.localeList != null })

        // bold italics: what the author wrote, printed after an answer
        val both = markup("The author wrote ***arma virumque cano.***")
        assertEquals("The author wrote arma virumque cano.", both.text)
        val span = both.spanStyles.single { it.item.localeList != null }
        assertEquals("arma virumque cano.", both.text.substring(span.start, span.end))
        assertEquals(androidx.compose.ui.text.font.FontWeight.Bold, span.item.fontWeight)
        assertEquals(androidx.compose.ui.text.font.FontStyle.Italic, span.item.fontStyle)

        // a word filled into one of the app's sentences in bold alone would carry no mark: only the three
        // that print English may do so. Latin is filled in as *%1$s* or ***%1$s***.
        val boldOnly = Regex("""<string name="(\w+)">[^<]*(?<!\*)\*\*%\d\$[sd]\*\*(?!\*)""")
        assertEquals(setOf("use_answer", "tiles_answer", "passage_answer"),
            boldOnly.findAll(java.io.File("src/main/res/values/strings.xml").readText()).map { it.groupValues[1] }.toSet())

        // the sentences that R6 changed: each marks the Latin word it is given, and shows no star
        val naming = listOf(
            R.string.gap_answer, R.string.find_answer, R.string.build_right, R.string.build_answer,
            R.string.table_answer, R.string.syll_answer, R.string.scan_feet, R.string.gap_word,
            R.string.q_case, R.string.q_number, R.string.q_person, R.string.q_verb_form, R.string.q_tense,
            R.string.q_voice, R.string.q_voice_dep, R.string.q_degree, R.string.q_compound, R.string.q_use_case,
            R.string.q_use_subjunctive, R.string.q_use_condition, R.string.q_use_verbal, R.string.q_verbal,
            R.string.q_find_antecedent, R.string.q_participle, R.string.q_infinitive, R.string.q_find_agrees,
            R.string.q_find_object, R.string.q_find_subject,
        )
        for (id in naming) {
            val name = rule.activity.resources.getResourceEntryName(id)
            val text = markup(rule.activity.getString(id, "amat", "other"))
            assertEquals(name, listOf("amat"), latinIn(text))
            assertFalse(name, '*' in text.text)
        }
        val enclitic = markup(rule.activity.getString(R.string.word_with_enclitic, "populus", "que", "and"))
        assertEquals(listOf("populus", "que"), latinIn(enclitic))

        waitForTag("path")
        val vm = vm()

        // the explanations under an answer: the Latin they quote is marked. (Until 1.0-rc20 none of them
        // marked any: "The ending -o (or -m in sum)" stood on a picture for the store.) A star in the
        // wrong place would mark English, or a piece with a space or a quotation mark at its edge.
        val explanations = vm.content!!.explanations
        assertEquals(listOf("-o", "-m", "sum"), latinIn(markup(explanations.getValue("person.1sg").text)))
        for ((key, explanation) in explanations) {
            for (piece in latinIn(markup(explanation.text))) {
                assertTrue("$key: '$piece'", piece.isNotEmpty() && piece == piece.trim() && '"' !in piece)
            }
            // the name of a use may quote Latin too, marked since 1.0-rc21
            for (piece in latinIn(markup(explanation.label.orEmpty()))) {
                assertTrue("$key: '$piece'", piece.isNotEmpty() && piece == piece.trim() && '"' !in piece)
            }
        }
        assertEquals("the explanations that quote Latin", 87,
            explanations.values.count { latinIn(markup(it.text)).isNotEmpty() })
        assertEquals("the names of uses that quote Latin", 9,
            explanations.values.count { latinIn(markup(it.label.orEmpty())).isNotEmpty() })
        assertEquals(listOf("timeo", "metuo", "vereor"), latinIn(markup(explanations.getValue("use.subj.fear").label!!)))
        // after a wrong answer the name is printed in bold within a sentence: its Latin is the same there,
        // also where the name ends in a Latin word and three stars meet ("*mea*, *tua***.")
        for (explanation in explanations.values) {
            val name = explanation.label ?: continue
            val line = markup(rule.activity.getString(R.string.use_answer, name))
            assertEquals(explanation.key, latinIn(markup(name)), latinIn(line))
            val bold = line.spanStyles.filter { it.item.fontWeight == androidx.compose.ui.text.font.FontWeight.Bold }
            assertEquals(explanation.key, org.latinteacher.app.ui.plainText(name), bold.joinToString("") { line.text.substring(it.start, it.end) })
        }

        // Such a name on the screen: on the button of an answer, in the line that names the answer after a
        // wrong one, and in the list of what is missed most. Nowhere a star, everywhere its Latin as Latin.
        val cum = explanations.getValue("use.subj.cum")
        assertEquals(listOf("cum"), latinIn(markup(cum.label!!)))
        val plain = org.latinteacher.app.ui.plainText(cum.label!!)
        fun asksCum(ex: Exercise) = ex is ParseExercise && ex.kind == QuestionKind.USE && ex.answer == "subj.cum"
        /** Starts lessons of that unit until one asks it, and answers rightly up to the question. */
        fun reachTheQuestion(): Exercise {
            var tries = 0
            do {
                assertTrue("no lesson asks what a subjunctive after cum is doing", tries < 300)
                val lesson = tries % vm.content!!.units[cum.unit].lessons
                rule.runOnUiThread { if (vm.session != null) vm.back(); vm.startLesson(cum.unit, lesson) }
                tries++
            } while (vm.session?.queue?.none(::asksCum) != false)
            rule.waitForIdle()
            val asked = vm.session!!.queue.first(::asksCum)
            var before = 0
            while (vm.session!!.current !== asked) {
                assertTrue("the question is not reached", before++ < 40)
                val now = vm.session!!.current!!
                answer(now, correctly = true)
                if (now !is PairsExercise) rule.onNodeWithTag("check").performClick()
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }
            return asked
        }
        fun texts(tag: String) = rule.onNodeWithTag(tag).performScrollTo().fetchSemanticsNode()
            .config[SemanticsProperties.Text]
        // A use is listed as missed once it was known and then missed (a first wrong answer is no forgetting):
        // so the question is answered rightly once, and wrongly when it is met again.
        var asked = reachTheQuestion()
        val button = texts("option-subj.cum").single()
        assertEquals(plain, button.text)
        assertEquals(listOf("cum"), latinIn(button))
        answer(asked, correctly = true)
        rule.onNodeWithTag("check").performClick()
        rule.waitForIdle()
        asked = reachTheQuestion()
        answer(asked, correctly = false)
        rule.onNodeWithTag("check").performClick()
        rule.waitForIdle()
        val named = rule.onNodeWithTag("feedback-wrong").fetchSemanticsNode().config[SemanticsProperties.Text]
            .single { plain in it.text }
        assertFalse(named.text, '*' in named.text)
        assertTrue(named.text, "cum" in latinIn(named))
        rule.runOnUiThread { vm.back(); vm.tab(Screen.Practice) }
        rule.waitForIdle()
        val listed = rule.onNodeWithText(plain).performScrollTo().assertIsDisplayed().fetchSemanticsNode()
            .config[SemanticsProperties.Text].single()
        assertEquals(listOf("cum"), latinIn(listed))
        rule.runOnUiThread { vm.tab(Screen.Path) }
        rule.waitForIdle()
        rule.runOnUiThread { vm.startLesson(0, 0) }
        rule.waitForIdle()
        val latin = setOf("la")
        val checked = HashSet<String>()
        var missed = false
        var steps = 0
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            when (ex) {
                is PairsExercise -> {
                    val la = ex.latin.first()
                    assertEquals("a Latin word to match", latin, languagesOf("latin-$la"))
                    assertEquals("its English meaning", emptySet<String>(), languagesOf("english-${ex.pairs.getValue(la)}"))
                    checked.add(kind)
                }
                is GapExercise -> {
                    assertEquals("a form to put in the gap", latin, languagesOf("option-${ex.answer}"))
                    checked.add(kind)
                }
                is ParseExercise -> {
                    assertEquals("the name of a form", emptySet<String>(), languagesOf("option-${ex.answer}"))
                    val prompt = rule.onNodeWithTag("prompt").fetchSemanticsNode().config
                        .getOrNull(SemanticsProperties.Text).orEmpty().first()
                    if (ex.token.form in prompt.text) {
                        assertTrue("the word asked about: ${prompt.text}", latinIn(prompt).any { ex.token.form in it })
                    }
                    checked.add(kind)
                }
                is TilesExercise -> {
                    assertEquals("an English tile", emptySet<String>(), languagesOf("tile-${ex.sentence.tiles.first()}"))
                    checked.add(kind)
                }
                is org.latinteacher.app.exercise.BuildExercise -> {
                    assertEquals("a Latin tile", latin, languagesOf("tile-${ex.words.first()}"))
                    checked.add(kind)
                }
                is TableExercise -> {
                    assertEquals("a form for the table", latin, languagesOf("tile-${ex.answer(ex.blanks.first())}"))
                    checked.add(kind)
                }
                is FindExercise -> {
                    assertEquals("a word of the sentence", latin, languagesOf("word-${ex.answers.first()}"))
                    checked.add(kind)
                }
                else -> Unit
            }
            // one gap is missed, to see the answer that is then printed
            val wrong = !missed && ex is GapExercise
            answer(ex, correctly = !wrong)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                val feedback = rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").fetchSemanticsNode()
                    .config.getOrNull(SemanticsProperties.Text).orEmpty()
                // what is printed after an answer, an explanation of the course among it, shows no star
                feedback.forEach { assertFalse(it.text, '*' in it.text) }
                if (wrong) {
                    missed = true
                    val form = (ex as GapExercise).answer
                    val line = markup(rule.activity.getString(R.string.gap_answer, form)).text
                    assertTrue("the missing form is printed as Latin", feedback.any { it.text == line && latinIn(it) == listOf(form) })
                    checked.add("the answer to a missed gap")
                }
                if (ex is org.latinteacher.app.exercise.BuildExercise) {
                    assertTrue("what the author wrote is Latin", feedback.any { ex.sentence.text in latinIn(it) })
                }
            }
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            steps++
            assertTrue("the session does not end", steps < 40)
        }
        assertTrue("several kinds of exercise were looked at: $checked", checked.size >= 3)

        // an answer to a question on a passage may name a Latin word in the course's markup: it is shown
        // without its stars, and marked
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        val passage = vm.content!!.passages.first { p -> p.questions.any { q -> q.options.any { '*' in it } } }
        rule.runOnUiThread { vm.setUnlockAll(true) }
        rule.onNodeWithTag("tab-library").performClick()
        rule.onNodeWithTag("passage-${passage.id}").performScrollTo().performClick()
        rule.onNodeWithTag("finish-reading").performClick()   // it stands under the text, outside what scrolls
        rule.waitForIdle()
        var starred = 0
        while (vm.session != null) {
            val ex = vm.session!!.current as PassageExercise
            for (option in ex.options.filter { '*' in it }) {
                val text = rule.onNodeWithTag("answer-${ex.options.indexOf(option)}").performScrollTo().fetchSemanticsNode().config
                    .getOrNull(SemanticsProperties.Text).orEmpty().first()
                assertFalse(text.text, '*' in text.text)
                assertTrue(text.text, latinIn(text).isNotEmpty())
                starred++
            }
            answer(ex, correctly = true)
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        assertTrue("answers that name a Latin word were seen", starred > 0)
    }

    /**
     * Plays the session on screen to its end; returns the number of exercises answered. [end]: the sound its end
     * is to make, where the test is about that; otherwise the end is held to [soundOfTheEnd].
     */
    private fun play(vm: AppViewModel, shots: String? = null, missOnce: Boolean = false, end: Sound? = null): Int {
        var steps = 0
        var missed = !missOnce
        while (vm.session != null) {
            val ex = vm.session!!.current!!
            val kind = ex::class.simpleName!!
            if (shots != null && seen.add("$shots-$kind")) shot("$shots-$kind")
            val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
            if (wrong) missed = true
            heard.clear()
            answer(ex, correctly = !wrong)
            if (ex !is PairsExercise) {
                rule.onNodeWithTag("check").performClick()
                rule.onNodeWithTag(if (wrong) "feedback-wrong" else "feedback-right").assertIsDisplayed()
            }
            assertVerdictHeard(ex, correctly = !wrong)
            // without the sound of the course on the phone, or without the extra, no sentence has a button
            if (!Extras.readAloud || pack.isEmpty()) rule.onAllNodes(aloudButtons).assertCountEquals(0)
            val progressBefore = vm.progress
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            // going on makes no sound, unless it ends the lesson, the review, the drill or the reading
            if (vm.screen is Screen.LessonDone) assertHeard(end ?: soundOfTheEnd(vm, progressBefore)) else assertHeard()
            steps++
            assertTrue("the session does not end", steps < 40)
        }
        return steps
    }

    /**
     * Catula, the wolf cub (roadmap R12). She waits beside the app's name on the path, sits beside the bar of a
     * lesson and answers a right and a wrong answer, and cheers at the lesson's end. A screen reader is told
     * nothing of her and she cannot be tapped. The learner's switch in Profile takes her away and is kept. Where
     * the phone is set to show no animations she answers with her face alone. In a build without the extra
     * there is nobody, no switch, and the screens are as they were.
     */
    @Test
    fun catulaKeepsCompanyAndTheAppIsWholeWithoutHer() {
        waitForTag("path")
        val vm = vm()
        val had = Extras.companion
        val resolver = rule.activity.contentResolver
        // a widget of hers on a home screen, and one day for the app and for the widget
        val day = LocalDate.of(2026, 12, 20)
        rule.runOnUiThread { vm.clock = { day } }
        CompanionWidget.clock = { day }
        val home = org.robolectric.Shadows.shadowOf(android.appwidget.AppWidgetManager.getInstance(rule.activity))
        val widget = home.createWidget(CompanionWidget::class.java, R.layout.companion_widget_small)
        fun onWidget() = home.getViewFor(widget).findViewById<android.widget.TextView>(R.id.companion_streak).text.toString()
        /** The app leaves the screen, as when the learner goes to the home screen, and comes back. */
        fun leaveAndComeBack() {
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            rule.waitForIdle()
        }
        fun mood(tag: String) = rule.onNodeWithTag(tag).fetchSemanticsNode().config[CompanionMood]
        /** The screens are built anew, as they are when the learner goes from one to another. */
        fun again() {
            rule.onNodeWithTag("profile").performClick()
            rule.waitForIdle()
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
        /**
         * Plays a lesson to its end and returns the moods she was seen in after a wrong and a right answer and
         * as the end came; each is null where she was not there. The clock is held while she answers, so that
         * the answer does not pass before it is looked at.
         */
        fun lesson(shots: String?): Triple<String?, String?, String?> {
            rule.runOnUiThread { vm.startLesson(0, 0) }
            rule.waitForIdle()
            var afterWrong: String? = null
            var afterRight: String? = null
            var missed = false
            var steps = 0
            fun there() = rule.onAllNodesWithTag("companion-lesson").fetchSemanticsNodes().isNotEmpty()
            while (true) {
                val ex = vm.session!!.current!!
                if (there()) assertEquals("between two answers she waits", "waiting", mood("companion-lesson"))
                val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
                answer(ex, correctly = !wrong)
                rule.waitForIdle()
                if (ex !is PairsExercise) {
                    rule.mainClock.autoAdvance = false
                    rule.onNodeWithTag("check").performClick()
                    rule.mainClock.advanceTimeBy(300)
                    if (there()) {
                        val now = mood("companion-lesson")
                        if (wrong) afterWrong = now else afterRight = now
                        if (shots != null && seen.add("$shots-${if (wrong) "wrong" else "right"}")) shot("$shots-${if (wrong) "wrong" else "right"}")
                    }
                    // her answer passes: two seconds and a half are more than the longer of the two lasts
                    rule.mainClock.advanceTimeBy(2500)
                    rule.mainClock.autoAdvance = true
                    rule.waitForIdle()
                }
                if (wrong) missed = true
                rule.mainClock.autoAdvance = false
                rule.onNodeWithTag("continue").performClick()
                rule.mainClock.advanceTimeBy(280)
                if (vm.session == null) break
                // what she answered to the pairs of a board passes as well
                rule.mainClock.advanceTimeBy(2500)
                rule.mainClock.autoAdvance = true
                rule.waitForIdle()
                assertTrue("the lesson does not end", ++steps < 40)
            }
            // the screen that ends the lesson, a quarter of a second old: she is in the air of her first jump
            val atTheEnd = if (rule.onAllNodesWithTag("companion-end").fetchSemanticsNodes().isNotEmpty()) mood("companion-end") else null
            if (shots != null && atTheEnd != null) shot("$shots-end-$atTheEnd")
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertTrue("a wrong answer was given", missed)
            return Triple(afterWrong, afterRight, atTheEnd)
        }
        try {
            Extras.companion = true
            rule.runOnUiThread { vm.setUnlockAll(true) }
            again()
            // on the path she waits, and is nothing to a screen reader or to a finger
            assertEquals("waiting", mood("companion-path"))
            val onPath = rule.onNodeWithTag("companion-path").fetchSemanticsNode().config
            assertFalse(onPath.contains(SemanticsProperties.ContentDescription))
            assertFalse(onPath.contains(androidx.compose.ui.semantics.SemanticsActions.OnClick))
            rule.onNodeWithTag("profile").assertIsDisplayed()
            shot("42-companion-path")

            // in a lesson she answers what happens, and at its end she cheers, and then is glad
            assertEquals(Triple("wrong", "right", "cheering"), lesson("42-companion"))
            assertEquals("glad", mood("companion-end"))
            shot("42-companion-end-glad")
            // the widget does not know of the lesson yet; it does when the app has left the screen
            assertEquals("🔥 0", onWidget())
            leaveAndComeBack()
            assertEquals("🔥 1", onWidget())
            assertEquals("glad", mood("companion-end"))
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()

            // where the placement test says where the learner begins, she stands and is glad, and stays so
            fun placed(): String? {
                rule.runOnUiThread { vm.open(Screen.PlacementDone(0, 0, 2, 5)) }
                rule.waitForIdle()
                rule.onNodeWithTag("placement-result").assertIsDisplayed()
                rule.onNodeWithTag("continue").assertIsDisplayed()
                val there = rule.onAllNodesWithTag("companion-placed").fetchSemanticsNodes().isNotEmpty()
                val mood = if (there) mood("companion-placed") else null
                if (there) shot("42-companion-placed")
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
                return mood
            }
            assertEquals("glad", placed())

            // the learner's switch: off, she is nowhere, and that is kept
            rule.onNodeWithTag("profile").performClick()
            rule.onNodeWithTag("companion").performScrollTo().assertIsOn()
            shot("42-companion-profile")
            rule.onNodeWithTag("companion").performClick()
            rule.onNodeWithTag("companion").assertIsOff()
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            rule.onAllNodesWithTag("companion-path").assertCountEquals(0)
            assertEquals(Triple(null, null, null), lesson(null))
            rule.runOnUiThread { vm.back() }
            assertNull(placed())
            assertFalse(rule.activity.getSharedPreferences(Catula.FILE, android.content.Context.MODE_PRIVATE).getBoolean(Catula.ON, true))
            rule.activityRule.scenario.recreate()
            waitForTag("path")
            rule.onAllNodesWithTag("companion-path").assertCountEquals(0)
            rule.onNodeWithTag("profile").performClick()
            rule.onNodeWithTag("companion").performScrollTo().assertIsOff()
            rule.onNodeWithTag("companion").performClick()
            rule.onNodeWithTag("companion").assertIsOn()
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            assertEquals("waiting", mood("companion-path"))

            // a phone set to show no animations: she answers with her face, and at the end she is glad at once
            android.provider.Settings.Global.putFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
            assertEquals(Triple("wrong", "right", "glad"), lesson("42-companion-still"))
            // movement is switched on again outside the app: when the app comes back she is asked anew, and cheers
            android.provider.Settings.Global.putFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            rule.mainClock.autoAdvance = false
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            rule.mainClock.advanceTimeBy(300)
            assertEquals("cheering", mood("companion-end"))
            rule.mainClock.autoAdvance = true
            rule.waitForIdle()
            assertEquals("glad", mood("companion-end"))
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()

            // a build without the extra: nobody anywhere, no switch, and the path's top as it was
            Extras.companion = false
            again()
            rule.onAllNodesWithTag("companion-path").assertCountEquals(0)
            rule.onNodeWithTag("profile").performClick()
            rule.onNodeWithTag("review-constructions").assertExists()
            rule.onAllNodesWithTag("companion").assertCountEquals(0)
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            shot("42-path-without-companion")
            assertEquals(Triple(null, null, null), lesson(null))
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            assertNull(placed())
            // and the screen of privacy, which named the widget, says nothing of one
            fun privacyNamesTheWidget(): Boolean {
                rule.runOnUiThread { vm.open(Screen.Privacy) }
                rule.waitForIdle()
                rule.onNodeWithTag("privacy-title").assertIsDisplayed()
                val named = rule.onAllNodesWithText("The widget on the home screen").fetchSemanticsNodes().isNotEmpty()
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
                return named
            }
            assertFalse(privacyNamesTheWidget())
            Extras.companion = true
            assertTrue(privacyNamesTheWidget())
            Extras.companion = false
            // and leaving the screen brings no widget up to date: the day has turned, and the widget has not
            CompanionWidget.clock = { day.plusDays(2) }
            leaveAndComeBack()
            assertEquals("🔥 1", onWidget())
            Extras.companion = true
            leaveAndComeBack()
            assertEquals("🔥 0", onWidget())
        } finally {
            rule.mainClock.autoAdvance = true
            android.provider.Settings.Global.putFloat(resolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
            CompanionWidget.clock = { LocalDate.now() }
            Extras.companion = had
        }
    }

    @Test
    fun aFreezeKeepsTheStreakAndTheAppIsWholeWithoutIt() {
        waitForTag("path")
        val vm = vm()
        val day = LocalDate.of(2026, 12, 20)
        /** Earns something on each of these days, as lessons would have, and has the app read its record again. */
        fun practised(days: Iterable<LocalDate>) {
            val store = ProgressStore(rule.activity.application)
            for (d in days) store.addXp(10, d)
            store.close()
            rule.runOnUiThread { vm.setStreakFreeze(vm.progress.streakFreeze) }
            rule.waitForIdle()
        }
        val had = Extras.streakFreeze
        val hadSounds = Extras.sounds
        try {
            Extras.streakFreeze = true
            // a week of practice earns a freeze, and the streak card says so
            rule.runOnUiThread { vm.clock = { day.minusDays(2) } }
            practised((3L..9L).map { day.minusDays(it) })
            rule.onNodeWithTag("streak").assertTextContains("7", substring = true)
            rule.onNodeWithTag("streak-freezes").assertTextEquals("1 freeze in hand")
            shot("32-streak-freeze-in-hand")
            // a day is missed, the next is not: the streak has gone on, and the freeze is spent
            practised(listOf(day.minusDays(1)))
            rule.runOnUiThread { vm.clock = { day } }
            rule.waitForIdle()
            rule.onNodeWithTag("streak").assertTextContains("8", substring = true)
            rule.onAllNodesWithTag("streak-freezes").assertCountEquals(0)
            rule.onNodeWithTag("profile").performClick()
            rule.onNodeWithTag("streak-freeze").performScrollTo().assertIsDisplayed()
            rule.onNodeWithTag("streak-freeze-now", useUnmergedTree = true)
                .assertTextContains("You have 0 freezes in hand. The last one was used on", substring = true)
            shot("32-streak-freeze-profile")
            // switched off, the streak is days in a row again; switched on, nothing has been lost
            rule.onNodeWithTag("streak-freeze").performClick()
            rule.waitForIdle()
            assertFalse(vm.progress.streakFreeze)
            assertEquals(1, vm.progress.streak(day))
            rule.onAllNodesWithTag("streak-freeze-now", useUnmergedTree = true).assertCountEquals(0)
            rule.onNodeWithTag("streak-freeze").performClick()
            rule.waitForIdle()
            assertEquals(8, vm.progress.streak(day))

            // a build without the extras: days in a row, no switch, nothing about freezes anywhere
            Extras.streakFreeze = false
            Extras.sounds = false
            rule.runOnUiThread { vm.setStreakFreeze(true) }
            rule.waitForIdle()
            assertEquals(1, vm.progress.streak(day))
            rule.onAllNodesWithTag("streak-freeze").assertCountEquals(0)
            rule.onAllNodesWithTag("sounds").assertCountEquals(0)
            rule.onNodeWithTag("review-constructions").assertExists()
            shot("32-profile-without-extras")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            rule.onNodeWithTag("streak").assertTextContains("1", substring = true)
            rule.onAllNodesWithTag("streak-freezes").assertCountEquals(0)
            // and a week in a row earns nothing there
            practised((0L..0L).map { day.minusDays(it) })
            rule.runOnUiThread { vm.clock = { day.plusDays(6) } }
            practised((1L..6L).map { day.plusDays(it) })
            rule.onNodeWithTag("streak").assertTextContains("8", substring = true)
            rule.onAllNodesWithTag("streak-freezes").assertCountEquals(0)
        } finally {
            Extras.streakFreeze = had
            Extras.sounds = hadSounds
        }
    }

    /**
     * The Latin read aloud (roadmap R9). With the sound of the course on the phone, a sentence of a lesson has
     * its button once it is answered, or from the first where its meaning is what is asked; a sentence of a
     * passage in prose has one, and a line of a poem when the reader asks for them. Each asks for the file of
     * its own text and asks again when tapped again. The reading stops when the learner goes on, when a verdict
     * is heard, and when the app leaves the front; it is not begun over the sound of an answer. Without the
     * pack, and in a build without the extra, there is no button anywhere and nothing is asked for.
     */
    @Test
    fun theLatinIsReadAloudWhereItsSoundIsOnThePhone() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        val had = Extras.readAloud
        val hadSounds = Extras.sounds
        try {
            Extras.readAloud = true
            Extras.sounds = true
            ReadAloud.clock = { 50_000 }
            val names = packOfTheCourse()
            // every file is a text of the course under the name the app gives it
            val sentences = content.sentences.map { ReadAloud.sentence(it.id) }.toSet()
            val prose = content.passages.filter { !it.verse }.flatMap { p -> p.sentences.map { ReadAloud.passageSentence(it.id) } }.toSet()
            for (name in names) {
                assertTrue(name, name in sentences || name in prose || content.passages.any { it.verse && ReadAloud.isLineOf(name, it.id) })
            }
            assertTrue("most sentences of the lessons have sound", names.count { it in sentences } > content.sentences.size * 0.85)
            // the phone's volume keys set the volume the reading is played at, without the sounds as well
            Extras.sounds = false
            rule.activityRule.scenario.recreate()
            assertEquals(android.media.AudioManager.STREAM_MUSIC, volumeKeys())
            Extras.sounds = true
            rule.runOnUiThread { vm.setUnlockAll(true) }

            // no pack yet: a lesson shows no button, answered or not
            rule.runOnUiThread { vm.startLesson(0, 0) }
            rule.waitForIdle()
            while (vm.session!!.current!!.heardAfterAnswer == null) {
                answer(vm.session!!.current!!, correctly = true)
                if (vm.session!!.current !is PairsExercise) rule.onNodeWithTag("check").performClick()
                assertEquals(emptyList<String>(), aloudShown())
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }
            assertEquals(emptyList<String>(), aloudShown())

            // the pack comes: a question about a form does not let the sentence be heard before it is answered
            onPhone(names)
            var ex = vm.session!!.current!!
            var tries = 0
            while (ReadAloud.sentence(ex.heardAfterAnswer!!.id) !in names) {
                assertTrue("no lesson begins with a sentence that has sound", tries++ < 40)
                rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
                rule.waitForIdle()
                while (vm.session!!.current!!.heardAfterAnswer == null) {
                    answer(vm.session!!.current!!, correctly = true)
                    if (vm.session!!.current !is PairsExercise) rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag("continue").performClick()
                    rule.waitForIdle()
                }
                ex = vm.session!!.current!!
            }
            val name = ReadAloud.sentence(ex.heardAfterAnswer!!.id)
            assertAloud(ex, answered = false)
            shot("37-aloud-waits")
            answer(ex, correctly = false)
            val beforeTheVerdict = silenced
            rule.onNodeWithTag("check").performClick()
            rule.onNodeWithTag("feedback-wrong").assertIsDisplayed()
            // the sound of the verdict is not played over a reading: whatever is being read is stopped for it
            assertTrue(silenced > beforeTheVerdict)
            assertEquals(name, assertAloud(ex, answered = true))
            rule.onNodeWithTag("aloud-$name").performScrollTo().assertIsDisplayed()
                .assert(androidx.compose.ui.test.hasContentDescription("Listen to the Latin"))
            shot("37-aloud-answered")
            // the verdict has just been heard: the reading waits for the end of its sound
            read.clear()
            rule.onNodeWithTag("aloud-$name").performClick()
            assertEquals(listOf(name to 50_000L + Sound.WRONG.millis), read.toList())
            // asked again, it is read again
            ReadAloud.clock = { 60_000 }
            rule.onNodeWithTag("aloud-$name").performClick()
            assertEquals(listOf(name, name), read.map { it.first })
            // the app leaves the front of the phone: the reading stops
            var quiet = silenced
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.CREATED)
            assertTrue(silenced > quiet)
            rule.activityRule.scenario.moveToState(androidx.lifecycle.Lifecycle.State.RESUMED)
            rule.waitForIdle()
            // going on stops it too
            rule.onNodeWithTag("aloud-$name").performClick()
            quiet = silenced
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
            assertTrue(silenced > quiet)

            // the cards that the feedback of a wrong answer opens quote sentences of the course: each can be
            // heard there too, and leaving the card stops the reading. Not every feedback has the cards to
            // open, so the lesson is gone through until one has.
            var onCards = 0
            var asks = 0
            while (onCards == 0) {
                val asked = vm.session?.current
                assertNotNull("no feedback of this lesson opened the cards", asked)
                assertTrue("no feedback of this lesson opened the cards", asks++ < 40)
                val wrongly = asked is ParseExercise || asked is GapExercise
                answer(asked!!, correctly = !wrongly)
                if (asked !is PairsExercise) rule.onNodeWithTag("check").performClick()
                rule.waitForIdle()
                if (wrongly && rule.onAllNodesWithTag("open-cards").fetchSemanticsNodes().isNotEmpty()) {
                    val behind = aloudShown()           // the exercise keeps its own button behind the cards
                    rule.onNodeWithTag("open-cards").performClick()
                    rule.waitForIdle()
                    for (card in content.cards.getValue(0)) {
                        rule.onNodeWithTag("card-title").assertTextEquals(card.title)
                        val quoted = card.blocks.filterIsInstance<Block.Example>().map { ReadAloud.sentence(it.sentence!!) }
                            .filter { it in names && it !in behind }
                        for (text in quoted) rule.onNodeWithTag("aloud-$text").assertExists()
                        val heardHere = quoted.isNotEmpty() && onCards++ == 0
                        if (heardHere) {
                            rule.onNodeWithTag("aloud-${quoted[0]}").performScrollTo().performClick()
                            assertEquals(quoted[0], read.last().first)
                        }
                        quiet = silenced
                        rule.onNodeWithTag("card-next").performClick()
                        rule.waitForIdle()
                        if (heardHere) assertTrue("the reading stops when the card is left", silenced > quiet)
                    }
                    assertTrue("a card of the first unit quotes a sentence that can be heard", onCards > 0)
                    rule.onAllNodesWithTag("card-title").assertCountEquals(0)
                }
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }

            // a passage in prose: every sentence that has sound has its button beside "Show English"
            ReadAloud.clock = { 70_000 }            // the sound of the last verdict ended long ago
            rule.runOnUiThread { vm.back(); vm.tab(Screen.Library) }
            var lines = 0
            for (p in content.passages) {
                rule.onNodeWithTag("passage-${p.id}").performScrollTo().performClick()
                rule.onNodeWithTag("passage-title").assertTextEquals(p.title)
                if (!p.verse) {
                    val want = p.sentences.map { ReadAloud.passageSentence(it.id) }.filter { it in names }
                    assertEquals(p.id, want, aloudShown())
                    if (p.id == "john-1") {
                        assertTrue(want.isNotEmpty())
                        shot("38-aloud-prose")
                        read.clear()
                        rule.onNodeWithTag("aloud-${want[0]}").performScrollTo().performClick()
                        // asked long after the last answer's sound: it does not wait
                        assertEquals(listOf(want[0]), read.map { it.first })
                        assertTrue(read.all { it.second <= ReadAloud.clock() })
                        // leaving the passage stops the reading
                        quiet = silenced
                        rule.runOnUiThread { vm.back() }
                        rule.waitForIdle()
                        assertTrue(silenced > quiet)
                        continue
                    }
                } else {
                    // a poem keeps its shape: its lines have their buttons when the reader asks for them
                    val want = names.filter { ReadAloud.isLineOf(it, p.id) }
                    assertTrue("${p.id} has lines that are read", want.isNotEmpty())
                    assertEquals(emptyList<String>(), aloudShown())
                    rule.onNodeWithTag("aloud-lines").performScrollTo().assertTextEquals("Listen line by line").performClick()
                    assertEquals(p.id, want, aloudShown())
                    lines += want.size
                    rule.onNodeWithTag("aloud-lines").assertTextEquals("Hide the listening buttons")
                    // a screen reader tells the buttons apart by the number of the line, counted from 1
                    for (line in listOf(want.first(), want.last())) {
                        rule.onNodeWithTag("aloud-$line").assert(androidx.compose.ui.test.hasContentDescription(
                            "Listen to line ${line.substringAfterLast('-').toInt() + 1}"))
                    }
                    if (p.lines.isNotEmpty()) {
                        if (seen.add("aloud-verse")) shot("38-aloud-verse")
                        read.clear()
                        rule.onNodeWithTag("aloud-${want[0]}").performScrollTo().performClick()
                        // asked long after the last answer's sound: it does not wait
                        assertEquals(listOf(want[0]), read.map { it.first })
                        assertTrue(read.all { it.second <= ReadAloud.clock() })
                        if (seen.add("aloud-turned")) {
                            // the phone is turned: what was being read stops, and the lines keep their buttons
                            quiet = silenced
                            rule.activityRule.scenario.recreate()
                            rule.waitForIdle()
                            assertTrue(silenced > quiet)
                            assertEquals(p.id + " turned", want, aloudShown())
                            rule.onNodeWithTag("aloud-lines").assertTextEquals("Hide the listening buttons")
                            rule.onNodeWithTag("aloud-${want[0]}").performScrollTo().performClick()
                        }
                        // shown scanned, each line is the same line and has the same button; the turn stops the reading
                        quiet = silenced
                        rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
                        rule.waitForIdle()
                        assertTrue(silenced > quiet)
                        assertEquals(p.id + " scanned", want, aloudShown())
                        if (seen.add("aloud-scanned")) shot("38-aloud-scanned")
                        rule.onNodeWithTag("aloud-${want.last()}").performScrollTo().performClick()
                        assertEquals(want.last(), read.last().first)
                        rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
                    }
                    rule.onNodeWithTag("aloud-lines").performScrollTo().performClick()
                    assertEquals(emptyList<String>(), aloudShown())
                }
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
            }
            assertEquals("every file of a line was met on its button", names.count { n -> content.passages.any { ReadAloud.isLineOf(n, it.id) } }, lines)

            // a card of a unit, pictured with the button of a sentence it quotes
            rule.runOnUiThread { vm.open(Screen.Cards(0)) }
            rule.waitForIdle()
            val quoting = content.cards.getValue(0).indexOfFirst { card ->
                card.blocks.any { it is Block.Example && ReadAloud.sentence(it.sentence!!) in names }
            }
            repeat(quoting) { rule.onNodeWithTag("card-next").performClick() }
            val onCard = content.cards.getValue(0)[quoting].blocks.filterIsInstance<Block.Example>()
                .map { ReadAloud.sentence(it.sentence!!) }.first { it in names }
            rule.onNodeWithTag("aloud-$onCard").performScrollTo().assertIsDisplayed()
            shot("38-aloud-card")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()

            // a word of the dictionary: its example sentences can be heard
            rule.onNodeWithTag("tab-reference").performClick()
            rule.onNodeWithTag("section-dictionary").performClick()
            rule.onNodeWithTag("search").performTextInput("aqu")
            rule.waitForIdle()
            rule.onNodeWithTag("entry-aqua").performClick()
            val examples = content.sentences.filter { s -> s.tokens.any { it.lemma == "aqua" } }.take(3)
                .map { ReadAloud.sentence(it.id) }.filter { it in names }
            assertTrue(examples.isNotEmpty())
            assertEquals(examples, aloudShown())
            shot("38-aloud-dictionary")
            read.clear()
            rule.onNodeWithTag("aloud-${examples[0]}").performScrollTo().performClick()
            assertEquals(examples[0], read.single().first)
            // a word met only in the passages: a sentence of a passage in prose is its example, and can be heard
            assertTrue(content.sentences.none { s -> s.tokens.any { it.lemma == "calix" } })
            rule.onNodeWithTag("search").performTextReplacement("calix")
            rule.waitForIdle()
            rule.onNodeWithTag("entry-calix").performClick()
            val fromPassages = content.passages.flatMap { p -> p.sentences.filter { s -> s.tokens.any { it.lemma == "calix" } } }.take(3)
                .map { ReadAloud.passageSentence(it.id) }.filter { it in names }
            assertTrue(fromPassages.isNotEmpty())
            assertEquals(fromPassages, aloudShown())
            rule.onNodeWithTag("aloud-${fromPassages[0]}").performScrollTo().performClick()
            assertEquals(fromPassages[0], read.last().first)

            // the profile says what the button is, and the sources name the voice
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("read-aloud").performScrollTo().assertIsDisplayed()
            shot("38-aloud-profile")
            rule.runOnUiThread { vm.open(Screen.Sources) }
            rule.onNodeWithText("The reading aloud").performScrollTo().assertIsDisplayed()
            // the tool that is credited is the one that made the pack, in each voice, and its address can be tapped
            for (reader in Reader.entries) {
                val tool = packList(reader).getString("tool")
                assertTrue(tool, tool in rule.activity.getString(R.string.sources_read_aloud_text))
            }
            rule.onNodeWithTag("link-extra").performScrollTo().assertIsDisplayed()
                .assertTextEquals(rule.activity.getString(R.string.sources_read_aloud_address))
            shot("38-aloud-sources")

            // the pack is gone again, and then the extra: nothing of it is left on any screen
            for (without in listOf("pack", "extra")) {
                if (without == "pack") onPhone(emptySet()) else {
                    onPhone(names)
                    Extras.readAloud = false
                }
                read.clear()
                rule.runOnUiThread { vm.back(); vm.back() }
                rule.runOnUiThread { vm.open(Screen.Sources) }
                rule.onAllNodes(androidx.compose.ui.test.hasText("The reading aloud")).assertCountEquals(0)
                rule.onAllNodesWithTag("link-extra").assertCountEquals(0)
                rule.runOnUiThread { vm.back(); vm.open(Screen.Profile) }
                rule.waitForIdle()
                rule.onAllNodesWithTag("read-aloud").assertCountEquals(0)
                for (reader in Reader.entries) rule.onAllNodesWithTag("read-aloud-voice-${reader.folder}").assertCountEquals(0)
                rule.runOnUiThread { vm.back(); vm.tab(Screen.Library) }
                for (id in listOf("john-1", content.passages.first { it.lines.isNotEmpty() }.id)) {
                    rule.onNodeWithTag("passage-$id").performScrollTo().performClick()
                    rule.onNodeWithTag("passage-title").assertIsDisplayed()
                    rule.onAllNodes(aloudButtons).assertCountEquals(0)
                    rule.runOnUiThread { vm.back() }
                    rule.waitForIdle()
                }
                rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(0, 0) }
                rule.waitForIdle()
                assertEquals(vm.session!!.total, play(vm))
                assertEquals("without the $without nothing is asked for", emptyList<Any>(), read.toList())
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }
        } finally {
            Extras.readAloud = had
            Extras.sounds = hadSounds
        }
    }

    /**
     * The buttons of the reading aloud where room is scarcest: a screen 320 dp wide with the system's text at
     * one and a half times its size. An answered exercise has its button under the options, a sentence of a
     * passage beside "Show the English", a line of verse beside the line, scanned or not. Each is wholly on
     * the screen once it is scrolled to, and each screen is pictured and measured for the finger like the others.
     */
    @Test
    @Config(qualifiers = "w320dp-h640dp-480dpi")
    fun theListeningButtonsInLargeTextOnANarrowScreen() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        val had = Extras.readAloud
        try {
            Extras.readAloud = true
            rule.activityRule.scenario.recreate()
            val names = packOfTheCourse()
            onPhone(names)
            rule.runOnUiThread { vm.setUnlockAll(true) }
            /**
             * The button is wholly on the screen once it is scrolled to. With [atTheRight] it also stands at the
             * right edge, with no more than the screen's margin after it. Returns how far from the left it stands.
             */
            fun whole(tag: String, atTheRight: Boolean = false): Float {
                val node = rule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().fetchSemanticsNode()
                assertTrue("$tag is cut off", node.boundsInRoot.width >= node.size.width - 1 && node.boundsInRoot.height >= node.size.height - 1)
                if (atTheRight) {
                    val after = rule.onRoot().fetchSemanticsNode().size.width - node.boundsInRoot.right
                    assertTrue("$tag is not at the right", after < 40 * rule.activity.resources.displayMetrics.density)
                }
                return node.positionInRoot.x
            }

            // a lesson: the first exercise that keeps its sentence until it is answered
            rule.runOnUiThread { vm.startLesson(0, 0) }
            rule.waitForIdle()
            var steps = 0
            while (vm.session!!.current!!.heardAfterAnswer == null) {
                assertTrue("the lesson has no exercise that waits", steps++ < 40)
                answer(vm.session!!.current!!, correctly = true)
                if (vm.session!!.current !is PairsExercise) rule.onNodeWithTag("check").performClick()
                rule.onNodeWithTag("continue").performClick()
                rule.waitForIdle()
            }
            val ex = vm.session!!.current!!
            answer(ex, correctly = false)
            rule.onNodeWithTag("check").performClick()
            val answered = assertAloud(ex, answered = true)
            assertNotNull("the first lesson's sentences have sound", answered)
            whole("aloud-$answered")
            shot("a11y-large-narrow-aloud-answered")

            // the most that is printed after an answer in this lesson: a sentence built with two forms that are
            // not the author's, each of them explained. (When chance made it the first exercise above, the button
            // was cut off, until 1.0-rc20: what was printed left the exercise less room than the button is high.)
            fun twoTraps() = vm.session?.queue
                ?.indexOfFirst { it is org.latinteacher.app.exercise.BuildExercise && it.traps.size == 2 } ?: -1
            var tries = 0
            do {
                assertTrue("no lesson has a sentence to build with two wrong forms", tries++ < 300)
                rule.runOnUiThread { if (vm.session != null) vm.back(); vm.startLesson(0, 0) }
            } while (twoTraps() < 0)
            rule.waitForIdle()
            val tallest = vm.session!!.queue[twoTraps()]
            /** Answers rightly up to [target], and answers it wrongly. */
            fun missAt(target: Exercise) {
                steps = 0
                while (vm.session!!.current !== target) {
                    assertTrue("the exercise is not reached", steps++ < 40)
                    val now = vm.session!!.current!!
                    answer(now, correctly = true)
                    if (now !is PairsExercise) rule.onNodeWithTag("check").performClick()
                    rule.onNodeWithTag("continue").performClick()
                    rule.waitForIdle()
                }
                answer(target, correctly = false)
                rule.onNodeWithTag("check").performClick()
                rule.waitForIdle()
            }
            /**
             * What is printed is longer than its room: the panel keeps to half the screen, and the end of its texts
             * can be scrolled to. (Since 1.0-rc21 the texts scroll and not the panel: a link stays under them.)
             */
            fun keepsToHalfAndScrolls() {
                val panel = rule.onNodeWithTag("feedback-wrong").fetchSemanticsNode().boundsInRoot
                // the node is what stands within the panel's margin of 14 dp, above and below
                val margins = 2 * 14 * rule.activity.resources.displayMetrics.density
                assertTrue("what is printed takes more than half the screen",
                    panel.height + margins <= rule.onRoot().fetchSemanticsNode().size.height / 2 + 1)
                val texts = { rule.onNodeWithTag("feedback-text", useUnmergedTree = true).fetchSemanticsNode() }
                // how far the texts are scrolled, and how far they can be
                val scrolled = { texts().config[androidx.compose.ui.semantics.SemanticsProperties.VerticalScrollAxisRange] }
                val shown = texts().boundsInRoot
                assertTrue("this is not the case that needs room", scrolled().maxValue() > 1f)
                assertEquals("the texts do not begin at their beginning", 0f, scrolled().value())
                assertTrue("the texts leave the panel", shown.top >= panel.top && shown.bottom <= panel.bottom)
                // as many strokes as the texts are long: one does not reach the end of the longest accounts
                var strokes = 0
                do {
                    val was = scrolled().value()
                    rule.onNodeWithTag("feedback-text", useUnmergedTree = true).performTouchInput { swipeUp() }
                    rule.waitForIdle()
                } while (scrolled().value() > was && scrolled().value() < scrolled().maxValue() - 1f && ++strokes < 20)
                assertTrue("its end cannot be reached", scrolled().value() >= scrolled().maxValue() - 1f)
            }
            missAt(tallest)
            whole("aloud-" + assertAloud(tallest, answered = true)!!)
            shot("a11y-large-narrow-aloud-tallest")
            keepsToHalfAndScrolls()

            // The same where the unit's cards are linked, which is after a question on what a case or a mood is
            // doing: the longest of those accounts run to 230 letters and more. The link keeps its place under the
            // texts, whole and in reach, before they are scrolled and after.
            fun longUse(ex: Exercise) = ex is ParseExercise && ex.kind == QuestionKind.USE &&
                (content.explanations["use.${ex.answer}"]?.text?.length ?: 0) >= 230
            val units = content.explanations.values
                .filter { it.key.startsWith("use.") && it.text.length >= 230 }.map { it.unit }.distinct()
            tries = 0
            do {
                assertTrue("no lesson asks for a use with a long account", tries < 300)
                val unit = units[tries % units.size]
                val lesson = (tries / units.size) % content.units[unit].lessons
                rule.runOnUiThread { if (vm.session != null) vm.back(); vm.startLesson(unit, lesson) }
                tries++
            } while (vm.session?.queue?.none(::longUse) != false)
            rule.waitForIdle()
            missAt(vm.session!!.queue.first(::longUse))
            fun link(): androidx.compose.ui.geometry.Rect {
                val panel = rule.onNodeWithTag("feedback-wrong").fetchSemanticsNode().boundsInRoot
                val node = rule.onNodeWithTag("open-cards").assertIsDisplayed().assertHasClickAction().fetchSemanticsNode()
                assertTrue("the link to the cards is cut off", node.boundsInRoot.height >= node.size.height - 1 &&
                    node.boundsInRoot.width >= node.size.width - 1)
                assertTrue("the link to the cards is not in the panel",
                    node.boundsInRoot.top >= panel.top && node.boundsInRoot.bottom <= panel.bottom + 1)
                assertTrue("the link to the cards is too low for a finger",
                    node.size.height >= 48 * rule.activity.resources.displayMetrics.density - 1)
                return node.boundsInRoot
            }
            val linkBefore = link()
            shot("a11y-large-narrow-feedback-link")
            keepsToHalfAndScrolls()
            assertEquals("the link moved when the texts were scrolled", linkBefore, link())
            shot("a11y-large-narrow-feedback-link-end")

            // a passage in prose
            rule.runOnUiThread { vm.back(); vm.tab(Screen.Library) }
            val prose = content.passages.first { it.id == "john-1" }
            rule.onNodeWithTag("passage-${prose.id}").performScrollTo().performClick()
            val sentences = prose.sentences.map { ReadAloud.passageSentence(it.id) }.filter { it in names }
            assertTrue(sentences.isNotEmpty())
            assertEquals(sentences, aloudShown())
            assertEquals(1, sentences.asReversed().map { whole("aloud-$it", atTheRight = true) }.toSet().size)
            shot("a11y-large-narrow-aloud-prose")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()

            // a poem, as it is printed and then scanned: the longest lines the reader has are hexameters
            val poem = content.passages.first { it.id == "amores-1-1a" }
            rule.onNodeWithTag("passage-${poem.id}").performScrollTo().performClick()
            val lines = names.filter { ReadAloud.isLineOf(it, poem.id) }
            assertTrue(lines.size > 3)
            rule.onNodeWithTag("aloud-lines").performScrollTo().performClick()
            assertEquals(lines, aloudShown())
            // the buttons stand in one column at the right, however long or short each line is
            assertEquals(1, lines.asReversed().map { whole("aloud-$it", atTheRight = true) }.toSet().size)
            shot("a11y-large-narrow-aloud-verse")
            rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
            rule.waitForIdle()
            assertEquals(lines, aloudShown())
            assertEquals(1, lines.asReversed().map { whole("aloud-$it", atTheRight = true) }.toSet().size)
            shot("a11y-large-narrow-aloud-scanned")

            // the choice of the voice in Profile: the row of each voice is wholly on the screen once it is scrolled
            // to, and high enough for a finger (the check of the pictures does not hold that: it measures what
            // answers a touch, which is higher than what is drawn); that no name is cut off is for whoever looks at it
            rule.runOnUiThread { vm.back(); vm.open(Screen.Profile) }
            rule.waitForIdle()
            for (reader in Reader.entries.asReversed()) {
                whole("read-aloud-voice-${reader.folder}")
                rule.onNodeWithTag("read-aloud-voice-${reader.folder}").assertHeightIsAtLeast(48.dp)
                // the button that reads a sentence in this voice keeps its place at the right, whole, however
                // many lines the name beside it takes; that it is large enough to hit is the check of the picture
                whole("read-aloud-sample-${reader.folder}", atTheRight = true)
            }
            shot("a11y-large-narrow-aloud-voices")
        } finally {
            Extras.readAloud = had
        }
    }

    /**
     * The choice between the voices (docs/PLAN.md, decision 19), under "Reading aloud" in Profile. Nicola
     * reads until the learner chooses Sara; the choice is kept in a file of its own, silences what was being
     * read, and the next text asked for is read in the voice chosen. A pack that holds one voice offers no
     * choice and is read in that voice; without a pack, and in a build without the extra, nothing is offered.
     * Beside each name a button reads one sentence of the course in that voice and chooses nothing (decision 21).
     */
    @Test
    fun theLearnerChoosesWhoReadsTheLatin() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        val app = rule.activity.application
        val had = Extras.readAloud
        fun row(reader: Reader) = rule.onNodeWithTag("read-aloud-voice-${reader.folder}")
        fun sample(reader: Reader) = rule.onNodeWithTag("read-aloud-sample-${reader.folder}")
        fun kept() = app.getSharedPreferences(ReadAloud.FILE, android.content.Context.MODE_PRIVATE).getString(ReadAloud.VOICE, null)
        val prose = content.passages.first { it.id == "john-1" }
        /**
         * Opens the passage, asks for its first sentence that has sound, and comes back: the voice it was asked
         * for in. The passage is opened as the app opens it, and not by its row in the library, which is closed
         * until its unit is finished.
         */
        fun listen(): Reader {
            rule.runOnUiThread { vm.open(Screen.Reader(prose.id)) }
            rule.onNodeWithTag("passage-title").assertTextEquals(prose.title)
            val first = aloudShown().first()
            assertEquals(ReadAloud.passageSentence(prose.sentences.first { ReadAloud.passageSentence(it.id) in withSound }.id), first)
            val before = read.size
            rule.onNodeWithTag("aloud-$first").performScrollTo().performClick()
            assertEquals(before + 1, read.size)
            assertEquals(first, read.last().first)
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            return readBy.last()
        }
        try {
            Extras.readAloud = true
            rule.activityRule.scenario.recreate()
            val names = packOfTheCourse()
            onPhone(names)
            assertEquals("until the learner chooses, the first voice reads", Reader.NICOLA, listen())

            // Profile offers the two, by the names the interface gives them, and the first is the one chosen
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("read-aloud").performScrollTo().assertIsDisplayed()
            row(Reader.NICOLA).performScrollTo().assertIsDisplayed().assertIsSelected()
                .assertTextEquals(rule.activity.getString(R.string.read_aloud_voice_nicola))
            row(Reader.SARA).performScrollTo().assertIsDisplayed().assertIsNotSelected()
                .assertTextEquals(rule.activity.getString(R.string.read_aloud_voice_sara))
            assertNull("nothing is kept before the learner chooses", kept())
            // each row is high enough for a finger
            for (reader in Reader.entries) row(reader).assertHeightIsAtLeast(48.dp)
            shot("39-aloud-voices")

            // each voice can be heard before it is chosen: the button beside its name says whose voice it is,
            // reads one sentence of the course in that voice, and chooses nothing
            val quoted = content.sentences.single { ReadAloud.sentence(it.id) == ReadAloud.SAMPLE }
            assertEquals("Cicero, Philippicae 14.32", quoted.citation)
            assertTrue("the sample has its sound", ReadAloud.SAMPLE in names)
            val called = mapOf(Reader.NICOLA to R.string.cd_read_aloud_sample_nicola, Reader.SARA to R.string.cd_read_aloud_sample_sara)
            // the two stand in one column at the right edge, whatever the length of the name beside them
            val places = Reader.entries.map { sample(it).performScrollTo().fetchSemanticsNode().boundsInRoot }
            assertEquals(1, places.map { it.left }.toSet().size)
            assertTrue(rule.onRoot().fetchSemanticsNode().size.width - places.first().right < 40 * rule.activity.resources.displayMetrics.density)
            for (reader in listOf(Reader.SARA, Reader.NICOLA)) {
                sample(reader).performScrollTo().assertIsDisplayed().assertHasClickAction()
                    .assertContentDescriptionEquals(rule.activity.getString(called.getValue(reader)))
                val before = read.size
                sample(reader).performClick()
                assertEquals(before + 1, read.size)
                assertEquals(ReadAloud.SAMPLE, read.last().first)
                assertEquals("read in the voice of its row", reader, readBy.last())
                row(Reader.NICOLA).assertIsSelected()
                row(Reader.SARA).assertIsNotSelected()
                assertNull("hearing a voice chooses nothing", kept())
            }
            // the profile is left while the sample is read: it stops
            val stops = silenced
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
            assertTrue(silenced > stops)
            rule.runOnUiThread { vm.open(Screen.Profile) }
            row(Reader.SARA).performScrollTo().assertIsDisplayed()
            // a voice whose pack does not have that sentence has no button, and is still offered
            onPhone(mapOf(Reader.NICOLA to names, Reader.SARA to names - ReadAloud.SAMPLE))
            sample(Reader.NICOLA).assertExists()
            sample(Reader.SARA).assertDoesNotExist()
            row(Reader.SARA).assertExists()
            onPhone(names)
            sample(Reader.SARA).assertExists()

            // the other is chosen: whatever was being read is silenced, and the choice is kept in a file of its own
            val quiet = silenced
            val asked = read.size
            row(Reader.SARA).performClick()
            row(Reader.SARA).assertIsSelected()
            row(Reader.NICOLA).assertIsNotSelected()
            assertTrue(silenced > quiet)
            assertEquals("choosing reads nothing", asked, read.size)
            assertEquals(Reader.SARA.folder, kept())
            ProgressStore(app).let { store ->
                assertEquals("the record of progress knows nothing of it", "absent", store.setting(ReadAloud.VOICE, "absent"))
                store.close()
            }
            rule.runOnUiThread { vm.back() }
            assertEquals("the next text asked for is read in the voice chosen", Reader.SARA, listen())

            // the phone is turned: the choice stands
            rule.activityRule.scenario.recreate()
            rule.runOnUiThread { vm.open(Screen.Profile) }
            row(Reader.SARA).performScrollTo().assertIsSelected()
            row(Reader.NICOLA).assertIsNotSelected()
            rule.runOnUiThread { vm.back() }

            // a pack with one voice of the two: Profile says what the button is and offers no choice, the one
            // voice reads, and the learner's choice is left as it was for a pack that has it
            onPhone(mapOf(Reader.NICOLA to names))
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("read-aloud").performScrollTo().assertIsDisplayed()
            for (reader in Reader.entries) {
                row(reader).assertDoesNotExist()
                sample(reader).assertDoesNotExist()
            }
            rule.runOnUiThread { vm.back() }
            assertEquals(Reader.NICOLA, listen())
            assertEquals(Reader.SARA.folder, kept())
            onPhone(names)
            assertEquals(Reader.SARA, listen())

            // chosen back, the first voice reads again
            rule.runOnUiThread { vm.open(Screen.Profile) }
            row(Reader.NICOLA).performScrollTo().performClick()
            row(Reader.NICOLA).assertIsSelected()
            assertEquals(Reader.NICOLA.folder, kept())
            rule.runOnUiThread { vm.back() }
            assertEquals(Reader.NICOLA, listen())

            // without the pack, and then without the extra, there is nothing to choose
            for (without in listOf("pack", "extra")) {
                if (without == "pack") onPhone(emptySet()) else {
                    onPhone(names)
                    Extras.readAloud = false
                }
                rule.runOnUiThread { vm.open(Screen.Profile) }
                rule.waitForIdle()
                rule.onAllNodesWithTag("read-aloud").assertCountEquals(0)
                for (reader in Reader.entries) {
                    row(reader).assertDoesNotExist()
                    sample(reader).assertDoesNotExist()
                }
                rule.runOnUiThread { vm.back() }
                rule.waitForIdle()
            }
        } finally {
            Extras.readAloud = had
            app.getSharedPreferences(ReadAloud.FILE, android.content.Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    /** The choice of the voice in the dark, pictured for whoever looks at its colours: no assertion holds them. */
    @Test
    @Config(qualifiers = "+night")
    fun theChoiceOfTheVoiceInTheDark() {
        waitForTag("path")
        val vm = vm()
        val had = Extras.readAloud
        try {
            Extras.readAloud = true
            rule.activityRule.scenario.recreate()
            onPhone(packOfTheCourse())
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("read-aloud-voice-${Reader.SARA.folder}").performScrollTo().assertIsDisplayed()
            shot("a11y-dark-aloud-voices")
        } finally {
            Extras.readAloud = had
        }
    }

    /**
     * The sounds for an answer (roadmap R8). Each verdict is heard when it is given: a right answer, a wrong
     * one, and each pair of the board as it is matched or refused. Going on is silent, until it ends the lesson,
     * which has a sound of its own. The switch in Profile silences all of it and is kept in a file of its own.
     * The same lesson is then played as in a build without the extra: no switch, and nothing is heard.
     */
    @Test
    fun aVerdictAndAFinishedLessonAreHeardUnlessSwitchedOff() {
        waitForTag("path")
        val vm = vm()
        val app = rule.activity.application
        val had = Extras.sounds
        val hadAloud = Extras.readAloud
        try {
            Extras.sounds = true
            // the phone's volume keys set the volume the sounds are played at, on every Android
            rule.activityRule.scenario.recreate()
            assertEquals(android.media.AudioManager.STREAM_MUSIC, volumeKeys())
            heard.clear()
            rule.runOnUiThread { vm.startLesson(0, 0) }
            assertHeard()

            // the board of pairs: one side picked is no pair yet; a wrong pair; then each right one
            val board = vm.session!!.current as PairsExercise
            val first = board.latin.first()
            rule.onNodeWithTag("latin-$first").performClick()
            assertHeard()
            rule.onNodeWithTag("english-${board.english.first { it != board.pairs.getValue(first) }}").performClick()
            assertHeard(Sound.WRONG)
            for (la in board.latin) {
                rule.onNodeWithTag("latin-$la").performClick()
                rule.onNodeWithTag("english-${board.pairs.getValue(la)}").performClick()
                assertHeard(Sound.RIGHT)
            }
            // leaving the board judges nothing more
            rule.onNodeWithTag("continue").performClick()
            assertHeard()

            // the rest of the lesson, with one answer missed: choosing is silent, the check is heard, and going
            // on is silent until it ends the lesson
            var missed = false
            var steps = 0
            while (vm.session != null) {
                val ex = vm.session!!.current!!
                val wrong = !missed && (ex is ParseExercise || ex is GapExercise)
                answer(ex, correctly = !wrong)
                if (ex !is PairsExercise) {
                    assertHeard()
                    rule.onNodeWithTag("check").performClick()
                }
                assertVerdictHeard(ex, correctly = !wrong)
                if (wrong) missed = true
                val last = vm.session!!.let { it.position == it.queue.size - 1 }
                rule.onNodeWithTag("continue").performClick()
                if (last) assertHeard(Sound.LESSON) else assertHeard()
                assertTrue("the lesson does not end", ++steps < 40)
            }
            assertTrue("an answer was missed, and heard as missed", missed)
            assertTrue(vm.screen is Screen.LessonDone)
            // the phone is turned and the last screen is drawn again: the sound went with the moment, not the screen
            rule.activityRule.scenario.recreate()
            rule.onNodeWithTag("done-title").assertIsDisplayed()
            assertHeard()
            rule.onNodeWithTag("continue").performClick()
            assertHeard()

            // the switch in Profile: on at first; switched off, a whole lesson is silent
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("sounds").performScrollTo().assertIsDisplayed().assertIsOn()
            shot("36-profile-sounds")
            rule.onNodeWithTag("sounds").performClick()
            rule.onNodeWithTag("sounds").assertIsOff()
            soundsOn = false
            // it is kept in a file of its own, and the record of progress knows nothing of it
            assertFalse(app.getSharedPreferences(Sounds.FILE, android.content.Context.MODE_PRIVATE).getBoolean(Sounds.ON, true))
            ProgressStore(app).let { store ->
                assertEquals("absent", store.setting("sounds", "absent"))
                store.close()
            }
            val whenSwitchedOff = askedToHear
            rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
            rule.waitForIdle()
            assertTrue(play(vm, missOnce = true) > 3)
            assertTrue(vm.screen is Screen.LessonDone)
            assertEquals("switched off, nothing was asked of the player", whenSwitchedOff, askedToHear)
            rule.onNodeWithTag("continue").performClick()

            // switched on again, a verdict is heard again
            rule.runOnUiThread { vm.open(Screen.Profile) }
            rule.onNodeWithTag("sounds").performScrollTo().assertIsOff().performClick()
            rule.onNodeWithTag("sounds").assertIsOn()
            soundsOn = true
            rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
            rule.waitForIdle()
            assertTrue(play(vm, missOnce = true) > 3)
            assertTrue("switched on again, the lesson was heard", askedToHear > whenSwitchedOff + 3)
            rule.onNodeWithTag("continue").performClick()

            // a build without the extras: Profile has no switch, and the lesson is silent from end to end
            // (the reading aloud keeps the volume keys on the app's sound too: see the test of it)
            Extras.sounds = false
            Extras.readAloud = false
            val withoutTheExtra = askedToHear
            rule.runOnUiThread { vm.tab(Screen.Path); vm.open(Screen.Profile) }
            rule.onNodeWithTag("review-constructions").assertExists()
            rule.onAllNodesWithTag("sounds").assertCountEquals(0)
            // and the volume keys are left as Android has them
            rule.activityRule.scenario.recreate()
            val plain = org.robolectric.Robolectric.buildActivity(android.app.Activity::class.java).setup()
            val asAndroidHasThem = plain.get().volumeControlStream
            plain.pause().stop().destroy()
            assertNotEquals(android.media.AudioManager.STREAM_MUSIC, asAndroidHasThem)
            assertEquals(asAndroidHasThem, volumeKeys())
            rule.runOnUiThread { vm.back(); vm.startLesson(0, 0) }
            rule.waitForIdle()
            assertTrue(play(vm, missOnce = true) > 3)
            assertTrue(vm.screen is Screen.LessonDone)
            assertEquals("without the extra, nothing was asked of the player", withoutTheExtra, askedToHear)
        } finally {
            Extras.sounds = had
            Extras.readAloud = hadAloud
        }
    }

    /**
     * The three moments that have a sound of their own since 1.0-rc18 (docs/PLAN.md, decision 25). The end of a
     * lesson makes one sound and never two: the one for a finished unit when this lesson was the last of its unit
     * still to be done, else the one for the day's goal when its points brought the day to the goal, else the
     * lesson's own. (A stage passed in the placement test is in the test of the placement test.)
     */
    @Test
    fun aFinishedUnitAndTheDaysGoalHaveSoundsOfTheirOwn() {
        waitForTag("path")
        val vm = vm()
        val unit = vm.content!!.units[0]
        assertEquals("this test names the sound of each of the first unit's five lessons", 5, unit.lessons)
        assertEquals(20, vm.progress.dailyGoal)
        val had = Extras.sounds
        val day = LocalDate.of(2026, 12, 13)
        try {
            Extras.sounds = true
            rule.runOnUiThread { vm.clock = { day } }
            /** Plays a lesson of the first unit without a miss, and holds its end to [end] and the day's points to [xp]. */
            fun lesson(n: Int, end: Sound, xp: Int, unitDone: Boolean = false) {
                rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(0, n) }
                rule.waitForIdle()
                assertTrue(play(vm, end = end) > 3)
                assertEquals("lesson ${n + 1}", unitDone, (vm.screen as Screen.LessonDone).unitDone)
                assertEquals("lesson ${n + 1}", xp, vm.progress.xpOn(vm.clock()))
                rule.onAllNodesWithTag("unit-done").assertCountEquals(if (unitDone) 1 else 0)
            }
            lesson(0, Sound.LESSON, 15)
            // the second lesson brings the day from 15 points to 30, past the goal of 20
            lesson(1, Sound.GOAL, 30)
            // the goal is reached once a day: the lessons after it have the lesson's own sound again
            lesson(2, Sound.LESSON, 45)
            lesson(3, Sound.LESSON, 60)
            // the last lesson of the unit still to be done: the unit is finished, and the screen says so
            lesson(4, Sound.UNIT, 75, unitDone = true)
            rule.onNodeWithTag("unit-done").assertTextEquals("You have finished this unit.")
            shot("40-unit-done")
            // the phone is turned: the screen still says it, and nothing is heard again
            rule.activityRule.scenario.recreate()
            rule.onNodeWithTag("unit-done").assertIsDisplayed()
            assertHeard()
            // done again, the same lesson finishes nothing: the unit was finished already
            lesson(4, Sound.LESSON, 85)

            // the next day begins at nothing. A lesson done again is worth 10 points: the second one reaches the
            // goal. A lesson that both finishes a unit and reaches the goal makes the unit's sound alone.
            rule.runOnUiThread { vm.clock = { day.plusDays(1) } }
            lesson(0, Sound.LESSON, 10)
            lesson(1, Sound.GOAL, 20)
            lesson(2, Sound.LESSON, 30)
            rule.runOnUiThread { vm.clock = { day.plusDays(2) }; vm.setUnlockAll(true) }
            val second = vm.content!!.units[1]
            for (n in 0 until second.lessons) {
                rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(1, n) }
                rule.waitForIdle()
                // 15 points each: the second reaches the goal, the last finishes the unit
                play(vm, end = when (n) { second.lessons - 1 -> Sound.UNIT; 1 -> Sound.GOAL; else -> Sound.LESSON })
            }
            assertTrue("the second unit has more than two lessons", second.lessons > 2)
            // with a goal of 10 points, the one lesson that finishes a unit also reaches the goal: one sound, the unit's
            rule.runOnUiThread { vm.clock = { day.plusDays(3) }; vm.setDailyGoal(10) }
            val third = vm.content!!.units[2]
            for (n in 0 until third.lessons - 1) {
                rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(2, n) }
                rule.waitForIdle()
                play(vm, end = if (n == 0) Sound.GOAL else Sound.LESSON)
            }
            rule.runOnUiThread { vm.clock = { day.plusDays(4) }; vm.tab(Screen.Path); vm.startLesson(2, third.lessons - 1) }
            rule.waitForIdle()
            assertEquals(0, vm.progress.xpOn(vm.clock()))
            play(vm, end = Sound.UNIT)
            assertTrue("the day's goal was reached by the same lesson", vm.progress.xpOn(vm.clock()) >= 10)

            // a build without the sounds: the screen still says that the unit is finished, in silence
            Extras.sounds = false
            val fourth = vm.content!!.units[3]
            for (n in 0 until fourth.lessons) {
                rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(3, n) }
                rule.waitForIdle()
                play(vm)
            }
            assertTrue((vm.screen as Screen.LessonDone).unitDone)
            rule.onNodeWithTag("unit-done").assertIsDisplayed()
        } finally {
            Extras.sounds = had
        }
    }

    /**
     * The screen that ends a lesson holds one line more when the lesson finished its unit, and two lines for it
     * on a narrow screen in large text, with the two lines of a lesson in which something was missed. The screen
     * here is 568 dp high: a phone of 640 dp less the bars at its top and its foot, which this test does not
     * draw. "Continue" is whole and large enough for a finger, and everything above it can be reached.
     */
    @Test
    @Config(qualifiers = "w320dp-h568dp-480dpi")
    fun aFinishedUnitInLargeTextOnANarrowScreen() {
        waitForTag("path")
        val vm = vm()
        val unit = vm.content!!.units[0]
        // every lesson of the first unit but the last, answered without the screen
        rule.runOnUiThread {
            for (n in 0 until unit.lessons - 1) {
                vm.startLesson(0, n)
                while (vm.session != null) {
                    vm.answered(true)
                    vm.next()
                }
                vm.tab(Screen.Path)
            }
            vm.startLesson(0, unit.lessons - 1)
        }
        rule.waitForIdle()
        assertTrue(play(vm, missOnce = true, end = Sound.UNIT) > 3)
        val done = vm.screen as Screen.LessonDone
        assertTrue(done.unitDone)
        assertEquals(1, done.mistakes)
        val density = rule.activity.resources.displayMetrics.density
        val button = rule.onNodeWithTag("continue").assertIsDisplayed().fetchSemanticsNode()
        assertTrue("Continue is cut off", button.boundsInRoot.width >= button.size.width - 1 && button.boundsInRoot.height >= button.size.height - 1)
        assertTrue("Continue is ${button.size.height / density} dp high", button.size.height >= 48 * density - 1)
        assertTrue("Continue stands on the screen", button.boundsInRoot.bottom <= rule.onRoot().fetchSemanticsNode().size.height)
        for (tag in listOf("done-title", "unit-done", "xp-earned", "streak", "xp-today")) {
            val node = rule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().fetchSemanticsNode()
            assertTrue("$tag is cut off", node.boundsInRoot.height >= node.size.height - 1)
            assertTrue("$tag lies under Continue", node.boundsInRoot.bottom <= button.boundsInRoot.top + 1)
        }
        shot("41-unit-done-narrow-large")
    }

    /**
     * The screen that ends the placement test on the same narrow screen in large text, with Catula on it in a
     * build that has her: for a learner put at the beginning, for one put at the unit with the longest title,
     * and for one who passed every stage. "Continue" is whole and large enough for a finger, and she and the
     * words can be reached above it.
     */
    @Test
    @Config(qualifiers = "w320dp-h568dp-480dpi")
    fun thePlacementTestEndsInLargeTextOnANarrowScreen() {
        waitForTag("path")
        val vm = vm()
        val longest = vm.content!!.units.filter { it.n > 0 }.maxBy { it.title.length }
        val density = rule.activity.resources.displayMetrics.density
        val stages = vm.content!!.units.maxOf { it.stage }
        val cases = listOf(
            "start" to Screen.PlacementDone(0, 0, 2, 5),
            "long" to Screen.PlacementDone(longest.stage, longest.n, 20, 24),
            "all" to Screen.PlacementDone(stages, null, 42, 42),
        )
        for ((name, done) in cases) {
            rule.runOnUiThread { vm.open(done) }
            rule.waitForIdle()
            val button = rule.onNodeWithTag("continue").assertIsDisplayed().fetchSemanticsNode()
            assertTrue("$name: Continue is cut off: ${button.boundsInRoot.height / density} of ${button.size.height / density} dp",
                button.boundsInRoot.width >= button.size.width - 1 && button.boundsInRoot.height >= button.size.height - 1)
            assertTrue("$name: Continue is ${button.size.height / density} dp high", button.size.height >= 48 * density - 1)
            assertTrue("$name: Continue stands on the screen", button.boundsInRoot.bottom <= rule.onRoot().fetchSemanticsNode().size.height)
            val tags = listOfNotNull("companion-placed".takeIf { Extras.companion }, "done-title", "placement-result", "placement-note")
            for (tag in tags) {
                val node = rule.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().fetchSemanticsNode()
                assertTrue("$name: $tag is cut off", node.boundsInRoot.height >= node.size.height - 1)
                assertTrue("$name: $tag lies under Continue", node.boundsInRoot.bottom <= button.boundsInRoot.top + 1)
            }
            // pictured as the screen opens, from its top
            rule.onNodeWithTag(tags.first()).performScrollTo()
            shot("43-placement-done-narrow-large-$name")
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }
    }

    @Test
    fun constructionsAndScansionComeBackUnlessSwitchedOff() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!
        rule.runOnUiThread { vm.setUnlockAll(true) }
        // a lesson on purpose and result clauses, and one on the hexameter
        for (id in listOf("5.02", "7.02")) {
            val unit = content.units.first { it.id == id }.n
            rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(unit, 0) }
            rule.waitForIdle()
            play(vm)
            rule.onNodeWithTag("continue").performClick()
            rule.waitForIdle()
        }
        val learnt = vm.progress.items.values
        assertTrue("uses are remembered: ${learnt.map { it.key }}", learnt.any { it.isUse })
        assertTrue("scansion is remembered", learnt.any { it.isVerse })

        val later = LocalDate.now().plusDays(5)
        rule.runOnUiThread { vm.clock = { later }; vm.tab(Screen.Practice) }
        rule.waitForIdle()
        rule.onNodeWithTag("review-due").assertIsDisplayed()
        shot("30-practise-constructions-due")
        val due = vm.progress.due(later)
        assertTrue(due.any { it.isConstruction })
        rule.onNodeWithTag("start-review").performClick()
        rule.waitForIdle()
        fun isConstruction(ex: Exercise) =
            ex is ScanExercise || ex is SyllableExercise || ex is ParseExercise && ex.kind == QuestionKind.USE
        val asked = vm.session!!.queue.count(::isConstruction)
        assertTrue("$asked constructions in the review", asked in 1..3)
        play(vm, shots = "31-review")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertTrue("a construction that was right moves away",
            vm.progress.due(later).count { it.isConstruction } < due.count { it.isConstruction })

        // switched off in Profile: the review is one of words and forms, and nothing is forgotten
        val kept = vm.progress.items.size
        rule.runOnUiThread { vm.setReviewConstructions(false) }
        rule.waitForIdle()
        assertTrue(vm.progress.due(later).none { it.isConstruction })
        assertEquals(kept, vm.progress.items.size)
        rule.runOnUiThread { vm.startReview(anyway = true) }
        rule.waitForIdle()
        assertTrue(vm.session!!.queue.none(::isConstruction))
        play(vm)
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        shot("32-practise-words-and-forms-only")
        rule.runOnUiThread { vm.setReviewConstructions(true) }
        rule.waitForIdle()
        assertTrue(vm.progress.reviewItems.any { it.isConstruction })
    }

    @Test
    fun whatWasLearntComesBackAndPassagesCanBeRead() {
        waitForTag("path")
        val vm = vm()
        val content = vm.content!!

        // before the first lesson there is nothing to review
        rule.onNodeWithTag("tab-practice").performClick()
        rule.onNodeWithTag("review-empty").assertIsDisplayed()
        shot("20-practise-empty")

        // one lesson: its words and forms are remembered, and none is due the same day
        rule.runOnUiThread { vm.tab(Screen.Path); vm.startLesson(0, 0) }
        rule.waitForIdle()
        play(vm)
        rule.onNodeWithTag("continue").performClick()
        val learnt = vm.progress.items
        assertTrue("forms are remembered: ${learnt.keys}", learnt.keys.count { it.startsWith("f:") } >= 3)
        assertTrue("words are remembered", learnt.keys.count { it.startsWith("w:") } >= 5)
        assertTrue(learnt.values.all { it.due > LocalDate.now().toEpochDay() })
        rule.onNodeWithTag("tab-practice").performClick()
        rule.onNodeWithTag("review-none").assertIsDisplayed()
        shot("21-practise-nothing-due")

        // five days later they are due
        val later = LocalDate.now().plusDays(5)
        rule.runOnUiThread { vm.clock = { later } }
        rule.waitForIdle()
        rule.onNodeWithTag("review-due").assertIsDisplayed()
        shot("22-practise-due")
        val dueBefore = vm.progress.due(later).size
        assertEquals(learnt.size, dueBefore)

        rule.onNodeWithTag("start-review").performClick()
        rule.waitForIdle()
        val session = vm.session!!
        assertEquals(Activity.REVIEW, session.activity)
        val planned = session.total
        // How many depends on what the lesson happened to teach: five words and three forms can make as little as
        // one board of pairs and one table. This line used to ask for five at least, and failed by chance; the
        // builder promises no least number, only never more than its size.
        assertTrue("a review has $planned exercises", planned <= ReviewBuilder.SIZE)
        // the first points of that day, and fewer than the goal: the review ends with the lesson's sound
        val steps = play(vm, shots = "23-review", missOnce = true, end = Sound.LESSON)
        assertEquals(planned + 1, steps)
        val done = vm.screen as Screen.LessonDone
        assertEquals(Activity.REVIEW, done.activity)
        assertEquals(10, done.xp)
        shot("24-review-done")
        val after = vm.progress
        assertTrue("fewer are due after the review", after.due(later).size < dueBefore)
        assertEquals("the missed form is marked as forgotten", 1, after.items.values.count { it.lapses == 1 })
        assertTrue("what was right moves further away",
            after.items.values.filter { it.key in learnt && it.last == later.toEpochDay() && it.lastRight }
                .all { it.due - it.last > 4 })
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        shot("25-practise-after")

        // a table drill
        rule.onNodeWithTag("drill-decl1.porta").performScrollTo().performClick()
        rule.waitForIdle()
        assertEquals(Activity.DRILL, vm.session!!.activity)
        // the review's 10 points and the drill's 10 make the day's 20: a drill reaches the goal as a lesson does
        assertEquals(5, play(vm, shots = "26-drill", end = Sound.GOAL))
        assertEquals(20, vm.progress.xpOn(later))
        assertEquals(Activity.DRILL, (vm.screen as Screen.LessonDone).activity)
        rule.onNodeWithTag("continue").performClick()

        // the passages are closed until their unit is finished
        rule.onNodeWithTag("tab-library").performClick()
        shot("27-library-locked")
        rule.onNodeWithTag("passage-john-1").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Library, vm.screen)
        rule.runOnUiThread { vm.setUnlockAll(true) }
        rule.waitForIdle()
        shot("28-library")
        for (pack in content.passages.map { it.pack }.distinct()) rule.onNodeWithTag("pack-$pack").assertExists()
        rule.onNodeWithTag("pack-Virgil").performScrollTo()
        shot("28-library-packs")
        rule.onNodeWithTag("passage-john-1").performScrollTo()

        // prose: tap a word, show the English, finish
        rule.onNodeWithTag("passage-john-1").performClick()
        rule.onNodeWithTag("passage-title").assertTextEquals("In the beginning")
        rule.onNodeWithTag("word-0-1").performClick()                      // principio
        rule.onNodeWithTag("word-parse").assertTextContains("ablative singular", substring = true)
        rule.onAllNodesWithTag("english-toggle")[0].performClick()
        rule.onNodeWithTag("english").assertIsDisplayed()
        shot("29-reader-prose")
        val xpBefore = vm.progress.totalXp
        rule.onNodeWithTag("finish-reading").performClick()
        rule.waitForIdle()

        // its questions follow: one is missed and comes back, and only then does the passage count as read
        val questions = vm.session!!
        assertEquals(Activity.READING, questions.activity)
        assertEquals(content.passages.first { it.id == "john-1" }.questions.size, questions.total)
        assertEquals(null, vm.progress.passagesRead["john-1"])
        shot("30-question")
        val first = questions.current as PassageExercise
        answer(first, correctly = false)
        rule.onNodeWithTag("check").performClick()
        rule.onNodeWithTag("feedback-wrong").assertIsDisplayed()
        shot("30-question-missed")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        // the day's goal was reached already, by the review and the drill: a reading ends with the lesson's
        // sound, and finishes no unit
        assertEquals(questions.total, play(vm, end = Sound.LESSON))
        assertEquals(Activity.READING, (vm.screen as Screen.LessonDone).activity)
        assertFalse((vm.screen as Screen.LessonDone).unitDone)
        assertEquals(xpBefore + 15, vm.progress.totalXp)
        assertEquals(1, vm.progress.passagesRead["john-1"])
        shot("30-reader-done")
        rule.onNodeWithTag("continue").performClick()
        rule.waitForIdle()
        assertEquals(Screen.Library, vm.screen)

        // every passage opens; a word with a note shows it
        for (p in content.passages) {
            rule.onNodeWithTag("passage-${p.id}").performScrollTo().performClick()
            rule.onNodeWithTag("passage-title").assertTextEquals(p.title)
            val noted = p.sentences.withIndex().firstNotNullOfOrNull { (i, s) ->
                s.tokens.firstOrNull { it.note != null }?.let { i to it }
            }
            if (noted != null) {
                rule.onNodeWithTag("word-${noted.first}-${noted.second.n}").performScrollTo().performClick()
                rule.onNodeWithTag("word-note").assertIsDisplayed()
            }
            if (p.verse) {
                rule.onNodeWithTag("english-toggle").performScrollTo().performClick()
                rule.onAllNodesWithTag("english")[0].performScrollTo().assertIsDisplayed()
            }
            shot("31-reader-${p.id}")
            if (p.lines.isNotEmpty()) {
                // a poem in a metre the course teaches can be shown scanned, and turned back to its words
                rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
                rule.onNodeWithTag("scanned-0").performScrollTo().assertIsDisplayed()
                rule.onAllNodesWithTag("word-0-0").assertCountEquals(0)
                shot("31-reader-${p.id}-scanned")
                rule.onNodeWithTag("scansion-toggle").performScrollTo().performClick()
                rule.onNodeWithTag("word-0-0").performScrollTo().assertIsDisplayed()
            } else {
                rule.onAllNodesWithTag("scansion-toggle").assertCountEquals(0)
            }
            rule.runOnUiThread { vm.back() }
            rule.waitForIdle()
        }

        // the reference: a grammar card, the tables, and a word looked up
        rule.onNodeWithTag("tab-reference").performClick()
        shot("32-reference-grammar")
        rule.onNodeWithTag("ref-card-2-0").performScrollTo().performClick()
        rule.onNodeWithTag("card-title").assertTextEquals(content.cards.getValue(2)[0].title)
        shot("33-reference-card")
        rule.runOnUiThread { vm.back() }
        rule.onNodeWithTag("section-tables").performClick()
        shot("34-reference-tables")
        rule.onNodeWithTag("section-dictionary").performClick()
        rule.onNodeWithTag("dictionary-count").assertTextContains(content.words.size.toString(), substring = true)
        rule.onNodeWithTag("search").performTextInput("aqu")
        rule.waitForIdle()
        rule.onNodeWithTag("entry-aqua").performClick()
        shot("35-reference-dictionary")
        rule.onNodeWithTag("entry-detail", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("search").performTextInput("zzz")
        rule.onNodeWithTag("nothing").assertIsDisplayed()

        // back from a tab leads to the path
        rule.runOnUiThread { assertTrue(vm.back()) }
        assertEquals(Screen.Path, vm.screen)
    }
}
