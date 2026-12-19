package com.superpowercalculator.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.superpowercalculator.app.ui.FoundationScreen
import com.superpowercalculator.app.ui.theme.SuperpowerCalculatorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SuperpowerCalculatorTheme {
                FoundationScreen()
            }
        }
    }
}
