package com.example.gameplay

import android.annotation.SuppressLint
import android.content.Context
import android.view.SurfaceHolder
import android.view.SurfaceView

/**
 * Native SurfaceView hosting the dedicated 60 FPS GameLoop.
 * Movement, jump, and slide actions are driven by the multi-touch
 * on-screen controls in GameplayScreen (Left, Right, Slide, Jump).
 */
@SuppressLint("ViewConstructor")
class GameSurfaceView(
    context: Context,
    private val engine: GameEngine,
) : SurfaceView(context), SurfaceHolder.Callback {

    private var gameLoop: GameLoop? = null

    @Volatile
    private var surfaceAvailable = false

    @Volatile
    private var hostResumed = true

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        surfaceAvailable = true
        if (hostResumed) {
            startLoopLocked()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        surfaceAvailable = width > 0 && height > 0 && holder.surface.isValid
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        surfaceAvailable = false
        engine.clearInputs()
        stopLoopLocked()
    }

    fun pauseLoop() {
        hostResumed = false
        engine.clearInputs()
        stopLoopLocked()
    }

    fun resumeLoop() {
        hostResumed = true
        if (surfaceAvailable && holder.surface.isValid) {
            startLoopLocked()
        }
    }

    @Synchronized
    private fun startLoopLocked() {
        if (gameLoop == null && surfaceAvailable && holder.surface.isValid) {
            gameLoop = GameLoop(holder, engine).also { it.startLoop() }
        }
    }

    @Synchronized
    private fun stopLoopLocked() {
        val loop = gameLoop ?: return
        gameLoop = null
        loop.stopLoop()
    }
}
