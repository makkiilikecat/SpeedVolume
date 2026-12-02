package dev.makkii.speedvolume

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dev.makkii.speedvolume.ui.SpeedVolumeApp
import dev.makkii.speedvolume.ui.theme.SpeedVolumeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SpeedVolumeTheme {
                SpeedVolumeApp()
            }
        }
    }
}
