package org.latinteacher.app.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Content

/** Progress so far, the daily goal, and where the texts and analyses come from. */
@Composable
fun ProfileScreen(vm: AppViewModel, content: Content) {
    val progress = vm.progress
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Text(stringResource(R.string.back))
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.profile), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.heading())
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Stat(progress.totalXp.toString(), stringResource(R.string.stat_xp))
                Stat(progress.streak(vm.clock()).toString(), stringResource(R.string.stat_streak))
                Stat(progress.lessonsCompleted.toString(), stringResource(R.string.stat_lessons))
            }

            Section(stringResource(R.string.daily_goal))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (goal in listOf(10, 20, 30, 50)) {
                    FilterChip(
                        selected = progress.dailyGoal == goal,
                        onClick = { vm.setDailyGoal(goal) },
                        label = { Text(stringResource(R.string.goal_xp, goal)) },
                    )
                }
            }

            Section(stringResource(R.string.settings))
            // the whole row is the switch: its label is read with it, and all of it can be tapped
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.toggleable(progress.unlockAll, role = Role.Switch) { vm.setUnlockAll(it) }.testTag("unlock-all")) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.unlock_all), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.unlock_all_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = progress.unlockAll, onCheckedChange = null)
            }
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 12.dp)
                    .toggleable(progress.reviewConstructions, role = Role.Switch) { vm.setReviewConstructions(it) }
                    .testTag("review-constructions")) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.review_constructions), style = MaterialTheme.typography.bodyLarge)
                    Text(stringResource(R.string.review_constructions_hint), style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Switch(checked = progress.reviewConstructions, onCheckedChange = null)
            }
            // the switches of whatever extras this build has: none, and nothing is drawn
            Extras.Settings(progress, vm.clock(), vm::setStreakFreeze)

            Section(stringResource(R.string.placement_title))
            Text(stringResource(R.string.placement_offer_text), style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = { vm.open(Screen.Placement) }, modifier = Modifier.testTag("placement-open")) {
                Text(stringResource(R.string.placement_take))
            }

            Section(stringResource(R.string.about))
            Text(stringResource(R.string.about_text), style = MaterialTheme.typography.bodyMedium)

            TextButton(onClick = { vm.open(Screen.Sources) }, modifier = Modifier.testTag("sources-open")) {
                Text(stringResource(R.string.credits))
            }
            TextButton(onClick = { vm.open(Screen.Privacy) }, modifier = Modifier.testTag("privacy-open")) {
                Text(stringResource(R.string.privacy))
            }
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Section(title: String) {
    Spacer(Modifier.height(20.dp))
    HorizontalDivider()
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, bottom = 8.dp).heading())
}
