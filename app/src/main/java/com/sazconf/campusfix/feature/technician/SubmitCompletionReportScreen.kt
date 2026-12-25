package com.sazconf.campusfix.feature.technician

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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import com.sazconf.campusfix.feature.reporter.PhotoPreviewFromFile
import com.sazconf.campusfix.feature.reporter.ReporterErrorBanner
import com.sazconf.campusfix.feature.reporter.ReporterInfoBanner

/**
 * Technician Submit Completion Report screen matching 04_Technician_Wireframes.puml and FR-024:
 * requires both a valid completion photo (JPEG/PNG/WebP <= 5 MB) and a non-empty remark.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubmitCompletionReportScreen(
    complaintId: Int,
    complaintTitle: String,
    viewModel: SubmitCompletionReportViewModel,
    onSubmitted: (complaintId: Int, complaintTitle: String) -> Unit,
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

    LaunchedEffect(complaintId, complaintTitle) {
        viewModel.initialize(complaintId = complaintId, complaintTitle = complaintTitle)
    }

    LaunchedEffect(uiState.submittedReport) {
        if (uiState.submittedReport != null) {
            viewModel.consumeSubmission()
            onSubmitted(complaintId, complaintTitle)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = "Submit Completion Report") },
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
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "Complaint #$complaintId",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = complaintTitle.ifBlank { "Assigned Maintenance Task #$complaintId" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
            }

            if (!uiState.errorMessage.isNullOrBlank()) {
                ReporterErrorBanner(message = uiState.errorMessage!!)
            }

            // Mandatory Completion Photo Card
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
                        text = "Completion Photo (Required)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Supported formats: JPEG, PNG, or WebP (max 5 MB). Stored privately on the server and served via authenticated API endpoints.",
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
                            contentDescription = "Selected completion proof photo"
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
                            enabled = !uiState.isBusy,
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
                                enabled = !uiState.isBusy,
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

            // Mandatory Completion Remark
            OutlinedTextField(
                value = uiState.remark,
                onValueChange = viewModel::onRemarkChange,
                label = { Text("Completion Remark (Required)") },
                placeholder = { Text("Describe the repair performed and parts replaced...") },
                minLines = 4,
                maxLines = 7,
                enabled = !uiState.isBusy,
                isError = uiState.remarkError != null,
                supportingText = uiState.remarkError?.let { { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            ReporterInfoBanner(
                message = "Ensure the photo clearly shows the completed maintenance work. Submitting a report preserves history and keeps status as Assigned - In Progress until Administrator review."
            )

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = viewModel::submitReport,
                enabled = !uiState.isBusy,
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
                    Text(text = "SUBMIT REPORT")
                }
            }

            TextButton(
                onClick = {
                    viewModel.discardUnsavedPhoto()
                    onCancel()
                },
                enabled = !uiState.isSubmitting,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = "CANCEL")
            }
        }
    }
}
