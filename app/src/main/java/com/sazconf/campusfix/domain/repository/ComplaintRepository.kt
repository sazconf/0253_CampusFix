package com.sazconf.campusfix.domain.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import kotlinx.coroutines.flow.Flow

interface ComplaintRepository {
    fun getComplaints(): Flow<Resource<List<Complaint>>>
}
