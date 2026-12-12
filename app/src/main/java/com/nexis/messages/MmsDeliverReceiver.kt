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

/**
 * Parses an incoming M-Notification.ind with the MMS library's PDU parser,
 * stores its metadata, and asks Android telephony to retrieve the full PDU.
 */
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
            ?.substringBefore("/TYPE=")
            ?.trim()
            ?.takeIf { it.isNotBlank() } ?: run {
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
            ?.toString(Charsets.ISO_8859_1)
            .orEmpty()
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
                context,
                contentLocation,
                messageUri,
                null,
                pendingIntent
            )
        }.onSuccess {
            resultCode = Activity.RESULT_OK
        }.onFailure {
            resultCode = Activity.RESULT_CANCELED
        }
    }
}

class MmsDownloadStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MMS_DOWNLOAD_RESULT) return
        val messageUri = intent.getStringExtra("message_uri")?.let(Uri::parse)
        if (messageUri != null) {
            val retrieveStatus = if (resultCode == Activity.RESULT_OK) {
                RETRIEVE_STATUS_RETRIEVED
            } else {
                RETRIEVE_STATUS_ERROR
            }
            runCatching {
                context.contentResolver.update(
                    messageUri,
                    ContentValues().apply {
                        put(Telephony.Mms.RETRIEVE_STATUS, retrieveStatus)
                    },
                    null,
                    null
                )
            }
        }
        context.sendBroadcast(
            Intent(ACTION_SMS_DATABASE_CHANGED).setPackage(context.packageName)
        )
    }
}
