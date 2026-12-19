package org.latinteacher.app.ui

import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import org.latinteacher.app.R
import org.latinteacher.app.exercise.BuildExercise
import org.latinteacher.app.exercise.Exercise
import org.latinteacher.app.exercise.FindExercise
import org.latinteacher.app.exercise.ScanExercise
import org.latinteacher.app.exercise.SyllableExercise
import org.latinteacher.app.exercise.FindKind
import org.latinteacher.app.exercise.GapExercise
import org.latinteacher.app.exercise.Grade
import org.latinteacher.app.exercise.Grader
import org.latinteacher.app.exercise.PairsExercise
import org.latinteacher.app.exercise.ParseExercise
import org.latinteacher.app.exercise.PassageExercise
import org.latinteacher.app.exercise.QuestionKind
import org.latinteacher.app.exercise.TableExercise
import org.latinteacher.app.exercise.heardAfterAnswer
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.exercise.TilesExercise
import org.latinteacher.app.exercise.TranslateExercise
import org.latinteacher.app.model.Content
import org.latinteacher.app.progress.ProgressSnapshot
import java.time.LocalDate

/** The lesson player: one exercise at a time, a check, an explanation, and on to the next. */
@Composable
fun LessonScreen(vm: AppViewModel, content: Content, session: LessonSession) {
    // kept when the phone is turned: a question that was open stays open
    var quitting by rememberOnScreen("quitting") { mutableStateOf(false) }
    var cardsFor by rememberOnScreen("cards-for") { mutableStateOf<Int?>(null) }
    BackHandler { quitting = true }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 20.dp, top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            val leave = stringResource(R.string.cd_leave_lesson)
            TextButton(onClick = { quitting = true },
                modifier = Modifier.semantics { contentDescription = leave }.testTag("quit")) {
                // the cross is a picture: the button is read by its name
                Text("✕", style = MaterialTheme.typography.titleLarge, modifier = Modifier.clearAndSetSemantics { })
            }
            LinearProgressIndicator(
                progress = { session.fraction },
                modifier = Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)),
                drawStopIndicator = {},     // no dot at the far end: it reads as a mark the lesson must reach
            )
            // whoever the extras put beside the bar, to answer what happens in the lesson
            Extras.InLesson(Modifier.padding(start = 8.dp))
        }
        val ex = session.current
        val answer = session.answer
        if (ex != null && answer != null) {
            key(session.position) {
                ExerciseHost(content, ex, answer, onAnswered = vm::answered, onPair = vm::paired, onContinue = vm::next,
                    onOpenCards = { cardsFor = it })
            }
        }
    }

    if (quitting) {
        AlertDialog(
            onDismissRequest = { quitting = false },
            title = { Text(stringResource(R.string.quit_title)) },
            text = { Text(stringResource(R.string.quit_text)) },
            confirmButton = {
                TextButton(onClick = { quitting = false; vm.back() }) { Text(stringResource(R.string.quit_confirm)) }
            },
            dismissButton = { TextButton(onClick = { quitting = false }) { Text(stringResource(R.string.quit_stay)) } },
        )
    }
    cardsFor?.let { unit ->
        Dialog(onDismissRequest = { cardsFor = null }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
            Surface(Modifier.fillMaxSize().padding(vertical = 24.dp), shape = RoundedCornerShape(16.dp)) {
                CardsScreen(content, content.units[unit], onDone = { cardsFor = null }, onClose = { cardsFor = null })
            }
        }
    }
}

