package org.latinteacher.app.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.toMutableStateList
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Passage
import org.latinteacher.app.model.ReadingSentence
import org.latinteacher.app.model.Token

/** The read tab: the passages, author by author, each author's in the order they open. */
@Composable
fun LibraryScreen(vm: AppViewModel, content: Content) {
    val progress = vm.progress
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp).testTag("library")) {
        TabTitle(stringResource(R.string.read_title))
        Text(stringResource(R.string.read_intro), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
        // an author's pack stands where its first passage does
        val packs = content.passages.groupBy { it.pack }
        for ((pack, passages) in packs) {
          Text(pack, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 2.dp).heading().testTag("pack-$pack"))
          for (passage in passages) {
            val open = progress.unlocked(passage, content.units)
            val read = progress.timesRead(passage) > 0
            Column(
                Modifier
                    .padding(horizontal = 16.dp, vertical = 6.dp)
                    .fillMaxWidth()
                    .alpha(if (open) 1f else 0.5f)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .clickable(enabled = open) { vm.open(Screen.Reader(passage.id)) }
                    .padding(16.dp)
                    .testTag("passage-${passage.id}")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(passage.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f))
                    if (open) {
                        Text(stringResource(if (read) R.string.passage_read_times else R.string.passage_new),
                            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Text(passage.citation, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic)
                Text(
                    text = if (open) pluralStringResource(R.plurals.passage_words, passage.words, passage.words)
                    else stringResource(R.string.passage_locked, passage.unit + 1, content.units[passage.unit].title),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
          }
        }
    }
}

/** A word of a passage: where it is, so that two equal words are told apart. */
private data class Place(val sentence: Int, val token: Int)

/** One printed word: its text with any punctuation, and the analysed word in it, if there is one. */
private class Piece(val text: String, val place: Place?, val token: Token?)

private fun pieces(index: Int, s: ReadingSentence): List<Piece> {
    val out = ArrayList<Piece>()
    var offset = 0
    for (text in s.text.split(" ")) {
        val start = offset
        val end = offset + text.length
        offset = end + 1
        val token = s.tokens.firstOrNull { it.start >= start && it.start < end }
        out.add(Piece(text, token?.let { Place(index, it.n) }, token))
    }
    return out
}

/** A passage: the Latin with every word open to a tap, and the English on request. */
@Composable
fun ReaderScreen(vm: AppViewModel, content: Content, passage: Passage) {
    var selected by remember(passage.id) { mutableStateOf<Place?>(null) }
    // what the reader has opened is kept when the phone is turned
    val english = rememberOnScreen("english", passage.id,
        saver = listSaver<SnapshotStateList<Int>, Int>(save = { it.toList() }, restore = { it.toMutableStateList() })) {
        mutableStateListOf()   // the sentences whose English is shown
    }
    var allEnglish by rememberOnScreen("all-english", passage.id) { mutableStateOf(false) }
    var scanned by rememberOnScreen("scanned", passage.id) { mutableStateOf(false) }
    // what the extras put beside the lines of a poem is asked for by the reader, and takes room from the lines
    val beside = rememberOnScreen("beside-lines", passage.id) { mutableStateOf(false) }
    val token = selected?.let { place -> passage.sentences[place.sentence].tokens.firstOrNull { it.n == place.token } }

    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(bottom = 16.dp)) {
            TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
                Text(stringResource(R.string.back))
            }
            Column(Modifier.padding(horizontal = 20.dp)) {
                Text(passage.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    modifier = Modifier.heading().testTag("passage-title"))
                Text(passage.citation, style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(markup(passage.intro), style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 10.dp, bottom = 6.dp))
                Text(stringResource(R.string.reader_tap), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 14.dp))

                if (passage.lines.isNotEmpty()) {
                    Toggle(stringResource(if (scanned) R.string.hide_scansion else R.string.show_scansion), "scansion-toggle") {
                        scanned = !scanned
                        selected = null
                    }
                }
                if (passage.verse) Extras.PassageLinesSwitch(passage.id, beside)
                if (passage.verse && scanned) {
                    Scansion(passage, beside.value)
                    EnglishToggle(allEnglish) { allEnglish = !allEnglish }
                    if (allEnglish) {
                        for (s in passage.sentences) English(s.translation)
                    }
                } else if (passage.verse) {
                    // a poem keeps its lines, whatever the sentences do
                    val lines = ArrayList<ArrayList<Piece>>()
                    for ((i, s) in passage.sentences.withIndex()) {
                        for (piece in pieces(i, s)) {
                            if (lines.isEmpty() || piece.token?.lineStart == true) lines.add(ArrayList())
                            lines.last().add(piece)
                        }
                    }
                    for ((n, line) in lines.withIndex()) {
                        if (beside.value) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    Words(line, selected, verse = true) { selected = if (selected == it) null else it }
                                }
                                Extras.BesidePassageLine(passage.id, n)
                            }
                        } else {
                            Words(line, selected, verse = true) { selected = if (selected == it) null else it }
                        }
                    }
                    EnglishToggle(allEnglish) { allEnglish = !allEnglish }
                    if (allEnglish) {
                        for (s in passage.sentences) English(s.translation)
                    }
                } else {
                    for ((i, s) in passage.sentences.withIndex()) {
                        Words(pieces(i, s), selected) { selected = if (selected == it) null else it }
                        val shown = i in english
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            EnglishToggle(shown) { if (shown) english.remove(i) else english.add(i) }
                            Spacer(Modifier.weight(1f))
                            Extras.BesidePassageSentence(s.id)
                        }
                        if (shown) English(s.translation)
                        Spacer(Modifier.height(10.dp))
                    }
                }

                Text(
                    text = if (passage.translator.isEmpty()) stringResource(R.string.translation_own)
                    else stringResource(R.string.translation_by, passage.translator),
                    style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 14.dp),
                )
            }
        }
        if (token != null) WordPanel(content, token)
        Button(
            onClick = { vm.finishPassage(passage.id) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp).testTag("finish-reading"),
        ) { Text(stringResource(R.string.finish_reading)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Words(pieces: List<Piece>, selected: Place?, verse: Boolean = false, onTap: (Place) -> Unit) {
    // a line of verse should fit the width of a phone, so that the poem keeps its shape
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(if (verse) 0.dp else 3.dp),
        verticalArrangement = Arrangement.spacedBy(if (verse) 0.dp else 2.dp),
        modifier = Modifier.padding(vertical = if (verse) 3.dp else 2.dp),
    ) {
        for (piece in pieces) {
            val place = piece.place
            val chosen = place != null && place == selected
            Text(
                // the mark of a note goes on the word, before any comma or full stop
                text = latin(piece.token?.takeIf { it.note != null }?.let { piece.text.replaceFirst(it.form, it.form + "°") }
                    ?: piece.text),
                fontSize = if (verse) 18.sp else 21.sp,
                lineHeight = if (verse) 24.sp else 30.sp,
                fontWeight = if (chosen) FontWeight.Bold else FontWeight.Normal,
                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(if (chosen) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
                    .clickable(enabled = place != null) { place?.let(onTap) }
                    .padding(horizontal = 3.dp, vertical = 1.dp)
                    .testTag(if (place != null) "word-${place.sentence}-${place.token}" else "plain"),
            )
        }
    }
}

/**
 * The poem line by line with its quantities marked and its feet divided. A line that takes a licence
 * is printed plainly and said to be one.
 */
@Composable
private fun Scansion(passage: Passage, beside: Boolean) {
    Text(stringResource(R.string.scansion_key), style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 10.dp))
    for ((i, line) in passage.lines.withIndex()) {
        val verse = line.verse
        Column(Modifier.padding(vertical = 6.dp).testTag("scanned-$i")) {
            if (verse != null) {
                val marks = verse.syllables.map { if (!it.counted) null else if (it.long) 'L' else 'S' }
                // the line is too long for a phone: it is broken at the end of a word, as near as may be
                // to the middle of the third foot, where both metres commonly pause
                val split = verse.halfway(line.text)
                VerseSyllables(line.text, verse, marks, bars = true, part = 0 until split)
                if (beside) {
                    // the lines here are those the reader prints, in the same order
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f).padding(start = 16.dp)) {
                            VerseSyllables(line.text, verse, marks, bars = true, part = split..verse.syllables.lastIndex)
                        }
                        Extras.BesidePassageLine(passage.id, i)
                    }
                } else {
                    Box(Modifier.padding(start = 16.dp)) {
                        VerseSyllables(line.text, verse, marks, bars = true, part = split..verse.syllables.lastIndex)
                    }
                }
            } else {
                Text(latin(line.text), fontSize = 18.sp, lineHeight = 24.sp)
                Text(stringResource(R.string.scansion_licence), style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (beside) Extras.BesidePassageLine(passage.id, i)
            }
        }
    }
}

