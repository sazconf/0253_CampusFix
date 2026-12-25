package com.sazconf.campusfix.feature.technician

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.feature.reporter.ComplaintStatusBadge
import com.sazconf.campusfix.feature.reporter.PhotoPreviewFromBytes
import com.sazconf.campusfix.feature.reporter.ReporterErrorBanner
import com.sazconf.campusfix.feature.reporter.ReporterInfoBanner
import com.sazconf.campusfix.feature.reporter.ReviewStatusBadge
import com.sazconf.campusfix.feature.reporter.formatApiDate

/**
 * Technician Task Details screen matching 04_Technician_Wireframes.puml and FR-023:
 * displays complaint info, original Reporter photo, assignment metadata, prior completion
 * reports (including Admin rework feedback), and CTA to submit/resubmit a completion report.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianTaskDetailScreen(
    complaintId: Int,
    viewModel: TechnicianTaskDetailViewModel,
    onSubmitReportClick: (complaintId: Int, complaintTitle: String) -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(complaintId) {
        viewModel.loadTask(complaintId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Task Details") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.loadTask(complaintId) },
                        enabled = !uiState.isLoading
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh task"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    actionIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isLoading) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ReporterErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadTask(complaintId) }
                    )
                }
            }

            val complaint = uiState.complaint
            if (complaint != null) {
                // Rework Requested highlight banner
                uiState.latestReworkReport?.let { reworkReport ->
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ReportProblem,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                    Text(
                                        text = "Admin Requested Rework",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onErrorContainer
                                    )
                                }
                                Text(
                                    text = reworkReport.reviewRemark?.takeIf { it.isNotBlank() }
                                        ?: "Please review and resubmit updated completion proof.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                if (!reworkReport.reviewedAt.isNullOrBlank()) {
                                    Text(
                                        text = "Reviewed: ${formatApiDate(reworkReport.reviewedAt)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (uiState.hasPendingReport && uiState.canSubmitCompletionReport) {
                    item {
                        ReporterInfoBanner(
                            message = "Your latest completion report is pending Administrator review. Complaint status remains Assigned - In Progress."
                        )
                    }
                }

                // 1. Complaint Metadata Card
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "#${complaint.id} · ${complaint.title}",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ComplaintStatusBadge(status = complaint.status)
                                Text(
                                    text = complaint.categoryName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            HorizontalDivider()

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = complaint.location,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "Description",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = complaint.description,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Text(
                                text = "Reported: ${formatApiDate(complaint.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // 2. Original Reporter Photo Card
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Original Reporter Photo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (complaint.hasPhoto) {
                                PhotoPreviewFromBytes(
                                    bytes = uiState.complaintPhotoBytes,
                                    isLoading = uiState.isLoadingComplaintPhoto,
                                    errorMessage = uiState.complaintPhotoError,
                                    contentDescription = "Original complaint photo"
                                )
                            } else {
                                Text(
                                    text = "No photo was attached by the reporter.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3. Assignment Information Card
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Engineering,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Assignment Information",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val assignment = complaint.assignment
                            if (assignment != null) {
                                Text(
                                    text = "Assigned by: Administrator (#${assignment.assignedByAdminId})",
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                Text(
                                    text = "Assigned at: ${formatApiDate(assignment.assignedAt)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Assignment details unavailable.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 4. Primary Action CTA (Submit / Resubmit Completion Report)
                if (uiState.canSubmitCompletionReport) {
                    item {
                        Button(
                            onClick = { onSubmitReportClick(complaint.id, complaint.title) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.UploadFile,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (uiState.latestReworkReport != null) {
                                    "RESUBMIT COMPLETION REPORT"
                                } else {
                                    "SUBMIT COMPLETION REPORT"
                                }
                            )
                        }
                    }
                }

                // 5. Prior Completion Reports History
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Submitted Completion Reports",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (uiState.completionReports.isEmpty()) {
                                Text(
                                    text = "No completion reports submitted yet for this task.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                uiState.completionReports.forEachIndexed { index, report ->
                                    if (index > 0) {
                                        HorizontalDivider()
                                    }
                                    TechnicianCompletionReportRow(
                                        report = report,
                                        photoBytes = uiState.completionPhotoBytes[report.id],
                                        isLoadingPhoto = report.id in uiState.loadingCompletionPhotoIds
                                    )
                                }
                            }
                        }
                    }
                }

                // 6. Status History Timeline
                if (uiState.history.isNotEmpty()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Status History",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }

                                uiState.history.forEachIndexed { index, entry ->
                                    if (index > 0) {
                                        HorizontalDivider()
                                    }
                                    TechnicianStatusHistoryRow(entry = entry)
                                }
                            }
                        }
                    }
                }
            }

            item {
                OutlinedButton(
                    onClick = onBackClick,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text(text = "BACK TO TASKS")
                }
            }
        }
    }
}

@Composable
private fun TechnicianCompletionReportRow(
    report: CompletionReport,
    photoBytes: ByteArray?,
    isLoadingPhoto: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "Report #${report.id}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
            ReviewStatusBadge(status = report.reviewStatus)
        }

        Text(
            text = report.remark,
            style = MaterialTheme.typography.bodyMedium
        )

        PhotoPreviewFromBytes(
            bytes = photoBytes,
            isLoading = isLoadingPhoto,
            errorMessage = "Completion photo unavailable",
            contentDescription = "Submitted completion proof photo"
        )

        Text(
            text = "Submitted: ${formatApiDate(report.submittedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!report.reviewRemark.isNullOrBlank()) {
            val reviewer = report.reviewedByAdminName?.let { " ($it)" }.orEmpty()
            Text(
                text = "Admin Feedback$reviewer: ${report.reviewRemark}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

@Composable
private fun TechnicianStatusHistoryRow(entry: ComplaintStatusHistory) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val transitionLabel = if (entry.oldStatus != null) {
            "${entry.oldStatus.displayName} → ${entry.newStatus.displayName}"
        } else {
            "Created · ${entry.newStatus.displayName}"
        }
        Text(
            text = transitionLabel,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold
        )
        Text(
            text = "By ${entry.changedByName} · ${formatApiDate(entry.createdAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (!entry.remark.isNullOrBlank()) {
            Text(
                text = "Remark: ${entry.remark}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
