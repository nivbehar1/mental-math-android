package com.mentalmath.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.mentalmath.app.ui.MentalMathRoot
import com.mentalmath.app.ui.MentalMathViewModel

class MainActivity : ComponentActivity() {
    private val viewModel: MentalMathViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MentalMathRoot(viewModel)
        }
    }
}
