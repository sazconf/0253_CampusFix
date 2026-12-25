package com.sazconf.campusfix.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CompletionReportEnvelopeDto(
    @SerializedName("completion_report") val completionReport: CompletionReportDto? = null
)
