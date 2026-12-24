// DeadEye — AimService.kt
// Reads Config.active every frame — toggles and sliders apply live.
package com.deadeye

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import kotlin.math.sqrt
import kotlin.random.Random

class AimService : AccessibilityService() {

    private val handler = Handler(Looper.getMainLooper())
    private var aiming = false
    private var triggerCooldown = false

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        handler.post(aimLoop)
    }

    private val aimLoop = object : Runnable {
        override fun run() {
            val p = Config.active

            if (p.aimEnabled && VisionDetector.hasTarget) {
                val cx = VisionDetector.lastTargetX
                val cy = VisionDetector.lastTargetY
                val screenW = resources.displayMetrics.widthPixels.toFloat()
                val screenH = resources.displayMetrics.heightPixels.toFloat()
                val dx = cx - screenW / 2f
                val dy = cy - screenH / 2f
                val dist = sqrt(dx * dx + dy * dy)

                if (dist <= p.fovRadius) {
                    if (!aiming) {
                        aiming = true
                        dispatchAim(cx, cy, p)
                    }
                    if (p.triggerEnabled && !triggerCooldown) {
                        triggerCooldown = true
                        dispatchTrigger(cx, cy)
                        handler.postDelayed({ triggerCooldown = false }, 180L)
                    }
                } else {
                    aiming = false
                }
            } else {
                aiming = false
            }
            handler.postDelayed(this, 16L)
        }
    }

    private fun dispatchAim(targetX: Float, targetY: Float, p: Profile) {
        val screenW = resources.displayMetrics.widthPixels.toFloat()
        val screenH = resources.displayMetrics.heightPixels.toFloat()

        val j = p.jitterPx
        val jx = Random.nextFloat() * j * 2f - j
        val jy = Random.nextFloat() * j * 2f - j

        val path = Path().apply {
            moveTo(screenW / 2f, screenH / 2f)
            lineTo(targetX + jx, targetY + jy)
        }

        val duration = (p.smoothMs * (0.7f + Random.nextFloat() * 0.6f)).toLong().coerceAtLeast(40L)
        val stroke = GestureDescription.StrokeDescription(path, 0, duration)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun dispatchTrigger(x: Float, y: Float) {
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x + 1f, y + 1f)
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 60L)
        dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    override fun onDestroy() {
        handler.removeCallbacks(aimLoop)
        super.onDestroy()
    }
}
