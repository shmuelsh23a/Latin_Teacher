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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.model.Content
import org.latinteacher.app.srs.ReviewItem
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** The practise tab: the review of what is due, and drills on single tables. */
@Composable
fun PracticeScreen(vm: AppViewModel, content: Content) {
    val progress = vm.progress
    val today = vm.clock()
    val due = progress.due(today)
    val items = progress.reviewItems
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp).testTag("practice")) {
        TabTitle(stringResource(R.string.practise_title))
        DayBar(progress, today)

        Column(
            Modifier
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.primaryContainer)
                .padding(16.dp)
        ) {
            val ink = MaterialTheme.colorScheme.onPrimaryContainer
            Text(stringResource(R.string.review_title), style = MaterialTheme.typography.labelLarge, color = ink)
            when {
                items.isEmpty() -> Text(stringResource(R.string.review_empty), style = MaterialTheme.typography.bodyLarge,
                    color = ink, modifier = Modifier.padding(top = 6.dp).testTag("review-empty"))
                due.isNotEmpty() -> {
                    Text(pluralStringResource(R.plurals.review_due, due.size, due.size),
                        style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = ink,
                        modifier = Modifier.padding(top = 4.dp).testTag("review-due"))
                    Text(if (progress.reviewConstructions) stringResource(R.string.review_due_detail_all,
                            due.count { it.isWord }, due.count { it.isForm }, due.count { it.isConstruction })
                        else stringResource(R.string.review_due_detail, due.count { it.isWord }, due.count { it.isForm }),
                        style = MaterialTheme.typography.bodyMedium, color = ink)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = { vm.startReview() }, modifier = Modifier.fillMaxWidth().testTag("start-review")) {
                        Text(stringResource(R.string.review_start))
                    }
                }
                else -> {
                    Text(stringResource(R.string.review_nothing_due), style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold, color = ink, modifier = Modifier.padding(top = 4.dp).testTag("review-none"))
                    progress.nextDue()?.let { next ->
                        val days = ChronoUnit.DAYS.between(today, next).toInt()
                        Text(
                            if (days <= 1) stringResource(R.string.review_next_tomorrow)
                            else stringResource(R.string.review_next_days, days),
                            style = MaterialTheme.typography.bodyMedium, color = ink,
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(onClick = { vm.startReview(anyway = true) },
                        modifier = Modifier.fillMaxWidth().testTag("review-anyway")) {
                        Text(stringResource(R.string.review_anyway))
                    }
                }
            }
            if (items.isNotEmpty()) {
                val words = items.count { it.isWord }.let { pluralStringResource(R.plurals.keeping_words, it, it) }
                val forms = items.count { it.isForm }.let { pluralStringResource(R.plurals.keeping_forms, it, it) }
                Text(if (progress.reviewConstructions) stringResource(R.string.review_keeping_all, words, forms,
                        items.count { it.isConstruction }.let { pluralStringResource(R.plurals.keeping_constructions, it, it) })
                    else stringResource(R.string.review_keeping, words, forms),
                    style = MaterialTheme.typography.bodySmall, color = ink, modifier = Modifier.padding(top = 10.dp))
            }
        }
        Text(stringResource(if (progress.reviewConstructions) R.string.review_intro_all else R.string.review_intro), style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))

        val hardest = items.filter { it.lapses > 0 }.sortedWith(compareByDescending<ReviewItem> { it.lapses }.thenBy { it.key }).take(5)
        if (hardest.isNotEmpty()) {
            SectionTitle(stringResource(R.string.hardest_title))
            for (item in hardest) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    val word = if (item.isWord) content.words[item.name] else null
                    Column(Modifier.weight(1f)) {
                        if (word != null) {
                            Text(latin(word.headword), style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                            Text(word.gloss, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            val label = when {
                                item.isWord -> item.name
                                item.isUse -> content.explanations["use." + item.name]?.label ?: item.name
                                item.name == "scan.hex" -> stringResource(R.string.review_scan_hex)
                                item.name == "scan.pent" -> stringResource(R.string.review_scan_pent)
                                item.isVerse -> stringResource(R.string.review_syllable, content.explanations[item.name]?.label ?: item.name)
                                else -> itemLabel(item.name)
                            }
                            // the name of a use may quote Latin, in the course's markup
                            Text(markup(label), style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                    Text(pluralStringResource(R.plurals.missed_times, item.lapses, item.lapses),
                        style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        SectionTitle(stringResource(R.string.drill_title))
        val tables = content.paradigms.values.filter { progress.unlockAll || it.unit <= progress.reached }
            .filter { p -> p.rows.any { row -> row.cells.any { it.item != null } } }
        if (tables.isEmpty()) {
            Text(stringResource(R.string.drill_empty), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
        } else {
            Text(stringResource(R.string.drill_intro), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp))
            for (p in tables) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable { vm.startDrill(p.id) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                        .testTag("drill-${p.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(p.title, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic)
                        Text(p.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("›", style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

/** The heading of a tab. */
@Composable
fun TabTitle(text: String) {
    Text(text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp).heading())
}

@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 4.dp).heading())
}
