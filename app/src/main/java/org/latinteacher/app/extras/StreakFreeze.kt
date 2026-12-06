package org.latinteacher.app.extras

import org.latinteacher.app.progress.StreakState
import java.time.LocalDate

/**
 * The streak freeze: a missed day does not break the streak while a freeze is in hand.
 *
 * Nothing is stored for it. The freezes earned and spent are worked out from the days on which
 * something was earned, which the core keeps anyway, so the record is the same with the rule and
 * without it, and switching it off or leaving it out of a build loses nothing.
 */
object StreakFreeze {
    /** A freeze is earned with every so many days in a row. */
    const val EARN_EVERY = 7
    /** The most that can be held at once. */
    const val MOST = 2

    /**
     * Walks the days from the first one to today. A day with a lesson lengthens the streak; a day
     * without one spends a freeze if there is one, and otherwise ends the streak. A day a freeze
     * covered keeps the streak alive but is not counted in it. Today is never held against the
     * learner: the streak is alive until the day is over.
     */
    fun state(daysWithXp: Set<LocalDate>, today: LocalDate): StreakState {
        var day = daysWithXp.minOrNull() ?: return StreakState(0)
        var length = 0
        var freezes = 0
        var towardsNext = 0
        val frozen = HashSet<LocalDate>()
        while (!day.isAfter(today)) {
            if (day in daysWithXp) {
                length++
                if (++towardsNext == EARN_EVERY) {
                    towardsNext = 0
                    if (freezes < MOST) freezes++
                }
            } else if (day != today) {
                if (length > 0 && freezes > 0) {
                    freezes--
                    frozen += day
                } else {
                    length = 0
                    towardsNext = 0
                    frozen.clear()
                }
            }
            day = day.plusDays(1)
        }
        return StreakState(length, freezes, frozen)
    }
}
