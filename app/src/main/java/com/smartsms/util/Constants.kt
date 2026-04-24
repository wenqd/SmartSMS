package com.smartsms.util

object Constants {
    const val NOTIFICATION_CHANNEL_MONITORING = "channel_monitoring"
    const val NOTIFICATION_CHANNEL_ALERT = "channel_alert"
    const val NOTIFICATION_ID_MONITORING = 1001
    const val NOTIFICATION_ID_ALERT = 1002

    const val ACTION_PROCESS_SMS = "com.smartsms.PROCESS_SMS"
    const val ACTION_SHOW_ALERT = "com.smartsms.SHOW_ALERT"
    const val ACTION_DISMISS_ALERT = "com.smartsms.DISMISS_ALERT"
    const val EXTRA_SMS_BODY = "sms_body"
    const val EXTRA_SENDER = "sender"

    // Alert window extras
    const val EXTRA_ALERT_RULE_NAME = "alert_rule_name"
    const val EXTRA_ALERT_KEYWORDS = "alert_keywords"
    const val EXTRA_ALERT_SMS_BODY = "alert_sms_body"
    const val EXTRA_ALERT_SENDER = "alert_sender"
    const val EXTRA_ALERT_IS_FLASH = "alert_is_flash"

    const val PREFS_NAME = "smartsms_prefs"
}
