package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.data.remote.ApiErrorParser
import com.sazconf.campusfix.data.remote.ApiService
import com.sazconf.campusfix.domain.model.NotificationItem
import com.sazconf.campusfix.domain.model.NotificationsPage
import com.sazconf.campusfix.domain.repository.NotificationRepository
import java.io.IOException

class NotificationRepositoryImpl(
    private val apiService: ApiService
) : NotificationRepository {

    override suspend fun getNotifications(page: Int, perPage: Int): Resource<NotificationsPage> {
        return try {
            val response = apiService.getNotifications(page = page, perPage = perPage)
            if (response.isSuccessful) {
                val body = response.body()
                if (body?.success == true) {
                    val items = body.data?.map { it.toDomain() }.orEmpty()
                    val unreadCount = body.meta?.unreadCount ?: items.count { !it.isRead }
                    Resource.Success(NotificationsPage(notifications = items, unreadCount = unreadCount))
                } else {
                    Resource.Error(body?.message ?: "Failed to load notifications.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error("Unable to reach CampusFix server. Check your network connection.")
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Unable to load notifications.")
        }
    }

    override suspend fun markAsRead(notificationId: Int): Resource<NotificationItem> {
        return try {
            val response = apiService.markNotificationRead(notificationId)
            if (response.isSuccessful) {
                val body = response.body()
                val updated = body?.data?.notification?.toDomain()
                if (body?.success == true && updated != null) {
                    Resource.Success(updated)
                } else {
                    Resource.Error(body?.message ?: "Failed to mark notification as read.")
                }
            } else {
                val parsed = ApiErrorParser.parse(
                    httpCode = response.code(),
                    rawErrorBody = response.errorBody()?.string()
                )
                Resource.Error(parsed.message)
            }
        } catch (_: IOException) {
            Resource.Error("Unable to reach CampusFix server. Check your network connection.")
        } catch (exception: Exception) {
            Resource.Error(exception.localizedMessage ?: "Unable to mark notification as read.")
        }
    }
}
