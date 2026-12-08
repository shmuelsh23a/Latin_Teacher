package org.latinteacher.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.lifecycle.DEFAULT_ARGS_KEY
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.viewmodel.MutableCreationExtras
import org.latinteacher.app.extras.Extras
import org.latinteacher.app.ui.AppViewModel
import org.latinteacher.app.ui.LatinApp

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

    /**
     * The view model is handed what Android kept for it, and nothing else. Left as it is made, it would be
     * handed the extras of the intent that opened this screen whenever Android had kept nothing, and any app
     * can send such an intent: a lesson could be put into the learner's hand from outside.
     */
    override val defaultViewModelCreationExtras: CreationExtras
        get() = MutableCreationExtras(super.defaultViewModelCreationExtras).apply { set(DEFAULT_ARGS_KEY, Bundle()) }

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // Opened once from an installer's "Open" button and then from the home screen, Android starts a second
        // copy of this screen on top of the first, and the lesson in hand seems lost. The second copy steps
        // aside and the first is shown again.
        if (!isTaskRoot && intent.action == Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER)) {
            finish()
            return
        }
        Extras.onScreen(this)
        setContent { LatinApp(vm) }
    }
}
