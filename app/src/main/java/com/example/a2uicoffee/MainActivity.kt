package com.example.a2uicoffee

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.a2uicoffee.ui.CoffeeOrderScreen
import com.example.a2uicoffee.ui.CoffeeOrderViewModel
import com.example.a2uicoffee.ui.theme.CoffeeA2uiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            CoffeeA2uiTheme {
                val vm: CoffeeOrderViewModel = viewModel()
                CoffeeOrderScreen(viewModel = vm)
            }
        }
    }
}
