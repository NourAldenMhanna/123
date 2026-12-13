package com.example.blindhelper

import android.content.Context
import android.net.Uri
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.TelephonyManager

object CallState {
    @Volatile var ringing = false
    @Volatile var inCall = false
    private var name = ""
    private var lastNumber: String? = null
    private var announced = false

    fun onChange(c: Context, state: String?, number: String?) {
        Speaker.init(c)
        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                ringing = true
                inCall = false
                if (number != null && number != lastNumber) {
                    lastNumber = number
                    name = lookup(c, number)
                }
                if (name.isNotEmpty() && !announced && Prefs.bool(c, "autoCaller")) {
                    announced = true
                    Speaker.say("مكالمة واردة من $name")
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK -> {
                ringing = false
                inCall = true
            }
            TelephonyManager.EXTRA_STATE_IDLE -> {
                ringing = false
                inCall = false
                name = ""
                lastNumber = null
                announced = false
            }
        }
    }

    private fun lookup(c: Context, number: String): String {
        try {
            val uri = Uri.withAppendedPath(
                ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            c.contentResolver.query(
                uri, arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME), null, null, null
            )?.use { if (it.moveToFirst()) return it.getString(0) }
        } catch (e: Exception) { }
        return number.toCharArray().joinToString(" ")
    }

    fun speakCaller() {
        Speaker.say(if (name.isEmpty()) "مكالمة واردة من رقم غير معروف" else "المتصل $name")
    }

    fun answer(c: Context) {
        try {
            (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).acceptRingingCall()
        } catch (e: SecurityException) {
            Speaker.say("أحتاج إذن الرد على المكالمات")
        }
    }

    fun end(c: Context) {
        try {
            (c.getSystemService(Context.TELECOM_SERVICE) as TelecomManager).endCall()
        } catch (e: SecurityException) {
            Speaker.say("أحتاج إذن إنهاء المكالمات")
        }
    }
}
