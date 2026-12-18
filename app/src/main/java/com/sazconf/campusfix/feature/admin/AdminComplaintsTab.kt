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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sazconf.campusfix.domain.model.Complaint
import com.sazconf.campusfix.domain.model.ComplaintStatus
import com.sazconf.campusfix.feature.reporter.CategoryDropdownField
import com.sazconf.campusfix.feature.reporter.ComplaintStatusBadge
import com.sazconf.campusfix.feature.reporter.ReporterEmptyState
import com.sazconf.campusfix.feature.reporter.ReporterErrorBanner
import com.sazconf.campusfix.feature.reporter.ReporterInfoBanner
import com.sazconf.campusfix.feature.reporter.StatusFilterDropdown

/**
 * Admin Complaint Management list matching 03_Admin_Wireframes.puml and FR-020:
 * combined AND search/status/category filtering, create, view, edit, and confirmed hard delete.
 */
@Composable
fun AdminComplaintsTab(
    uiState: AdminComplaintsUiState,
    onSearchQueryChange: (String) -> Unit,
    onApplySearch: () -> Unit,
    onStatusSelected: (ComplaintStatus?) -> Unit,
    onCategorySelected: (Int?) -> Unit,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit,
    onCreateComplaintClick: () -> Unit,
    onViewComplaintClick: (Int) -> Unit,
    onEditComplaintClick: (Int) -> Unit,
    onDeleteComplaintConfirmed: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    var pendingDeleteComplaint by remember { mutableStateOf<Complaint?>(null) }

    pendingDeleteComplaint?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteComplaint = null },
            title = { Text(text = "Delete Complaint Permanently?") },
            text = {
                Text(
                    text = "Are you sure you want to permanently delete #${target.id} \"${target.title}\"? " +
                        "This action cannot be undone and will remove its assignment, completion reports, status history, and attached photos."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteComplaint = null
                        onDeleteComplaintConfirmed(target.id)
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
                TextButton(onClick = { pendingDeleteComplaint = null }) {
                    Text(text = "CANCEL")
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Complaint Management",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Search, filter (AND), triage, and manage all campus complaints.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, enabled = !uiState.isLoading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh complaints"
                    )
                }
            }
        }

        // Create Complaint primary CTA
        item {
            Button(
                onClick = onCreateComplaintClick,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "+ CREATE COMPLAINT")
            }
        }

        // Combined AND Search + Status + Category Filters
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search complaints") },
                    placeholder = { Text("Title, description, location, or category...") },
                    leadingIcon = {
                        Icon(imageVector = Icons.Default.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (uiState.searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onSearchQueryChange("")
                                    onApplySearch()
                                }
                            ) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onApplySearch() }),
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    StatusFilterDropdown(
                        selectedStatus = uiState.selectedStatus,
                        onStatusSelected = onStatusSelected,
                        modifier = Modifier.weight(1f)
                    )
                    CategoryDropdownField(
                        label = "Category",
                        categories = uiState.categories,
                        selectedCategoryId = uiState.selectedCategoryId,
                        includeAllOption = true,
                        allOptionLabel = "All Categories",
                        onCategorySelected = { category -> onCategorySelected(category?.id) },
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedButton(
                        onClick = onApplySearch,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "SEARCH")
                    }
                    if (uiState.hasActiveFilters) {
                        TextButton(
                            onClick = onClearFilters,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(text = "CLEAR FILTERS")
                        }
                    }
                }
            }
        }

        if (uiState.isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (!uiState.infoMessage.isNullOrBlank()) {
            item { ReporterInfoBanner(message = uiState.infoMessage) }
        }

        if (!uiState.errorMessage.isNullOrBlank()) {
            item {
                ReporterErrorBanner(
                    message = uiState.errorMessage,
                    onRetry = onRefresh
                )
            }
        }

        if (uiState.complaints.isEmpty() && !uiState.isLoading) {
            item {
                ReporterEmptyState(
                    icon = Icons.AutoMirrored.Filled.Assignment,
                    title = if (uiState.hasActiveFilters) "No matching complaints" else "No complaints yet",
                    subtitle = if (uiState.hasActiveFilters) {
                        "Try adjusting your keyword, status, or category filter."
                    } else {
                        "Create a campus maintenance complaint or wait for reporters to submit issues."
                    },
                    actionLabel = if (uiState.hasActiveFilters) "Clear Filters" else "Create Complaint",
                    onAction = if (uiState.hasActiveFilters) onClearFilters else onCreateComplaintClick
                )
            }
        } else {
            items(
                items = uiState.complaints,
                key = { it.id }
            ) { complaint ->
                AdminComplaintItemCard(
                    complaint = complaint,
                    isDeleting = uiState.deletingComplaintId == complaint.id,
                    onViewClick = { onViewComplaintClick(complaint.id) },
                    onEditClick = { onEditComplaintClick(complaint.id) },
                    onDeleteClick = { pendingDeleteComplaint = complaint }
                )
            }
        }
    }
}

@Composable
private fun AdminComplaintItemCard(
    complaint: Complaint,
    isDeleting: Boolean,
    onViewClick: () -> Unit,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val reporterLabel = complaint.reporterName?.takeIf { it.isNotBlank() }
        ?: if (complaint.reporterId == null) "Admin-created" else "Reporter #${complaint.reporterId}"

    Card(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = !isDeleting, onClick = onViewClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "#${complaint.id} · ${complaint.title}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                ComplaintStatusBadge(status = complaint.status)
            }

            Text(
                text = "Category: ${complaint.categoryName}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Reporter: $reporterLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = complaint.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            complaint.assignment?.let { assignment ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Engineering,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Technician: ${assignment.technicianName ?: "Technician #${assignment.technicianId}"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onViewClick,
                    enabled = !isDeleting,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Visibility,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "VIEW", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onEditClick,
                    enabled = !isDeleting,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(text = "EDIT", maxLines = 1)
                }

                OutlinedButton(
                    onClick = onDeleteClick,
                    enabled = !isDeleting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "DELETE", maxLines = 1)
                    }
                }
            }
        }
    }
}
