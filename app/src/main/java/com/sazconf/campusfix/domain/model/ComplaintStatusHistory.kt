package com.sazconf.campusfix.domain.model

data class ComplaintStatusHistory(
    val id: Int,
    val complaintId: Int,
    val changedByUserId: Int,
    val changedByName: String,
    val changedByRole: UserRole?,
    val oldStatus: ComplaintStatus?,
    val newStatus: ComplaintStatus,
    val remark: String?,
    val createdAt: String
)
