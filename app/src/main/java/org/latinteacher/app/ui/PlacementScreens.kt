package org.latinteacher.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.exercise.LessonBuilder
import org.latinteacher.app.model.Content

/** What the placement test is and what it does, before it starts. */
@Composable
fun PlacementScreen(vm: AppViewModel, content: Content) {
    val next = content.units.getOrNull(vm.progress.placed)
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                Text(stringResource(R.string.back))
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(stringResource(R.string.placement_title), style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, modifier = Modifier.heading().testTag("placement-title"))
                Spacer(Modifier.height(12.dp))
                if (next == null) {
                    Text(stringResource(R.string.placement_all_open), style = MaterialTheme.typography.bodyLarge)
                } else {
                    val lines = listOf(
                        stringResource(R.string.placement_how_1, LessonBuilder.PLACEMENT_QUESTIONS, next.stage),
                        stringResource(R.string.placement_how_2, LessonBuilder.PLACEMENT_PASS),
                        stringResource(R.string.placement_how_3),
                        stringResource(R.string.placement_how_4),
                    )
                    for (line in lines) {
                        Text(line, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(bottom = 10.dp))
                    }
                }
            }
        }
        if (next != null) {
            Button(
                onClick = { vm.startPlacement() },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).testTag("placement-begin"),
            ) { Text(stringResource(R.string.placement_begin)) }
        }
    }
}

/** Where the test puts the learner. */
@Composable
fun PlacementDoneScreen(vm: AppViewModel, content: Content, done: Screen.PlacementDone) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        // What the test found stands in the middle and scrolls where it is taller than the screen (a narrow
        // screen in large text); "Continue" keeps its place and its size under it.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Extras.WherePlaced(Modifier.padding(bottom = 8.dp))
            Text(stringResource(R.string.placement_done), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, modifier = Modifier.heading().testTag("done-title"))
            Text(stringResource(R.string.placement_score, done.right, done.asked), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(28.dp))
            val start = done.start?.let(content.units::getOrNull)
            val headline = when {
                start == null -> stringResource(R.string.placement_result_all)
                start.n == 0 -> stringResource(R.string.placement_result_start)
                else -> stringResource(R.string.placement_result_unit, start.n + 1)
            }
            Text(headline, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.testTag("placement-result"))
            if (start != null) {
                Text(start.title, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 4.dp))
            }
            Text(
                text = when {
                    start == null -> stringResource(R.string.placement_note_all)
                    start.n == 0 -> stringResource(R.string.placement_note_start)
                    else -> pluralStringResource(R.plurals.placement_note_unit_plural, done.stages, done.stages)
                },
                style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 16.dp).testTag("placement-note"),
            )
        }
        Button(onClick = { vm.tab(Screen.Path) }, modifier = Modifier.fillMaxWidth().padding(top = 12.dp).testTag("continue")) {
            Text(stringResource(R.string.continue_))
        }
    }
}
