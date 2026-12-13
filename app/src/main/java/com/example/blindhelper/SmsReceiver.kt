package com.example.blindhelper

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Telephony

class SmsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) return
        if (!Prefs.bool(context, "autoSms")) return
        Speaker.init(context)
        val msgs = Telephony.Sms.Intents.getMessagesFromIntent(intent)
        val sender = msgs.firstOrNull()?.originatingAddress ?: "رقم غير معروف"
        val body = msgs.joinToString("") { it.messageBody ?: "" }
        Speaker.say("رسالة جديدة من $sender. $body")
    }
}
