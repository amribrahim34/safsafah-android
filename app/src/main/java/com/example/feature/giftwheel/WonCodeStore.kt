package com.example.feature.giftwheel

import android.content.Context
import androidx.core.content.edit

/** Remembers the last code won on the wheel so checkout can offer it. The server decides if it is still valid. */
class WonCodeStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("safsafah_wheel", Context.MODE_PRIVATE)

    var code: String?
        get() = prefs.getString("code", null)
        set(value) = prefs.edit { putString("code", value) }
}
