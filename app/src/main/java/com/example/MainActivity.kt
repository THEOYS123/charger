package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.navigation.AxChargeAppShell
import com.example.ui.AxChargeViewModel
import com.example.ui.theme.AxChargeTheme

class MainActivity : ComponentActivity() {

    private val viewModel: AxChargeViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val engine = (application as AxChargeApplication).monitorEngine
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onStart(owner: LifecycleOwner) {
                engine.setForegroundActive(true)
            }

            override fun onStop(owner: LifecycleOwner) {
                engine.setForegroundActive(false)
            }
        })

        setContent {
            val prefs by viewModel.preferences.collectAsStateWithLifecycle()
            AxChargeTheme(
                themeMode = prefs.themeMode,
                animationsEnabled = prefs.animationsEnabled
            ) {
                AxChargeAppShell(viewModel = viewModel)
            }
        }
    }
}
