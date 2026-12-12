package com.nexis.messages

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.android.mms.transaction.PushReceiver
import com.klinker.android.send_message.MmsReceivedReceiver

private const val ACTION_SMS_DATABASE_CHANGED = "com.nexis.messages.SMS_DATABASE_CHANGED"
private const val ACTION_MMS_RECEIVED = "com.klinker.android.messaging.MMS_RECEIVED"
private const val MMS_DIAGNOSTICS = "mms_diagnostics"

/**
 * Delegate incoming WAP push handling to android-smsmms.
 *
 * Its PushReceiver creates the notification record and starts the library's
 * system-download pipeline, which writes the raw PDU to MmsFileProvider.
 */
class MmsDeliverReceiver : PushReceiver()

/**
 * Receives the library's completion broadcast after it has parsed and persisted
 * the downloaded RetrieveConf PDU into the Telephony MMS provider.
 */
class NexisMmsReceivedReceiver : MmsReceivedReceiver() {
    override fun onMessageReceived(context: Context, messageUri: Uri) {
        val messageId = messageUri.lastPathSegment.orEmpty()
        val partDetails = mutableListOf<String>()
        var partQueryError = "none"

        try {
            context.contentResolver.query(
                Uri.parse("content://mms/part"),
                arrayOf("_id", "ct", "seq", "name", "fn", "_data"),
                "mid = ?",
                arrayOf(messageId),
                "seq ASC"
            )?.use { cursor ->
                while (cursor.moveToNext()) {
                    partDetails += "id=${cursor.getString(0)}, type=${cursor.getString(1)}, seq=${cursor.getString(2)}, namePresent=${!cursor.getString(3).isNullOrBlank()}, filenamePresent=${!cursor.getString(4).isNullOrBlank()}, dataPathPresent=${!cursor.getString(5).isNullOrBlank()}"
                }
            } ?: run {
                partQueryError = "query returned null cursor"
            }
        } catch (error: Exception) {
            partQueryError = "${error.javaClass.name}: ${error.message ?: "(none)"}"
        }

        val partCount = partDetails.size
        val summary = if (partCount > 0) {
            "Attachment downloaded • $partCount part(s)"
        } else {
            "MMS downloaded, but no attachment parts were found"
        }
        val report = buildString {
            appendLine("nexis Messages — MMS receive report")
            appendLine("Stage: library parsed and persisted the retrieved MMS")
            appendLine("Message ID: $messageId")
            appendLine("Message URI: $messageUri")
            appendLine("Attachment part rows ($partCount):")
            appendLine(partDetails.joinToString("\n").ifBlank { "(none)" })
            appendLine("Part query error: $partQueryError")
        }

        context.getSharedPreferences(MMS_DIAGNOSTICS, Context.MODE_PRIVATE)
            .edit()
            .putString(messageId, report)
            .putString("${messageId}_summary", summary)
            .apply()

        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
    }

    override fun onError(context: Context, error: String) {
        context.getSharedPreferences(MMS_DIAGNOSTICS, Context.MODE_PRIVATE)
            .edit()
            .putString("last_error", "MMS receive failed: $error")
            .apply()

        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
    }
}
