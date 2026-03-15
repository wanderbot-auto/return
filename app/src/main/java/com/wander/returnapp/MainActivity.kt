package com.wander.returnapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.wander.returnapp.ui.ReturnApp
import com.wander.returnapp.ui.ReturnViewModel
import com.wander.returnapp.ui.theme.ReturnTheme

class MainActivity : ComponentActivity() {
    private val viewModel by viewModels<ReturnViewModel> {
        ReturnViewModel.Factory(
            repository = (application as ReturnApplication).container.repository,
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ReturnTheme {
                ReturnApp(viewModel = viewModel)
            }
        }
    }
}
