package com.example.gameplay

import android.graphics.Canvas
import android.view.SurfaceHolder

/**
 * Dedicated 60 FPS game loop thread with clamped delta-time and synchronized
 * surface lifecycle guarding so lockCanvas()/unlockCanvasAndPost() never race
 * against surfaceDestroyed() or trigger BufferQueueProducer disconnect errors.
 */
class GameLoop(
    private val surfaceHolder: SurfaceHolder,
    private val engine: GameEngine,
) : Thread("SuperAdventureGameLoop") {

    private val surfaceLock = Any()

    @Volatile
    private var running = false

    @Volatile
    private var surfaceReady = true

    fun startLoop() {
        running = true
        surfaceReady = true
        start()
    }

    fun stopLoop() {
        running = false
        synchronized(surfaceLock) {
            surfaceReady = false
        }
        interrupt()
        try {
            join(1000)
        } catch (_: InterruptedException) {
            currentThread().interrupt()
        }
    }

    override fun run() {
        val targetFrameNs = 1_000_000_000L / 60L
        var lastTimeNs = System.nanoTime()

        while (running && !isInterrupted) {
            val frameStartNs = System.nanoTime()
            val rawDt = (frameStartNs - lastTimeNs) / 1_000_000_000f
            lastTimeNs = frameStartNs
            val dt = rawDt.coerceIn(0.001f, 0.033f)

            engine.update(dt)

            synchronized(surfaceLock) {
                if (!running || !surfaceReady || !surfaceHolder.surface.isValid) {
                    return@synchronized
                }
                var canvas: Canvas? = null
                try {
                    canvas = surfaceHolder.lockCanvas()
                    if (canvas != null && running && surfaceReady) {
                        engine.draw(canvas, canvas.width, canvas.height)
                    }
                } catch (_: Exception) {
                } finally {
                    if (canvas != null) {
                        try {
                            surfaceHolder.unlockCanvasAndPost(canvas)
                        } catch (_: Exception) {
                        }
                    }
                }
            }

            if (!running) break
            val elapsedNs = System.nanoTime() - frameStartNs
            val sleepMs = (targetFrameNs - elapsedNs) / 1_000_000L
            if (sleepMs > 1L) {
                try {
                    sleep(sleepMs)
                } catch (_: InterruptedException) {
                    if (!running) break
                }
            }
        }
    }
}
