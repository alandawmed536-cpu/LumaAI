package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.opengl.GLSurfaceView
import android.view.MotionEvent

class LumaGLSurfaceView(
    context: Context,
    private val simulation: GameSimulation,
    onPhotoCaptured: (Bitmap) -> Unit
) : GLSurfaceView(context) {

    val renderer: LumaGLRenderer

    private var lastTouchX = 0f
    private var lastTouchY = 0f

    init {
        setEGLContextClientVersion(3)
        renderer = LumaGLRenderer(simulation, onPhotoCaptured)
        setRenderer(renderer)
        renderMode = RENDERMODE_CONTINUOUSLY
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                lastTouchX = event.x
                lastTouchY = event.y
            }
            MotionEvent.ACTION_MOVE -> {
                val dx = event.x - lastTouchX
                val dy = event.y - lastTouchY
                lastTouchX = event.x
                lastTouchY = event.y
                simulation.input.cameraYawOffset -= dx * 0.0055f
                simulation.input.cameraPitchOffset = (simulation.input.cameraPitchOffset + dy * 0.004f).coerceIn(-1.2f, 2.2f)
            }
        }
        return true
    }
}
