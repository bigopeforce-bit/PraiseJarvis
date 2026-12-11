package com.praisejarvis.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { PraiseJarvisScreen() }
    }
}

private val Night = Color(0xFF050B14)
private val Cyan = Color(0xFF55DDF5)

@Composable
fun PraiseJarvisScreen() {
    MaterialTheme(colorScheme = darkColorScheme(
        background = Night, surface = Color(0xFF101C2A), primary = Cyan,
        onBackground = Color(0xFFEAF7FF), onSurface = Color(0xFFEAF7FF)
    )) {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color(0xFF10243A), Night)))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(26.dp))
            Text("PRAISEJARVIS", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 3.sp)
            Text("YOUR PERSONAL AI. YOUR ANDROID. YOUR JARVIS.", color = Color.LightGray, fontSize = 9.sp, letterSpacing = 1.sp)
            Spacer(Modifier.height(42.dp))
            Box(
                modifier = Modifier.size(220.dp)
                    .background(Color(0xFF102B40), RoundedCornerShape(110.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text("◉", color = Cyan, fontSize = 104.sp)
            }
            Spacer(Modifier.height(28.dp))
            Text("SYSTEM STANDBY", color = Cyan, fontSize = 12.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(10.dp))
            Text("Good day. PraiseJarvis interface initialized.", color = Color.White, fontSize = 16.sp)
            Spacer(Modifier.weight(1f))
            Surface(color = Color(0xFF12283A), shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(18.dp)) {
                    Text("COMMAND CONSOLE", color = Cyan, fontSize = 11.sp, letterSpacing = 2.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Voice intelligence and AI connection will be added in the next development milestone.", color = Color(0xFFB9C9D8), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(16.dp))
            Text("ANDROID 10+  •  BUILD 0.1.0", color = Color(0xFF7893A8), fontSize = 10.sp)
        }
    }
}
