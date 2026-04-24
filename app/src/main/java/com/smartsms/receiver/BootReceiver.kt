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
        try {
            context.startForegroundService(serviceIntent)
            Log.d("BootReceiver", "Started service via startForegroundService")
        } catch (e: Exception) {
            Log.e("BootReceiver", "startForegroundService failed on boot, falling back to startService", e)
            try {
                context.startService(serviceIntent)
                Log.d("BootReceiver", "Fallback startService succeeded")
            } catch (e2: Exception) {
                Log.e("BootReceiver", "Fallback startService also failed", e2)
            }
        }
    }
}
