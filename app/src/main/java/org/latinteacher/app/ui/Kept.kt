package org.latinteacher.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.autoSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.staticCompositionLocalOf

/** The number of this run of the app ([AppViewModel.life]): another one each time Android starts the app afresh. */
val LocalAppLife = staticCompositionLocalOf<Long> { error("LatinApp provides the run of the app") }

/**
 * Something a screen holds that must outlast the screen being built again (the phone turned, the theme
 * changed) but not the app being started afresh. After Android has ended the app in the background it opens
 * on the path, or in the lesson that was in hand ([KeptLesson]), and with no other screen on top; a card
 * number or an open question saved by the old screen would otherwise turn up in the next screen that stands
 * in the same place. So what is saved is marked with the run of the app that saved it, and no other run
 * takes it back. A lesson taken up again therefore comes back without the box "Leave now?" if that was open.
 */
@Composable
fun <T : Any> rememberOnScreen(name: String, vararg inputs: Any?, saver: Saver<T, out Any> = autoSaver(), init: () -> T): T =
    rememberSaveable(*inputs, saver = saver, key = "$name-${inputs.joinToString("-")}-${LocalAppLife.current}", init = init)
