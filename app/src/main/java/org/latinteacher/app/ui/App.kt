package org.latinteacher.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
                    BackHandler(enabled = vm.stack.size > 1 && vm.screen != Screen.Lesson) { vm.back() }
                    when (val screen = vm.screen) {
                        Screen.Path -> PathScreen(vm, content)
                        is Screen.UnitDetail -> UnitScreen(vm, content, content.units[screen.unit])
                        is Screen.Cards -> CardsScreen(content, content.units[screen.unit],
                            onDone = { vm.cardsFinished(screen.unit) }, onClose = { vm.back() })
                        Screen.Lesson -> vm.session?.let { LessonScreen(vm, content, it) }
                        is Screen.LessonDone -> LessonDoneScreen(vm, content, screen)
                        Screen.Profile -> ProfileScreen(vm, content)
                    }
                }
            }
        }
    }
}
