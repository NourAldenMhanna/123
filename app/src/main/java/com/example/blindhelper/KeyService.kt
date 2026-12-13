package com.example.blindhelper

import android.accessibilityservice.AccessibilityService
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class KeyService : AccessibilityService() {

    private val h = Handler(Looper.getMainLooper())
    private var longFired = false
    private var longRunnable: Runnable? = null
    private var taps = 0
    private var tapUp = true
    private val tapDone = Runnable {
        val n = taps
        taps = 0
        handleTaps(tapUp, n)
    }

    override fun onServiceConnected() {
        Speaker.init(this)
        Speaker.say("مساعد الكفيف يعمل")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    override fun onKeyEvent(e: KeyEvent): Boolean {
        val code = e.keyCode
        if (code != KeyEvent.KEYCODE_VOLUME_UP && code != KeyEvent.KEYCODE_VOLUME_DOWN) return false
        val up = code == KeyEvent.KEYCODE_VOLUME_UP
        when (e.action) {
            KeyEvent.ACTION_DOWN -> if (e.repeatCount == 0) {
                longFired = false
                val r = Runnable { longFired = true; onLong(up) }
                longRunnable = r
                h.postDelayed(r, 800)
            }
            KeyEvent.ACTION_UP -> {
                longRunnable?.let { h.removeCallbacks(it) }
                if (!longFired) onTap(up)
            }
        }
        return true
    }

    private fun adjust(up: Boolean) {
        val am = getSystemService(AUDIO_SERVICE) as AudioManager
        val stream = if (CallState.inCall) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_MUSIC
        am.adjustStreamVolume(
            stream,
            if (up) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
    }

    private fun onTap(up: Boolean) {
        if (!CallState.ringing) { adjust(up); return }
        if (up != tapUp) taps = 0
        tapUp = up
        taps++
        h.removeCallbacks(tapDone)
        h.postDelayed(tapDone, 450)
    }

    private fun handleTaps(up: Boolean, n: Int) {
        if (!CallState.ringing) return
        if (up) {
            if (n == 1) CallState.speakCaller() else CallState.answer(this)
        } else {
            if (n >= 2) CallState.end(this) else Speaker.say("اضغط مرتين لرفض المكالمة")
        }
    }

    private fun onLong(up: Boolean) {
        if (up) {
            val t = SimpleDateFormat("h:mm a", Locale("ar")).format(Date())
            val bm = getSystemService(BATTERY_SERVICE) as BatteryManager
            val level = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            Speaker.say("الساعة $t، والبطارية $level بالمئة")
        } else {
            if (CallState.ringing || CallState.inCall) CallState.end(this)
            else Speaker.say(Speaker.last.ifEmpty { "لا يوجد شيء لإعادته" })
        }
    }
}
