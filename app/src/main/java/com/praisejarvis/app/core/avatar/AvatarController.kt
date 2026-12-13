package com.praisejarvis.app.core.avatar

enum class AvatarState { IDLE, LISTENING, THINKING, SPEAKING, ERROR }

/** Avatar runtime contract. Real-time 3D renderer/floating overlay will implement this. */
interface AvatarController {
    fun setState(state: AvatarState)
}
