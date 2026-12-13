package com.example.blindhelper

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast

// شاشة المساعد فقط. الكفيف لا يحتاج لفتحها.
class MainActivity : Activity() {

    private val perms = arrayOf(
        Manifest.permission.READ_PHONE_STATE, Manifest.permission.READ_CALL_LOG,
        Manifest.permission.ANSWER_PHONE_CALLS, Manifest.permission.READ_CONTACTS,
        Manifest.permission.RECEIVE_SMS, Manifest.permission.READ_SMS
    )
    private var status: TextView? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        Speaker.init(this)
        showLock()
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
    }

    private fun column(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        layoutDirection = View.LAYOUT_DIRECTION_RTL
        setPadding(32, 48, 32, 32)
    }

    private fun showLock() {
        val saved = Prefs.pin(this)
        val root = column()
        root.addView(TextView(this).apply {
            textSize = 22f
            text = if (saved == null) "أول استخدام: اختر رمزاً سرياً (4 أرقام أو أكثر) لحماية الإعدادات"
                   else "أدخل رمز المساعد"
        })
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            textSize = 26f
        }
        root.addView(input)
        root.addView(Button(this).apply {
            text = "متابعة"
            textSize = 22f
            setOnClickListener {
                val v = input.text.toString()
                if (saved == null) {
                    if (v.length >= 4) { Prefs.setPin(this@MainActivity, v); showSettings() }
                    else Toast.makeText(this@MainActivity, "الرمز قصير", Toast.LENGTH_SHORT).show()
                } else if (v == saved) showSettings()
                else Toast.makeText(this@MainActivity, "الرمز خاطئ", Toast.LENGTH_SHORT).show()
            }
        })
        setContentView(root)
    }

    private fun showSettings() {
        val root = column()
        fun btn(label: String, action: () -> Unit) {
            root.addView(Button(this).apply {
                text = label
                textSize = 18f
                setOnClickListener { action() }
            })
        }
        fun sw(label: String, key: String) {
            root.addView(Switch(this).apply {
                text = label
                textSize = 18f
                isChecked = Prefs.bool(this@MainActivity, key)
                setOnCheckedChangeListener { _, on -> Prefs.setBool(this@MainActivity, key, on) }
            })
        }

        status = TextView(this).apply { textSize = 18f }
        root.addView(status)

        btn("1) منح الأذونات") { requestPermissions(perms, 1) }
        btn("2) تفعيل خدمة الأزرار (إمكانية الوصول)") {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        btn("3) السماح بالعمل في الخلفية (البطارية)") {
            startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
        }
        btn("4) صوت عربي يعمل بدون إنترنت (إعدادات النطق)") {
            try { startActivity(Intent("com.android.settings.TTS_SETTINGS")) }
            catch (e: Exception) { startActivity(Intent(Settings.ACTION_SETTINGS)) }
        }
        sw("قراءة الرسائل الواردة تلقائياً", "autoSms")
        sw("إعلان اسم المتصل تلقائياً عند الرنين", "autoCaller")
        btn("تجربة النطق") { Speaker.say("هذه تجربة للنطق. مساعد الكفيف يعمل بدون إنترنت") }
        btn("تغيير الرمز السري") { Prefs.setPin(this, null); showLock() }

        root.addView(TextView(this).apply {
            textSize = 16f
            text = "\nأزرار الصوت للكفيف:\n" +
                "• عند الرنين: ضغطة على رفع الصوت = اسم المتصل، ضغطتان = رد.\n" +
                "• عند الرنين: ضغطتان على خفض الصوت = رفض.\n" +
                "• ضغط مطوّل على رفع الصوت = الوقت والبطارية.\n" +
                "• ضغط مطوّل على خفض الصوت = إعادة آخر جملة، وأثناء المكالمة = إنهاؤها."
        })
        setContentView(ScrollView(this).apply { addView(root) })
        refreshStatus()
    }

    private fun refreshStatus() {
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        )?.contains(packageName) == true
        status?.text = if (enabled) "✔ خدمة الأزرار مفعّلة" else "✘ خدمة الأزرار غير مفعّلة (الخطوة 2)"
    }
}
