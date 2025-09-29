package com.example.contactmessengerapp

import android.app.Application
import android.content.Context
import android.graphics.Color
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

class MyApp : Application() {

    companion object {
        const val PREFS = "AppPrefs"
        const val KEY_LAST_PAUSE = "lastPauseTime"
        const val KEY_SHOW_TOAST = "shouldShowReturnToast"
        const val KEY_TOOLBAR_COLOR = "toolbarColor"

        const val ACTION_CONTACTS_UPDATED = "com.example.contactmessengerapp.ACTION_CONTACTS_UPDATED"

        // 🔐 Fallback number (used when SIM phone number is unavailable, e.g. emulator)
        const val MY_PHONE_NUMBER = "+33600000000"

        fun getToolbarColor(context: Context): Int {
            val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            return prefs.getInt(KEY_TOOLBAR_COLOR, Color.parseColor("#6200EE"))
        }

        // ✅ Minimal phone normalizer (used for send protection and validation)
        fun normalizePhone(raw: String?): String {
            if (raw.isNullOrBlank()) return ""
            return raw.filter { it.isDigit() }
        }

        // ✅ Get device phone number, with fallback
        fun getDevicePhoneNumber(context: Context): String {
            val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
            return try {
                if (ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.READ_PHONE_NUMBERS
                    ) == PackageManager.PERMISSION_GRANTED ||
                    ContextCompat.checkSelfPermission(
                        context,
                        android.Manifest.permission.READ_PHONE_STATE
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    val simNumber = tm.line1Number
                    if (!simNumber.isNullOrBlank()) {
                        normalizePhone(simNumber)
                    } else {
                        normalizePhone(MY_PHONE_NUMBER)
                    }
                } else {
                    normalizePhone(MY_PHONE_NUMBER)
                }
            } catch (e: SecurityException) {
                normalizePhone(MY_PHONE_NUMBER)
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level == TRIM_MEMORY_UI_HIDDEN) {
            val prefs = getSharedPreferences(PREFS, MODE_PRIVATE)
            prefs.edit()
                .putLong(KEY_LAST_PAUSE, System.currentTimeMillis())
                .putBoolean(KEY_SHOW_TOAST, true)
                .apply()
        }
    }
}
