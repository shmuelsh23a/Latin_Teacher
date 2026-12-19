package org.latinteacher.app.extras

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import androidx.annotation.VisibleForTesting
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import org.latinteacher.app.R
import org.latinteacher.app.progress.ProgressStore
import java.time.LocalDate
import java.time.ZoneId

/**
 * Catula's widget for the home screen (docs/PLAN.md, decision 30): she, the streak and the day's goal. Where
 * the widget is wide it also shows the day's points with their bar and a line on what the day still wants.
 * She is asleep until the day's first lesson, awake while the goal is being reached, and glad once it is.
 * Tapping the widget opens the app as its icon does.
 *
 * - It is made with Android's own classes for widgets and no library. Google's newer library for them (Glance)
 *   rests on WorkManager, which adds permissions to the app, and this app asks for none.
 * - Android draws a widget for the app from a short list of things and runs none of the app's code while it
 *   is shown. So she does not hop or wave here as she does in a lesson: her picture is drawn when the widget
 *   is brought up to date, and the one thing that moves is her blink, which the layout does by itself
 *   (layout/companion_widget_small.xml). On a phone that is set to show no animations when the widget is
 *   brought up to date, she is drawn with her eyes in her picture and nothing is laid over it to blink.
 * - It is brought up to date when the app leaves the screen ([Extras.Running.Shown]), soon after the turn of
 *   the day, of which it asks to be told (an alarm that wakes nothing and needs no permission), when Android
 *   asks for it (res/xml/companion_widget.xml: when it is placed, after a restart, and four times a day at
 *   most), and when it is made wider, narrower, taller or lower. Nothing tells it that the phone's clock or
 *   time zone was changed: it is then behind until the next of these.
 * - It reads the record of progress and writes nothing to it.
 * - Whatever goes wrong here ends here: a widget that cannot be drawn stays as it was, and the app, which may
 *   be in front with a lesson in hand, is not ended by it.
 */
class CompanionWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = show(context, manager, ids)

    // the sizes are read anew from Android in [show]; what is handed over here is not needed, and may be nothing
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle?) =
        show(context, manager, intArrayOf(id))

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == NEW_DAY) refresh(context) else super.onReceive(context, intent)
    }

    /** The last widget was taken from the home screen: nothing needs to be told of the turn of the day. */
    override fun onDisabled(context: Context) {
        try {
            context.getSystemService(AlarmManager::class.java)?.cancel(newDay(context))
        } catch (e: Exception) {
            Log.w(TAG, "the alarm for the turn of the day could not be taken back", e)
        }
    }

    /** What a day looks like in the widget. */
    internal enum class State { ASLEEP, AWAKE, GLAD }

    /** What the widget shows of the learner's progress on one day. */
    internal data class Day(val streak: Int, val xp: Int, val goal: Int) {
        val state: State
            get() = when {
                xp <= 0 -> State.ASLEEP
                xp < goal -> State.AWAKE
                else -> State.GLAD
            }
    }

    companion object {
        private const val TAG = "CompanionWidget"

        /** What the alarm at the turn of the day sends. Only this app can send it: the widget is not open to others. */
        const val NEW_DAY = "org.latinteacher.app.extras.NEW_DAY"

        /**
         * From this width, in dp, the widget is laid out wide: there the day's points and their bar have room
         * beside her (a test draws it at this width). It is meant to lie between two cells of a home screen and
         * three, and that is a guess: by rough reckoning two cells are 150 to 200 dp wide and three 205 to 290,
         * so that on a narrow phone with five columns three cells may still get the narrow widget. No launcher
         * has been asked.
         */
        const val WIDE_FROM = 215

        /**
         * From this height, in dp, the wide widget also has room for its line on what the day still wants.
         * Under it, down to the least height the widget may have (res/xml/companion_widget.xml), the line is
         * left out, and what is left fits.
         */
        const val HINT_FROM = 150

        /**
         * The width of her picture in the widget, in dp, and the most it may be in points of the screen. Her
         * picture there is higher than wide, by [PICTURE_ROOM] parts in ten: with that room above her the line
         * of her eyes is the middle of the picture, and so the middle of wherever the picture is fitted in,
         * which is the line her eyes close about (anim/companion_blink.xml).
         */
        private const val PICTURE_DP = 128
        private const val PICTURE_MOST = 512
        private const val PICTURE_ROOM = 1

        /** The day it is. The tests set it. */
        @VisibleForTesting
        internal var clock: () -> LocalDate = { LocalDate.now() }

        /** Brings every widget on the home screen up to date. Where there is none, nothing is read or drawn. */
        fun refresh(context: Context) {
            try {
                val manager = AppWidgetManager.getInstance(context) ?: return
                val ids = manager.getAppWidgetIds(ComponentName(context, CompanionWidget::class.java))
                if (ids.isNotEmpty()) show(context, manager, ids)
            } catch (e: Exception) {
                Log.w(TAG, "the widgets could not be found", e)
            }
        }

        private fun show(context: Context, manager: AppWidgetManager, ids: IntArray) {
            if (ids.isEmpty()) return
            try {
                val day = read(context)
                val pictures = pictures(context, day)
                for (id in ids) manager.updateAppWidget(id, views(context, day, manager.getAppWidgetOptions(id), pictures))
            } catch (e: Exception) {
                Log.w(TAG, "the widget could not be drawn", e)
            }
            // asked for also where the widget could not be drawn: the next day may draw it
            try {
                tellOfTheNewDay(context)
            } catch (e: Exception) {
                Log.w(TAG, "the turn of the day could not be asked for", e)
            }
        }

        /**
         * The widget for a home screen that gives these [sizes]. Android gives two: the narrow and high one the
         * widget has on an upright home screen, and the wide and low one it has on a home screen held on its
         * side. Which of the two is in use only the home screen knows (the app may be in front on its side
         * while the home screen never turns), so where they ask for different layouts both are handed over, and
         * the home screen takes the one for the way it is held. A home screen that gives no sizes gets the
         * narrow widget.
         */
        internal fun views(context: Context, day: Day, sizes: Bundle?, pictures: Pictures = pictures(context, day)): RemoteViews {
            fun laidOut(width: String, height: String): Pair<Boolean, Boolean> {
                val wide = (sizes?.getInt(width) ?: 0) >= WIDE_FROM
                return wide to (wide && (sizes?.getInt(height) ?: 0) >= HINT_FROM)
            }
            val upright = laidOut(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
            val onItsSide = laidOut(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT)
            val forUpright = views(context, day, upright.first, upright.second, pictures)
            if (onItsSide == upright) return forUpright
            // her pictures are the same in both, and travel to the home screen once
            return RemoteViews(views(context, day, onItsSide.first, onItsSide.second, pictures), forUpright)
        }

        /** Reads the day from the record of progress, by the rule the app itself counts the streak by. */
        internal fun read(context: Context): Day {
            val store = ProgressStore(context.applicationContext)
            try {
                val today = clock()
                val days = store.days()
                val rule = Extras.streakRule(store.setting("streak_freeze", "1") == "1")
                return Day(
                    streak = rule(days.filterValues { it > 0 }.keys, today).length,
                    xp = days[today] ?: 0,
                    goal = store.setting("daily_goal", "20").toIntOrNull() ?: 20,
                )
            } finally {
                store.close()
            }
        }

        /** Her pictures for the widget on one day: she, and her open eyes where they are laid over her to blink. */
        internal class Pictures(val body: Bitmap, val eyes: Bitmap?)

        internal fun pictures(context: Context, day: Day): Pictures {
            val side = (PICTURE_DP * context.resources.displayMetrics.density).toInt().coerceIn(64, PICTURE_MOST)
            val high = side + side * PICTURE_ROOM / 10
            return when (day.state) {
                State.ASLEEP -> Pictures(picture(side, Poses.asleep, high = high), null)
                // a phone set to show no animations: her eyes stay open, as she stands still in the app
                State.AWAKE -> if (!moving(context)) Pictures(picture(side, Poses.waiting, high = high), null) else
                    Pictures(picture(side, Poses.waiting, Part.WITHOUT_OPEN_EYES, high), picture(side, Poses.waiting, Part.OPEN_EYES, high))
                State.GLAD -> Pictures(picture(side, Poses.cheering, high = high), null)
            }
        }

        /**
         * The widget in one layout: [wide] with the day's points beside her, and then with its line on what
         * the day still wants where there is the height for it ([hint]).
         */
        internal fun views(context: Context, day: Day, wide: Boolean, hint: Boolean = true,
                           pictures: Pictures = pictures(context, day)): RemoteViews {
            val views = RemoteViews(context.packageName, if (wide) R.layout.companion_widget_wide else R.layout.companion_widget_small)
            views.setImageViewBitmap(R.id.companion_body, pictures.body)
            if (pictures.eyes != null) {
                // her open eyes lie over her picture, twice, and blink as the layout turns from one to the other
                views.setImageViewBitmap(R.id.companion_eyes_one, pictures.eyes)
                views.setImageViewBitmap(R.id.companion_eyes_two, pictures.eyes)
            }
            views.setViewVisibility(R.id.companion_eyes, if (pictures.eyes != null) View.VISIBLE else View.GONE)
            val resources = context.resources
            views.setTextViewText(R.id.companion_streak, resources.getString(R.string.streak_days, day.streak))
            if (wide) {
                views.setTextViewText(R.id.companion_xp, resources.getString(R.string.xp_today, day.xp, day.goal))
                views.setProgressBar(R.id.companion_bar, day.goal.coerceAtLeast(1), day.xp.coerceIn(0, day.goal), false)
                views.setViewVisibility(R.id.companion_hint, if (hint) View.VISIBLE else View.GONE)
                views.setTextViewText(R.id.companion_hint, when (day.state) {
                    State.ASLEEP -> resources.getString(if (day.streak > 0) R.string.companion_widget_keep else R.string.companion_widget_begin)
                    State.AWAKE -> resources.getQuantityString(R.plurals.companion_widget_more, day.goal - day.xp, day.goal - day.xp)
                    State.GLAD -> resources.getString(R.string.companion_widget_reached)
                })
            }
            // a screen reader says the widget as one sentence, and not the flame before the number
            views.setContentDescription(R.id.companion_widget,
                resources.getQuantityString(R.plurals.companion_widget_says, day.streak, day.streak, day.xp, day.goal))
            // a tap opens the app as its icon does: the lesson in hand, if there is one, is where it was
            context.packageManager.getLaunchIntentForPackage(context.packageName)?.let { open ->
                views.setOnClickPendingIntent(R.id.companion_widget,
                    PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            }
            return views
        }

        /**
         * Her picture as the widget is handed it, drawn by the code that draws her in the app: [side] points
         * wide and [high], which is as much again unless more is asked for; she stands on its floor.
         */
        internal fun picture(side: Int, pose: Pose, part: Part = Part.ALL, high: Int = side): Bitmap {
            val image = ImageBitmap(side, high)
            CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(side.toFloat(), high.toFloat())) {
                catula(pose, part)
            }
            return image.asAndroidBitmap()
        }

        private fun newDay(context: Context): PendingIntent = PendingIntent.getBroadcast(context, 0,
            Intent(context, CompanionWidget::class.java).setAction(NEW_DAY),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

        /**
         * Asks Android to send [NEW_DAY] soon after midnight, when she is asleep again and the streak may have
         * ended: within [NEW_DAY_WITHIN] of a few seconds past it, which is the room Android is given to send
         * it together with other things. The alarm wakes nothing: a phone that sleeps through midnight is told
         * when it is next awake, and may show the day before for a moment then. An alarm of this kind needs
         * no permission.
         */
        private fun tellOfTheNewDay(context: Context) {
            val alarms = context.getSystemService(AlarmManager::class.java) ?: return
            val midnight = clock().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            alarms.setWindow(AlarmManager.RTC, midnight + 5_000, NEW_DAY_WITHIN, newDay(context))
        }

        /** Ten minutes, in thousandths of a second. */
        const val NEW_DAY_WITHIN = 600_000L
    }
}
