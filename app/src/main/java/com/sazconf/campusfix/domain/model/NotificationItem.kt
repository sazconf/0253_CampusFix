package com.sazconf.campusfix.domain.model

data class NotificationItem(
    val id: Int,
    val userId: Int,
    val complaintId: Int?,
    val title: String,
    val message: String,
    val isRead: Boolean,
    val readAt: String?,
    val createdAt: String
)

data class NotificationsPage(
    val notifications: List<NotificationItem>,
    val unreadCount: Int
)
