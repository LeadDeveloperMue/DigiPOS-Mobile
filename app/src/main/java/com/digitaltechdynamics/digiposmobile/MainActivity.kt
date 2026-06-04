package com.digitaltechdynamics.digiposmobile

import android.os.Bundle
import androidx.fragment.app.FragmentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.digitaltechdynamics.digiposmobile.ui.DigiPosMainApp
import com.digitaltechdynamics.digiposmobile.ui.DigiPosViewModel
import com.digitaltechdynamics.digiposmobile.ui.DigiPosViewModelFactory
import com.digitaltechdynamics.digiposmobile.ui.theme.MyApplicationTheme

class MainActivity : FragmentActivity() {

    private val viewModel: DigiPosViewModel by viewModels {
        val app = application as DigiPosApplication
        DigiPosViewModelFactory(app.repository)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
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
