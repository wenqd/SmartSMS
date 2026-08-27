package com.smartsms.service

import android.app.ActivityManager
import android.app.Notification
import android.app.Service
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Telephony
import android.util.Log
import com.smartsms.data.database.SmartSMSDatabase
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.repository.SmartSMSRepository
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger
import com.smartsms.notification.NotificationHelper
import com.smartsms.util.Constants
import com.smartsms.util.KeywordMatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicLong

class SmsMonitoringService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + Job())
    private lateinit var repository: SmartSMSRepository
    private var smsObserver: ContentObserver? = null
    private val lastProcessedSmsTime = AtomicLong(0L)
    private val processLock = Mutex()

    /**
     * 双通道去重：SmsReceiver 广播与 ContentObserver 会在几百毫秒内先后触发同一条短信，
     * 用 (sender|body) 的最近处理时间窗口拦截重复处理。
     */
    private val recentSmsHashes = ConcurrentHashMap<String, Long>()
    private val DEDUP_WINDOW_MS = 8_000L
    private val MAX_DEDUP_ENTRIES = 32

    override fun onCreate() {
        super.onCreate()
        Log.d("SmsMonitoringService", "Service onCreate")

        val database = SmartSMSDatabase.getInstance(this)
        repository = SmartSMSRepository(database.keywordRuleDao(), database.alertHistoryDao())

        NotificationHelper.createChannels(this)

        try {
            val notification = NotificationHelper.buildPersistentNotification(this)
            startForeground(
                Constants.NOTIFICATION_ID_MONITORING,
                notification
            )
            Log.d("SmsMonitoringService", "Foreground notification started")
        } catch (e: Exception) {
            Log.e("SmsMonitoringService", "Failed to start foreground", e)
        }

        // 服务每次启动时按保留期清理一次过期历史
        cleanupExpiredHistory()

        // Register ContentObserver as fallback for Android 14+ where SMS_RECEIVED broadcast is restricted
        registerSmsContentObserver()
    }

    private fun cleanupExpiredHistory() {
        serviceScope.launch {
            try {
                val app = application as com.smartsms.SmartSMSApp
                app.preferences.historyRetentionDays.collect { days ->
                    repository.purgeOldHistory(days)
                }
            } catch (e: Exception) {
                Log.e("SmsMonitoringService", "Error cleaning expired history", e)
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d("SmsMonitoringService", "onStartCommand: action=${intent?.action}, flags=$flags, startId=$startId")

        startedTimestamp = System.currentTimeMillis()

        when (intent?.action) {
            Constants.ACTION_PROCESS_SMS -> {
                val smsBody = intent.getStringExtra(Constants.EXTRA_SMS_BODY)
                val sender = intent.getStringExtra(Constants.EXTRA_SENDER)

                Log.d("SmsMonitoringService", "Processing SMS via broadcast: body=$smsBody, sender=$sender")

                serviceScope.launch {
                    try {
                        processSms(smsBody ?: "", sender)
                    } catch (e: Exception) {
                        Log.e("SmsMonitoringService", "Error processing SMS", e)
                    }
                }
            }
            null -> {
                Log.d("SmsMonitoringService", "Service restarted (null intent), ContentObserver is active")
            }
            else -> {
                Log.d("SmsMonitoringService", "Unknown action: ${intent.action}")
            }
        }
        return START_STICKY
    }

    private fun registerSmsContentObserver() {
        smsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                super.onChange(selfChange, uri)
                Log.d("SmsMonitoringService", "ContentObserver: SMS database changed: $uri")

                // Ignore outgoing SMS
                if (uri?.toString()?.contains("sent", ignoreCase = true) == true) {
                    return
                }

                serviceScope.launch {
                    try {
                        checkLatestSms()
                    } catch (e: Exception) {
                        Log.e("SmsMonitoringService", "Error in ContentObserver onChange", e)
                    }
                }
            }
        }

        contentResolver.registerContentObserver(
            Telephony.Sms.Inbox.CONTENT_URI,
            true,
            smsObserver!!
        )
        Log.d("SmsMonitoringService", "ContentObserver registered on ${Telephony.Sms.Inbox.CONTENT_URI}")

        // Also observe the general SMS URI
        contentResolver.registerContentObserver(
            Telephony.Sms.CONTENT_URI,
            true,
            smsObserver!!
        )
        Log.d("SmsMonitoringService", "ContentObserver registered on ${Telephony.Sms.CONTENT_URI}")
    }

    private suspend fun checkLatestSms() {
        processLock.withLock {
            try {
                val cursor = contentResolver.query(
                    Telephony.Sms.Inbox.CONTENT_URI,
                    arrayOf("_id", "address", "body", "date", "type"),
                    null,
                    null,
                    "date DESC LIMIT 1"
                )

                cursor?.use {
                    if (it.moveToFirst()) {
                        val dateIdx = it.getColumnIndex("date")
                        val senderIdx = it.getColumnIndex("address")
                        val bodyIdx = it.getColumnIndex("body")
                        val typeIdx = it.getColumnIndex("type")

                        val smsTime = if (dateIdx >= 0) it.getLong(dateIdx) else 0L
                        val sender = if (senderIdx >= 0) it.getString(senderIdx) else null
                        val body = if (bodyIdx >= 0) it.getString(bodyIdx) else ""
                        val type = if (typeIdx >= 0) it.getInt(typeIdx) else 0

                        // Type 1 = inbox (received), Type 2 = sent (outgoing)
                        if (type != 1) {
                            Log.d("SmsMonitoringService", "ContentObserver: Ignoring non-inbox SMS (type=$type)")
                            return
                        }

                        // Avoid processing the same SMS twice
                        if (smsTime <= lastProcessedSmsTime.get()) {
                            Log.d("SmsMonitoringService", "ContentObserver: SMS already processed (time=$smsTime)")
                            return
                        }

                        lastProcessedSmsTime.set(smsTime)
                        Log.d("SmsMonitoringService", "ContentObserver: New inbox SMS from=$sender, body=${body.take(50)}")

                        if (body.isNotBlank()) {
                            processSms(body, sender)
                        }
                    }
                }
            } catch (e: SecurityException) {
                Log.e("SmsMonitoringService", "ContentObserver: Permission denied reading SMS", e)
            } catch (e: Exception) {
                Log.e("SmsMonitoringService", "ContentObserver: Error reading latest SMS", e)
            }
        }
    }

    private suspend fun processSms(smsBody: String, sender: String?) {
        Log.d("SmsMonitoringService", "processSms: body=${smsBody.take(100)}, sender=$sender")

        // 双通道去重：同一条短信在去重窗口内只处理一次
        val hash = "${sender.orEmpty().takeLast(4)}|${smsBody.take(120)}"
        val now = System.currentTimeMillis()
        val lastHandled = recentSmsHashes[hash]
        if (lastHandled != null && now - lastHandled < DEDUP_WINDOW_MS) {
            Log.d("SmsMonitoringService", "processSms: duplicate SMS skipped (dedup window)")
            return
        }
        recentSmsHashes[hash] = now
        if (recentSmsHashes.size > MAX_DEDUP_ENTRIES) {
            val expiredKeys = recentSmsHashes.entries
                .filter { now - it.value >= DEDUP_WINDOW_MS }
                .map { it.key }
            expiredKeys.forEach { recentSmsHashes.remove(it) }
        }

        val enabledRules = repository.getEnabledRules()
        Log.d("SmsMonitoringService", "Found ${enabledRules.size} enabled rule(s)")

        if (enabledRules.isEmpty()) {
            Log.w("SmsMonitoringService", "No enabled rules found! Add a rule to start monitoring.")
            return
        }

        var matchedCount = 0
        for (rule in enabledRules) {
            Log.d("SmsMonitoringService", "Checking rule: name='${rule.name}', keywords='${rule.keywords}'")

            val matchedKeywords = KeywordMatcher.matchKeywords(smsBody, rule.keywords)
            Log.d("SmsMonitoringService", "Rule '${rule.name}': matched=${matchedKeywords.joinToString(",")}")

            if (matchedKeywords.isEmpty()) continue

            matchedCount++
            Log.d("SmsMonitoringService", "Keywords matched: rule=${rule.name}, keywords=${matchedKeywords.joinToString()}")

            val alertMode = runCatching { AlertMode.valueOf(rule.alertMode) }
                .getOrDefault(AlertMode.FLASH)

            Log.d("SmsMonitoringService", "Dispatching alert: mode=$alertMode")

            AlertTrigger.dispatch(
                this,
                alertMode,
                rule.name,
                matchedKeywords,
                smsBody,
                sender
            )

            repository.insertAlert(
                AlertHistory(
                    ruleId = rule.id,
                    matchedKeywords = matchedKeywords.joinToString(", "),
                    senderNumber = sender,
                    smsBody = smsBody
                )
            )
            Log.d("SmsMonitoringService", "Alert recorded to history")
        }

        if (matchedCount == 0) {
            Log.d("SmsMonitoringService", "No rules matched for this SMS")
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        /** 本次会话的启动时间戳（监控台展示「已连续运行 X 小时 Y 分」） */
        @Volatile
        var startedTimestamp: Long = 0L

        /** 监控台用：查询本服务是否正在运行 */
        fun isRunning(context: Context): Boolean {
            val activityManager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return false
            return try {
                activityManager.getRunningServices(Int.MAX_VALUE).any {
                    it.service.className == SmsMonitoringService::class.java.name
                }
            } catch (e: Exception) {
                Log.e("SmsMonitoringService", "Failed to check running state", e)
                false
            }
        }
    }

    override fun onDestroy() {
        Log.d("SmsMonitoringService", "Service onDestroy")
        smsObserver?.let {
            try {
                contentResolver.unregisterContentObserver(it)
                Log.d("SmsMonitoringService", "ContentObserver unregistered")
            } catch (e: Exception) {
                Log.e("SmsMonitoringService", "Error unregistering ContentObserver", e)
            }
        }
        super.onDestroy()
    }
}
