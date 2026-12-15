package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.configureAppCheck
import com.example.auth.authStateFlow
import com.example.auth.signOutFromGoogle
import com.example.ui.AuthScreen
import com.example.ui.FaceMorphStudioScreen
import com.example.ui.FaceMorphViewModel
import com.example.ui.theme.FaceMorphTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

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
                FaceMorphAppRoot()
            }
        }
    }
}

@Composable
private fun FaceMorphAppRoot() {
    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { /* AuthStateListener updates currentUser automatically */ })
    } else {
        val context = LocalContext.current
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }

        key(user.uid) {
            val viewModel: FaceMorphViewModel = viewModel(
                key = user.uid,
                factory = FaceMorphViewModel.provideFactory(context, user.uid)
            )
            FaceMorphStudioScreen(
                viewModel = viewModel,
                userDisplayName = user.displayName,
                userEmail = user.email,
                userPhotoUrl = user.photoUrl?.toString(),
                onSignOut = {
                    signOutFromGoogle(
                        credentialManager = credentialManager,
                        scope = scope
                    )
                }
            )
        }
    }
}
