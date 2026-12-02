package com.example.talentbridge

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.talentbridge.ui.LandlordViewModel
import com.example.talentbridge.ui.MainAppScaffold
import com.example.talentbridge.ui.theme.TALENTBRIDGETheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TALENTBRIDGETheme {
                val viewModel: LandlordViewModel = viewModel()
                MainAppScaffold(viewModel = viewModel)
            }
        }
    }
}
