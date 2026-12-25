package com.sazconf.campusfix.feature.reporter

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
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
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sazconf.campusfix.domain.model.ComplaintDraft

/**
 * Offline SQLite Draft Management screen matching 02_Reporter_Wireframes.puml,
 * FR-015, FR-016, FR-017, and OI-07 (per-user isolation).
 */
@Composable
fun DraftListTab(
    uiState: DraftListUiState,
    onSearchQueryChange: (String) -> Unit,
    onCreateDraftClick: () -> Unit,
    onEditDraftClick: (Long) -> Unit,
    onDeleteDraftConfirmed: (Long) -> Unit,
    onSubmitDraftClick: (Long) -> Unit,
    modifier: Modifier = Modifier,
    isOnline: Boolean = true,
    onSyncAllDraftsClick: () -> Unit = {}
) {
    var pendingDeleteDraft by remember { mutableStateOf<ComplaintDraft?>(null) }

    if (pendingDeleteDraft != null) {
        val draftToDelete = pendingDeleteDraft!!
        AlertDialog(
            onDismissRequest = { pendingDeleteDraft = null },
            title = { Text("Delete Draft?") },
            text = {
                Text("Are you sure you want to delete \"${draftToDelete.title}\"? Any locally saved photo attached to this draft will also be removed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingDeleteDraft = null
                        onDeleteDraftConfirmed(draftToDelete.id)
                    }
                ) {
                    Text("DELETE", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteDraft = null }) {
                    Text("CANCEL")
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
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("Search drafts by title, location, category...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Search drafts")
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "Clear search")
                        }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onCreateDraftClick,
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
                    Text(text = "CREATE NEW DRAFT")
                }

                if (uiState.drafts.isNotEmpty()) {
                    val canSyncAll = isOnline &&
                        !uiState.isSyncingAll &&
                        uiState.submittingDraftId == null &&
                        uiState.deletingDraftId == null
                    OutlinedButton(
                        onClick = onSyncAllDraftsClick,
                        enabled = canSyncAll,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                    ) {
                        if (uiState.isSyncingAll) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = "SYNCING DRAFTS...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.CloudUpload,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isOnline) {
                                    "SYNC ALL DRAFTS (${uiState.drafts.size})"
                                } else {
                                    "OFFLINE — CONNECT TO SYNC DRAFTS"
                                }
                            )
                        }
                    }
                }
            }
        }

        if (!uiState.hasCachedCategories) {
            item {
                ReporterInfoBanner(
                    message = "Existing saved drafts remain accessible offline. Creating a new draft offline requires previously synced complaint categories."
                )
            }
        }

        if (uiState.isLoading) {
            item { LinearProgressIndicator(modifier = Modifier.fillMaxWidth()) }
        }

        if (!uiState.errorMessage.isNullOrBlank()) {
            item { ReporterErrorBanner(message = uiState.errorMessage) }
        }

        if (!uiState.infoMessage.isNullOrBlank()) {
            item { ReporterInfoBanner(message = uiState.infoMessage) }
        }

        item {
            Text(
                text = "Saved Drafts (${uiState.drafts.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (uiState.drafts.isEmpty() && !uiState.isLoading) {
            item {
                ReporterEmptyState(
                    icon = Icons.Default.Drafts,
                    title = if (uiState.searchQuery.isBlank()) "No saved drafts" else "No matching drafts",
                    subtitle = if (uiState.searchQuery.isBlank()) {
                        "Save a complaint draft offline and submit it whenever you are ready."
                    } else {
                        "Try a different keyword to search your local drafts."
                    },
                    actionLabel = if (uiState.searchQuery.isBlank()) "Create New Draft" else null,
                    onAction = if (uiState.searchQuery.isBlank()) onCreateDraftClick else null
                )
            }
        } else {
            items(
                items = uiState.drafts,
                key = { it.id }
            ) { draft ->
                val isBusy = uiState.isSyncingAll ||
                    uiState.submittingDraftId != null ||
                    uiState.deletingDraftId != null
                DraftCard(
                    draft = draft,
                    isSubmitting = uiState.submittingDraftId == draft.id,
                    isDeleting = uiState.deletingDraftId == draft.id,
                    actionsEnabled = !isBusy,
                    onEditClick = { onEditDraftClick(draft.id) },
                    onDeleteClick = { pendingDeleteDraft = draft },
                    onSubmitClick = { onSubmitDraftClick(draft.id) }
                )
            }
        }
    }
}

@Composable
private fun DraftCard(
    draft: ComplaintDraft,
    isSubmitting: Boolean,
    isDeleting: Boolean,
    actionsEnabled: Boolean,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    onSubmitClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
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
                    text = draft.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (!draft.photoUri.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.PhotoCamera,
                                contentDescription = "Photo attached",
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Photo",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Text(
                text = "Category: ${draft.categoryName ?: "Category #${draft.categoryId}"}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Medium
            )

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = draft.location,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Last edited: ${formatDraftDate(draft.updatedAt)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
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
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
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

                Button(
                    onClick = onSubmitClick,
                    enabled = actionsEnabled,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(text = "SUBMIT", maxLines = 1)
                    }
                }
            }
        }
    }
}
