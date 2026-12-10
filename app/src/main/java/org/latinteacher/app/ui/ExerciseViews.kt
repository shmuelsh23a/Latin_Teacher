package org.latinteacher.app.ui

import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import org.latinteacher.app.R
import org.latinteacher.app.exercise.Checker
import org.latinteacher.app.exercise.BuildExercise
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.PassageExercise
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.exercise.TranslateExercise
import org.latinteacher.app.model.Content
import org.latinteacher.app.model.Sentence
import org.latinteacher.app.model.VerseLine
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.em
import androidx.compose.ui.semantics.text
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints

/** What the learner has entered for the exercise on screen. */
class AnswerState(ex: Exercise) {
    /** Whether the answer was right, once it has been checked. */
    var result by mutableStateOf<Boolean?>(null)

    /** Parse and gap: the option picked. Find: the number of the word tapped. */
    var selected by mutableStateOf<String?>(null)

    /** Tiles and build: positions in the bank, in the order chosen. */
    val chosen = mutableStateListOf<Int>()

    /** Table: for each blank, the position in the bank of the tile put there. */
    val filled = mutableStateListOf<Int?>().apply { if (ex is TableExercise) repeat(ex.blanks.size) { add(null) } }
    var activeBlank by mutableIntStateOf(0)

    /** Pairs: the Latin words already matched, and the two sides being tried. */
    val matched = mutableStateListOf<String>()
    var pickedLatin by mutableStateOf<String?>(null)
    var pickedEnglish by mutableStateOf<String?>(null)
    var wrongPair by mutableStateOf<Pair<String, String>?>(null)

    /** Pairs: the Latin words that were part of a wrong try. */
    val mistaken = HashSet<String>()

    /** Scan: the mark put on each syllable of the line, 'L' long or 'S' short. */
    val marks = mutableStateListOf<Char?>().apply { if (ex is ScanExercise) repeat(ex.verse.syllables.size) { add(null) } }

    /** Translate: what the learner wrote, and whether the course's translation is now shown beside it. */
    var typed by mutableStateOf("")
    var comparing by mutableStateOf(false)

    fun ready(ex: Exercise): Boolean = when (ex) {
        is ParseExercise, is GapExercise, is FindExercise, is PassageExercise, is SyllableExercise -> selected != null
        is ScanExercise -> ex.verse.syllables.withIndex().all { (i, s) -> !s.counted || marks[i] != null }
        is TranslateExercise -> typed.isNotBlank()
        is TilesExercise, is BuildExercise -> chosen.isNotEmpty()
        is TableExercise -> filled.all { it != null }
        is PairsExercise -> matched.size == ex.pairs.size
    }

    fun check(ex: Exercise): Boolean = when (ex) {
        is ParseExercise -> selected == ex.answer
        is GapExercise -> selected == ex.answer
        is TilesExercise -> Checker.tiles(ex, chosen.map { ex.bank[it] })
        is BuildExercise -> Checker.build(ex, chosen.map { ex.bank[it] })
        is FindExercise -> Checker.find(ex, selected?.toIntOrNull())
        is TableExercise -> Checker.table(ex, filled.map { i -> i?.let { ex.bank[it] } })
        is PairsExercise -> true
        is TranslateExercise -> Checker.translation(ex.sentence, typed)
        is PassageExercise -> selected == ex.answer
        is ScanExercise -> Checker.scan(ex, marks)
        is SyllableExercise -> Checker.syllable(ex, selected)
    }
}

@Composable
private fun Prompt(text: String) {
    Text(markup(text), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 4.dp, bottom = 16.dp).heading().testTag("prompt"))
}

