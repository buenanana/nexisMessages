package com.nexis.messages

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.telephony.SmsManager
import android.provider.Telephony

private const val ACTION_MMS_DOWNLOAD_RESULT = "com.nexis.messages.MMS_DOWNLOAD_RESULT"

/**
 * Handles an incoming MMS notification and asks Android's telephony service
 * to retrieve the actual multimedia message from the carrier.
 */
class MmsDeliverReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Telephony.Sms.Intents.WAP_PUSH_DELIVER_ACTION) return

        val pdu = intent.getByteArrayExtra("data") ?: run {
            resultCode = Activity.RESULT_CANCELED
            return
        }
        val notification = MmsNotification.parse(pdu) ?: run {
            resultCode = Activity.RESULT_CANCELED
            return
        }

        runCatching {
            val threadId = Telephony.Threads.getOrCreateThreadId(context, notification.sender)
            val values = ContentValues().apply {
                put(Telephony.Mms.THREAD_ID, threadId)
                put(Telephony.Mms.DATE, System.currentTimeMillis() / 1000L)
                put(Telephony.Mms.MESSAGE_BOX, 1)
                put(Telephony.Mms.READ, 0)
                put(Telephony.Mms.SEEN, 0)
                put(Telephony.Mms.MESSAGE_TYPE, 130)
                put(Telephony.Mms.CONTENT_LOCATION, notification.contentLocation)
                put(Telephony.Mms.TRANSACTION_ID, notification.transactionId)
            }
            val messageUri = context.contentResolver.insert(Telephony.Mms.CONTENT_URI, values)
                ?: error("Unable to create the incoming MMS record")

            val callback = Intent(context, MmsDownloadStatusReceiver::class.java).apply {
                action = ACTION_MMS_DOWNLOAD_RESULT
                data = Uri.parse("nexis-mms://download/\${messageUri.lastPathSegment}")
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
                notification.contentLocation,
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

/**
 * Reads only the notification fields needed to start a carrier download.
 * Android's telephony service handles the downloaded PDU and its parts.
 */
private data class MmsNotification(
    val sender: String,
    val contentLocation: String,
    val transactionId: String
) {
    companion object {
        fun parse(pdu: ByteArray): MmsNotification? {
            val sender = readFromHeader(pdu) ?: return null
            val location = readTextHeader(pdu, 0x83)
                ?.takeIf { it.startsWith("http://") || it.startsWith("https://") }
                ?: return null
            val transaction = readTextHeader(pdu, 0x98).orEmpty()
            return MmsNotification(sender, location, transaction)
        }

        private fun readTextHeader(bytes: ByteArray, token: Int): String? {
            for (index in bytes.indices) {
                if ((bytes[index].toInt() and 0xFF) != token) continue
                val start = index + 1
                if (start >= bytes.size) continue
                val end = (start until bytes.size).firstOrNull { bytes[it].toInt() == 0 }
                    ?: continue
                if (end == start) continue
                val value = bytes.copyOfRange(start, end).toString(Charsets.ISO_8859_1)
                if (value.all { it.code in 0x20..0x7E }) return value
            }
            return null
        }

        private fun readFromHeader(bytes: ByteArray): String? {
            for (index in bytes.indices) {
                if ((bytes[index].toInt() and 0xFF) != 0x89) continue
                var cursor = index + 1
                if (cursor >= bytes.size) continue

                val first = bytes[cursor].toInt() and 0xFF
                if (first <= 30) {
                    cursor++
                } else if (first == 31) {
                    cursor += 2
                } else {
                    continue
                }
                if (cursor >= bytes.size) continue
                if ((bytes[cursor].toInt() and 0xFF) == 0x80) cursor++
                if (cursor >= bytes.size) continue

                val end = (cursor until bytes.size).firstOrNull { bytes[it].toInt() == 0 }
                    ?: continue
                if (end <= cursor) continue
                val encoded = bytes.copyOfRange(cursor, end).toString(Charsets.ISO_8859_1)
                val address = encoded.substringBefore("/TYPE=").trim()
                if (address.matches(Regex("[+0-9][+0-9(). -]{4,}"))) return address
            }
            return null
        }
    }
}

class MmsDownloadStatusReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MMS_DOWNLOAD_RESULT) return
        context.sendBroadcast(
            Intent("com.nexis.messages.SMS_DATABASE_CHANGED").setPackage(context.packageName)
        )
    }
}
