package com.example.blindhelper

import android.content.Context

object Prefs {
    private fun p(c: Context) = c.getSharedPreferences("bh", Context.MODE_PRIVATE)

    fun bool(c: Context, key: String): Boolean = p(c).getBoolean(key, true)

    fun setBool(c: Context, key: String, v: Boolean) {
        p(c).edit().putBoolean(key, v).apply()
    }

    fun pin(c: Context): String? = p(c).getString("pin", null)

    fun setPin(c: Context, v: String?) {
        val e = p(c).edit()
        if (v == null) e.remove("pin") else e.putString("pin", v)
        e.apply()
    }
}
