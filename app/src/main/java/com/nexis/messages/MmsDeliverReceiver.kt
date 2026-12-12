package com.nexis.messages

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Telephony
import android.telephony.SmsManager
import com.google.android.mms.pdu_alt.NotificationInd
import com.google.android.mms.pdu_alt.PduParser

private const val ACTION_MMS_DOWNLOAD_RESULT = "com.nexis.messages.MMS_DOWNLOAD_RESULT"
private const val ACTION_SMS_DATABASE_CHANGED = "com.nexis.messages.SMS_DATABASE_CHANGED"

// WAP MMS Retrieve-status values from the MMS encapsulation specification.
private const val RETRIEVE_STATUS_RETRIEVED = 0x81
private const val RETRIEVE_STATUS_DEFERRED = 0x83
private const val RETRIEVE_STATUS_ERROR = 0xC0
private const val MMS_DIAGNOSTICS = "mms_diagnostics"

class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return

        val pdu = intent.getByteArrayExtra("data") ?: run {
            resultCode = Activity.RESULT_CANCELED
            return
        }
        val notification = runCatching {
            PduParser(pdu).parse() as? NotificationInd
        }.getOrNull() ?: run {
            resultCode = Activity.RESULT_CANCELED
            return
        }

        val sender = notification.from?.string
            ?.substringBefore("/TYPE=")?.trim()?.takeIf { it.isNotBlank() } ?: run {
                resultCode = Activity.RESULT_CANCELED
                return
            }
        val contentLocation = notification.contentLocation
            ?.toString(Charsets.ISO_8859_1)
            ?.takeIf { it.startsWith("http://") || it.startsWith("https://") } ?: run {
                resultCode = Activity.RESULT_CANCELED
                return
            }
        val transactionId = notification.transactionId
            ?.toString(Charsets.ISO_8859_1).orEmpty()
        val nowSeconds = System.currentTimeMillis() / 1000L
        val rawExpiry = notification.expiry
        val expiryTimestamp = when {
            rawExpiry <= 0L -> 0L
            rawExpiry <= 315_360_000L -> nowSeconds + rawExpiry
            else -> rawExpiry
        }

        runCatching {
            val threadId = Telephony.Threads.getOrCreateThreadId(context, sender)
            val values = ContentValues().apply {
                put(Telephony.Mms.THREAD_ID, threadId)
                put(Telephony.Mms.DATE, nowSeconds)
                put(Telephony.Mms.MESSAGE_BOX, Telephony.Mms.MESSAGE_BOX_INBOX)
                put(Telephony.Mms.READ, 0)
                put(Telephony.Mms.SEEN, 0)
                put(Telephony.Mms.MESSAGE_TYPE, 130)
                put(Telephony.Mms.CONTENT_LOCATION, contentLocation)
                put(Telephony.Mms.TRANSACTION_ID, transactionId)
                put(Telephony.Mms.MESSAGE_SIZE, notification.messageSize)
                if (expiryTimestamp > 0L) put(Telephony.Mms.EXPIRY, expiryTimestamp)
                notification.subject?.string?.takeIf { it.isNotBlank() }?.let {
                    put(Telephony.Mms.SUBJECT, it)
                }
                put(Telephony.Mms.RETRIEVE_STATUS, RETRIEVE_STATUS_DEFERRED)
            }
            val messageUri = context.contentResolver.insert(Telephony.Mms.CONTENT_URI, values)
                ?: error("Unable to create the incoming MMS record")
            context.getSharedPreferences(MMS_DIAGNOSTICS, Context.MODE_PRIVATE)
                .edit()
                .putString(messageUri.lastPathSegment, "Waiting to download attachment…")
                .apply()

            val callback = Intent(context, MmsDownloadStatusReceiver::class.java).apply {
                action = ACTION_MMS_DOWNLOAD_RESULT
                data = Uri.parse("nexis-mms://download/" + messageUri.lastPathSegment)
                putExtra("message_uri", messageUri.toString())
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                messageUri.hashCode(),
                callback,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            SmsManager.getDefault().downloadMultimediaMessage(
                context, contentLocation, messageUri, null, pendingIntent
            )
        }.onSuccess {
            resultCode = Activity.RESULT_OK
        }.onFailure { error ->
            resultCode = Activity.RESULT_CANCELED
            context.getSharedPreferences(MMS_DIAGNOSTICS, Context.MODE_PRIVATE)
                .edit()
                .putString("last_error", "MMS setup failed: ${error.javaClass.simpleName}: ${error.message.orEmpty()}")
                .apply()
        }
    }
}

class MmsDownloadStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MMS_DOWNLOAD_RESULT) return
        val messageUri = intent.getStringExtra("message_uri")?.let(Uri::parse)
        if (messageUri != null) {
            val messageId = messageUri.lastPathSegment.orEmpty()
            val httpStatus = intent.getIntExtra(SmsManager.EXTRA_MMS_HTTP_STATUS, -1)
            val downloadResult = resultCode
            val partDetails = mutableListOf<String>()
            var partQueryError = "none"
            try {
                context.contentResolver.query(
                    Uri.parse("content://mms/part"),
                    arrayOf("_id", "ct", "seq", "name", "fn", "_data"),
                    "mid = ?", arrayOf(messageId), "seq ASC"
                )?.use { cursor ->
                    while (cursor.moveToNext()) {
                        val dataPath = cursor.getString(5)
                        partDetails += "id=${cursor.getString(0)}, type=${cursor.getString(1)}, seq=${cursor.getString(2)}, namePresent=${!cursor.getString(3).isNullOrBlank()}, filenamePresent=${!cursor.getString(4).isNullOrBlank()}, dataPathPresent=${!dataPath.isNullOrBlank()}"
                    }
                } ?: run { partQueryError = "query returned null cursor" }
            } catch (error: Exception) {
                partQueryError = "${error.javaClass.name}: ${error.message ?: "(none)"}"
            }
            val partCount = partDetails.size
            val recordDetails = runCatching {
                context.contentResolver.query(
                    messageUri,
                    arrayOf("_id", "m_type", "retr_st", "ct_l", "m_size", "exp", "tr_id"),
                    null, null, null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) (0 until cursor.columnCount).joinToString("\n") { index ->
                        val name = cursor.getColumnName(index)
                        val value = cursor.getString(index)
                        "$name=${if (name == "ct_l") value?.substringBefore("?") + if (value?.contains("?") == true) " [query redacted]" else "" else value ?: "(null)"}"
                    } else "(no MMS record row)"
                } ?: "(null cursor)"
            }.getOrElse { "QUERY ERROR: ${it.javaClass.name}: ${it.message ?: "(none)"}" }
            val success = downloadResult == Activity.RESULT_OK &&
                (httpStatus == -1 || httpStatus in 200..299) && partCount > 0
            runCatching {
                context.contentResolver.update(
                    messageUri,
                    ContentValues().apply {
                        put(
                            Telephony.Mms.RETRIEVE_STATUS,
                            if (success) RETRIEVE_STATUS_RETRIEVED else RETRIEVE_STATUS_ERROR
                        )
                    },
                    null,
                    null
                )
            }
            val diagnostic = when {
                success -> "Attachment downloaded • $partCount part(s)"
                downloadResult != Activity.RESULT_OK -> "Download failed • Android result $downloadResult"
                httpStatus in 300..599 -> "Download failed • HTTP $httpStatus"
                partCount == 0 -> "Download returned successfully, but no attachment parts were saved"
                else -> "Download incomplete • result $downloadResult • HTTP $httpStatus • parts $partCount"
            }
            val report = buildString {
                appendLine("nexis Messages — MMS diagnostic report")
                appendLine("Stage: Android download callback")
                appendLine("Message ID: $messageId")
                appendLine("Message URI: $messageUri")
                appendLine("Android result: $downloadResult (${when(downloadResult) { Activity.RESULT_OK -> "RESULT_OK"; 2 -> "MMS_ERROR_INVALID_APN"; 3 -> "MMS_ERROR_UNABLE_CONNECT_MMS"; 4 -> "MMS_ERROR_HTTP_FAILURE"; 5 -> "MMS_ERROR_IO_ERROR"; 6 -> "MMS_ERROR_RETRY"; 7 -> "MMS_ERROR_CONFIGURATION_ERROR"; 8 -> "MMS_ERROR_NO_DATA_NETWORK"; else -> "unknown" }})")
                appendLine("HTTP status: ${if (httpStatus >= 0) httpStatus else "(not supplied)"}")
                appendLine("Callback extras: ${intent.extras?.keySet()?.sorted()?.joinToString().orEmpty()}")
                appendLine("MMS record after callback:")
                appendLine(recordDetails)
                appendLine("Attachment part rows ($partCount):")
                appendLine(partDetails.joinToString("\n").ifBlank { "(none)" })
                appendLine("Part query error: $partQueryError")
                appendLine("Note: Android exposes a result code here, not the underlying exception or stack trace.")
            }
            context.getSharedPreferences(MMS_DIAGNOSTICS, Context.MODE_PRIVATE)
                .edit()
                .putString(messageId, report)
                .putString("${messageId}_summary", diagnostic)
                .apply()
        }
        context.sendBroadcast(Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName))
    }
}
