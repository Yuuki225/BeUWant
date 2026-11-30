package com.beuwant.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.beuwant.app.ui.BeUWantApp
import com.beuwant.app.ui.theme.BeUWantTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { BeUWantTheme { BeUWantApp() } }
    }
}
