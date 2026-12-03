package com.sazconf.campusfix.data.remote.dto

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName

data class ApiResponse<T>(
    @SerializedName("success") val success: Boolean = false,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("errors") val errors: JsonElement? = null,
    @SerializedName("meta") val meta: ApiMetaDto? = null
)

data class ApiMetaDto(
    @SerializedName("timestamp") val timestamp: String? = null,
    @SerializedName("pagination") val pagination: ApiPaginationDto? = null,
    @SerializedName("unread_count") val unreadCount: Int? = null
)

data class ApiPaginationDto(
    @SerializedName("page") val page: Int = 1,
    @SerializedName("per_page") val perPage: Int = 20,
    @SerializedName("total") val total: Int = 0,
    @SerializedName("total_pages") val totalPages: Int = 0
)
