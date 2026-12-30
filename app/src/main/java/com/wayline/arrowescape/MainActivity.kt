package com.wayline.arrowescape

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.wayline.arrowescape.ui.navigation.WaylineNavHost
import com.wayline.arrowescape.ui.theme.WaylineTheme
import com.wayline.arrowescape.viewmodel.WaylineViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: WaylineViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val save by viewModel.save.collectAsState()
            WaylineTheme(
                themeId = save.settings.selectedTheme,
                colorblindContrast = save.settings.colorblindContrast
            ) {
                WaylineNavHost(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppResumed()
    }

    override fun onPause() {
        viewModel.onAppPaused()
        super.onPause()
    }
}
