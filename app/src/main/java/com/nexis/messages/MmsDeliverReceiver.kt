package com.nexis.messages

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Receives carrier-delivered MMS notifications.
 *
 * TODO: Parse the WAP push payload, retrieve the MMS content, and persist it
 * through the Telephony provider. Kept intentionally minimal until MMS support
 * is implemented.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // MMS delivery handling will be added in a follow-up implementation.
    }
}
