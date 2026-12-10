package org.latinteacher.app.ui

import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Paradigm
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.Token

/** Marks a title as a heading, so that a screen reader can move from one to the next. */
fun Modifier.heading(): Modifier = semantics { heading() }

/**
 * A Latin sentence whose words can be tapped for their meaning.
 * [highlight] marks one word; [gap] replaces one word with a blank.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LatinSentence(
    content: Content,
    sentence: Sentence,
    modifier: Modifier = Modifier,
    highlight: Int? = null,
    /** A second word marked with the first: est in missus est. */
    also: Int? = null,
    gap: Int? = null,
    filled: String? = null,
    /** In a smaller hand, for a long sentence of a passage. */
    small: Boolean = false,
    /**
     * Whether the sentence may be heard now, in a build that reads aloud: not while hearing it would answer
     * the question that is being asked of it.
     */
    aloud: Boolean = false,
) {
    var hint by remember(sentence.id) { mutableStateOf<Token?>(null) }
    Column(modifier) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            var offset = 0
            for (piece in sentence.text.split(" ")) {
                val start = offset
                val end = offset + piece.length
                offset = end + 1
                val token = sentence.tokens.firstOrNull { it.start >= start && it.start < end }
                val isGap = token != null && token.n == gap
                val shown = if (isGap) piece.replace(token!!.form, filled ?: "______") else piece
                val marked = token != null && (token.n == highlight || token.n == also)
                Text(
                    text = if (isGap && filled == null) AnnotatedString(shown) else latin(shown),
                    fontSize = if (small) 20.sp else 24.sp,
                    fontWeight = if (marked || (isGap && filled != null)) FontWeight.Bold else FontWeight.Normal,
                    color = if (marked || isGap) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                    textDecoration = if (token != null && !isGap) TextDecoration.Underline else null,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (marked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.background)
                        .clickable(enabled = token != null && !isGap) { hint = if (hint == token) null else token }
                        .padding(horizontal = 3.dp, vertical = 1.dp),
                )
            }
        }
        if (aloud) Extras.BesideSentence(sentence.id)
        val t = hint
        if (t != null) {
            val word = content.words[t.lemma]
            val enclitic = t.enclitic?.let { e -> content.words[e.removePrefix("-")] }
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold, localeList = Latin)) { append(word?.headword ?: t.form) }
                    append("  ")
                    append(word?.gloss ?: "")
                    if (enclitic != null) {
                        append("   ")
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, localeList = Latin)) { append(enclitic.headword) }
                        append("  ")
                        append(enclitic.gloss)
                    }
                },
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier
                    .padding(top = 10.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.secondaryContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp)
                    .testTag("hint"),
            )
        } else {
            Text(
                text = stringResource(R.string.tap_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

/** A stem·ending form with the ending picked out. */
@Composable
fun formText(form: String) = buildAnnotatedString {
    val stem = form.substringBeforeLast("·", "")
    val ending = form.substringAfterLast("·")
    withStyle(SpanStyle(localeList = Latin)) {
        append(stem)
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)) { append(ending) }
    }
}

/**
 * A declension or conjugation table. [blank] gives, for cells left empty in an
 * exercise, what to show in them (null: an empty box); [active] is the cell being filled.
 */
@Composable
fun ParadigmTable(
    paradigm: Paradigm,
    modifier: Modifier = Modifier,
    blank: Map<Pair<Int, Int>, String?> = emptyMap(),
    active: Pair<Int, Int>? = null,
    onCell: ((Int, Int) -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(12.dp)
    ) {
        Text(paradigm.title, style = MaterialTheme.typography.titleSmall, fontStyle = FontStyle.Italic)
        Text(paradigm.caption, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(top = 8.dp)) {
            Spacer(Modifier.weight(LABEL_WEIGHT))
            for (col in paradigm.cols) {
                Text(col, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f).padding(vertical = 4.dp))
            }
        }
        for ((r, row) in paradigm.rows.withIndex()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                Text(row.label, style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(LABEL_WEIGHT).padding(end = 6.dp))
                for ((c, cell) in row.cells.withIndex()) {
                    val key = r to c
                    Box(Modifier.weight(1f)) {
                        if (key in blank) {
                            val isActive = active == key
                            val emptyCell = stringResource(R.string.cd_empty_cell, row.label, paradigm.cols.getOrElse(c) { "" })
                            Text(
                                text = blank[key]?.let(::latin) ?: AnnotatedString("      "),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.background)
                                    .border(if (isActive) 2.dp else 1.dp,
                                        if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                        RoundedCornerShape(6.dp))
                                    .clickable(enabled = onCell != null) { onCell?.invoke(r, c) }
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                    .semantics {
                                        if (blank[key] == null) contentDescription = emptyCell
                                        selected = isActive      // the cell being filled is not shown by its border alone
                                    }
                                    .testTag("blank"),
                            )
                        } else {
                            Column {
                                Text(formText(cell.form), style = MaterialTheme.typography.bodyLarge)
                                if (cell.meaning.isNotEmpty() && blank.isEmpty()) {
                                    Text(cell.meaning, style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val LABEL_WEIGHT = 1.15f
