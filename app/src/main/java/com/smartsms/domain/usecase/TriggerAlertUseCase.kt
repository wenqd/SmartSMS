package com.smartsms.domain.usecase

import android.content.Context
import com.smartsms.data.model.AlertHistory
import com.smartsms.data.model.KeywordRule
import com.smartsms.data.repository.SmartSMSRepository
import com.smartsms.domain.model.AlertMode
import com.smartsms.notification.AlertTrigger

class TriggerAlertUseCase(
    private val repository: SmartSMSRepository
) {
    suspend operator fun invoke(
        context: Context,
        rule: KeywordRule,
        matchedKeywords: List<String>,
        smsBody: String,
        sender: String?
    ) {
        val alertMode = runCatching { AlertMode.valueOf(rule.alertMode) }
            .getOrDefault(AlertMode.FLASH)

        AlertTrigger.dispatch(
            context,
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
    }
}
