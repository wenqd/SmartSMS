package com.smartsms.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.smartsms.service.SmsMonitoringService

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in listOf(
                Intent.ACTION_BOOT_COMPLETED,
                "android.intent.action.QUICKBOOT_POWERON"
            )
        ) {
            return
        }

        Log.d("BootReceiver", "Boot completed, starting SMS monitoring service")
        val serviceIntent = Intent(context, SmsMonitoringService::class.java)
        context.startForegroundService(serviceIntent)
    }
}
