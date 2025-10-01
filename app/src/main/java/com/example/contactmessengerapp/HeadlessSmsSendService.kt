package com.example.contactmessengerapp

import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.util.Log

/**
 * Minimal stub service required for default SMS app registration.
 * The system does not actually call this in your emulator setup,
 * but it must exist for the manifest declaration.
 */
class HeadlessSmsSendService : Service() {

    override fun onBind(intent: Intent?): IBinder? {
        Log.d("MSG_TRACE", "HeadlessSmsSendService bound (not used in this app)")
        return null
    }
}