@Composable
private fun ExerciseHost(
    content: Content,
    ex: Exercise,
    answer: AnswerState,
    onAnswered: (Boolean, List<Grade>) -> Unit,
    onPair: (Boolean) -> Unit,
    onContinue: () -> Unit,
    onOpenCards: (Int) -> Unit,
) {
    val result = answer.result
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp)) {
            when (ex) {
                is ParseExercise -> ParseView(content, ex, answer, result)
                is GapExercise -> GapView(content, ex, answer, result)
                is TilesExercise -> TilesView(content, ex, answer, result)
                is FindExercise -> FindView(ex, answer, result)
                is BuildExercise -> BuildView(ex, answer, result)
                is PairsExercise -> PairsView(ex, answer, onPair)
                is TableExercise -> TableView(ex, answer, result)
                is TranslateExercise -> TranslateView(content, ex, answer, result)
                is PassageExercise -> PassageView(content, ex, answer, result)
                is ScanExercise -> ScanView(ex, answer, result)
                is SyllableExercise -> SyllableView(content, ex, answer, result)
            }
            // what the extras put beside the sentence once it is answered, where it could not stand before
            if (result != null) ex.heardAfterAnswer?.let { Extras.BesideSentence(it.id) }
        }
        val r = result
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
            if (r == null) {
                if (ex is PairsExercise) {
                    Button(
                        onClick = { onAnswered(true, Grader.pairs(ex, answer.mistaken)); onContinue() },
                        enabled = answer.matched.size == ex.pairs.size,
                        modifier = Modifier.fillMaxWidth().testTag("continue"),
                    ) { Text(stringResource(R.string.continue_)) }
                } else if (ex is TranslateExercise && answer.comparing) {
                    // the course's translation is on screen: the learner says whether theirs had the sense
                    Text(stringResource(R.string.translate_rate), style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(bottom = 8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { onAnswered(false, emptyList()); onContinue() },
                            modifier = Modifier.weight(1f).testTag("rate-wrong"),
                        ) { Text(stringResource(R.string.translate_missed)) }
                        Button(
                            onClick = { onAnswered(true, Grader.translation(content, ex.sentence, true)); onContinue() },
                            modifier = Modifier.weight(1f).testTag("rate-right"),
                        ) { Text(stringResource(R.string.translate_had_it)) }
                    }
                } else if (ex is TranslateExercise) {
                    Button(
                        onClick = {
                            // the course's own words need no judging; anything else the learner compares
                            if (answer.check(ex)) {
                                answer.result = true
                                onAnswered(true, Grader.translation(content, ex.sentence, true))
                            } else {
                                answer.comparing = true
                            }
                        },
                        enabled = answer.ready(ex),
                        modifier = Modifier.fillMaxWidth().testTag("check"),
                    ) { Text(stringResource(R.string.translate_compare)) }
                } else {
                    Button(
                        onClick = {
                            val ok = answer.check(ex)
                            answer.result = ok
                            onAnswered(ok, when (ex) {
                                is ParseExercise -> if (ex.kind == QuestionKind.USE) Grader.use(ex, ok) else Grader.choice(ex.token, ok)
                                is GapExercise -> Grader.choice(ex.token, ok)
                                is TilesExercise -> Grader.tiles(content, ex, ok)
                                is FindExercise -> Grader.choice(ex.token, ok)
                                is BuildExercise -> Grader.build(ex, answer.chosen.map { ex.bank[it] }, ok)
                                is TableExercise -> Grader.table(ex, answer.filled.map { i -> i?.let { ex.bank[it] } })
                                is ScanExercise -> Grader.scan(ex, ok)
                                is SyllableExercise -> Grader.syllable(ex, ok)
                                is PairsExercise, is TranslateExercise, is PassageExercise -> emptyList()
                            })
                        },
                        enabled = answer.ready(ex),
                        modifier = Modifier.fillMaxWidth().testTag("check"),
                    ) { Text(stringResource(R.string.check)) }
                }
            } else {
                Feedback(content, ex, r, onOpenCards)
                Spacer(Modifier.height(10.dp))
                Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().testTag("continue")) {
                    Text(stringResource(R.string.continue_))
                }
            }
        }
    }
}

