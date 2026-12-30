package com.youji.fuellog

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.youji.fuellog.ui.AppViewModel
import com.youji.fuellog.ui.YoujiApp
import com.youji.fuellog.ui.theme.YoujiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: AppViewModel = viewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            YoujiTheme(state.themePref) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = YoujiTheme.colors.bg
                ) {
                    YoujiApp(viewModel = viewModel, state = state)
                }
            }
        }
    }
}
