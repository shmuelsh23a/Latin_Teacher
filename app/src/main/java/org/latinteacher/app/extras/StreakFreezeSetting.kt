package org.latinteacher.app.extras

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.progress.ProgressSnapshot
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** The learner's switch for the streak freeze: what it does, how many are in hand, when one was last used. */
@Composable
fun StreakFreezeSetting(progress: ProgressSnapshot, today: LocalDate, onChange: (Boolean) -> Unit) {
    // the whole row is the switch: its label is read with it, and all of it can be tapped
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 12.dp)
            .toggleable(progress.streakFreeze, role = Role.Switch, onValueChange = onChange)
            .testTag("streak-freeze")) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.streak_freeze), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.streak_freeze_hint, StreakFreeze.EARN_EVERY, StreakFreeze.MOST),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (progress.streakFreeze) {
                val streak = progress.streakState(today)
                val last = streak.frozen.maxOrNull()
                val used = if (last == null) "" else
                    " " + stringResource(R.string.streak_freeze_used, last.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)))
                Text(pluralStringResource(R.plurals.streak_freezes_now, streak.freezes, streak.freezes) + used,
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.testTag("streak-freeze-now"))
            }
        }
        Switch(checked = progress.streakFreeze, onCheckedChange = null)
    }
}
