package org.latinteacher.app.ui

import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Block
import org.latinteacher.app.model.Card
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Word
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private enum class Section { GRAMMAR, TABLES, DICTIONARY }

/** The reference tab: every grammar card, every table and every word of the course, with a search. */
@Composable
fun ReferenceScreen(vm: AppViewModel, content: Content) {
    var section by rememberSaveable { mutableStateOf(Section.GRAMMAR) }
    var query by rememberSaveable { mutableStateOf("") }
    val q = query.trim().lowercase()
    Column(Modifier.fillMaxSize().testTag("reference")) {
        TabTitle(stringResource(R.string.reference_title))
        Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (s in Section.entries) {
                val selected = s == section
                Text(
                    stringResource(
                        when (s) {
                            Section.GRAMMAR -> R.string.ref_grammar
                            Section.TABLES -> R.string.ref_tables
                            Section.DICTIONARY -> R.string.ref_dictionary
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant)
                        .selectable(selected, role = Role.Tab) { section = s }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .testTag("section-${s.name.lowercase()}"),
                )
            }
        }
        val searchName = stringResource(R.string.search)
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            singleLine = true,
            // Latin is typed here as often as English: the keyboard must not "correct" amicus
            // the list answers as each letter is typed, so the keyboard's last key only puts the keyboard away
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false,
                imeAction = ImeAction.Done),
            label = { Text(searchName) },      // a label, not a description: a screen reader then still reads what was typed
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).testTag("search"),
        )
        when (section) {
            Section.GRAMMAR -> Grammar(vm, content, q)
            Section.TABLES -> Tables(content, q)
            Section.DICTIONARY -> Dictionary(vm, content, q)
        }
    }
}

private fun cardText(card: Card): String = buildString {
    append(card.title)
    for (b in card.blocks) {
        append(' ')
        when (b) {
            is Block.Para -> append(b.text)
            is Block.Item -> append(b.text)
            is Block.Example -> append(b.latin).append(' ').append(b.english).append(' ').append(b.note)
            is Block.Table -> Unit
        }
    }
}.replace("*", "").lowercase()

@Composable
private fun NoResults() {
    Text(stringResource(R.string.search_none), style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(20.dp).testTag("nothing"))
}

@Composable
private fun Grammar(vm: AppViewModel, content: Content, q: String) {
    val units = remember(q) {
        content.units.map { unit ->
            unit to (content.cards[unit.n] ?: emptyList()).filter { q.isEmpty() || q in cardText(it) }
        }.filter { it.second.isNotEmpty() }
    }
    if (units.isEmpty()) return NoResults()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        for ((unit, cards) in units) {
            Text(stringResource(R.string.unit_heading, unit.n + 1, unit.title),
                style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 2.dp))
            for (card in cards) {
                Text(
                    card.title,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { vm.open(Screen.RefCard(unit.n, card.n)) }
                        .padding(horizontal = 20.dp, vertical = 9.dp)
                        .testTag("ref-card-${unit.n}-${card.n}"),
                )
            }
        }
    }
}

@Composable
private fun Tables(content: Content, q: String) {
    val tables = remember(q) {
        content.paradigms.values.filter { q.isEmpty() || q in (it.title + " " + it.caption).lowercase() }
    }
    if (tables.isEmpty()) return NoResults()
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        items(tables, key = { it.id }) { ParadigmTable(it, Modifier.padding(vertical = 6.dp)) }
    }
}

/** Sorts as a Roman dictionary would be looked up today: without case, enclitics under their letter. */
private fun sortKey(w: Word): String = w.simple.removePrefix("-").lowercase()

@Composable
private fun Dictionary(vm: AppViewModel, content: Content, q: String) {
    val words = remember(q) {
        val all = content.words.values.sortedBy(::sortKey)
        if (q.isEmpty()) all
        else all.filter { sortKey(it).startsWith(q) } +
            all.filter { !sortKey(it).startsWith(q) && (q in it.headword.lowercase() || q in it.gloss.lowercase()) }
    }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    if (words.isEmpty()) return NoResults()
    LazyColumn(Modifier.fillMaxSize()) {
        item {
            Text(pluralStringResource(R.plurals.dictionary_count, words.size, words.size),
                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 2.dp).testTag("dictionary-count"))
        }
        items(words, key = { it.lemma }) { word ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { open = if (open == word.lemma) null else word.lemma }
                    .padding(horizontal = 20.dp, vertical = 8.dp)
                    .testTag("entry-${word.lemma}")
            ) {
                Text(latin(word.headword), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                Text(word.gloss, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (open == word.lemma) WordDetail(vm, content, word)
            }
        }
    }
}

@Composable
private fun WordDetail(vm: AppViewModel, content: Content, word: Word) {
    Column(
        Modifier
            .padding(top = 8.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(12.dp)
            .testTag("entry-detail")
    ) {
        val ink = MaterialTheme.colorScheme.onSecondaryContainer
        Text(
            text = content.units.getOrNull(word.unit)?.let { stringResource(R.string.word_from_unit, it.n + 1, it.title) }
                ?: stringResource(R.string.word_from_reading),
            style = MaterialTheme.typography.labelMedium, color = ink,
        )
        vm.progress.items["w:" + word.lemma]?.let { item ->
            val date = LocalDate.ofEpochDay(item.due).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
            Text(stringResource(R.string.word_next_review, date), style = MaterialTheme.typography.labelMedium, color = ink)
        }
        // the examples: real sentences of the course with this word, then the passages
        val lessons = remember(word.lemma) {
            content.sentences.filter { s -> s.tokens.any { it.lemma == word.lemma } }
                .take(3).map { Example(it.text, it.translation, it.citation, sentence = it.id) }
        }
        val readings = remember(word.lemma) {
            content.passages.flatMap { p ->
                p.sentences.filter { s -> s.tokens.any { it.lemma == word.lemma } }
                    .map { Example(it.text, it.translation, p.citation, passageSentence = it.id) }
            }.take(3 - lessons.size)
        }
        val examples = lessons + readings
        if (examples.isEmpty()) {
            Text(stringResource(R.string.word_no_examples), style = MaterialTheme.typography.bodySmall, color = ink,
                modifier = Modifier.padding(top = 6.dp))
        }
        for (example in examples) {
            Text(latin(example.text), style = MaterialTheme.typography.bodyLarge, color = ink, modifier = Modifier.padding(top = 8.dp))
            Text(example.english, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = ink)
            Text(example.citation, style = MaterialTheme.typography.labelSmall, color = ink.copy(alpha = 0.7f))
            // what the extras put beside a sentence: a sentence of a poem has nothing, its lines have
            example.sentence?.let { Extras.BesideSentence(it) }
            example.passageSentence?.let { Extras.BesidePassageSentence(it, labelled = true) }
        }
    }
}

/** A sentence shown with a word: a sentence of the lessons or of a passage, by its number there. */
private class Example(val text: String, val english: String, val citation: String,
                      val sentence: Int? = null, val passageSentence: Int? = null)

/** One grammar card, opened from the reference. */
@Composable
fun RefCardScreen(vm: AppViewModel, content: Content, screen: Screen.RefCard) {
    val unit = content.units[screen.unit]
    val card = content.cards[screen.unit]?.firstOrNull { it.n == screen.card } ?: return
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
        TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Text(stringResource(R.string.back))
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.unit_heading, unit.n + 1, unit.title),
                style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            CardBody(content, card)
            Text(stringResource(R.string.grammar_reference, unit.refs), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 16.dp))
        }
    }
}
