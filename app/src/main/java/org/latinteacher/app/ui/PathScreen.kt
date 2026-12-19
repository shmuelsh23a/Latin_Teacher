package org.latinteacher.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.CourseUnit
import org.latinteacher.app.progress.ProgressSnapshot
import java.time.LocalDate

/** The path: every unit in order, with what is done and what is open. */
@Composable
fun PathScreen(vm: AppViewModel, content: Content) {
    val progress = vm.progress
    val today = vm.clock()
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold, modifier = Modifier.heading())
            // whoever the extras put beside the name; without them the name stands alone, as it did
            Extras.OnPath(Modifier.padding(start = 8.dp))
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { vm.open(Screen.Profile) }, modifier = Modifier.testTag("profile")) {
                Text(stringResource(R.string.profile))
            }
        }
        DayBar(progress, today)
        LazyColumn(Modifier.fillMaxSize().testTag("path")) {
            if (progress.lessonsCompleted == 0 && progress.placed == 0 && !progress.unlockAll) {
                // before the first lesson: an offer to those who have Latin already
                item(key = "placement") {
                    Column(
                        Modifier
                            .padding(horizontal = 16.dp, vertical = 6.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .clickable { vm.open(Screen.Placement) }
                            .padding(horizontal = 14.dp, vertical = 12.dp)
                            .testTag("placement-card")
                    ) {
                        Text(stringResource(R.string.placement_offer), style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold)
                        Text(stringResource(R.string.placement_offer_text), style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            for ((stage, units) in content.units.groupBy { it.stage }.toSortedMap()) {
                item(key = "stage-$stage") {
                    Text(stringResource(R.string.stage_title, stage, stageName(stage)),
                        style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 20.dp, top = 16.dp, bottom = 4.dp).testTag("stage-$stage"))
                }
                items(units, key = { it.n }) { unit ->
                    UnitRow(unit, progress, progress.unlocked(unit, content.units)) { vm.open(Screen.UnitDetail(unit.n)) }
                }
            }
            item {
                Text(stringResource(R.string.more_to_come), style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp))
            }
        }
    }
}

@Composable
private fun stageName(stage: Int): String = stringResource(
    when (stage) {
        1 -> R.string.stage_1_name
        2 -> R.string.stage_2_name
        3 -> R.string.stage_3_name
        4 -> R.string.stage_4_name
        5 -> R.string.stage_5_name
        6 -> R.string.stage_6_name
        else -> R.string.stage_7_name
    }
)

@Composable
fun DayBar(progress: ProgressSnapshot, today: LocalDate) {
    val xp = progress.xpOn(today)
    val card = Modifier
        .fillMaxWidth()
        .padding(horizontal = 16.dp, vertical = 6.dp)
        .clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.secondaryContainer)
        .padding(horizontal = 14.dp, vertical = 10.dp)
    val streakPart: @Composable () -> Unit = {
        Column {
            val streak = progress.streakState(today)
            Text(stringResource(R.string.streak_days, streak.length), fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.testTag("streak"))
            Text(stringResource(R.string.streak_label), style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer)
            if (streak.freezes > 0) {
                // only a rule that an extra attached ever gives a freeze
                Text(pluralStringResource(R.plurals.streak_freezes, streak.freezes, streak.freezes),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.testTag("streak-freezes"))
            }
        }
    }
    val xpPart: @Composable () -> Unit = {
        Column {
            Text(stringResource(R.string.xp_today, xp, progress.dailyGoal), style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.testTag("xp-today"))
            Spacer(Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { (xp.toFloat() / progress.dailyGoal).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                trackColor = MaterialTheme.colorScheme.surface,
                drawStopIndicator = {},
            )
        }
    }
    if (LocalDensity.current.fontScale > 1.3f) {
        // in large text the two halves stand one above the other: side by side, the streak's words broke letter by letter
        Column(card, verticalArrangement = Arrangement.spacedBy(8.dp)) {
            streakPart()
            xpPart()
        }
    } else {
        Row(card, verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.width(92.dp)) { streakPart() }
            Box(Modifier.weight(1f)) { xpPart() }
        }
    }
}

@Composable
private fun UnitRow(unit: CourseUnit, progress: ProgressSnapshot, unlocked: Boolean, onOpen: () -> Unit) {
    val done = progress.lessonsDoneIn(unit)
    val complete = done == unit.lessons
    val placedOut = !complete && progress.placedOut(unit)
    Row(
        Modifier
            .fillMaxWidth()
            .alpha(if (unlocked) 1f else 0.45f)
            .clickable(enabled = unlocked, onClick = onOpen)
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .testTag("unit-${unit.n}"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (complete) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = if (complete || placedOut) "✓" else (unit.n + 1).toString(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = if (complete) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
        Column(Modifier.weight(1f)) {
            Text(unit.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(if (unlocked) unit.summary else stringResource(R.string.locked_hint),
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (placedOut) {
                Text(stringResource(R.string.placed_out), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("placed-out"))
            }
            if (unlocked) {
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { done.toFloat() / unit.lessons },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    drawStopIndicator = {},
                )
            }
        }
    }
}
