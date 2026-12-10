package com.sazconf.campusfix.feature.reporter

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.sazconf.campusfix.data.repository.CategoryRepositoryImpl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitComplaintScreen(
    userId: Int,
    draftId: Long?,
    viewModel: SubmitComplaintViewModel,
    onDraftSaved: () -> Unit,
    onComplaintSubmitted: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()
    val scrollState = rememberScrollState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.attachPhotoFromUri(uri)
        }
    }

    LaunchedEffect(userId, draftId) {
        viewModel.initialize(userId = userId, draftId = draftId)
    }

    LaunchedEffect(uiState.completedAction) {
        when (uiState.completedAction) {
            SubmitCompletedAction.DRAFT_SAVED -> {
                viewModel.consumeCompletion()
                onDraftSaved()
            }
            SubmitCompletedAction.COMPLAINT_SUBMITTED -> {
                viewModel.consumeCompletion()
                onComplaintSubmitted()
            }
            null -> Unit
        }
    }

    val screenTitle = if (uiState.editingDraftId != null) "Edit Draft" else "Submit Complaint"
    val formEnabled = !uiState.isBusy && !uiState.isNewDraftBlockedWithoutCategories

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = screenTitle) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            viewModel.discardUnsavedPhoto()
                            onCancel()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    navigationIconContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding()
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (uiState.isLoadingCategories || uiState.isLoadingDraft) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            // FR-015 pre-sync offline guard banner
            if (uiState.isNewDraftBlockedWithoutCategories) {
                ReporterErrorBanner(
                    message = uiState.categoriesUnavailableMessage
                        ?: CategoryRepositoryImpl.OFFLINE_NO_CACHE_MESSAGE,
                    onRetry = viewModel::retryLoadCategories
                )
            } else if (uiState.isCategoriesFromCache && uiState.categories.isNotEmpty()) {
                ReporterInfoBanner(
                    message = "Showing locally cached complaint categories. You can save drafts offline and submit once connected."
                )
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                ReporterErrorBanner(message = uiState.errorMessage!!)
            }

            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Complaint Title") },
                placeholder = { Text("e.g., Broken Classroom Light") },
                singleLine = true,
                enabled = formEnabled,
                isError = uiState.titleError != null,
                supportingText = uiState.titleError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            CategoryDropdownField(
                label = "Category (Required)",
                categories = uiState.categories,
                selectedCategoryId = uiState.selectedCategoryId,
                selectedFallbackName = uiState.selectedCategoryName,
                placeholder = "Select Category",
                isError = uiState.categoryError != null,
                supportingError = uiState.categoryError,
                enabled = formEnabled && uiState.categories.isNotEmpty(),
                onCategorySelected = { category ->
                    if (category != null) {
                        viewModel.onCategorySelected(category)
                    }
                },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.description,
                onValueChange = viewModel::onDescriptionChange,
                label = { Text("Description") },
                placeholder = { Text("Describe the facility problem clearly...") },
                minLines = 4,
                maxLines = 7,
                enabled = formEnabled,
                isError = uiState.descriptionError != null,
                supportingText = uiState.descriptionError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = uiState.location,
                onValueChange = viewModel::onLocationChange,
                label = { Text("Location (Enter Manually)") },
                placeholder = { Text("e.g., Building A - Room 101") },
                singleLine = true,
                enabled = formEnabled,
                isError = uiState.locationError != null,
                supportingText = uiState.locationError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            // Optional Photo Attachment Section
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "Attach Photo (Optional)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Supported formats: JPEG, PNG, or WebP (max 5 MB).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (uiState.isProcessingPhoto) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp
                            )
                            Text(
                                text = "Validating and saving photo locally...",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }

                    if (!uiState.photoPath.isNullOrBlank()) {
                        PhotoPreviewFromFile(
                            filePath = uiState.photoPath!!,
                            contentDescription = "Selected complaint photo"
                        )
                    } else if (!uiState.isProcessingPhoto) {
                        Text(
                            text = "No photo selected",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (!uiState.photoError.isNullOrBlank()) {
                        Text(
                            text = uiState.photoError!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = formEnabled,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddPhotoAlternate,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (uiState.photoPath.isNullOrBlank()) "SELECT PHOTO" else "CHANGE PHOTO"
                            )
                        }

                        if (!uiState.photoPath.isNullOrBlank()) {
                            OutlinedButton(
                                onClick = viewModel::removePhoto,
                                enabled = formEnabled,
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.DeleteOutline,
                                    contentDescription = "Remove photo",
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "REMOVE")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            // Primary Action Buttons
            OutlinedButton(
                onClick = { viewModel.saveAsDraft(userId) },
                enabled = formEnabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (uiState.isSavingDraft) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.editingDraftId != null) "UPDATE DRAFT" else "SAVE AS DRAFT"
                    )
                }
            }

            Button(
                onClick = { viewModel.submitComplaint(userId) },
                enabled = formEnabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Send,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "SUBMIT COMPLAINT")
                }
            }

            TextButton(
                onClick = {
                    viewModel.discardUnsavedPhoto()
                    onCancel()
                },
                enabled = !uiState.isSavingDraft && !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "CANCEL")
            }
        }
    }
}
