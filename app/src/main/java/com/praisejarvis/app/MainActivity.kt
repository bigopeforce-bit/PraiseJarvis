package com.praisejarvis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.praisejarvis.app.ui.navigation.PraiseJarvisRoot
import com.praisejarvis.app.ui.theme.PraiseJarvisTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PraiseJarvisTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    PraiseJarvisRoot()
                }
            }
        }
    }
}
