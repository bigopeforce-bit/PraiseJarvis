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
    private val model = FloatArray(16)
    private val mvp = FloatArray(16)
    private var lastFrame = 0L
    fun rotate(delta: Float) { angle += delta * 0.15f }

    override fun onSurfaceCreated(gl: javax.microedition.khronos.opengles.GL10?, config: javax.microedition.khronos.egl.EGLConfig?) {
        GLES20.glClearColor(0.015f, 0.035f, 0.065f, 1f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        program = GLES20.glCreateProgram().also {
            val vs = shader(GLES20.GL_VERTEX_SHADER, vertexShader)
            val fs = shader(GLES20.GL_FRAGMENT_SHADER, fragmentShader)
            GLES20.glAttachShader(it, vs); GLES20.glAttachShader(it, fs); GLES20.glLinkProgram(it)
        }
    }
    private fun shader(type: Int, source: String): Int {
        val s = GLES20.glCreateShader(type)
        GLES20.glShaderSource(s, source); GLES20.glCompileShader(s); return s
    }
    override fun onSurfaceChanged(gl: javax.microedition.khronos.opengles.GL10?, width: Int, height: Int) {
        GLES20.glViewport(0,0,width,height)
        Matrix.perspectiveM(projection,0,38f,width.toFloat()/height.coerceAtLeast(1),0.1f,30f)
        Matrix.setLookAtM(view,0,0f,0f,6.2f,0f,0f,0f,0f,1f,0f)
    }
    override fun onDrawFrame(gl: javax.microedition.khronos.opengles.GL10?) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        GLES20.glUseProgram(program)
        if (System.currentTimeMillis()-lastFrame>32) { angle += 0.22f; lastFrame=System.currentTimeMillis() }
        drawSphere(0f,0.9f,0f,0.78f,0.92f,0.98f,0.22f,0.30f,0.37f)
        drawSphere(0f,0.9f,0.48f,0.72f,0.90f,0.96f,0.65f,0.72f,0.78f)
        drawSphere(-0.32f,0.9f,1.08f,0.24f,0.06f,0.88f,0.98f,0.95f,0.45f)
        drawSphere(0.32f,0.9f,1.08f,0.24f,0.06f,0.88f,0.98f,0.95f,0.45f)
        drawSphere(0f,0.1f,0f,0.95f,0.55f,0.52f,0.55f,0.12f,0.10f)
        drawSphere(-0.9f,0.1f,0f,0.32f,0.78f,0.34f,0.39f,0.62f,0.72f)
        drawSphere(0.9f,0.1f,0f,0.32f,0.78f,0.34f,0.39f,0.62f,0.72f)
        drawSphere(-0.48f,-1.15f,0f,0.38f,0.82f,0.38f,0.43f,0.58f,0.68f)
        drawSphere(0.48f,-1.15f,0f,0.38f,0.82f,0.38f,0.43f,0.58f,0.68f)
    }
    private fun drawSphere(x:Float,y:Float,z:Float,sx:Float,sy:Float,sz:Float,r:Float,g:Float,b:Float) {
        val vertices = ArrayList<Float>()
        val latitudes=14; val longitudes=18
        for(i in 0..latitudes) {
            val lat=Math.PI*(-0.5+i.toDouble()/latitudes)
            for(j in 0..longitudes) {
                val lon=2*Math.PI*j.toDouble()/longitudes
                vertices.add((x+sx*cos(lat)*cos(lon)).toFloat())
                vertices.add((y+sy*sin(lat)).toFloat())
                vertices.add((z+sz*cos(lat)*sin(lon)).toFloat())
            }
        }
        val data=java.nio.ByteBuffer.allocateDirect(vertices.size*4).order(java.nio.ByteOrder.nativeOrder()).asFloatBuffer()
        vertices.forEach { data.put(it) }; data.position(0)
        Matrix.setIdentityM(model,0); Matrix.rotateM(model,0,angle,0f,1f,0f)
        Matrix.multiplyMM(mvp,0,view,0,model,0); Matrix.multiplyMM(mvp,0,projection,0,mvp,0)
        val pos=GLES20.glGetAttribLocation(program,"aPosition")
        GLES20.glEnableVertexAttribArray(pos)
        GLES20.glVertexAttribPointer(pos,3,GLES20.GL_FLOAT,false,0,data)
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(program,"uMvp"),1,false,mvp,0)
        GLES20.glUniform4f(GLES20.glGetUniformLocation(program,"uColor"),r,g,b,1f)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP,0,vertices.size/3)
        GLES20.glDisableVertexAttribArray(pos)
    }
}
