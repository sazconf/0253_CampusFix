package com.sazconf.campusfix.domain.model

data class Assignment(
    val id: Int,
    val technicianId: Int,
    val technicianName: String?,
    val technicianEmail: String?,
    val assignedByAdminId: Int,
    val assignedAt: String
)
