package ai.opendesign.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import ai.opendesign.android.ui.OpenDesignApp
import ai.opendesign.android.ui.rememberAppState
import ai.opendesign.android.ui.theme.OpenDesignTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // Upstream ships light-only (layout.tsx pins data-theme='light').
            OpenDesignTheme(darkTheme = false) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    OpenDesignApp(rememberAppState())
                }
            }
        }
    }
}
