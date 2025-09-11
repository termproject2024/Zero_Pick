package com.example.project_g.data.model

import android.content.Context
import android.content.SharedPreferences

class Prefs(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("zeropick_prefs", Context.MODE_PRIVATE)

    var keepSignedIn: Boolean
        get() = prefs.getBoolean(KEY_KEEP_SIGNED_IN, true) // 기본값: 유지 ON
        set(value) = prefs.edit().putBoolean(KEY_KEEP_SIGNED_IN, value).apply()

    companion object {
        private const val KEY_KEEP_SIGNED_IN = "key_keep_signed_in"
    }
}
