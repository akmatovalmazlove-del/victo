package com.stepflow.pedometer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.stepflow.pedometer.ui.navigation.StepFlowAppRoot
import com.stepflow.pedometer.ui.theme.StepFlowTheme
import com.stepflow.pedometer.ui.viewmodel.PedometerViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: PedometerViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()
            StepFlowTheme(
                themeMode = uiState.preferences.themeMode,
                accentPreset = uiState.preferences.accentPreset
            ) {
                StepFlowAppRoot(viewModel = viewModel)
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.onAppForegrounded()
    }
}
