package com.praisejarvis.app

import android.app.ActivityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.sceneview.node.ModelNode
import io.github.sceneview.SceneView
import io.github.sceneview.rememberModelInstance

@Composable
fun PraiseJarvisAvatarScene(status: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val supportsEs3 = remember {
        val manager = context.getSystemService(android.content.Context.ACTIVITY_SERVICE) as? ActivityManager
        (manager?.deviceConfigurationInfo?.reqGlEsVersion ?: 0) >= 0x30000
    }
    if (!supportsEs3) {
        AndroidView(
            factory = { JarvisAvatarView(it) },
            update = { it.setActivityState(status) },
            modifier = modifier
        )
        return
    }
    val animation = when {
        status.contains("LISTEN", ignoreCase = true) || status.contains("RECORD", ignoreCase = true) -> "JARVIS_Listening_Animation"
        status.contains("THINK", ignoreCase = true) || status.contains("PROCESS", ignoreCase = true) ||
            status.contains("CONNECT", ignoreCase = true) -> "JARVIS_Thinking_Animation"
        status.contains("SPEAK", ignoreCase = true) -> "JARVIS_Speaking_Animation"
        else -> "JARVIS_Idle_Animation"
    }
    SceneView(modifier = modifier) {
        rememberModelInstance(modelLoader, "models/praisejarvis_armor.glb")?.let { instance ->
            ModelNode(
                modelInstance = instance,
                scaleToUnits = 2.15f,
                autoAnimate = false,
                animationName = animation,
                animationLoop = true,
                animationSpeed = 1.0f
            )
        }
    }
}
