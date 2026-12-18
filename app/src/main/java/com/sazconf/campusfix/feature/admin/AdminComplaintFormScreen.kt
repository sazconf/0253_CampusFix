package com.sazconf.campusfix.feature.admin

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
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DeleteOutline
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
import com.sazconf.campusfix.feature.reporter.CategoryDropdownField
import com.sazconf.campusfix.feature.reporter.PhotoPreviewFromBytes
import com.sazconf.campusfix.feature.reporter.PhotoPreviewFromFile
import com.sazconf.campusfix.feature.reporter.ReporterErrorBanner
import com.sazconf.campusfix.feature.reporter.ReporterInfoBanner

/**
 * Admin Create / Edit Complaint screen matching 03_Admin_Wireframes.puml & FR-020.
 * Create mode supports optional photo attachment without requiring a Reporter.
 * Edit mode updates title, category, description, and location via PATCH /complaints/{id}.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminComplaintFormScreen(
    complaintId: Int?,
    viewModel: AdminComplaintFormViewModel,
    onSaved: () -> Unit,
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

    LaunchedEffect(complaintId) {
        viewModel.initialize(complaintId)
    }

    LaunchedEffect(uiState.completedAction) {
        if (uiState.completedAction != null) {
            viewModel.consumeCompletion()
            onSaved()
        }
    }

    val screenTitle = if (uiState.isEditMode) "Edit Complaint" else "Create Complaint"
    val formEnabled = !uiState.isBusy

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
            if (uiState.isLoadingCategories || uiState.isLoadingComplaint) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (!uiState.isEditMode) {
                ReporterInfoBanner(
                    message = "Admin-created complaints do not require a Reporter account and start in Under Review status."
                )
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                ReporterErrorBanner(message = uiState.errorMessage!!)
            }

            OutlinedTextField(
                value = uiState.title,
                onValueChange = viewModel::onTitleChange,
                label = { Text("Complaint Title") },
                placeholder = { Text("e.g., Broken Air Conditioner") },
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
                placeholder = { Text("Describe the campus facility issue clearly...") },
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
                placeholder = { Text("e.g., Building B - Lab 204") },
                singleLine = true,
                enabled = formEnabled,
                isError = uiState.locationError != null,
                supportingText = uiState.locationError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            // Photo section: attach optional photo in Create mode, preview existing photo in Edit mode
            if (!uiState.isEditMode) {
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
                                    text = "Validating selected photo...",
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
            } else if (uiState.existingHasPhoto) {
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Attached Photo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        PhotoPreviewFromBytes(
                            bytes = uiState.existingPhotoBytes,
                            isLoading = uiState.isLoadingExistingPhoto,
                            errorMessage = "Existing photo preview unavailable",
                            contentDescription = "Existing complaint photo"
                        )
                        Text(
                            text = "Existing attached photo is preserved when updating complaint details.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = viewModel::saveComplaint,
                enabled = formEnabled,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (uiState.isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (uiState.isEditMode) "SAVE CHANGES" else "CREATE COMPLAINT"
                    )
                }
            }

            TextButton(
                onClick = {
                    viewModel.discardUnsavedPhoto()
                    onCancel()
                },
                enabled = !uiState.isSaving,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "CANCEL")
            }
        }
    }
}