@Composable
private fun EnglishToggle(shown: Boolean, onToggle: () -> Unit) {
    Toggle(stringResource(if (shown) R.string.hide_english else R.string.show_english), "english-toggle", onToggle)
}

@Composable
private fun Toggle(text: String, tag: String, onToggle: () -> Unit) {
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button, onClick = onToggle)
            .heightIn(min = 48.dp)
            .padding(horizontal = 3.dp)
            .testTag(tag),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun English(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 3.dp, bottom = 6.dp).testTag("english"))
}

/** What the tapped word is: its dictionary form and meaning, its form, and the note on it. */
@Composable
private fun WordPanel(content: Content, t: Token) {
    val word = content.words[t.lemma]
    val enclitic = t.enclitic?.let { e -> content.words[e.removePrefix("-")] }
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag("word-panel")
    ) {
        val ink = MaterialTheme.colorScheme.onSecondaryContainer
        Text(latin(word?.headword ?: t.form), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = ink)
        if (word != null) Text(word.gloss, style = MaterialTheme.typography.bodyLarge, color = ink)
        if (enclitic != null) {
            Text(markup(stringResource(R.string.word_with_enclitic, t.form.dropLast(t.enclitic.length - 1), t.enclitic, enclitic.gloss)),
                style = MaterialTheme.typography.bodyMedium, color = ink)
        }
        Text(parseText(t), style = MaterialTheme.typography.bodyMedium, color = ink,
            modifier = Modifier.padding(top = 4.dp).testTag("word-parse"))
        t.note?.let {
            Text(markup(it), style = MaterialTheme.typography.bodyMedium, color = ink,
                modifier = Modifier.padding(top = 6.dp).testTag("word-note"))
        }
    }
}
