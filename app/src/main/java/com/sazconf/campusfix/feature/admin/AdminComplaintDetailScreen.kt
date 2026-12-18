package com.sazconf.campusfix.feature.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sazconf.campusfix.domain.model.ComplaintStatusHistory
import com.sazconf.campusfix.domain.model.CompletionReport
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.feature.reporter.ComplaintStatusBadge
import com.sazconf.campusfix.feature.reporter.PhotoPreviewFromBytes
import com.sazconf.campusfix.feature.reporter.ReporterErrorBanner
import com.sazconf.campusfix.feature.reporter.ReporterInfoBanner
import com.sazconf.campusfix.feature.reporter.ReviewStatusBadge
import com.sazconf.campusfix.feature.reporter.formatApiDate

/**
 * Admin Complaint Details, Technician Assignment/Reassignment, Completion Report Review,
 * Rework Request, Status Closure, and Permanent Deletion screen (03_Admin_Wireframes.puml).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminComplaintDetailScreen(
    complaintId: Int,
    viewModel: AdminComplaintDetailViewModel,
    onEditClick: (Int) -> Unit,
    onDeleted: () -> Unit,
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    var showAssignDialog by remember { mutableStateOf(false) }
    var showApproveDialog by remember { mutableStateOf(false) }
    var showReworkDialog by remember { mutableStateOf(false) }
    var showCloseDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(complaintId) {
        viewModel.loadComplaint(complaintId)
    }

    LaunchedEffect(uiState.isDeleted) {
        if (uiState.isDeleted) {
            onDeleted()
        }
    }

    val complaint = uiState.complaint

    if (showAssignDialog && complaint != null) {
        AssignTechnicianDialog(
            technicians = uiState.activeTechnicians,
            currentTechnicianId = complaint.assignment?.technicianId,
            isLoadingTechnicians = uiState.isLoadingTechnicians,
            onRefreshTechnicians = viewModel::refreshActiveTechnicians,
            onDismiss = { showAssignDialog = false },
            onConfirm = { selectedTechId ->
                showAssignDialog = false
                viewModel.assignTechnician(selectedTechId)
            }
        )
    }

    if (showApproveDialog && complaint != null) {
        ApproveCompletionDialog(
            complaintTitle = complaint.title,
            onDismiss = { showApproveDialog = false },
            onConfirm = { optionalRemark ->
                showApproveDialog = false
                viewModel.approveAndMarkCompleted(optionalRemark)
            }
        )
    }

    if (showReworkDialog && complaint != null) {
        MandatoryRemarkDialog(
            title = "Request Rework",
            description = "Provide clear rework instructions for the technician. " +
                "The complaint will remain in Assigned - In Progress status.",
            remarkLabel = "Rework Remark (Required)",
            remarkPlaceholder = "e.g., Light still flickers; please inspect wiring.",
            confirmLabel = "REQUEST REWORK",
            validator = AdminValidator::validateReworkRemark,
            isDestructive = false,
            onDismiss = { showReworkDialog = false },
            onConfirm = { remark ->
                showReworkDialog = false
                viewModel.requestRework(remark)
            }
        )
    }

    if (showCloseDialog && complaint != null) {
        MandatoryRemarkDialog(
            title = "Close Complaint",
            description = "Closing a complaint is terminal and cannot be undone. " +
                "Please enter a closure remark explaining why this complaint is being closed.",
            remarkLabel = "Closure Remark (Required)",
            remarkPlaceholder = "e.g., Duplicate report or issue resolved externally.",
            confirmLabel = "CLOSE COMPLAINT",
            validator = AdminValidator::validateClosureRemark,
            isDestructive = true,
            onDismiss = { showCloseDialog = false },
            onConfirm = { remark ->
                showCloseDialog = false
                viewModel.closeComplaint(remark)
            }
        )
    }

    if (showDeleteDialog && complaint != null) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(text = "Delete Complaint Permanently?") },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete #${complaint.id} \"${complaint.title}\"? " +
                        "All associated assignments, completion reports, status history, and photos will be removed."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        viewModel.deleteComplaint()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = "DELETE")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(text = "CANCEL")
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Admin Complaint Details") },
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
                        onClick = { viewModel.loadComplaint(complaintId) },
                        enabled = !uiState.isLoading && !uiState.isMutating
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Refresh details"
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
            if (uiState.isLoading || uiState.isMutating) {
                item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
            }

            if (!uiState.infoMessage.isNullOrBlank()) {
                item { ReporterInfoBanner(message = uiState.infoMessage!!) }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                item {
                    ReporterErrorBanner(
                        message = uiState.errorMessage!!,
                        onRetry = { viewModel.loadComplaint(complaintId) }
                    )
                }
            }

            if (complaint != null) {
                if (complaint.status.isTerminal) {
                    item {
                        ReporterInfoBanner(
                            message = "This complaint is ${complaint.status.displayName} (terminal). " +
                                "Status changes, technician assignments, and rework requests are locked."
                        )
                    }
                }

                // 1. Complaint Metadata Card
                item {
                    val reporterLabel = complaint.reporterName?.takeIf { it.isNotBlank() }
                        ?: if (complaint.reporterId == null) {
                            val adminNote = complaint.createdByAdminName?.let { " by $it" }.orEmpty()
                            "Admin-created$adminNote"
                        } else {
                            "Reporter #${complaint.reporterId}"
                        }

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
                                    imageVector = Icons.Default.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Reporter: $reporterLabel",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                            }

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
                                text = "Created: ${formatApiDate(complaint.createdAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            if (!complaint.adminClosureRemark.isNullOrBlank()) {
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Admin Closure Remark",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = complaint.adminClosureRemark,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Complaint Photo Card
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
                                text = "Complaint Photo",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            if (complaint.hasPhoto) {
                                PhotoPreviewFromBytes(
                                    bytes = uiState.complaintPhotoBytes,
                                    isLoading = uiState.isLoadingComplaintPhoto,
                                    errorMessage = uiState.complaintPhotoError,
                                    contentDescription = "Complaint evidence photo"
                                )
                            } else {
                                Text(
                                    text = "No photo attached to this complaint.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 3. Technician Assignment / Reassignment Card (FR-021)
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
                                    imageVector = Icons.Default.Engineering,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Technician Assignment",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            val assignment = complaint.assignment
                            if (assignment != null) {
                                Text(
                                    text = assignment.technicianName ?: "Technician #${assignment.technicianId}",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Medium
                                )
                                if (!assignment.technicianEmail.isNullOrBlank()) {
                                    Text(
                                        text = assignment.technicianEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = "Assigned: ${formatApiDate(assignment.assignedAt)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Not assigned yet",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            if (uiState.canModifyWorkflow) {
                                Button(
                                    onClick = { showAssignDialog = true },
                                    enabled = !uiState.isMutating,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Engineering,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (assignment != null) "REASSIGN TECHNICIAN" else "ASSIGN TECHNICIAN"
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Completion Reports & Review Section (FR-025–FR-028)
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
                                    text = "Completion Reports & Review",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (uiState.completionReports.isEmpty()) {
                                Text(
                                    text = "No technician completion reports submitted yet.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                uiState.completionReports.forEachIndexed { index, report ->
                                    if (index > 0) {
                                        HorizontalDivider()
                                    }
                                    AdminCompletionReportItem(
                                        report = report,
                                        photoBytes = uiState.completionPhotoBytes[report.id],
                                        isLoadingPhoto = report.id in uiState.loadingCompletionPhotoIds
                                    )
                                }
                            }

                            if (uiState.canMarkCompleted) {
                                HorizontalDivider()
                                Text(
                                    text = "Review Pending Completion Report",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Button(
                                    onClick = { showApproveDialog = true },
                                    enabled = !uiState.isMutating,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "APPROVE & MARK COMPLETED")
                                }
                                OutlinedButton(
                                    onClick = { showReworkDialog = true },
                                    enabled = !uiState.isMutating,
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        contentColor = MaterialTheme.colorScheme.error
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Replay,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "REQUEST REWORK")
                                }
                            } else if (uiState.canModifyWorkflow) {
                                Text(
                                    text = "Approval and Rework actions become available once the assigned technician submits a pending completion report.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // 5. Administrative Management Actions (Edit, Close, Delete)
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
                                text = "Complaint Management Actions",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )

                            OutlinedButton(
                                onClick = { onEditClick(complaint.id) },
                                enabled = !uiState.isMutating,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Edit,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "EDIT COMPLAINT")
                            }

                            if (uiState.canModifyWorkflow) {
                                OutlinedButton(
                                    onClick = { showCloseDialog = true },
                                    enabled = !uiState.isMutating,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Block,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(text = "CLOSE COMPLAINT")
                                }
                            }

                            OutlinedButton(
                                onClick = { showDeleteDialog = true },
                                enabled = !uiState.isMutating,
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = MaterialTheme.colorScheme.error
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = "DELETE COMPLAINT")
                            }
                        }
                    }
                }

                // 6. Status History Card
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
                                    AdminStatusHistoryRow(entry = entry)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminCompletionReportItem(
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
                text = report.technicianName ?: "Technician #${report.technicianId}",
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
            contentDescription = "Completion report photo"
        )

        Text(
            text = "Submitted: ${formatApiDate(report.submittedAt)}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (!report.reviewRemark.isNullOrBlank()) {
            val reviewerSuffix = report.reviewedByAdminName?.let { " ($it)" }.orEmpty()
            Text(
                text = "Admin Review$reviewerSuffix: ${report.reviewRemark}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun AdminStatusHistoryRow(entry: ComplaintStatusHistory) {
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

@Composable
private fun AssignTechnicianDialog(
    technicians: List<User>,
    currentTechnicianId: Int?,
    isLoadingTechnicians: Boolean,
    onRefreshTechnicians: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selectedTechId by remember(currentTechnicianId, technicians) {
        mutableStateOf(
            currentTechnicianId?.takeIf { id -> technicians.any { it.id == id } }
                ?: technicians.firstOrNull()?.id
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (currentTechnicianId != null) "Reassign Technician" else "Assign Technician"
                )
                IconButton(onClick = onRefreshTechnicians, enabled = !isLoadingTechnicians) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh technicians"
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Select an active Technician to handle this complaint.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (isLoadingTechnicians) {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
                if (technicians.isEmpty()) {
                    Text(
                        text = "No active Technician accounts are currently available. Create or activate a Technician under Users first.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(technicians, key = { it.id }) { tech ->
                            val isCurrent = tech.id == currentTechnicianId
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTechId = tech.id }
                                    .padding(vertical = 6.dp)
                            ) {
                                RadioButton(
                                    selected = selectedTechId == tech.id,
                                    onClick = { selectedTechId = tech.id }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isCurrent) "${tech.name} (Current)" else tech.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        text = tech.email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { selectedTechId?.let(onConfirm) },
                enabled = selectedTechId != null && !isLoadingTechnicians
            ) {
                Text(text = "CONFIRM ASSIGNMENT")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "CANCEL")
            }
        }
    )
}

@Composable
private fun ApproveCompletionDialog(
    complaintTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var remark by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = "Approve & Mark Completed") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Approving the pending completion report will mark \"$complaintTitle\" as Completed (terminal). This cannot be reopened.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = remark,
                    onValueChange = { remark = it },
                    label = { Text("Approval Remark (Optional)") },
                    placeholder = { Text("e.g., Verified repaired and functioning.") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(remark.trim().takeIf { it.isNotEmpty() }) }) {
                Text(text = "MARK AS COMPLETED")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "CANCEL")
            }
        }
    )
}

@Composable
private fun MandatoryRemarkDialog(
    title: String,
    description: String,
    remarkLabel: String,
    remarkPlaceholder: String,
    confirmLabel: String,
    validator: (String) -> String?,
    isDestructive: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var remark by remember { mutableStateOf("") }
    var remarkError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(text = title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = remark,
                    onValueChange = {
                        remark = it
                        remarkError = null
                    },
                    label = { Text(remarkLabel) },
                    placeholder = { Text(remarkPlaceholder) },
                    minLines = 3,
                    maxLines = 5,
                    isError = remarkError != null,
                    supportingText = remarkError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val error = validator(remark)
                    if (error != null) {
                        remarkError = error
                    } else {
                        onConfirm(remark.trim())
                    }
                },
                colors = if (isDestructive) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                } else {
                    ButtonDefaults.buttonColors()
                }
            ) {
                Text(text = confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(text = "CANCEL")
            }
        }
    )
}
