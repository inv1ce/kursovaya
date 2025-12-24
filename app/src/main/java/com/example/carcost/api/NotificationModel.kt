package com.example.carcost.api

import java.util.Date

data class Notification(
    val id: Int,
    val title: String,
    val message: String,
    val type: NotificationType,
    val eventId: Int? = null,
    val ticketId: Int? = null,
    val isRead: Boolean = false,
    val createdAt: Date = Date(),
    val scheduledTime: Date? = null
)

enum class NotificationType {
    EVENT_REMINDER,    // Напоминание о мероприятии
    TICKET_PURCHASED,  // Покупка билета
    TICKET_CANCELLED,  // Отмена билета
    EVENT_UPDATED,     // Изменение мероприятия
    EVENT_CANCELLED,   // Отмена мероприятия
    SYSTEM             // Системное уведомление
}

data class NotificationPreference(
    val eventReminders: Boolean = true,
    val purchaseConfirmations: Boolean = true,
    val eventUpdates: Boolean = true,
    val promotions: Boolean = false
)