@Composable
private fun Source(sentence: Sentence, translation: Boolean) {
    Column(Modifier.padding(top = 10.dp, bottom = 14.dp)) {
        if (translation) {
            Text(sentence.translation, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Text(sentence.citation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A button for one answer. After the check, the right one turns green and a wrong pick red. */
@Composable
private fun Choice(
    label: String,
    selected: Boolean,
    right: Boolean?,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    /** The answer is a Latin word or form, and is marked as Latin for a screen reader. */
    isLatin: Boolean = false,
    /**
     * The room for the tick or the cross is kept from the start, so that nothing moves when the verdict comes.
     * For a button whose width is set from outside (a list of answers, the board of pairs); one that is as
     * wide as its text would stand wider than it needs to.
     */
    verdictRoom: Boolean = false,
    onClick: () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val border = when {
        right == true -> AnswerColors.right()
        right == false -> scheme.error
        selected -> scheme.primary
        else -> scheme.outline
    }
    val verdict = when (right) {
        true -> stringResource(R.string.cd_right_answer)
        false -> stringResource(R.string.cd_wrong_answer)
        null -> null
    }
    val fill = when {
        right == true -> AnswerColors.rightContainer()
        right == false -> scheme.errorContainer
        selected -> scheme.primaryContainer
        else -> Color.Transparent
    }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(12.dp),
        color = fill,
        border = BorderStroke(if (selected || right != null) 2.dp else 1.dp, border),
        modifier = modifier.semantics {
            this.selected = selected
            verdict?.let { stateDescription = it }
        },
    ) {
        // An answer to a question on a passage may name a Latin word in the course's markup.
        val answer = if (isLatin) latin(label) else markup(label)
        val text = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
        if (right == null && !verdictRoom) {
            Text(answer, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface, modifier = text)
        } else {
            MarkedAnswer(answer, right, text)
        }
    }
}

/**
 * The text of an answer's button with its verdict, which is not left to colour alone: a tick or a cross stands
 * after the answer, or, while [right] is null, the empty place of one. The mark is part of the text, so it goes
 * where the words go, and its place is the same for a tick, for a cross and for neither. Where it can be, the
 * mark is joined to the last word: if the two have no room on the line, both go down. Where joining it would
 * cut a word, it is left free and goes down alone.
 */
@Composable
private fun MarkedAnswer(answer: AnnotatedString, right: Boolean?, modifier: Modifier) {
    val style = MaterialTheme.typography.bodyLarge
    val colour = MaterialTheme.colorScheme.onSurface
    val sign = mapOf(MARK to InlineTextContent(MARK_PLACE) {
        if (right != null) Text(if (right) "✓" else "✗", style = style, color = colour,
            softWrap = false, maxLines = 1, overflow = TextOverflow.Visible,
            // the foot of the place is the line the answer is written on: the mark is set on it too, a little
            // way after the answer
            modifier = Modifier.layout { measurable, constraints ->
                val glyph = measurable.measure(Constraints())
                layout(constraints.maxWidth, constraints.maxHeight) {
                    glyph.place((style.fontSize * MARK_GAP).roundToPx(), constraints.maxHeight - glyph[LastBaseline])
                }
            })
    })
    val measurer = rememberTextMeasurer()
    Layout(
        content = {
            // the answer both ways; which of the two is shown is settled when the width is known
            for (joined in listOf(true, false)) {
                Text(remember(answer, joined) { withMarkPlace(answer, joined) }, style = style, color = colour,
                    inlineContent = sign)
            }
        },
        // for the eye; a screen reader hears the answer and the state, and not the mark
        modifier = modifier.clearAndSetSemantics { text = answer },
    ) { (joined, free), constraints ->
        val shown = (if (joinsMark(measurer, answer, style, constraints.maxWidth)) joined else free).measure(constraints)
        layout(shown.width, shown.height) { shown.place(0, 0) }
    }
}

/**
 * An answer with the place of its mark after it, as a button shows it. [joined] puts a word joiner between the
 * two, which has no width and allows no break: the mark then stays with the last word. Without it the line may
 * end before the mark.
 */
internal fun withMarkPlace(answer: AnnotatedString, joined: Boolean): AnnotatedString = buildAnnotatedString {
    append(answer)
    if (joined) append(JOINER)
    appendInlineContent(MARK)
}

/** Where the place of the mark is in the text that [withMarkPlace] makes: its last character. */
internal fun markPlaceIn(text: AnnotatedString) = listOf(AnnotatedString.Range(MARK_PLACE, text.length - 1, text.length))

/**
 * Whether the mark of [answer] may be joined to its last word in a button with [width] pixels for its text: not
 * if the answer would be the worse for it. That happens when the last word and the mark together are wider than
 * a line. The line is then filled letter by letter: the last letters of the word go down with the mark
 * ("consiliu", "m ✓"), or the word goes down and the mark further down still. So the answer is laid out with
 * the mark joined and without any mark: the mark may cost one line and no more, and a line may begin only where
 * a line of the plain answer begins, or after a space.
 */
internal fun joinsMark(measurer: TextMeasurer, answer: AnnotatedString, style: TextStyle, width: Int): Boolean {
    if (width == Constraints.Infinity) return true
    val within = Constraints(maxWidth = width)
    val text = withMarkPlace(answer, joined = true)
    val joined = measurer.measure(text, style, constraints = within, placeholders = markPlaceIn(text))
    val plain = measurer.measure(answer, style, constraints = within)
    val plainStarts = (1 until plain.lineCount).map { plain.getLineStart(it) }
    return joined.lineCount <= plain.lineCount + 1 && (1 until joined.lineCount).map { joined.getLineStart(it) }
        .all { it < answer.length && (it in plainStarts || answer[it - 1].isWhitespace()) }
}

/** The gap between an answer and its mark, in ems; it is the first part of the mark's place. */
private const val MARK_GAP = 0.2f

/** The place of the mark. It is lower than a letter, so that the line it stands in is no taller for it. */
internal val MARK_PLACE = Placeholder((MARK_GAP + 0.9f).em, 0.8.em, PlaceholderVerticalAlign.AboveBaseline)

/** The name of the place of the mark in an answer's text. */
private const val MARK = "mark"
private const val JOINER = "\u2060"

private fun mark(option: String, answer: String, selected: String?, result: Boolean?): Boolean? = when {
    result == null -> null
    option == answer -> true
    option == selected -> false
    else -> null
}

@Composable
fun ParseView(content: Content, ex: ParseExercise, state: AnswerState, result: Boolean?) {
    Prompt(question(ex))
    LatinSentence(content, ex.sentence, highlight = ex.token.n, also = ex.partner)
    Source(ex.sentence, translation = true)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in ex.options) {
            Choice(
                label = optionLabel(content, ex.kind, option),
                selected = state.selected == option,
                right = mark(option, ex.answer, state.selected, result),
                enabled = result == null,
                modifier = Modifier.fillMaxWidth().testTag("option-$option"),
                verdictRoom = true,
            ) { state.selected = option }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GapView(content: Content, ex: GapExercise, state: AnswerState, result: Boolean?) {
    Prompt(stringResource(R.string.q_gap))
    LatinSentence(content, ex.sentence, gap = ex.token.n, filled = if (result == null) state.selected else ex.answer)
    Source(ex.sentence, translation = true)
    content.words[ex.token.lemma]?.let { word ->
        Text(markup(stringResource(R.string.gap_word, word.headword, word.gloss)), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(bottom = 12.dp))
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        for (option in ex.options) {
            Choice(
                label = option,
                selected = state.selected == option,
                right = mark(option, ex.answer, state.selected, result),
                enabled = result == null,
                modifier = Modifier.testTag("option-$option"),
                isLatin = true,
            ) { state.selected = option }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TilesView(content: Content, ex: TilesExercise, state: AnswerState, result: Boolean?) {
    Prompt(stringResource(R.string.q_tiles))
    LatinSentence(content, ex.sentence, aloud = true)     // its meaning is asked: hearing it answers nothing
    Source(ex.sentence, translation = false)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).testTag("answer-line"),
    ) {
        for (i in state.chosen) {
            Choice(ex.bank[i], selected = true, right = null, enabled = result == null,
                modifier = Modifier.testTag("chosen")) { state.chosen.remove(i) }
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, tile) in ex.bank.withIndex()) {
            val used = i in state.chosen
            Choice(tile, selected = false, right = null, enabled = !used && result == null,
                modifier = Modifier.alpha(if (used) 0.25f else 1f).testTag("tile-$tile")) { state.chosen.add(i) }
        }
    }
}

/**
 * The learner writes a translation. Once they ask to compare, the course's translation appears under
 * theirs and what they wrote can no longer be changed.
 */
@Composable
fun TranslateView(content: Content, ex: TranslateExercise, state: AnswerState, result: Boolean?) {
    Prompt(stringResource(R.string.q_translate))
    LatinSentence(content, ex.sentence, aloud = true)     // its meaning is asked: hearing it answers nothing
    Source(ex.sentence, translation = false)
    val open = result == null && !state.comparing
    val fieldName = stringResource(R.string.translate_hint)
    OutlinedTextField(
        value = state.typed,
        onValueChange = { state.typed = it },
        readOnly = !open,                 // kept as written, and still easy to read, beside the course's
        label = { Text(fieldName) },      // a label, not a description: a screen reader then still reads what was typed
        minLines = 2,
        modifier = Modifier.fillMaxWidth().testTag("translation-input"),
    )
    if (!open) {
        Text(stringResource(R.string.translate_reference), style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 16.dp))
        Text(ex.sentence.translation, style = MaterialTheme.typography.bodyLarge, fontStyle = FontStyle.Italic,
            modifier = Modifier.padding(top = 2.dp).testTag("reference"))
        ex.sentence.alternatives.firstOrNull()?.let {
            Text(stringResource(R.string.translate_or, it), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** A question on a passage, under the sentences of the passage that answer it. */
@Composable
fun PassageView(content: Content, ex: PassageExercise, state: AnswerState, result: Boolean?) {
    Text(ex.passage.title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 4.dp))
    Prompt(ex.question.text)
    for (i in ex.question.sentences) {
        val s = ex.passage.sentences.getOrNull(i) ?: continue
        // the reader's sentence, as the exercises know sentences: so its words can be tapped here too
        val sentence = Sentence(-s.id, ex.passage.unit, 0, s.text, s.translation, emptyList(), emptyList(), ex.passage.citation, s.tokens)
        LatinSentence(content, sentence, small = true, modifier = Modifier.padding(bottom = 10.dp))
    }
    Text(ex.passage.citation, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(bottom = 14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((n, option) in ex.options.withIndex()) {
            Choice(
                label = option,
                selected = state.selected == option,
                right = mark(option, ex.answer, state.selected, result),
                enabled = result == null,
                modifier = Modifier.fillMaxWidth().testTag("answer-$n"),
                verdictRoom = true,
            ) { state.selected = option }
        }
    }
}

/** The sentence as words to tap. The word the question is about is marked and cannot be tapped. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FindView(ex: FindExercise, state: AnswerState, result: Boolean?) {
    Prompt(findQuestion(ex))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        var offset = 0
        for (piece in ex.sentence.text.split(" ")) {
            val start = offset
            val end = offset + piece.length
            offset = end + 1
            val token = ex.sentence.tokens.firstOrNull { it.start >= start && it.start < end }
            if (token == null) {
                Text(latin(piece), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 10.dp))
            } else if (token.n == ex.about) {
                Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.testTag("about")) {
                    Text(latin(piece), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp))
                }
            } else {
                val picked = state.selected == token.n.toString()
                val right = when {
                    result == null -> null
                    token.n in ex.answers -> true
                    picked -> false
                    else -> null
                }
                Choice(piece, selected = picked, right = right, enabled = result == null,
                    modifier = Modifier.testTag("word-${token.n}"), isLatin = true) { state.selected = token.n.toString() }
            }
        }
    }
    Source(ex.sentence, translation = true)
}

/** The translation is given; the learner puts the Latin together. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BuildView(ex: BuildExercise, state: AnswerState, result: Boolean?) {
    Prompt(stringResource(R.string.q_build))
    Text(ex.sentence.translation, style = MaterialTheme.typography.titleLarge, modifier = Modifier.testTag("to-build"))
    Source(ex.sentence, translation = false)
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth().defaultMinSize(minHeight = 52.dp).testTag("answer-line"),
    ) {
        for (i in state.chosen) {
            Choice(ex.bank[i], selected = true, right = null, enabled = result == null,
                modifier = Modifier.testTag("chosen"), isLatin = true) { state.chosen.remove(i) }
        }
    }
    HorizontalDivider(Modifier.padding(vertical = 10.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, tile) in ex.bank.withIndex()) {
            val used = i in state.chosen
            Choice(tile, selected = false, right = null, enabled = !used && result == null,
                modifier = Modifier.alpha(if (used) 0.25f else 1f).testTag("tile-$tile"), isLatin = true) { state.chosen.add(i) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TableView(ex: TableExercise, state: AnswerState, result: Boolean?) {
    Prompt(stringResource(R.string.q_table))
    val blank = HashMap<Pair<Int, Int>, String?>()
    for ((i, ref) in ex.blanks.withIndex()) {
        blank[ref.row to ref.col] = if (result == null) state.filled[i]?.let { ex.bank[it] } else ex.answer(ref)
    }
    val active = ex.blanks.getOrNull(state.activeBlank)?.takeIf { result == null }?.let { it.row to it.col }
    ParadigmTable(ex.paradigm, blank = blank, active = active, onCell = { r, c ->
        if (result == null) {
            val i = ex.blanks.indexOfFirst { it.row == r && it.col == c }
            if (i >= 0) {
                state.filled[i] = null
                state.activeBlank = i
            }
        }
    })
    Spacer(Modifier.height(16.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for ((i, tile) in ex.bank.withIndex()) {
            val used = i in state.filled
            Choice(tile, selected = false, right = null, enabled = !used && result == null,
                modifier = Modifier.alpha(if (used) 0.25f else 1f).testTag("tile-$tile"), isLatin = true) {
                if (state.filled.getOrNull(state.activeBlank) == null && state.activeBlank < state.filled.size) {
                    state.filled[state.activeBlank] = i
                    val next = state.filled.indexOfFirst { it == null }
                    if (next >= 0) state.activeBlank = next
                }
            }
        }
    }
}

@Composable
fun PairsView(ex: PairsExercise, state: AnswerState, onPair: (Boolean) -> Unit) {
    Prompt(stringResource(R.string.q_pairs))

    fun tryPair() {
        val la = state.pickedLatin
        val en = state.pickedEnglish
        if (la != null && en != null) {
            val right = Checker.pair(ex, la, en)
            // the verdict on this pair, for whoever marks it
            onPair(right)
            if (right) {
                state.matched.add(la)
            } else {
                state.wrongPair = la to en
                state.mistaken.add(la)
                ex.pairs.entries.firstOrNull { it.value == en }?.let { state.mistaken.add(it.key) }
            }
            state.pickedLatin = null
            state.pickedEnglish = null
        }
    }

    val wrong = state.wrongPair
    LaunchedEffect(wrong) {
        if (wrong != null) {
            delay(700)
            state.wrongPair = null
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (la in ex.latin) {
                val done = la in state.matched
                Choice(la, selected = state.pickedLatin == la, right = if (done) true else if (wrong?.first == la) false else null,
                    enabled = !done, modifier = Modifier.fillMaxWidth().alpha(if (done) 0.5f else 1f).testTag("latin-$la"),
                    isLatin = true, verdictRoom = true) {
                    state.pickedLatin = la
                    tryPair()
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            for (en in ex.english) {
                val done = state.matched.any { ex.pairs[it] == en }
                Choice(en, selected = state.pickedEnglish == en, right = if (done) true else if (wrong?.second == en) false else null,
                    enabled = !done, modifier = Modifier.fillMaxWidth().alpha(if (done) 0.5f else 1f).testTag("english-$en"),
                    verdictRoom = true) {
                    state.pickedEnglish = en
                    tryPair()
                }
            }
        }
    }
}

/** The mark over a syllable: a line for long, a cup for short. Drawn, so that it needs no letter of any font. */
@Composable
private fun QuantityMark(mark: Char?, color: Color) {
    Canvas(Modifier.size(width = 18.dp, height = 9.dp)) {
        val w = 2.dp.toPx()
        when (mark) {
            'L' -> drawLine(color, Offset(w, size.height / 2), Offset(size.width - w, size.height / 2), strokeWidth = w, cap = StrokeCap.Round)
            'S' -> drawArc(color, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                // the cup hangs below the top edge, clear of the border of the syllable it stands in
                topLeft = Offset(3.dp.toPx(), -size.height * 0.35f), size = Size(size.width - 6.dp.toPx(), size.height * 1.2f),
                style = Stroke(width = w, cap = StrokeCap.Round))
        }
    }
}

/**
 * A line of verse as syllables; those of one word stand close together. [marks] are drawn over them.
 * A grey syllable is elided. With [onTap], the syllables that count can be tapped. After the check, [right]
 * colours each mark and bars divide the feet. [part] keeps only the words that begin in it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun VerseSyllables(
    text: String,
    line: VerseLine,
    marks: List<Char?>,
    highlight: Int? = null,
    right: List<Boolean?>? = null,
    bars: Boolean = false,
    part: IntRange? = null,
    onTap: ((Int) -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val pieces = line.pieces(text)
    val barAt = if (bars) line.bars else emptySet()
    val words = ArrayList<MutableList<Int>>()
    for (i in pieces.indices) if (pieces[i].second || words.isEmpty()) words.add(mutableListOf(i)) else words.last().add(i)
    if (part != null) words.retainAll { it[0] in part }       // the reader shows a line in two halves
    val gap = if (part != null) 6.dp else 10.dp
    FlowRow(horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap),
        modifier = Modifier.testTag("verse-line")) {
        for (word in words) {
            Row(horizontalArrangement = Arrangement.spacedBy(if (part != null) 0.dp else 2.dp), verticalAlignment = Alignment.Bottom) {
                for (i in word) {
                    val syllable = line.syllables[i]
                    if (i in barAt) {
                        Text("|", style = MaterialTheme.typography.titleLarge, color = scheme.primary,
                            modifier = Modifier.padding(horizontal = if (part != null) 1.dp else 3.dp).testTag("bar-$i"))
                    }
                    val mark = marks.getOrNull(i)
                    val ok = right?.getOrNull(i)
                    val markColor = when (ok) {
                        true -> AnswerColors.right()
                        false -> scheme.error
                        null -> scheme.primary
                    }
                    val described = stringResource(when {
                        syllable.elided -> R.string.cd_syllable_elided
                        mark == 'L' -> R.string.cd_syllable_long
                        mark == 'S' -> R.string.cd_syllable_short
                        else -> R.string.cd_syllable_plain
                    }, pieces[i].first)
                    val chip = @Composable {
                        Column(horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(horizontal = if (part != null) 2.dp else 6.dp, vertical = 5.dp)) {
                            QuantityMark(mark, markColor)
                            Text(latin(pieces[i].first), style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (i == highlight) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    syllable.elided -> scheme.outline
                                    i == highlight -> scheme.primary
                                    else -> scheme.onSurface
                                })
                        }
                    }
                    val shape = RoundedCornerShape(8.dp)
                    val modifier = Modifier.testTag("syl-$i").semantics { contentDescription = described }
                    when {
                        onTap != null && syllable.counted -> Surface(onClick = { onTap(i) }, shape = shape,
                            color = if (mark != null) scheme.primaryContainer else Color.Transparent,
                            border = BorderStroke(if (mark != null) 2.dp else 1.dp, if (mark != null) scheme.primary else scheme.outline),
                            modifier = modifier) { chip() }
                        i == highlight -> Surface(shape = shape, color = scheme.primaryContainer,
                            border = BorderStroke(2.dp, scheme.primary), modifier = modifier) { chip() }
                        ok == false -> Surface(shape = shape, color = scheme.errorContainer, modifier = modifier) { chip() }
                        else -> Surface(shape = shape, color = Color.Transparent, modifier = modifier) { chip() }
                    }
                }
            }
        }
    }
}

/** The other lines of the sentence, printed plainly, so that a line of a couplet is seen with its partner. */
@Composable
private fun VerseContext(sentence: Sentence, line: Int, before: Boolean) {
    for ((l, v) in sentence.verse.withIndex()) {
        if (l == line || (l < line) != before) continue
        Text(latin(sentence.text.substring(v.start, v.end)), style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
    }
}

/** Scan the line: each syllable is tapped once for long and again for short. */
@Composable
fun ScanView(ex: ScanExercise, state: AnswerState, result: Boolean?) {
    val line = ex.verse
    Prompt(stringResource(if (line.metre == "pentameter") R.string.q_scan_pentameter else R.string.q_scan_hexameter))
    VerseContext(ex.sentence, ex.line, before = true)
    if (result == null) {
        VerseSyllables(ex.sentence.text, line, state.marks) { i -> state.marks[i] = if (state.marks[i] == 'L') 'S' else 'L' }
    } else {
        // the line as it scans; a syllable the learner had wrong is marked in red
        val truth = line.syllables.map { if (!it.counted) null else if (it.long) 'L' else 'S' }
        VerseSyllables(ex.sentence.text, line, truth, bars = true,
            right = truth.mapIndexed { i, t -> t?.let { it == state.marks.getOrNull(i) } })
    }
    VerseContext(ex.sentence, ex.line, before = false)
    Text(stringResource(if (line.syllables.any { it.elided }) R.string.scan_note_elided else R.string.scan_note_last),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 12.dp))
    Source(ex.sentence, translation = true)
}

/** One syllable is marked: is it short, or what makes it long? */
@Composable
fun SyllableView(content: Content, ex: SyllableExercise, state: AnswerState, result: Boolean?) {
    Prompt(stringResource(R.string.q_syllable))
    VerseContext(ex.sentence, ex.line, before = true)
    VerseSyllables(ex.sentence.text, ex.verse, emptyList(), highlight = ex.syllable)
    VerseContext(ex.sentence, ex.line, before = false)
    Source(ex.sentence, translation = true)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (option in ex.options) {
            Choice(
                label = content.explanations["syll.$option"]?.label ?: option,
                selected = state.selected == option,
                right = when {
                    result == null -> null
                    option in ex.answers -> true
                    option == state.selected -> false
                    else -> null
                },
                enabled = result == null,
                modifier = Modifier.fillMaxWidth().testTag("option-$option"),
                verdictRoom = true,
            ) { state.selected = option }
        }
    }
}
