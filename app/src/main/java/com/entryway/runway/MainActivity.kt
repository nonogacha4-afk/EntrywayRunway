package com.entryway.runway

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.entryway.runway.ui.MainApp
import com.entryway.runway.ui.theme.EntrywayRunwayTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            EntrywayRunwayTheme {
                MainApp()
            }
        }
    }
}
