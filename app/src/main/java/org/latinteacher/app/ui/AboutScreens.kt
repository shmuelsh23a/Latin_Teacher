package org.latinteacher.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.model.Content

/**
 * Where everything in the course comes from: each source with the credit its licence asks for, the licence,
 * and its address, which opens in the browser. Then what was done to the sources, the terms of the course's
 * own writing, and the software the app is built with.
 */
@Composable
fun SourcesScreen(vm: AppViewModel, content: Content) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp).testTag("sources")) {
        TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Text(stringResource(R.string.back))
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.credits), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.heading().testTag("sources-title"))
            Part(stringResource(R.string.sources_makers))
            Paragraph(stringResource(R.string.sources_makers_text), Modifier.testTag("makers"))

            Paragraph(stringResource(R.string.sources_intro))

            Part(stringResource(R.string.sources_works))
            for ((i, credit) in content.credits.withIndex()) {
                Column(Modifier.padding(vertical = 8.dp).testTag("credit-$i")) {
                    Text(credit.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
                    Text(credit.credit, style = MaterialTheme.typography.bodyMedium)
                    Text(stringResource(R.string.licence, credit.licence), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Address(credit.url, "link-$i")
                }
            }

            Part(stringResource(R.string.sources_changes))
            Paragraph(stringResource(R.string.sources_changes_text))

            // what the extras of this build have to credit: without them, nothing
            Extras.Sources(part = { Part(it) }, paragraph = { Paragraph(it) }, address = { Address(it, "link-extra") })

            Part(stringResource(R.string.sources_course))
            Paragraph(stringResource(R.string.sources_course_text))

            Part(stringResource(R.string.sources_software))
            Paragraph(stringResource(R.string.sources_software_text))

            val context = LocalContext.current
            val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull()
            Paragraph(stringResource(R.string.version_line, version ?: "?", content.units.size, content.sentences.size))
        }
    }
}

/** What the app does with information about the learner: nothing leaves the phone. */
@Composable
fun PrivacyScreen(vm: AppViewModel) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 24.dp).testTag("privacy")) {
        TextButton(onClick = { vm.back() }, modifier = Modifier.padding(start = 8.dp, top = 4.dp)) {
            Text(stringResource(R.string.back))
        }
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(stringResource(R.string.privacy), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                modifier = Modifier.heading().testTag("privacy-title"))
            Paragraph(stringResource(R.string.privacy_summary))
            Part(stringResource(R.string.privacy_stored))
            Paragraph(stringResource(R.string.privacy_stored_text))
            // what the extras of this build show of it outside the app: without them, nothing
            Extras.Privacy(part = { Part(it) }, paragraph = { Paragraph(it) })
            Part(stringResource(R.string.privacy_backup))
            Paragraph(stringResource(R.string.privacy_backup_text))
            Part(stringResource(R.string.privacy_delete))
            Paragraph(stringResource(R.string.privacy_delete_text))
        }
    }
}

@Composable
private fun Part(title: String) {
    HorizontalDivider(Modifier.padding(top = 18.dp))
    Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(top = 14.dp, bottom = 4.dp).heading())
}

/** An address of the web, which opens in the phone's browser when tapped. */
@Composable
private fun Address(url: String, tag: String) {
    val links = LocalUriHandler.current
    Text(
        url,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.primary,
        textDecoration = TextDecoration.Underline,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button) { runCatching { links.openUri(url) } }
            .heightIn(min = 48.dp)
            .wrapContentHeight(Alignment.CenterVertically)
            .testTag(tag),
    )
}

@Composable
private fun Paragraph(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = modifier.padding(top = 6.dp))
}