/** What is shown after an answer: right or wrong, and why. */
@Composable
private fun Feedback(content: Content, ex: Exercise, correct: Boolean, onOpenCards: (Int) -> Unit) {
    val lines = ArrayList<String>()
    var linkUnit: Int? = null
    when (ex) {
        is ParseExercise -> {
            val t = ex.token
            val word = content.words[t.lemma]
            val partner = ex.partner?.let(ex.sentence.tokens::getOrNull)
            val person = partner?.formKey?.let(org.latinteacher.app.exercise.Forms::person)
            lines += when {
                ex.kind == QuestionKind.COMPOUND && person != null -> stringResource(R.string.desc_compound, compoundForm(ex),
                    stringResource(R.string.compound_tense, tenseLabel(ex.answer)), personName(person),
                    word?.simple ?: t.lemma, word?.shortGloss ?: "")
                ex.kind == QuestionKind.INFINITIVE && partner != null -> stringResource(R.string.desc_compound_inf,
                    compoundForm(ex), stringResource(if (ex.answer == "fut") R.string.inf_fut_act else R.string.inf_perf_pass),
                    word?.simple ?: t.lemma, word?.shortGloss ?: "")
                t.formKey == null && t.degree != null -> stringResource(R.string.desc_adverb_degree, t.form,
                    degreeName(t.degree), word?.simple ?: t.lemma, word?.shortGloss ?: "")
                else -> describe(content, t)
            }
            if (t.role.isNotEmpty()) lines += t.role.replaceFirstChar { it.uppercase() } + "."
            val explanation = content.explanations[explainKey(ex.kind, ex.answer, t)]
            // what a case is doing is the lesson itself, so it is said after a right answer too
            if (correct && ex.kind == QuestionKind.USE) explanation?.let { lines += it.text }
            if (!correct) {
                explanation?.let {
                    if (ex.kind == QuestionKind.USE) lines += stringResource(R.string.use_answer, it.label ?: ex.answer)
                    lines += it.text
                    linkUnit = minOf(it.unit, ex.sentence.unit)   // never a unit the learner has not reached
                }
            }
        }
        is GapExercise -> {
            val t = ex.token
            if (!correct) lines += stringResource(R.string.gap_answer, ex.answer)
            lines += describe(content, t)
            if (t.role.isNotEmpty()) lines += t.role.replaceFirstChar { it.uppercase() } + "."
            if (!correct) {
                t.formKey?.let { key -> content.explanations[org.latinteacher.app.exercise.Forms.explainKey(key)] }?.let {
                    lines += it.text
                    linkUnit = minOf(it.unit, ex.sentence.unit)   // never a unit the learner has not reached
                }
            }
        }
        is TilesExercise -> {
            if (!correct) lines += stringResource(R.string.tiles_answer, ex.sentence.translation)
            lines += ex.sentence.citation
        }
        is FindExercise -> {
            val tokens = ex.sentence.tokens
            val first = tokens[ex.answers.min()]
            if (!correct) lines += stringResource(R.string.find_answer, ex.answers.sorted().joinToString(", ") { tokens[it].form })
            when (ex.kind) {
                FindKind.AGREES -> {
                    val adjective = tokens[ex.about!!]
                    lines += describe(content, adjective)
                    lines += describe(content, first)
                    lines += stringResource(R.string.find_agrees)
                }
                FindKind.OBJECT -> {
                    lines += describe(content, first)
                    lines += stringResource(R.string.find_object, tokens[ex.about!!].form)
                }
                FindKind.SUBJECT -> {
                    lines += describe(content, first)
                    lines += stringResource(R.string.find_subject, tokens[ex.about!!].form)
                }
                FindKind.CASE, FindKind.TENSE, FindKind.MOOD -> lines += describe(content, first)
                FindKind.ANTECEDENT -> {
                    lines += describe(content, tokens[ex.about!!])
                    lines += describe(content, first)
                    lines += stringResource(R.string.find_antecedent)
                }
            }
            if (!correct) {
                val key = when (ex.kind) {
                    FindKind.OBJECT -> "case.acc"
                    FindKind.SUBJECT -> "case.nom"
                    FindKind.ANTECEDENT -> "rel.antecedent"
                    else -> ex.token.formKey?.let { org.latinteacher.app.exercise.Forms.explainKey(it) }
                }
                content.explanations[key]?.let {
                    lines += it.text
                    linkUnit = minOf(it.unit, ex.sentence.unit)
                }
            }
        }
        is BuildExercise -> {
            lines += stringResource(if (correct) R.string.build_right else R.string.build_answer, ex.sentence.text)
            if (!correct) {
                for ((wrong, n) in ex.traps) {
                    val t = ex.sentence.tokens[n]
                    lines += stringResource(R.string.build_trap, wrong, t.form) + " " + describe(content, t)
                }
            }
            lines += ex.sentence.citation
        }
        is TableExercise -> {
            if (!correct) {
                lines += stringResource(R.string.table_answer, ex.blanks.joinToString(", ") { ex.answer(it) })
                linkUnit = ex.paradigm.unit
            }
        }
        is PairsExercise -> Unit
        is TranslateExercise -> lines += ex.sentence.citation
        is PassageExercise -> {
            if (!correct) lines += stringResource(R.string.passage_answer, ex.answer)
            lines += ex.question.why
        }
        is ScanExercise -> {
            lines += stringResource(R.string.scan_feet, ex.verse.feetText(ex.sentence.text))
            lines += ex.sentence.citation
            if (!correct) {
                content.explanations[if (ex.verse.metre == "pentameter") "scan.pent" else "scan.hex"]?.let {
                    lines += it.text
                    linkUnit = minOf(it.unit, ex.sentence.unit)
                }
            }
        }
        is SyllableExercise -> {
            val syllable = ex.verse.syllables[ex.syllable]
            val labels = ex.answers.mapNotNull { content.explanations["syll.$it"]?.label }
            lines += stringResource(R.string.syll_answer, ex.sentence.text.substring(syllable.start, syllable.end),
                labels.joinToString(stringResource(R.string.syll_and)))
            if (!correct) {
                content.explanations["syll.${ex.answers.first()}"]?.let {
                    lines += it.text
                    linkUnit = minOf(it.unit, ex.sentence.unit)
                }
            }
        }
    }
    val container = if (correct) AnswerColors.rightContainer() else MaterialTheme.colorScheme.errorContainer
    val ink = if (correct) AnswerColors.right() else MaterialTheme.colorScheme.onErrorContainer
    val scroll = rememberScrollState()
    // A line and a half of the texts, at the size the learner reads them in: the last line in sight is then
    // plainly fading wherever the cut falls, also between two lines.
    val lineHeight = MaterialTheme.typography.bodyMedium.lineHeight
    val fade = with(LocalDensity.current) { if (lineHeight.isSp) (lineHeight * 1.5f).toPx() else FEEDBACK_FADE.toPx() }
    Column(
        Modifier
            .fillMaxWidth()
            // Never more than half the screen's height: what is longer scrolls within. On a small screen in large
            // text a sentence built with two wrong forms printed so much that the exercise above was left less
            // room than its button to listen is high.
            .heightIn(max = LocalConfiguration.current.screenHeightDp.dp / 2)
            .clip(RoundedCornerShape(14.dp))
            .background(container)
            .padding(14.dp)
            // read as one piece, and marked to be said by a screen reader as it appears
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite }
            .testTag(if (correct) "feedback-right" else "feedback-wrong")
    ) {
        // The texts are what scrolls. The link under them keeps its place, so it is in reach however much is
        // printed; and where more stands below or above, that edge of the texts fades, which is the one sign
        // that there is more.
        Column(
            Modifier
                .weight(1f, fill = false)
                .drawWithContent {
                    drawContent()
                    val clear = container.copy(alpha = 0f)
                    // never more than a third of the room: where the link leaves the texts little of it (a small
                    // window), the two edges must not meet and veil every line
                    val edge = minOf(fade, size.height / 3)
                    if (scroll.canScrollBackward) {
                        drawRect(Brush.verticalGradient(listOf(container, clear), startY = 0f, endY = edge),
                            size = Size(size.width, edge))
                    }
                    if (scroll.canScrollForward) {
                        drawRect(Brush.verticalGradient(listOf(clear, container), startY = size.height - edge, endY = size.height),
                            topLeft = Offset(0f, size.height - edge), size = Size(size.width, edge))
                    }
                }
                .verticalScroll(scroll)
                .testTag("feedback-text")
        ) {
            Text(stringResource(if (correct) R.string.correct else R.string.not_quite), fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.titleMedium, color = ink)
            for (line in lines) {
                if (line.isNotEmpty()) {
                    Text(markup(line), style = MaterialTheme.typography.bodyMedium, color = ink, modifier = Modifier.padding(top = 4.dp))
                }
            }
        }
        linkUnit?.let { unit ->
            // Its corners are a little rounded and not the half circles a button has by default: a long title
            // in large text runs to four lines, and the half circles then cut into the first letter of the first
            // line and of the last.
            TextButton(onClick = { onOpenCards(unit) }, shape = RoundedCornerShape(10.dp),
                modifier = Modifier.testTag("open-cards")) {
                Text(stringResource(R.string.open_unit, unit + 1, content.units[unit].title), color = ink,
                    fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

/** How much of the edge of what is printed after an answer fades, where the theme names no height of a line. */
private val FEEDBACK_FADE = 30.dp

@Composable
fun LessonDoneScreen(vm: AppViewModel, content: Content, done: Screen.LessonDone) {
    val progress: ProgressSnapshot = vm.progress
    val today = vm.clock()
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        // What the lesson brought stands in the middle and scrolls where it is taller than the screen (a narrow
        // screen in large text, a finished unit, a miss); "Continue" keeps its place and its size under it.
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Extras.AtTheEnd(Modifier.padding(bottom = 8.dp))
            val headline = when (done.activity) {
                Activity.LESSON -> R.string.lesson_complete
                Activity.REVIEW -> R.string.review_complete
                Activity.DRILL -> R.string.drill_complete
                Activity.READING -> R.string.reading_complete
                Activity.PLACEMENT -> R.string.placement_title
            }
            Text(stringResource(headline), style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center,
                modifier = Modifier.heading().testTag("done-title"))
            if (done.label.isNotEmpty()) {
                Text(done.label, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            }
            if (done.unitDone) {
                Text(stringResource(R.string.unit_complete), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp).testTag("unit-done"))
            }
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.xp_earned, done.xp), style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold, modifier = Modifier.testTag("xp-earned"))
            if (done.activity != Activity.READING) {
                Text(
                    text = if (done.mistakes == 0) stringResource(R.string.no_mistakes)
                    else stringResource(R.string.mistakes_repeated, done.mistakes),
                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp),
                )
            }
            if (done.activity == Activity.REVIEW) {
                val left = progress.due(today).size
                Text(
                    text = if (left == 0) stringResource(R.string.review_none_left)
                    else pluralStringResource(R.plurals.review_left, left, left),
                    style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp).testTag("review-left"),
                )
            }
            Spacer(Modifier.height(24.dp))
            DayBar(progress, today)
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = { vm.back() }, modifier = Modifier.fillMaxWidth().testTag("continue")) {
            Text(stringResource(R.string.continue_))
        }
    }
}
