package com.sazconf.campusfix.data.remote.dto

import com.google.gson.annotations.SerializedName
import com.sazconf.campusfix.domain.model.NotificationItem

data class NotificationDto(
    @SerializedName("id") val id: Int = 0,
    @SerializedName("user_id") val userId: Int = 0,
    @SerializedName("complaint_id") val complaintId: Int? = null,
    @SerializedName("title") val title: String = "",
    @SerializedName("message") val message: String = "",
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("read_at") val readAt: String? = null,
    @SerializedName("created_at") val createdAt: String = ""
) {
    fun toDomain(): NotificationItem = NotificationItem(
        id = id,
        userId = userId,
        complaintId = complaintId,
        title = title,
        message = message,
        isRead = isRead,
        readAt = readAt,
        createdAt = createdAt
    )
}

data class NotificationEnvelopeDto(
    @SerializedName("notification") val notification: NotificationDto? = null
)
