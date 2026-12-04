package org.latinteacher.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import java.time.LocalDate
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import org.latinteacher.app.R

@Composable
fun LatinApp(vm: AppViewModel) {
    LatinTheme {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .safeDrawingPadding()
        ) {
            val content = vm.content
            val error = vm.loadError
            when {
                error != null -> Text(
                    stringResource(R.string.load_error, error),
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
                content == null -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                else -> {
                    BackHandler(enabled = vm.screen != Screen.Path && vm.screen != Screen.Lesson) { vm.back() }
                    val screen = vm.screen
                    Column(Modifier.fillMaxSize()) {
                        Box(Modifier.weight(1f)) {
                            when (screen) {
                                Screen.Path -> PathScreen(vm, content)
                                Screen.Practice -> PracticeScreen(vm, content)
                                Screen.Library -> LibraryScreen(vm, content)
                                Screen.Reference -> ReferenceScreen(vm, content)
                                is Screen.UnitDetail -> UnitScreen(vm, content, content.units[screen.unit])
                                is Screen.Cards -> CardsScreen(content, content.units[screen.unit],
                                    onDone = { vm.cardsFinished(screen.unit) }, onClose = { vm.back() })
                                Screen.Lesson -> vm.session?.let { LessonScreen(vm, content, it) }
                                is Screen.LessonDone -> LessonDoneScreen(vm, content, screen)
                                Screen.Profile -> ProfileScreen(vm, content)
                                is Screen.Reader -> content.passages.firstOrNull { it.id == screen.passage }?.let {
                                    ReaderScreen(vm, content, it)
                                }
                                is Screen.RefCard -> RefCardScreen(vm, content, screen)
                                Screen.Placement -> PlacementScreen(vm, content)
                                is Screen.PlacementDone -> PlacementDoneScreen(vm, content, screen)
                            }
                        }
                        if (screen.isTab) TabBar(screen, vm.progress.due(vm.clock()).size, vm::tab)
                    }
                }
            }
        }
    }
}

/** The four tabs at the foot of the screen. [due] is shown beside "Practise" when something waits for review. */
@Composable
private fun TabBar(current: Screen, due: Int, onTab: (Screen) -> Unit) {
    val tabs = listOf(
        Screen.Path to stringResource(R.string.tab_learn),
        Screen.Practice to
            if (due > 0) stringResource(R.string.tab_practise_due, due) else stringResource(R.string.tab_practise),
        Screen.Library to stringResource(R.string.tab_read),
        Screen.Reference to stringResource(R.string.tab_reference),
    )
    Column {
        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
        Row(Modifier.fillMaxWidth()) {
            for ((screen, label) in tabs) {
                val selected = screen == current
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onTab(screen) }
                        .padding(top = 6.dp, bottom = 10.dp)
                        .testTag("tab-" + screen.toString().lowercase()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.background)
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
            }
        }
    }
}
