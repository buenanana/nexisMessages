package com.nexis.messages

import android.app.Service
import android.content.Intent
import android.os.IBinder

/**
 * Entry point for replies requested by Android system surfaces.
 *
 * TODO: Extract the recipient from the intent data and message text from
 * Intent.EXTRA_TEXT, then send through the SMS/MMS pipeline.
 */
class RespondViaMessageService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // System-initiated reply handling will be implemented separately.
        stopSelf(startId)
        return START_NOT_STICKY
    }
}
