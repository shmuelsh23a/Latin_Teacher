package org.latinteacher.app.extras

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R

/** The sign on the button: a triangle pointing right, as on any player. Drawn here, so that no font decides its look. */
private val Play: ImageVector = ImageVector.Builder(defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f)
    .apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(8f, 5f)
            lineTo(8f, 19f)
            lineTo(19f, 12f)
            close()
        }
    }
    .build()

/**
 * The button that reads one text aloud, where its sound is on the phone; elsewhere nothing is drawn, and
 * no room is kept. Asked again, it reads again from the beginning. When the button leaves the screen (the
 * learner has gone on) what it was reading stops.
 *
 * [labelled] puts the word "Listen" beside the sign, where there is room for it; a screen reader says the
 * same name either way. The button of a line of verse is named with the number of its [line], counted
 * from 1: a poem has a button on every line, and a screen reader's user must be able to tell them apart.
 */
@Composable
internal fun AloudButton(aloud: ReadAloud, name: String, labelled: Boolean, modifier: Modifier = Modifier, line: Int? = null) {
    if (name !in aloud.onPhone) return
    DisposableEffect(aloud, name) { onDispose { aloud.left(name) } }
    val says = if (line == null) stringResource(R.string.cd_read_aloud) else stringResource(R.string.cd_read_aloud_line, line)
    val tint = MaterialTheme.colorScheme.primary
    if (labelled) {
        TextButton(onClick = { aloud.speak(name) },
            modifier = modifier.semantics { contentDescription = says }.testTag("aloud-$name")) {
            Icon(Play, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            // the button is read by its name, which says more than the word on it
            Text(stringResource(R.string.read_aloud), modifier = Modifier.padding(start = 4.dp).clearAndSetSemantics { })
        }
    } else {
        IconButton(onClick = { aloud.speak(name) }, modifier = modifier.testTag("aloud-$name")) {
            Icon(Play, contentDescription = says, tint = tint)
        }
    }
}

/**
 * The switch of a passage in verse that gives every line its button. It is off at first, so that the poem
 * keeps its shape: a button at the end of a line takes room from the line. Drawn only where the sound of
 * some line of the passage is on the phone.
 */
@Composable
internal fun AloudLinesSwitch(aloud: ReadAloud, passage: String, on: MutableState<Boolean>) {
    val names = aloud.onPhone
    val some = remember(names, passage) { names.any { ReadAloud.isLineOf(it, passage) } }
    if (!some) return
    Box(
        Modifier
            .clip(RoundedCornerShape(6.dp))
            .clickable(role = Role.Button) { on.value = !on.value }
            .heightIn(min = 48.dp)
            .padding(horizontal = 3.dp)
            .testTag("aloud-lines"),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(stringResource(if (on.value) R.string.read_aloud_lines_off else R.string.read_aloud_lines),
            style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

/**
 * What the profile says of the reading aloud, where the phone has the sound: there is no switch to explain
 * it. Where the phone has the sound in more than one voice, the learner chooses here which of them reads;
 * with one voice there is nothing to choose and nothing is offered. Beside each name is a button that reads
 * one sentence in that voice and chooses nothing, so that a voice can be heard before it is chosen; what it
 * reads stops when the profile is left.
 */
@Composable
internal fun AloudNote(aloud: ReadAloud) {
    if (aloud.onPhone.isEmpty()) return
    Text(stringResource(R.string.read_aloud_title), style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.padding(top = 12.dp).testTag("read-aloud"))
    Text(stringResource(R.string.read_aloud_hint), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
    val readers = aloud.readers
    if (readers.size < 2) return
    Text(stringResource(R.string.read_aloud_voice), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
    DisposableEffect(aloud) { onDispose { aloud.left(ReadAloud.SAMPLE) } }
    // one of them is chosen at any time: each row is the whole choice, its name read with it
    Column(Modifier.selectableGroup()) {
        for (reader in readers) {
            Row(verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)
                    .selectable(reader == aloud.reader, role = Role.RadioButton) { aloud.choose(reader) }
                    .testTag("read-aloud-voice-${reader.folder}")) {
                RadioButton(selected = reader == aloud.reader, onClick = null)
                Text(stringResource(reader.label), style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).padding(start = 12.dp))
                // a button of its own inside the row: it reads and does not choose, and a screen reader names it apart
                if (aloud.hasSample(reader)) {
                    IconButton(onClick = { aloud.sample(reader) }, modifier = Modifier.testTag("read-aloud-sample-${reader.folder}")) {
                        Icon(Play, contentDescription = stringResource(reader.sample), tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

/** What the screen of sources says of the reading aloud, where the phone has the sound. */
@Composable
internal fun AloudSources(aloud: ReadAloud, part: @Composable (String) -> Unit, paragraph: @Composable (String) -> Unit,
                          address: @Composable (String) -> Unit) {
    if (aloud.onPhone.isEmpty()) return
    part(stringResource(R.string.sources_read_aloud))
    paragraph(stringResource(R.string.sources_read_aloud_text))
    address(stringResource(R.string.sources_read_aloud_address))
}
