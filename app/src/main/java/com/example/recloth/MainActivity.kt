package com.example.recloth

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.recloth.ui.navigation.ReClothNavHost
import com.example.recloth.ui.theme.ReClothTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            ReClothTheme {
                ReClothNavHost(auth = appContainer.auth)
            }
        }
    }
}
