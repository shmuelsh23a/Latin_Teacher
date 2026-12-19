package org.latinteacher.app

import android.app.AlarmManager
import android.app.Application
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.ViewFlipper
import androidx.test.core.app.ApplicationProvider
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.latinteacher.app.extras.Catula
import org.latinteacher.app.extras.CompanionWidget
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.extras.Eyes
import org.latinteacher.app.extras.Part
import org.latinteacher.app.extras.Pose
import org.latinteacher.app.extras.Poses
import org.latinteacher.app.extras.keys
import org.latinteacher.app.progress.ProgressStore
import org.latinteacher.app.ui.Moment
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.abs

/**
 * Catula below the screens of the app: how she is drawn, what her widget shows of a day and when it is brought
 * up to date. That she stands on the path, answers a lesson and is glad at its end, and that the app is whole
 * without her, is in the walkthrough. Pictures of her and of the widget are saved under build/outputs/companion.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-420dpi")
class CompanionTest {
    private val app: Application get() = ApplicationProvider.getApplicationContext()
    private val widgets get() = AppWidgetManager.getInstance(app)
    private val day: LocalDate = LocalDate.of(2026, 12, 20)

    private val hadFreeze = Extras.streakFreeze

    @After
    fun normal() {
        CompanionWidget.clock = { LocalDate.now() }
        Extras.streakFreeze = hadFreeze
    }

    private fun save(picture: Bitmap, name: String) {
        val file = File("build/outputs/companion/$name.png")
        file.parentFile.mkdirs()
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** How many points of the picture are drawn on at all. */
    private fun drawn(picture: Bitmap): Int {
        val points = IntArray(picture.width * picture.height)
        picture.getPixels(points, 0, picture.width, 0, 0, picture.width, picture.height)
        return points.count { it ushr 24 != 0 }
    }

    /** The greatest difference between two pictures of one size, in any colour of any point. */
    private fun apart(one: Bitmap, other: Bitmap): Int {
        assertEquals(one.width to one.height, other.width to other.height)
        val a = IntArray(one.width * one.height).also { one.getPixels(it, 0, one.width, 0, 0, one.width, one.height) }
        val b = IntArray(a.size).also { other.getPixels(it, 0, one.width, 0, 0, one.width, one.height) }
        var most = 0
        for (i in a.indices) for (shift in intArrayOf(0, 8, 16, 24)) most = maxOf(most, abs((a[i] ushr shift and 255) - (b[i] ushr shift and 255)))
        return most
    }

    /** Lays one picture over another, as the widget lays her eyes over her. */
    private fun over(under: Bitmap, upper: Bitmap): Bitmap =
        under.copy(Bitmap.Config.ARGB_8888, true).also { Canvas(it).drawBitmap(upper, 0f, 0f, null) }

    @Test
    fun sheIsDrawnInEveryPose() {
        val poses = linkedMapOf(
            "waiting" to Poses.waiting,
            "blinking" to Poses.waiting.alive(breath = 0.5f, blinking = 0.94f, wag = 0.5f),
            "right" to Poses.right(0.3f),
            "right-still" to Poses.rightStill,
            "wrong" to Poses.wrong(0.5f),
            "done-jump" to Poses.done(1.28f),
            "done-land" to Poses.done(2.6f),
            "done-after" to Poses.done(3.15f),
            "glad" to Poses.glad,
            "cheering" to Poses.cheering,
            "asleep" to Poses.asleep,
        )
        val pictures = poses.mapValues { (name, pose) -> CompanionWidget.picture(400, pose).also { save(it, "pose-$name") } }
        // she fills a good part of her square in every pose, and no two of these poses are one picture
        for ((name, picture) in pictures) assertTrue("$name is all but empty", drawn(picture) > 400 * 400 / 5)
        val names = pictures.keys.toList()
        for (i in names.indices) for (j in i + 1 until names.size) {
            assertTrue("${names[i]} and ${names[j]} are the same picture", apart(pictures.getValue(names[i]), pictures.getValue(names[j])) > 100)
        }
        // where nothing may move, a wrong answer shows the middle of the movement it would have been
        assertEquals(0, apart(pictures.getValue("wrong"), CompanionWidget.picture(400, Poses.wrongStill)))
        // drawn twice she is the same: nothing of her is left to chance, the falling leaves neither
        assertEquals(0, apart(pictures.getValue("done-jump"), CompanionWidget.picture(400, Poses.done(1.28f))))
    }

    /**
     * The widget blinks by laying her open eyes over a picture of her without them. The two together must be
     * her whole picture, or she would be seen to change each time the widget is drawn anew.
     */
    @Test
    fun herEyesAndTheRestOfHerMakeUpHerPicture() {
        val whole = CompanionWidget.picture(400, Poses.waiting)
        val rest = CompanionWidget.picture(400, Poses.waiting, Part.WITHOUT_OPEN_EYES)
        val eyes = CompanionWidget.picture(400, Poses.waiting, Part.OPEN_EYES)
        assertTrue("the eyes are a small part of her", drawn(eyes) in 500..6000)
        assertTrue("without her eyes she is another picture", apart(whole, rest) > 100)
        assertTrue("laid together they are her, to a hair", apart(whole, over(rest, eyes)) <= 3)
        // In the widget her picture is higher than wide by a tenth, as the widget asks for it: the line of her
        // eyes is then its middle, which is what the widget's blink closes them about, however the picture is fitted in.
        val inWidget = CompanionWidget.picture(400, Poses.waiting, Part.OPEN_EYES, high = 440)
        val points = IntArray(400 * 440).also { inWidget.getPixels(it, 0, 400, 0, 0, 400, 440) }
        val rows = (0 until 440).filter { y -> (0 until 400).any { x -> points[y * 400 + x] ushr 24 != 0 } }
        assertEquals(0.5f, (rows.first() + rows.last()) / 2f / 440f, 0.005f)
        assertEquals("the widget asks for that picture", 11f / 10f,
            (CompanionWidget.views(app, CompanionWidget.Day(1, 1, 20), wide = false).apply(app, FrameLayout(app))
                .findViewById<ImageView>(R.id.companion_body).drawable as android.graphics.drawable.BitmapDrawable)
                .bitmap.let { it.height.toFloat() / it.width }, 0.01f)
        assertEquals("anim/companion_blink.xml closes them about the middle", 1,
            Regex("android:pivotY=\"50%\"").findAll(File("src/main/res/anim/companion_blink.xml").readText()).count())
        // where her eyes are not open, there is nothing to lay over her
        assertEquals(0, drawn(CompanionWidget.picture(400, Poses.asleep, Part.OPEN_EYES)))
        assertEquals(0, apart(CompanionWidget.picture(400, Poses.asleep), CompanionWidget.picture(400, Poses.asleep, Part.WITHOUT_OPEN_EYES)))
    }

    @Test
    fun aMovementBeginsAndEndsAtRest() {
        // what moves her is back where it began when the movement is over, so that she does not jerk into waiting
        for (pose in listOf(Poses.right(0f), Poses.right(1f), Poses.wrong(0f), Poses.wrong(1f), Poses.done(0f), Poses.done(Poses.DONE_LASTS))) {
            assertEquals(0f, pose.lift, 0f)
            assertEquals(1f, pose.wide, 0f)
            assertEquals(1f, pose.tall, 0f)
            assertEquals(0f, pose.head, 0f)
        }
        for (pose in listOf(Poses.right(0f), Poses.right(1f), Poses.wrong(0f), Poses.wrong(1f), Poses.done(Poses.DONE_LASTS))) {
            assertEquals(0f, pose.armLeft, 0f)
            assertEquals(0f, pose.armRight, 0f)
        }
        // and by then the last leaf has fallen: nothing of the end is left in the air
        assertEquals(0, apart(CompanionWidget.picture(400, Poses.glad), CompanionWidget.picture(400, Poses.done(Poses.DONE_LASTS))))
        // in between she is off the ground, and at a wrong answer she is not: she only tilts her head
        assertTrue(Poses.right(0.3f).lift > 15f)
        assertTrue(Poses.done(0.28f).lift > 30f && Poses.done(1.28f).lift > 30f && Poses.done(2.28f).lift > 30f)
        assertEquals(0f, Poses.wrong(0.5f).lift, 0f)
        assertEquals(-9f, Poses.wrong(0.5f).head, 0f)
        assertEquals(Eyes.OPEN, Poses.wrong(0.5f).eyes)
        // a blink shuts her eyes almost, and they are wide open for most of the time
        assertEquals(1f, Pose().alive(0f, 0.5f, 0f).blink, 0f)
        assertEquals(Pose.SHUT, Pose().alive(0f, 0.94f, 0f).blink, 0.001f)
        // the steps between two moments are gentle and stay between their values
        assertEquals(5f, keys(0.5f, 0f to 0f, 1f to 10f), 0.001f)
        assertEquals(10f, keys(2f, 0f to 0f, 1f to 10f), 0f)
        assertEquals(0f, keys(-1f, 0f to 0f, 1f to 10f), 0f)
    }

    @Test
    fun whatHappensInALessonIsKeptForHerAndHerSwitchIsKept() {
        val catula = Catula(app)
        assertTrue(catula.on)
        assertNull(catula.happened)
        catula.mark(Moment.RIGHT)
        catula.mark(Moment.RIGHT)
        // the same thing twice is two things: she hops at each
        assertEquals(Catula.Happened(Moment.RIGHT, 2), catula.happened)
        catula.switch(false)
        assertFalse(Catula(app).on)
        assertFalse(app.getSharedPreferences(Catula.FILE, Context.MODE_PRIVATE).getBoolean(Catula.ON, true))
        // the switch is not in the record of progress: a build without her reads the same record
        val store = ProgressStore(app)
        assertEquals("unset", store.setting("companion", "unset"))
        store.close()
    }

    /** The widget as the home screen would draw it, at a size in dp: 300 by 160 where it is wide, 140 by 140 where not. */
    private fun drawWidget(day: CompanionWidget.Day, wide: Boolean, name: String, hint: Boolean = true,
                           w: Int = if (wide) 300 else 140, h: Int = if (wide) 160 else 140): View {
        val density = app.resources.displayMetrics.density
        val view = CompanionWidget.views(app, day, wide, hint).apply(app, FrameLayout(app))
        view.measure(View.MeasureSpec.makeMeasureSpec((w * density).toInt(), View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec((h * density).toInt(), View.MeasureSpec.EXACTLY))
        view.layout(0, 0, view.measuredWidth, view.measuredHeight)
        val picture = Bitmap.createBitmap(view.measuredWidth, view.measuredHeight, Bitmap.Config.ARGB_8888)
        view.draw(Canvas(picture))
        save(picture, "widget-$name")
        return view
    }

    private fun View.text(id: Int): String = findViewById<TextView>(id).text.toString()

    @Test
    fun theWidgetShowsTheDay() {
        val asleep = CompanionWidget.Day(streak = 12, xp = 0, goal = 20)
        val awake = CompanionWidget.Day(streak = 12, xp = 8, goal = 20)
        val glad = CompanionWidget.Day(streak = 13, xp = 25, goal = 20)
        assertEquals(listOf(CompanionWidget.State.ASLEEP, CompanionWidget.State.AWAKE, CompanionWidget.State.GLAD),
            listOf(asleep, awake, glad).map { it.state })
        // the goal exactly reached is reached
        assertEquals(CompanionWidget.State.GLAD, CompanionWidget.Day(1, 20, 20).state)

        for ((day, name) in listOf(asleep to "asleep", awake to "awake", glad to "glad")) {
            val small = drawWidget(day, wide = false, name = "small-$name")
            assertEquals("🔥 ${day.streak}", small.text(R.id.companion_streak))
            assertNull("the narrow widget has no room for the day's points", small.findViewById<View>(R.id.companion_xp))
            assertEquals("${day.streak} day streak. Today: ${day.xp} of 20 XP.", small.contentDescription.toString())
            assertTrue("a tap opens the app", small.hasOnClickListeners())

            val wide = drawWidget(day, wide = true, name = "wide-$name")
            assertEquals("🔥 ${day.streak}", wide.text(R.id.companion_streak))
            assertEquals("day streak", wide.text(R.id.companion_streak_label))
            assertEquals("Today: ${day.xp} of 20 XP", wide.text(R.id.companion_xp))
            val bar = wide.findViewById<ProgressBar>(R.id.companion_bar)
            assertEquals(20, bar.max)
            assertEquals(minOf(day.xp, 20), bar.progress)

            for (view in listOf(small, wide)) {
                // her picture is there, and her eyes are laid over it only while she is awake
                assertNotNull(view.findViewById<ImageView>(R.id.companion_body).drawable)
                val eyes = view.findViewById<ViewFlipper>(R.id.companion_eyes)
                assertEquals(if (day === awake) View.VISIBLE else View.GONE, eyes.visibility)
                assertTrue("the eyes are set to blink by themselves", eyes.isAutoStart)
                assertEquals(2, eyes.childCount)
                assertNotNull(eyes.inAnimation)
                if (day === awake) for (i in 0..1) assertNotNull((eyes.getChildAt(i) as ImageView).drawable)
            }
        }
        assertEquals("A lesson today keeps the streak", drawWidget(asleep, true, "wide-asleep").text(R.id.companion_hint))
        assertEquals("A lesson today begins a streak", drawWidget(asleep.copy(streak = 0), true, "wide-no-streak").text(R.id.companion_hint))
        assertEquals("12 more XP to the day's goal", drawWidget(awake, true, "wide-awake").text(R.id.companion_hint))
        assertEquals("The day's goal is reached", drawWidget(glad, true, "wide-glad").text(R.id.companion_hint))
    }

    /**
     * The wide widget at the least sizes it is given: at the width from which it is laid out wide and the
     * least height a widget may have, without its line on the day; and at the height from which that line is
     * shown, with it. Nothing is cut off there, in words or in height, with a long streak and the day's goal
     * passed by a number of two figures.
     */
    @Test
    fun theWideWidgetFitsWhereItIsSmallest() {
        val least = Regex("android:minResizeHeight=\"(\\d+)dp\"").find(File("src/main/res/xml/companion_widget.xml").readText())!!.groupValues[1].toInt()
        val days = listOf(CompanionWidget.Day(streak = 365, xp = 0, goal = 50), CompanionWidget.Day(streak = 365, xp = 38, goal = 50),
            CompanionWidget.Day(streak = 365, xp = 75, goal = 50), CompanionWidget.Day(streak = 0, xp = 0, goal = 20))
        for ((n, day) in days.withIndex()) for (hint in listOf(false, true)) {
            val h = if (hint) CompanionWidget.HINT_FROM else least
            val view = drawWidget(day, wide = true, name = "least-$n-${if (hint) "hint" else "low"}", hint = hint, w = CompanionWidget.WIDE_FROM, h = h)
            // each line has the height it asks for, and the bar its own: a column too high for the widget is squeezed
            val bar = view.findViewById<View>(R.id.companion_bar)
            assertEquals("the bar is squeezed at $h dp", (8 * app.resources.displayMetrics.density).toInt(), bar.height)
            assertEquals(if (hint) View.VISIBLE else View.GONE, view.findViewById<View>(R.id.companion_hint).visibility)
            for (id in listOf(R.id.companion_streak, R.id.companion_streak_label, R.id.companion_xp, R.id.companion_hint)) {
                val text = view.findViewById<TextView>(id)
                if (text.visibility != View.VISIBLE) continue
                val lines = text.layout
                for (line in 0 until lines.lineCount) assertEquals("\"${text.text}\" is cut off at $h dp", 0, lines.getEllipsisCount(line))
                assertTrue("\"${text.text}\" is wider than its place", lines.getLineWidth(0) <= text.width)
                assertTrue("\"${text.text}\" is cut off below at $h dp", lines.height + text.paddingTop + text.paddingBottom <= text.height)
            }
        }
    }

    /** On a phone set to show no animations nothing is laid over her to blink: her eyes are in her picture. */
    @Test
    fun theWidgetDoesNotBlinkWhereThePhoneShowsNoMovement() {
        val awake = CompanionWidget.Day(streak = 12, xp = 8, goal = 20)
        val picture = { v: View -> (v.findViewById<ImageView>(R.id.companion_body).drawable as android.graphics.drawable.BitmapDrawable).bitmap }
        val moving = CompanionWidget.views(app, awake, wide = false).apply(app, FrameLayout(app))
        android.provider.Settings.Global.putFloat(app.contentResolver, android.provider.Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        val still = CompanionWidget.views(app, awake, wide = false).apply(app, FrameLayout(app))
        assertEquals(View.VISIBLE, moving.findViewById<View>(R.id.companion_eyes).visibility)
        assertEquals(View.GONE, still.findViewById<View>(R.id.companion_eyes).visibility)
        assertTrue("her eyes are in the picture then", apart(picture(moving), picture(still)) > 100)
    }

    @Test
    @Config(qualifiers = "+night")
    fun theWidgetInTheDark() {
        val view = drawWidget(CompanionWidget.Day(streak = 12, xp = 8, goal = 20), wide = true, name = "wide-awake-dark")
        // the colours of the dark theme: light words on a dark ground
        assertEquals(0xFFF4E0A6.toInt(), view.findViewById<TextView>(R.id.companion_xp).currentTextColor)
        // asleep on the dark ground, where the letters of her sleep must still show
        drawWidget(CompanionWidget.Day(streak = 12, xp = 0, goal = 20), wide = true, name = "wide-asleep-dark")
        drawWidget(CompanionWidget.Day(streak = 12, xp = 0, goal = 20), wide = false, name = "small-asleep-dark")
    }

    /**
     * The picture the home screen shows of the widget where widgets are chosen (res/drawable-nodpi) is the
     * narrow widget on a day in hand, as this test draws it: it is copied from build/outputs/companion when
     * she or the widget is drawn otherwise. Here it is held to be the widget still: its size, its ground, and
     * her, to her eyes (a picture of her with her eyes shut, or of her a little larger, does not pass). Two
     * points in a thousand may differ, which is the hair by which two machines draw a letter differently; so
     * another number under her would pass.
     */
    @Test
    fun thePictureWhereWidgetsAreChosenIsTheWidget() {
        drawWidget(CompanionWidget.Day(streak = 12, xp = 8, goal = 20), wide = false, name = "preview")
        val drawn = android.graphics.BitmapFactory.decodeFile("build/outputs/companion/widget-preview.png")
        val kept = android.graphics.BitmapFactory.decodeResource(app.resources, R.drawable.companion_widget_preview,
            android.graphics.BitmapFactory.Options().apply { inScaled = false })
        assertEquals(drawn.width to drawn.height, kept.width to kept.height)
        fun other(one: Bitmap, two: Bitmap): Int {
            val a = IntArray(one.width * one.height).also { one.getPixels(it, 0, one.width, 0, 0, one.width, one.height) }
            val b = IntArray(a.size).also { two.getPixels(it, 0, two.width, 0, 0, two.width, two.height) }
            return a.indices.count { i -> intArrayOf(0, 8, 16, 24).any { abs((a[i] ushr it and 255) - (b[i] ushr it and 255)) > 48 } }
        }
        val most = drawn.width * drawn.height / 500
        assertTrue("${other(drawn, kept)} points of the kept picture are not the widget's", other(drawn, kept) < most)
        // and the measure can fail: asleep, she is not the kept picture
        drawWidget(CompanionWidget.Day(streak = 12, xp = 0, goal = 20), wide = false, name = "preview-asleep")
        assertTrue(other(android.graphics.BitmapFactory.decodeFile("build/outputs/companion/widget-preview-asleep.png"), kept) >= most)
    }

    /** Earns something on each of these days, as lessons would have. */
    private fun practised(vararg days: LocalDate, xp: Int = 10) {
        val store = ProgressStore(app)
        for (d in days) store.addXp(xp, d)
        store.close()
    }

    @Test
    fun theWidgetReadsTheRecordByTheRuleOfTheApp() {
        CompanionWidget.clock = { day }
        // nothing done yet, ever
        assertEquals(CompanionWidget.Day(streak = 0, xp = 0, goal = 20), CompanionWidget.read(app))
        // three days in a row to yesterday: the streak is alive today before the day's first lesson
        practised(day.minusDays(3), day.minusDays(2), day.minusDays(1))
        assertEquals(CompanionWidget.Day(streak = 3, xp = 0, goal = 20), CompanionWidget.read(app))
        practised(day, xp = 15)
        assertEquals(CompanionWidget.Day(streak = 4, xp = 15, goal = 20), CompanionWidget.read(app))
        // the goal the learner set in Profile
        ProgressStore(app).apply { setSetting("daily_goal", "10"); close() }
        assertEquals(CompanionWidget.Day(streak = 4, xp = 15, goal = 10), CompanionWidget.read(app))
        assertEquals(CompanionWidget.State.GLAD, CompanionWidget.read(app).state)

        // a day was missed after a week of practice: with the streak freeze the streak goes on, as in the app
        CompanionWidget.clock = { day.plusDays(20) }
        practised(*(10L..16L).map { day.plusDays(it) }.toTypedArray(), day.plusDays(18), day.plusDays(19))
        Extras.streakFreeze = true
        assertEquals(9, CompanionWidget.read(app).streak)
        // switched off by the learner, or in a build without it, it is days in a row
        ProgressStore(app).apply { setSetting("streak_freeze", "0"); close() }
        assertEquals(2, CompanionWidget.read(app).streak)
        ProgressStore(app).apply { setSetting("streak_freeze", "1"); close() }
        Extras.streakFreeze = false
        assertEquals(2, CompanionWidget.read(app).streak)
    }

    @Test
    fun aWidgetOnTheHomeScreenIsBroughtUpToDate() {
        CompanionWidget.clock = { day }
        val home = shadowOf(widgets)
        val provider = ComponentName(app, CompanionWidget::class.java)
        // none on the home screen: nothing is drawn, and nothing asked of Android
        CompanionWidget.refresh(app)
        assertEquals(0, widgets.getAppWidgetIds(provider).size)
        assertNull(shadowOf(app.getSystemService(AlarmManager::class.java)).peekNextScheduledAlarm())

        practised(day.minusDays(1))
        val id = home.createWidget(CompanionWidget::class.java, R.layout.companion_widget_small)
        assertEquals("🔥 1", home.getViewFor(id).text(R.id.companion_streak))
        assertEquals(View.GONE, home.getViewFor(id).findViewById<View>(R.id.companion_eyes).visibility)

        // a lesson is done and the app leaves the screen: the widget follows
        practised(day)
        assertEquals("🔥 1", home.getViewFor(id).text(R.id.companion_streak))
        CompanionWidget.refresh(app)
        assertEquals("🔥 2", home.getViewFor(id).text(R.id.companion_streak))
        assertEquals(View.VISIBLE, home.getViewFor(id).findViewById<View>(R.id.companion_eyes).visibility)

        // made wide, it is laid out wide, with its line on the day where it is high enough; made narrow again, narrow.
        // Of the two sizes Android gives, an upright phone's widget has the lesser width and the greater height.
        fun sized(width: Int, height: Int, handed: Boolean = true) {
            widgets.updateAppWidgetOptions(id, Bundle().apply {
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, width)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, width)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, height)
                putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, height)
            })
            CompanionWidget().onAppWidgetOptionsChanged(app, widgets, id, if (handed) widgets.getAppWidgetOptions(id) else null)
        }
        sized(CompanionWidget.WIDE_FROM, CompanionWidget.HINT_FROM)
        assertEquals("Today: 10 of 20 XP", home.getViewFor(id).text(R.id.companion_xp))
        assertEquals(View.VISIBLE, home.getViewFor(id).findViewById<View>(R.id.companion_hint).visibility)
        assertEquals("10 more XP to the day's goal", home.getViewFor(id).text(R.id.companion_hint))
        sized(CompanionWidget.WIDE_FROM, CompanionWidget.HINT_FROM - 1)
        assertEquals("Today: 10 of 20 XP", home.getViewFor(id).text(R.id.companion_xp))
        assertEquals(View.GONE, home.getViewFor(id).findViewById<View>(R.id.companion_hint).visibility)
        // a launcher that hands over no sizes with its word ends nothing: they are read from Android
        sized(CompanionWidget.WIDE_FROM - 1, CompanionWidget.HINT_FROM, handed = false)
        assertNull(home.getViewFor(id).findViewById<View>(R.id.companion_xp))

        // it has asked to be told of the turn of the day, by an alarm that wakes nothing
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        val alarm = alarms.peekNextScheduledAlarm()
        assertNotNull(alarm)
        assertEquals(AlarmManager.RTC, alarm!!.type)
        assertEquals(day.plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() + 5_000, alarm.triggerAtMs)
        assertEquals("Android may send it up to ten minutes later, and not later", CompanionWidget.NEW_DAY_WITHIN, alarm.windowLengthMs)
        assertEquals(1, alarms.scheduledAlarms.size)
        // the day turns: she is asleep again, and the streak stands, alive until the day is over
        CompanionWidget.clock = { day.plusDays(1) }
        CompanionWidget().onReceive(app, shadowOf(alarm.operation).savedIntent)
        assertEquals("🔥 2", home.getViewFor(id).text(R.id.companion_streak))
        assertEquals(View.GONE, home.getViewFor(id).findViewById<View>(R.id.companion_eyes).visibility)
        // a day missed: the streak is over (this build's streak freeze has nothing in hand after two days)
        CompanionWidget.clock = { day.plusDays(2) }
        CompanionWidget.refresh(app)
        assertEquals("🔥 0", home.getViewFor(id).text(R.id.companion_streak))

        // the last widget is taken from the home screen: the alarm is taken back
        CompanionWidget().onDisabled(app)
        assertEquals(0, alarms.scheduledAlarms.size)
    }

    /** The two sizes Android gives a widget, as a home screen of four columns gives them for a widget of two cells by two. */
    private fun twoCells() = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 170)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 220)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 340)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
    }

    /** And for a widget of three cells by two: wide either way, high enough for its line on the day only upright. */
    private fun threeCells() = Bundle().apply {
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 260)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 220)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 500)
        putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120)
    }

    /**
     * The home screen chooses between the two layouts it is handed, by the way it is held itself: upright, a
     * widget of two cells is narrow, whatever way the phone was held when the app brought it up to date.
     */
    @Test
    fun anUprightHomeScreenTakesTheLayoutForItsOwnSize() {
        val view = CompanionWidget.views(app, CompanionWidget.Day(12, 8, 20), twoCells()).apply(app, FrameLayout(app))
        assertNull("two cells on an upright home screen are narrow", view.findViewById<View>(R.id.companion_xp))
        assertEquals("🔥 12", view.text(R.id.companion_streak))
        // three cells upright are wide, and as high as an upright home screen makes them: the line on the day is there
        val three = CompanionWidget.views(app, CompanionWidget.Day(12, 8, 20), threeCells()).apply(app, FrameLayout(app))
        assertEquals("Today: 8 of 20 XP", three.text(R.id.companion_xp))
        assertEquals(View.VISIBLE, three.findViewById<View>(R.id.companion_hint).visibility)
        // where both sizes ask for one layout, one is handed over; where the home screen gives no sizes, the narrow one
        for (sizes in listOf(null, Bundle())) {
            assertEquals(R.layout.companion_widget_small, CompanionWidget.views(app, CompanionWidget.Day(12, 8, 20), sizes).layoutId)
        }
    }

    /** And held on its side, where the same two cells are wide and low, it takes the wide layout without its line on the day. */
    @Test
    @Config(qualifiers = "+land")
    fun aHomeScreenOnItsSideTakesTheLayoutForItsOwnSize() {
        val view = CompanionWidget.views(app, CompanionWidget.Day(12, 8, 20), twoCells()).apply(app, FrameLayout(app))
        assertEquals("Today: 8 of 20 XP", view.text(R.id.companion_xp))
        assertEquals(View.GONE, view.findViewById<View>(R.id.companion_hint).visibility)
        // her eyes are laid over her in whichever layout is taken
        assertEquals(View.VISIBLE, view.findViewById<View>(R.id.companion_eyes).visibility)
        // three cells on their side are wide and low: the line on the day, there upright, is not there
        val three = CompanionWidget.views(app, CompanionWidget.Day(12, 8, 20), threeCells()).apply(app, FrameLayout(app))
        assertEquals("Today: 8 of 20 XP", three.text(R.id.companion_xp))
        assertEquals(View.GONE, three.findViewById<View>(R.id.companion_hint).visibility)
    }

    /** A record of progress that cannot be read leaves the widget as it was, and ends nothing. */
    @Test
    fun aWidgetThatCannotBeDrawnEndsNothing() {
        CompanionWidget.clock = { day }
        val home = shadowOf(widgets)
        practised(day)
        val id = home.createWidget(CompanionWidget::class.java, R.layout.companion_widget_small)
        assertEquals("🔥 1", home.getViewFor(id).text(R.id.companion_streak))
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        CompanionWidget().onDisabled(app)
        assertEquals(0, alarms.scheduledAlarms.size)
        CompanionWidget.clock = { throw IllegalStateException("no day") }
        CompanionWidget.refresh(app)
        CompanionWidget().onUpdate(app, widgets, intArrayOf(id))
        assertEquals("🔥 1", home.getViewFor(id).text(R.id.companion_streak))
        assertEquals(0, alarms.scheduledAlarms.size)
        // the record cannot be read once, and the day can be told after that: the widget stays as it was, and
        // has still asked to be told of the next day, which may draw it
        var asked = 0
        CompanionWidget.clock = { if (asked++ == 0) throw IllegalStateException("no record") else day.plusDays(3) }
        CompanionWidget.refresh(app)
        assertEquals("🔥 1", home.getViewFor(id).text(R.id.companion_streak))
        assertEquals(1, alarms.scheduledAlarms.size)
    }

    /**
     * The widget is part of the extra: a build without it switches the widget off in the manifest, so that the
     * home screen offers none. Either way it is closed to other apps.
     */
    @Test
    fun theWidgetIsOfferedOnlyInABuildThatHasHer() {
        // asked for together with what is switched off: Android names no switched-off part of an app otherwise
        val receiver = app.packageManager.getReceiverInfo(ComponentName(app, CompanionWidget::class.java),
            android.content.pm.PackageManager.MATCH_DISABLED_COMPONENTS)
        assertEquals(BuildConfig.COMPANION, receiver.enabled)
        assertEquals(BuildConfig.COMPANION, app.resources.getBoolean(R.bool.companion_widget))
        assertFalse(receiver.exported)
        assertEquals(BuildConfig.COMPANION, Extras.companion)
    }
}
