package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ui.DigiPosMainApp
import com.example.ui.DigiPosViewModel
import com.example.ui.DigiPosViewModelFactory
import com.example.ui.theme.MyApplicationTheme

class MainActivity : ComponentActivity() {

    // Instantiate DigiPosViewModel with factory pointing to our Application repository
    private val viewModel: DigiPosViewModel by viewModels {
        val app = application as DigiPosApplication
        DigiPosViewModelFactory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Edge-To-Edge enabled by default to satisfy accessibility insets
        enableEdgeToEdge()
        
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize()
                ) {
                    DigiPosMainApp(viewModel = viewModel)
                }
            }
        }
    }
}
