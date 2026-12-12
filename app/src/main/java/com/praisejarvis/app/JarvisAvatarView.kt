package com.praisejarvis.app

import android.content.Context
import android.opengl.GLSurfaceView
import android.opengl.GLES20
import android.opengl.Matrix
import android.view.MotionEvent
import kotlin.math.cos
import kotlin.math.sin

class JarvisAvatarView(context: Context) : GLSurfaceView(context) {
    private val avatarRenderer = AvatarRenderer()
    init {
        setEGLContextClientVersion(2)
        setRenderer(avatarRenderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }
    fun setActivityState(state: String) { avatarRenderer.setActivityState(state) }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.action == MotionEvent.ACTION_MOVE) avatarRenderer.rotate(event.x - (width / 2f))
        return true
    }
}

private class AvatarRenderer : GLSurfaceView.Renderer {
    private val vertexShader = """
        attribute vec4 aPosition;
        uniform mat4 uMvp;
        void main(){ gl_Position = uMvp * aPosition; gl_PointSize = 4.0; }
    """
    private val fragmentShader = """
        precision mediump float;
        uniform vec4 uColor;
        void main(){ gl_FragColor = uColor; }
    """
    private var program = 0
    private var angle = 0f
    private val projection = FloatArray(16)
    private val view = FloatArray(16)
    private val baseView = FloatArray(16)
    private val rotationMatrix = FloatArray(16)
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private var lastFrame = 0L
    @Volatile private var activityState = 0 // 0 idle, 1 listening, 2 thinking, 3 speaking
    private var animationPhase = 0f
    private lateinit var sphereVertices: java.nio.FloatBuffer
    private lateinit var sphereIndices: java.nio.ShortBuffer
    private var sphereIndexCount = 0
    fun setActivityState(state: String) {
        activityState = when {
            state.contains("LISTEN", ignoreCase = true) || state.contains("RECORD", ignoreCase = true) -> 1
            state.contains("THINK", ignoreCase = true) || state.contains("PROCESS", ignoreCase = true) || state.contains("CONNECT", ignoreCase = true) -> 2
            state.contains("SPEAK", ignoreCase = true) -> 3
            else -> 0
        }
    }
    fun rotate(delta: Float) { angle += delta * 0.15f }

