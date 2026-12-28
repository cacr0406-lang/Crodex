package com.crodex.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.crodex.app.ui.screens.LoginScreen
import com.crodex.app.ui.screens.WorkspaceScreen
import com.crodex.app.ui.theme.CrodexColors
import com.crodex.app.ui.theme.CrodexTheme
import com.crodex.app.viewmodel.CrodexViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CrodexTheme {
                Surface(
                    modifier = Modifier
                        .fillMaxSize()
                        .safeDrawingPadding(),
                    color = CrodexColors.Background
                ) {
                    val viewModel: CrodexViewModel = viewModel()
                    val authState by viewModel.authState.collectAsState()

                    if (!authState.isAuthenticated) {
                        LoginScreen(authManager = viewModel.authManager)
                    } else {
                        WorkspaceScreen(viewModel = viewModel)
                    }
                }
            }
        }
    }
}
