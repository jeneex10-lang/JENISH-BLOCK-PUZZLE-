package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.game.BlockPreferencesRepository
import com.example.game.BlockPuzzleViewModel
import com.example.ui.screens.BlockPuzzleScreen
import com.example.ui.theme.BlockPuzzleTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        val repository = BlockPreferencesRepository(applicationContext)

        setContent {
            BlockPuzzleTheme {
                val vm: BlockPuzzleViewModel = viewModel(
                    factory = BlockPuzzleViewModel.Factory(repository)
                )
                BlockPuzzleScreen(viewModel = vm)
            }
        }
    }
}
