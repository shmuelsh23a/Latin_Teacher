package org.latinteacher.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.CourseUnit

/** One unit: its grammar cards and its lessons. */
@Composable
fun UnitScreen(vm: AppViewModel, content: Content, unit: CourseUnit) {
    val progress = vm.progress
    val read = unit.n in progress.cardsRead
    val next = progress.nextLesson(unit)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Text(stringResource(R.string.back))
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.unit_number, unit.n + 1), style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary)
            Text(unit.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.heading())
            Text(unit.summary, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(18.dp))

            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .clickable { vm.open(Screen.Cards(unit.n)) }
                    .padding(16.dp)
                    .testTag("learn"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.learn_title), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(stringResource(R.string.learn_cards, content.cards[unit.n]?.size ?: 0),
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                }
                Text(if (read) stringResource(R.string.read_done) else stringResource(R.string.start_here),
                    style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }

            Spacer(Modifier.height(18.dp))
            Text(stringResource(R.string.lessons_title), style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold)
            for (lesson in 0 until unit.lessons) {
                val times = progress.times(unit.n, lesson)
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.lesson_number, lesson + 1), style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = if (times > 0) stringResource(R.string.lesson_done_times, times)
                            else stringResource(R.string.lesson_sentences, content.lessonSentences(unit.n, lesson).size),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (lesson == next) {
                        Button(onClick = { vm.startLesson(unit.n, lesson) }, modifier = Modifier.testTag("start-lesson")) {
                            Text(stringResource(R.string.start))
                        }
                    } else {
                        TextButton(onClick = { vm.startLesson(unit.n, lesson) }) {
                            Text(stringResource(if (times > 0) R.string.practise_again else R.string.start))
                        }
                    }
                }
            }
            Spacer(Modifier.height(20.dp))
            Text(stringResource(R.string.grammar_reference, unit.refs), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
