package org.latinteacher.app.extras

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R

/** The learner's switch for the sounds: what they are, and when the app is quiet all the same. */
@Composable
internal fun SoundsSetting(on: Boolean, onChange: (Boolean) -> Unit) {
    // the whole row is the switch: its label is read with it, and all of it can be tapped
    Row(verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 12.dp)
            .toggleable(on, role = Role.Switch, onValueChange = onChange)
            .testTag("sounds")) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.sounds), style = MaterialTheme.typography.bodyLarge)
            Text(stringResource(R.string.sounds_hint), style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = on, onCheckedChange = null)
    }
}
