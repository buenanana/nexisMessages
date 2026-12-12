package com.nexis.messages

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import com.klinker.android.send_message.MmsSentReceiver
import java.io.File

class NexisMmsSentReceiver : MmsSentReceiver() {
    override fun updateInInternalDatabase(context: Context, intent: Intent, resultCode: Int) {
        val messageUri = intent.getStringExtra(EXTRA_CONTENT_URI)?.let(Uri::parse) ?: return
        val values = android.content.ContentValues().apply {
            put(
                Telephony.Mms.MESSAGE_BOX,
                if (resultCode == Activity.RESULT_OK) {
                    Telephony.Mms.MESSAGE_BOX_SENT
                } else {
                    Telephony.Mms.MESSAGE_BOX_FAILED
                }
            )
        }
        runCatching {
            context.contentResolver.update(messageUri, values, null, null)
        }

        intent.getStringExtra(EXTRA_FILE_PATH)?.let { path ->
            runCatching { File(path).delete() }
        }
        // Broadcast only after the provider reflects the final send result.
        context.sendBroadcast(
            Intent("com.nexis.messages.SMS_DATABASE_CHANGED").setPackage(context.packageName)
        )
    }

    override fun onMessageStatusUpdated(context: Context, intent: Intent, resultCode: Int) {
        // The database update and refresh are handled together above.
    }
}
