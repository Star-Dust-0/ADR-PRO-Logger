package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.example.ui.screens.MainHomeScreen
import com.example.ui.screens.UpdateProgressOverlay
import com.example.ui.theme.MyApplicationTheme
import com.example.utils.UpdateChecker
import com.example.viewmodel.CsvAggregatorViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: CsvAggregatorViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        UpdateChecker.init(this)
        // At most one check a day, on open, and only when the switch in Settings is on.
        UpdateChecker.autoCheck(this)
        setContent {
            MyApplicationTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                    MainHomeScreen(viewModel)
                    UpdateProgressOverlay()
                }
            }
        }
    }
}
