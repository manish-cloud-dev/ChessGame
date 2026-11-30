package com.luxury.marblechess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.luxury.marblechess.ui.ChessScreen
import com.luxury.marblechess.ui.MarbleChessTheme
import com.luxury.marblechess.viewmodel.ChessViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MarbleChessTheme {
                val vm: ChessViewModel = viewModel()
                ChessScreen(
                    viewModel = vm,
                    onQuitApp = { finishAndRemoveTask() }
                )
            }
        }
    }
}
