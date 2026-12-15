package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.ui.FaceMorphStudioScreen
import com.example.ui.FaceMorphViewModel
import com.example.ui.theme.FaceMorphTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Step 1: Configure Firebase App Check with launch intent before any UI, ViewModel,
        // or Firebase operations.
        configureAppCheck(this, intent)

        // Step 2: Enable full edge-to-edge darkroom layout
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            FaceMorphTheme {
                val viewModel: FaceMorphViewModel = viewModel(
                    factory = FaceMorphViewModel.provideFactory(this)
                )
                FaceMorphStudioScreen(viewModel = viewModel)
            }
        }
    }
}
