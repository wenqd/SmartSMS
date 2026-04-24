package com.smartsms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Telephony
import android.telephony.SmsMessage
import android.util.Log
import com.smartsms.service.SmsMonitoringService
import com.smartsms.util.Constants

class SmsReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        Log.d("SmsReceiver", "Broadcast received, action=${intent.action}")

        if (intent.action != Telephony.Sms.Intents.SMS_RECEIVED_ACTION) {
            Log.d("SmsReceiver", "Ignoring non-SMS_RECEIVED action: ${intent.action}")
            return
        }

        val bundle = intent.extras ?: run {
            Log.e("SmsReceiver", "Intent extras is null")
            return
        }

        val pdus = bundle.get("pdus") as? Array<*>
        if (pdus == null) {
            Log.e("SmsReceiver", "PDUs not found or wrong type in extras")
            return
        }

        Log.d("SmsReceiver", "Found ${pdus.size} PDU(s)")

        val format = bundle.getString("format")
        val messages = pdus.mapNotNull { pdu ->
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && format != null) {
                    SmsMessage.createFromPdu(pdu as ByteArray, format)
                } else {
                    @Suppress("DEPRECATION")
                    SmsMessage.createFromPdu(pdu as ByteArray)
                }
            } catch (e: Exception) {
                Log.e("SmsReceiver", "Failed to parse PDU", e)
                null
            }
        }

        if (messages.isEmpty()) {
            Log.e("SmsReceiver", "No messages parsed from ${pdus.size} PDU(s)")
            return
        }

        val smsBody = messages.joinToString("") { it.displayMessageBody ?: "" }
        val sender = messages.firstOrNull()?.displayOriginatingAddress

        Log.d("SmsReceiver", "Parsed SMS: from=$sender, length=${smsBody.length}, preview=${smsBody.take(50)}")

        val serviceIntent = Intent(context, SmsMonitoringService::class.java).apply {
            action = Constants.ACTION_PROCESS_SMS
            putExtra(Constants.EXTRA_SMS_BODY, smsBody)
            putExtra(Constants.EXTRA_SENDER, sender)
        }

        try {
            context.startForegroundService(serviceIntent)
            Log.d("SmsReceiver", "Started SmsMonitoringService via startForegroundService")
        } catch (e: Exception) {
            Log.e("SmsReceiver", "startForegroundService failed, falling back to startService", e)
            try {
                // Fallback: try regular startService for Android 12+ background FGS restrictions
                context.startService(serviceIntent)
                Log.d("SmsReceiver", "Fallback startService succeeded")
            } catch (e2: Exception) {
                Log.e("SmsReceiver", "Fallback startService also failed", e2)
            }
        }
    }
}
