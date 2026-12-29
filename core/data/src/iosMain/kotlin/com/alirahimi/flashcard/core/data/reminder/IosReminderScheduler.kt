package com.alirahimi.flashcard.core.data.reminder

import com.alirahimi.flashcard.core.domain.monetization.ReminderScheduler
import platform.Foundation.NSDateComponents
import platform.UserNotifications.UNAuthorizationOptionAlert
import platform.UserNotifications.UNAuthorizationOptionSound
import platform.UserNotifications.UNCalendarNotificationTrigger
import platform.UserNotifications.UNMutableNotificationContent
import platform.UserNotifications.UNNotificationRequest
import platform.UserNotifications.UNUserNotificationCenter

class IosReminderScheduler : ReminderScheduler {
    override fun scheduleDailyReminder(hourOfDay: Int) {
        val center = UNUserNotificationCenter.currentNotificationCenter()
        center.requestAuthorizationWithOptions(
            UNAuthorizationOptionAlert or UNAuthorizationOptionSound
        ) { granted, _ ->
            if (!granted) return@requestAuthorizationWithOptions
            val content = UNMutableNotificationContent().apply {
                setTitle("Time for your daily review!")
                setBody("Keep your learning streak alive with a quick flashcard session.")
            }
            val dateComponents = NSDateComponents().apply {
                hour = hourOfDay.coerceIn(0, 23).toLong()
                minute = 0
            }
            val trigger = UNCalendarNotificationTrigger.triggerWithDateMatchingComponents(
                dateComponents = dateComponents,
                repeats = true
            )
            val request = UNNotificationRequest.requestWithIdentifier(
                identifier = IDENTIFIER,
                content = content,
                trigger = trigger
            )
            center.addNotificationRequest(request, withCompletionHandler = null)
        }
    }

    override fun cancelDailyReminder() {
        UNUserNotificationCenter.currentNotificationCenter()
            .removePendingNotificationRequestsWithIdentifiers(listOf(IDENTIFIER))
    }

    private companion object {
        const val IDENTIFIER = "flashcard_daily_review_reminder"
    }
}
