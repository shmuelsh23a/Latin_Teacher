package org.latinteacher.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import org.latinteacher.app.ui.AppViewModel
import org.latinteacher.app.ui.LatinApp

class MainActivity : ComponentActivity() {
    private val vm: AppViewModel by viewModels()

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
        setContent { LatinApp(vm) }
    }
}