    override fun onSurfaceCreated(gl: javax.microedition.khronos.opengles.GL10?, config: javax.microedition.khronos.egl.EGLConfig?) {
        GLES20.glClearColor(0.015f, 0.035f, 0.065f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        program = GLES20.glCreateProgram().also {
            val vs = shader(GLES20.GL_VERTEX_SHADER, vertexShader)
            val fs = shader(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
            GLES20.glAttachShader(it, vs); GLES20.glAttachShader(it, fs); GLES20.glLinkProgram(it)
        }
        buildSphereMesh()
    }
    private fun shader(type: Int, source: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, source); GLES20.glCompileShader(s); return s
    }
    override fun onSurfaceChanged(gl: javax.microedition.khronos.opengles.GL10?, width: Int, height: Int) {
        GLES20.glViewport(0,0,width,height)
        Matrix.perspectiveM(projection,0,38f,width.toFloat()/height.coerceAtLeast(1),0.1f,30f)
        Matrix.setLookAtM(baseView,0,0f,0f,6.2f,0f,0f,0f,0f,1f,0f)
    }
    override fun onDrawFrame(gl: javax.microedition.khronos.opengles.GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        val now = System.currentTimeMillis()
        val delta = if (lastFrame == 0L) 0.032f else ((now - lastFrame).coerceAtMost(80L) / 1000f)
        lastFrame = now
        animationPhase += delta * when (activityState) { 1 -> 4.2f; 2 -> 2.8f; 3 -> 6.0f; else -> 1.15f }
        angle += delta * when (activityState) { 1 -> 3.5f; 2 -> 9.0f; 3 -> 5.5f; else -> 1.8f }
        val pulse = (0.5f + 0.5f * sin(animationPhase * 2.2f)).toFloat()
        val bob = when (activityState) { 1 -> 0.035f * sin(animationPhase); 2 -> 0.075f * sin(animationPhase); 3 -> 0.045f * sin(animationPhase * 1.7f); else -> 0.018f * sin(animationPhase) }
        Matrix.setIdentityM(rotationMatrix, 0)
        Matrix.translateM(rotationMatrix, 0, 0f, bob, 0f)
        Matrix.rotateM(rotationMatrix, 0, angle, 0f, 1f, 0f)
        Matrix.multiplyMM(view, 0, baseView, 0, rotationMatrix, 0)
        val eyeBlue = when (activityState) { 1 -> 0.72f + pulse * 0.28f; 2 -> 0.45f + pulse * 0.5f; 3 -> 0.82f + pulse * 0.18f; else -> 0.72f + pulse * 0.16f }
        // Procedural joint motion: shoulders, elbows, wrists and jaw respond to the live assistant state.
        val gestureSpeed = if (activityState == 2) 1.8f else 1.0f
        val armSwing = sin(animationPhase * gestureSpeed) * when (activityState) { 1 -> 0.14f; 2 -> 0.30f; 3 -> 0.22f; else -> 0.035f }
        val elbowLift = if (activityState == 2) 0.12f + 0.08f * pulse else if (activityState == 1) 0.05f else 0.025f * pulse
        val jawMotion = if (activityState == 3) 0.10f * (0.5f + 0.5f * sin(animationPhase * 8.5f)) else 0f
        drawSphere(0f,0.9f,0f,0.78f,0.92f,0.98f,0.22f,0.30f,0.37f)
        drawSphere(0f,0.9f,0.48f,0.72f,0.90f,0.96f,0.65f,0.72f,0.78f)
        drawSphere(-0.32f,0.9f,1.08f,0.24f,0.06f,0.88f,0.30f + eyeBlue * 0.65f,0.72f + eyeBlue * 0.25f,0.95f)
        drawSphere(0.32f,0.9f,1.08f,0.24f,0.06f,0.88f,0.30f + eyeBlue * 0.65f,0.72f + eyeBlue * 0.25f,0.95f)
        // Helmet brow, cheek plates, jaw and reactor details.
        drawSphere(0f,1.38f,0.68f,0.56f,0.12f,0.18f,0.78f,0.18f,0.12f)
        drawSphere(-0.48f,0.58f,0.56f,0.18f,0.34f,0.20f,0.72f,0.16f,0.11f)
        drawSphere(0.48f,0.58f,0.56f,0.18f,0.34f,0.20f,0.72f,0.16f,0.11f)
        drawSphere(0f,0.48f - jawMotion,0.64f,0.38f,0.13f + jawMotion * 0.35f,0.16f,0.82f,0.66f,0.42f)
        drawSphere(0f,0.1f,0f,0.95f,0.55f,0.52f,0.55f,0.12f,0.10f)
        drawSphere(0f,0.1f,0.54f,0.23f,0.23f,0.08f,0.30f,0.85f,0.98f)
        drawSphere(-0.9f,0.1f + armSwing,0f,0.32f,0.78f,0.34f,0.39f,0.62f,0.72f)
        drawSphere(0.9f,0.1f - armSwing,0f,0.32f,0.78f,0.34f,0.39f,0.62f,0.72f)
        drawSphere(-1.12f,-0.48f + armSwing * 0.55f + elbowLift,0.02f,0.24f,0.34f,0.27f,0.72f,0.18f,0.12f)
        drawSphere(1.12f,-0.48f - armSwing * 0.55f + elbowLift,0.02f,0.24f,0.34f,0.27f,0.72f,0.18f,0.12f)
        drawSphere(-1.18f,-0.83f + armSwing * 0.7f + elbowLift,0.08f,0.22f,0.27f,0.25f,0.66f,0.72f,0.78f)
        drawSphere(1.18f,-0.83f - armSwing * 0.7f + elbowLift,0.08f,0.22f,0.27f,0.25f,0.66f,0.72f,0.78f)
        drawSphere(-0.48f,-1.15f + armSwing * 0.08f,0f,0.38f,0.82f,0.38f,0.43f,0.58f,0.68f)
        drawSphere(0.48f,-1.15f - armSwing * 0.08f,0f,0.38f,0.82f,0.38f,0.43f,0.58f,0.68f)
    }
    private fun buildSphereMesh() {
        val vertices = ArrayList<Float>()
        val indices = ArrayList<Short>()
        val latitudes = 18
        val longitudes = 24
        for (i in 0..latitudes) {
            val lat = Math.PI * (-0.5 + i.toDouble() / latitudes)
            for (j in 0..longitudes) {
                val lon = 2.0 * Math.PI * j.toDouble() / longitudes
                vertices.add((cos(lat) * cos(lon)).toFloat())
                vertices.add(sin(lat).toFloat())
                vertices.add((cos(lat) * sin(lon)).toFloat())
            }
        }
        for (i in 0 until latitudes) {
            for (j in 0 until longitudes) {
                val a = (i * (longitudes + 1) + j).toShort()
                val b = (a.toInt() + longitudes + 1).toShort()
                val c = (a.toInt() + 1).toShort()
                val d = (b.toInt() + 1).toShort()
                indices.add(a); indices.add(b); indices.add(c)
                indices.add(c); indices.add(b); indices.add(d)
            }
        }
        sphereVertices = java.nio.ByteBuffer.allocateDirect(vertices.size * 4)
            .order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer().apply {
                vertices.forEach { put(it) }; position(0)
            }
        sphereIndices = java.nio.ByteBuffer.allocateDirect(indices.size * 2)
            .order(java.nio.ByteOrder.nativeOrder()).asShortBuffer().apply {
                indices.forEach { put(it) }; position(0)
            }
        sphereIndexCount = indices.size
    }

    private fun drawSphere(x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float) {
        Matrix.setIdentityM(model, 0)
        Matrix.translateM(model, 0, x, y, z)
        Matrix.scaleM(model, 0, sx, sy, sz)
        Matrix.multiplyMM(mvp, 0, view, 0, model, 0)
        Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0)
        val pos = GLES20.glGetAttribLocation(program, "aPosition")
        GLES20.glEnableVertexAttribArray(pos)
        sphereVertices.position(0)
        sphereIndices.position(0)
        GLES20.glVertexAttribPointer(pos, 3, GLES20.GL_FLOAT, false, 0, sphereVertices)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program, "uMvp"), 1, false, mvp, 0)
        GLES20.glUniform4f(GLES20.glGetUniformLocation(program, "uColor"), r, g, b, 1f)
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, sphereIndexCount, GLES20.GL_UNSIGNED_SHORT, sphereIndices)
        GLES20.glDisableVertexAttribArray(pos)
    }
}
