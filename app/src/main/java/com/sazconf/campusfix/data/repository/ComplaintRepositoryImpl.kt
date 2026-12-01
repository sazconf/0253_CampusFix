package com.sazconf.campusfix.data.repository

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.repository.ComplaintRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

class ComplaintRepositoryImpl : ComplaintRepository {
    override fun getComplaints(): Flow<Resource<List<Complaint>>> = flow {
        emit(Resource.Loading())
        emit(Resource.Success(emptyList()))
    }
}
