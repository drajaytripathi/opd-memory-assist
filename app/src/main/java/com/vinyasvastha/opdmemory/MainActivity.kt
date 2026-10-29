package com.vinyasvastha.opdmemory

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.vinyasvastha.opdmemory.ui.screens.MainScreen
import com.vinyasvastha.opdmemory.ui.theme.OPDMemoryTheme
import com.vinyasvastha.opdmemory.ui.viewmodel.OPDViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: OPDViewModel by viewModels {
        val app = application as OPDMemoryApp
        OPDViewModel.Factory(
            app.repository,
            app.imageStorageManager,
            app.backupManager
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            OPDMemoryTheme(darkTheme = true) {
                MainScreen(viewModel = viewModel)
            }
        }
    }
}
