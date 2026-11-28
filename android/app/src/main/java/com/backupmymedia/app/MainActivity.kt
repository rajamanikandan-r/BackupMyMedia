package com.backupmymedia.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.backupmymedia.app.ui.navigation.AppNavigation
import com.backupmymedia.app.ui.theme.BackupMyMediaTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BackupMyMediaTheme {
                AppNavigation()
            }
        }
    }
}
