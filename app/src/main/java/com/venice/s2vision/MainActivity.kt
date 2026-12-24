// DeadEye — MainActivity.kt
// UI: toggles (ESP/AIM/TRIGGER), sliders (FOV/smooth), profile 1/2/3.
// Applies immediately to Config.active; AimService reads it per frame.
package com.deadeye

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import kotlin.math.roundToInt

class MainActivity : Activity() {

    private lateinit var projectionManager: MediaProjectionManager

    private lateinit var espToggle: Switch
    private lateinit var aimToggle: Switch
    private lateinit var triggerToggle: Switch
    private lateinit var fovSeek: SeekBar
    private lateinit var smoothSeek: SeekBar
    private lateinit var fovLabel: TextView
    private lateinit var smoothLabel: TextView
    private lateinit var profileLabel: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Config.load(this)
        projectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.BLACK)
            setPadding(40, 40, 40, 40)
        }

        root.addView(TextView(this).apply {
            text = "DEADEYE"
            textSize = 30f
            setTextColor(Color.parseColor("#D32F2F"))
            gravity = Gravity.CENTER
        })

        // ---- Toggles ----
        espToggle = makeSwitch("ESP", Config.active.espEnabled) { Config.active.espEnabled = it }
        aimToggle = makeSwitch("AIM", Config.active.aimEnabled) { Config.active.aimEnabled = it }
        triggerToggle = makeSwitch("TRIGGER", Config.active.triggerEnabled) { Config.active.triggerEnabled = it }
        root.addView(espToggle)
        root.addView(aimToggle)
        root.addView(triggerToggle)

        // ---- FOV slider ----
        fovLabel = makeLabel("FOV: ${Config.active.fovRadius.roundToInt()}px")
        root.addView(fovLabel)
        fovSeek = SeekBar(this).apply {
            max = 600
            progress = Config.active.fovRadius.roundToInt().coerceIn(40, 600)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                    if (p < 40) { sb.progress = 40; return }
                    Config.active.fovRadius = p.toFloat()
                    fovLabel.text = "FOV: ${p}px"
                }
                override fun onStartTrackingTouch(sb: SeekBar) {}
                override fun onStopTrackingTouch(sb: SeekBar) { Config.save(this@MainActivity) }
            })
        }
        root.addView(fovSeek)

        // ---- Smooth slider ----
        smoothLabel = makeLabel("SMOOTH: ${Config.active.smoothMs}ms")
        root.addView(smoothLabel)
        smoothSeek = SeekBar(this).apply {
            max = 600
            progress = (Config.active.smoothMs - 60L).toInt().coerceIn(0, 600)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar, p: Int, fromUser: Boolean) {
                    val v = p + 60L
                    Config.active.smoothMs = v
                    smoothLabel.text = "SMOOTH: ${v}ms"
                }
                override fun onStartTrackingTouch(sb: SeekBar) {}
                override fun onStopTrackingTouch(sb: SeekBar) { Config.save(this@MainActivity) }
            })
        }
        root.addView(smoothSeek)

        // ---- Profiles ----
        profileLabel = makeLabel("PROFILE: ${Config.activeSlot + 1}/3")
        root.addView(profileLabel)

        val profileRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        for (i in 0 until 3) {
            profileRow.addView(Button(this).apply {
                text = "P${i + 1}"
                setTextColor(Color.BLACK)
                setBackgroundColor(Color.parseColor("#D32F2F"))
                setOnClickListener {
                    Config.switchSlot(this@MainActivity, i)
                    reloadUiFromConfig()
                }
            })
        }
        root.addView(profileRow)

        // ---- Start ----
        root.addView(Button(this).apply {
            text = "START"
            setTextColor(Color.BLACK)
            setBackgroundColor(Color.parseColor("#D32F2F"))
            setOnClickListener {
                Config.save(this@MainActivity)
                requestCapture()
            }
        })

        setContentView(root)
    }

    private fun reloadUiFromConfig() {
        espToggle.isChecked = Config.active.espEnabled
        aimToggle.isChecked = Config.active.aimEnabled
        triggerToggle.isChecked = Config.active.triggerEnabled
        fovSeek.progress = Config.active.fovRadius.roundToInt().coerceIn(40, 600)
        fovLabel.text = "FOV: ${Config.active.fovRadius.roundToInt()}px"
        smoothSeek.progress = (Config.active.smoothMs - 60L).toInt().coerceIn(0, 600)
        smoothLabel.text = "SMOOTH: ${Config.active.smoothMs}ms"
        profileLabel.text = "PROFILE: ${Config.activeSlot + 1}/3"
    }

    private fun makeLabel(text: String): TextView = TextView(this).apply {
        this.text = text
        setTextColor(Color.WHITE)
        textSize = 16f
        setPadding(0, 12, 0, 4)
    }

    private fun makeSwitch(label: String, initial: Boolean, onChange: (Boolean) -> Unit): Switch =
        Switch(this).apply {
            text = label
            setTextColor(Color.WHITE)
            isChecked = initial
            setOnCheckedChangeListener { _, v -> onChange(v) }
        }

    private fun requestCapture() {
        val intent = projectionManager.createScreenCaptureIntent()
        startActivityForResult(intent, REQ_CAPTURE)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ_CAPTURE && resultCode == RESULT_OK && data != null) {
            val svc = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("resultCode", resultCode)
                putExtra("data", data)
            }
            startForegroundService(svc)
        }
    }

    override fun onPause() {
        super.onPause()
        Config.save(this)
    }

    companion object {
        private const val REQ_CAPTURE = 1001
    }
}
