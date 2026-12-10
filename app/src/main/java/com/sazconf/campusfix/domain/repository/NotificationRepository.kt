package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.NotificationItem
import com.sazconf.campusfix.domain.model.NotificationsPage

interface NotificationRepository {
    suspend fun getNotifications(page: Int = 1, perPage: Int = 50): Resource<NotificationsPage>
    suspend fun markAsRead(notificationId: Int): Resource<NotificationItem>
}
