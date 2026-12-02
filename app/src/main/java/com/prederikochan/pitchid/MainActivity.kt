package com.prederikochan.pitchid

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import com.prederikochan.pitchid.ui.TunerScreen
import com.prederikochan.pitchid.ui.theme.PitchIDTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PitchIDTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    TunerScreen(
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}