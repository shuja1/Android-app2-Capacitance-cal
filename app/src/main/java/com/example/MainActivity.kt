package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.screens.VoltLabApp
import com.example.ui.theme.VoltLabTheme
import com.example.ui.viewmodel.VoltLabViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val vm: VoltLabViewModel = viewModel()
            val state by vm.uiState.collectAsStateWithLifecycle()
            val systemDark = isSystemInDarkTheme()
            val effectiveDark = if (state.hasUserToggledTheme) state.isDarkTheme else systemDark

            VoltLabTheme(darkTheme = effectiveDark) {
                VoltLabApp(
                    isDarkTheme = effectiveDark,
                    viewModel = vm,
                )
            }
        }
    }
}
