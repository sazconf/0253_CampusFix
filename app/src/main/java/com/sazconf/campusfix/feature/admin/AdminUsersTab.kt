package com.sazconf.campusfix.feature.admin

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
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.feature.reporter.ReporterEmptyState
import com.sazconf.campusfix.feature.reporter.ReporterErrorBanner
import com.sazconf.campusfix.feature.reporter.ReporterInfoBanner

/**
 * Admin User Management screen matching 03_Admin_Wireframes.puml and FR-008–FR-012.
 * Strictly manages REPORTER and TECHNICIAN accounts only (no ADMIN creation or promotion).
 */
@Composable
fun AdminUsersTab(
    uiState: AdminUsersUiState,
    onSearchQueryChange: (String) -> Unit,
    onApplySearch: () -> Unit,
    onRoleFilterSelected: (UserRole?) -> Unit,
    onClearFilters: () -> Unit,
    onRefresh: () -> Unit,
    onCreateUser: (name: String, email: String, password: String, role: UserRole) -> Unit,
    onUpdateUser: (userId: Int, name: String, email: String, role: UserRole) -> Unit,
    onToggleUserStatusConfirmed: (User) -> Unit,
    onSoftDeleteUserConfirmed: (User) -> Unit,
    onClearFormError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<User?>(null) }
    var pendingStatusToggleUser by remember { mutableStateOf<User?>(null) }
    var pendingDeleteUser by remember { mutableStateOf<User?>(null) }

    // Close create/edit modal automatically once ViewModel confirms save success
    LaunchedEffect(uiState.lastSavedNonce) {
        if (uiState.lastSavedNonce > 0) {
            showCreateDialog = false
            editingUser = null
        }
    }

    if (showCreateDialog) {
        ManagedUserFormDialog(
            editingUser = null,
            isSaving = uiState.isSavingForm,
            serverErrorMessage = uiState.formErrorMessage,
            onDismiss = {
                if (!uiState.isSavingForm) {
                    onClearFormError()
                    showCreateDialog = false
                }
            },
            onSubmitCreate = { name, email, password, role ->
                onCreateUser(name, email, password, role)
            },
            onSubmitEdit = { _, _, _, _ -> }
        )
    }

    editingUser?.let { target ->
        ManagedUserFormDialog(
            editingUser = target,
            isSaving = uiState.isSavingForm,
            serverErrorMessage = uiState.formErrorMessage,
            onDismiss = {
                if (!uiState.isSavingForm) {
                    onClearFormError()
                    editingUser = null
                }
            },
            onSubmitCreate = { _, _, _, _ -> },
            onSubmitEdit = { userId, name, email, role ->
                onUpdateUser(userId, name, email, role)
            }
        )
    }

    pendingStatusToggleUser?.let { target ->
        val disabling = target.isActive
        AlertDialog(
            onDismissRequest = { pendingStatusToggleUser = null },
            title = {
                Text(text = if (disabling) "Disable User Account?" else "Reactivate User Account?")
            },
            text = {
                Text(
                    text = if (disabling) {
                        "Disabling ${target.name} (${target.email}) will immediately revoke all active tokens and block login until reactivated."
                    } else {
                        "Reactivating ${target.name} (${target.email}) will allow them to sign in again."
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingStatusToggleUser = null
                        onToggleUserStatusConfirmed(target)
                    },
                    colors = if (disabling) {
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = MaterialTheme.colorScheme.onError
                        )
                    } else {
                        ButtonDefaults.buttonColors()
                    }
                ) {
                    Text(text = if (disabling) "DISABLE" else "ACTIVATE")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingStatusToggleUser = null }) {
                    Text(text = "CANCEL")
                }
            }
        )
    }

    pendingDeleteUser?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDeleteUser = null },
            title = { Text(text = "Soft Delete User?") },
            text = {
                Text(
                    text = "Are you sure you want to soft-delete ${target.name} (${target.email})? " +
                        "All active tokens will be revoked and their email address will be permanently reserved."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingDeleteUser = null
                        onSoftDeleteUserConfirmed(target)
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) {
                    Text(text = "SOFT DELETE")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteUser = null }) {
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
                        text = "User Management",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Manage Reporter and Technician accounts only (Admin accounts excluded).",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onRefresh, enabled = !uiState.isLoading) {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = "Refresh users"
                    )
                }
            }
        }

        // Create User CTA
        item {
            Button(
                onClick = {
                    onClearFormError()
                    showCreateDialog = true
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PersonAdd,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "+ CREATE USER")
            }
        }

        // Search & Role Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = onSearchQueryChange,
                    label = { Text("Search users") },
                    placeholder = { Text("Search by name or email...") },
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
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    ManagedRoleFilterDropdown(
                        selectedRole = uiState.selectedRoleFilter,
                        onRoleSelected = onRoleFilterSelected,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = onApplySearch,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Text(text = "SEARCH")
                    }
                }

                if (uiState.hasActiveFilters) {
                    TextButton(onClick = onClearFilters) {
                        Text(text = "CLEAR FILTERS")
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

        if (uiState.users.isEmpty() && !uiState.isLoading) {
            item {
                ReporterEmptyState(
                    icon = Icons.Default.Group,
                    title = if (uiState.hasActiveFilters) "No matching users" else "No managed users yet",
                    subtitle = if (uiState.hasActiveFilters) {
                        "Try clearing your search keyword or role filter."
                    } else {
                        "Create a Reporter or Technician account to get started."
                    },
                    actionLabel = if (uiState.hasActiveFilters) "Clear Filters" else "Create User",
                    onAction = if (uiState.hasActiveFilters) {
                        onClearFilters
                    } else {
                        {
                            onClearFormError()
                            showCreateDialog = true
                        }
                    }
                )
            }
        } else {
            items(
                items = uiState.users,
                key = { it.id }
            ) { managedUser ->
                ManagedUserCard(
                    user = managedUser,
                    isMutating = uiState.mutatingUserId == managedUser.id,
                    onEditClick = {
                        onClearFormError()
                        editingUser = managedUser
                    },
                    onToggleStatusClick = { pendingStatusToggleUser = managedUser },
                    onSoftDeleteClick = { pendingDeleteUser = managedUser }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ManagedRoleFilterDropdown(
    selectedRole: UserRole?,
    onRoleSelected: (UserRole?) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = selectedRole?.displayName ?: "All Roles",
            onValueChange = {},
            readOnly = true,
            label = { Text("Filter by Role") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            singleLine = true,
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
        )

        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("All Roles") },
                onClick = {
                    expanded = false
                    onRoleSelected(null)
                }
            )
            AdminValidator.MANAGED_ROLES.forEach { role ->
                DropdownMenuItem(
                    text = { Text(role.displayName) },
                    onClick = {
                        expanded = false
                        onRoleSelected(role)
                    }
                )
            }
        }
    }
}

@Composable
private fun ManagedUserCard(
    user: User,
    isMutating: Boolean,
    onEditClick: () -> Unit,
    onToggleStatusClick: () -> Unit,
    onSoftDeleteClick: () -> Unit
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = user.email,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                UserRoleBadge(role = user.role)
                UserActiveBadge(isActive = user.isActive)
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onEditClick,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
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
                    onClick = onToggleStatusClick,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1.1f)
                ) {
                    if (isMutating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (user.isActive) Icons.Default.Block else Icons.Default.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (user.isActive) "DISABLE" else "ACTIVATE",
                            maxLines = 1
                        )
                    }
                }

                OutlinedButton(
                    onClick = onSoftDeleteClick,
                    enabled = !isMutating,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                    modifier = Modifier.weight(1f)
                ) {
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

@Composable
private fun UserRoleBadge(role: UserRole) {
    val (container, content) = when (role) {
        UserRole.REPORTER -> Color(0xFFD1E4FF) to Color(0xFF00497D)
        UserRole.TECHNICIAN -> Color(0xFFE8DEF8) to Color(0xFF4A148C)
        UserRole.ADMIN -> Color(0xFFFDE2E1) to Color(0xFF9B1C1C)
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container
    ) {
        Text(
            text = role.displayName,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun UserActiveBadge(isActive: Boolean) {
    val (container, content) = if (isActive) {
        Color(0xFFD4F5DD) to Color(0xFF145A32)
    } else {
        Color(0xFFE5E7EB) to Color(0xFF374151)
    }

    Surface(
        shape = RoundedCornerShape(8.dp),
        color = container
    ) {
        Text(
            text = if (isActive) "Active" else "Disabled",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = content,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun ManagedUserFormDialog(
    editingUser: User?,
    isSaving: Boolean,
    serverErrorMessage: String?,
    onDismiss: () -> Unit,
    onSubmitCreate: (name: String, email: String, password: String, role: UserRole) -> Unit,
    onSubmitEdit: (userId: Int, name: String, email: String, role: UserRole) -> Unit
) {
    val isEdit = editingUser != null
    var name by remember(editingUser) { mutableStateOf(editingUser?.name.orEmpty()) }
    var email by remember(editingUser) { mutableStateOf(editingUser?.email.orEmpty()) }
    var password by remember(editingUser) { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var selectedRole by remember(editingUser) {
        mutableStateOf(
            editingUser?.role?.takeIf { it in AdminValidator.MANAGED_ROLES } ?: UserRole.REPORTER
        )
    }

    var nameError by remember { mutableStateOf<String?>(null) }
    var emailError by remember { mutableStateOf<String?>(null) }
    var passwordError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = if (isEdit) "Edit User Account" else "Create User Account")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = if (isEdit) {
                        "Update user details or switch role between Reporter and Technician."
                    } else {
                        "Create a Reporter or Technician account. Admin accounts cannot be created here."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (!serverErrorMessage.isNullOrBlank()) {
                    Text(
                        text = serverErrorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        nameError = null
                    },
                    label = { Text("Full Name") },
                    singleLine = true,
                    enabled = !isSaving,
                    isError = nameError != null,
                    supportingText = nameError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        email = it
                        emailError = null
                    },
                    label = { Text("Email Address") },
                    singleLine = true,
                    enabled = !isSaving,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    isError = emailError != null,
                    supportingText = emailError?.let { { Text(it) } },
                    modifier = Modifier.fillMaxWidth()
                )

                if (!isEdit) {
                    OutlinedTextField(
                        value = password,
                        onValueChange = {
                            password = it
                            passwordError = null
                        },
                        label = { Text("Password (min 8 chars)") },
                        singleLine = true,
                        enabled = !isSaving,
                        visualTransformation = if (passwordVisible) {
                            VisualTransformation.None
                        } else {
                            PasswordVisualTransformation()
                        },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) {
                                        Icons.Default.VisibilityOff
                                    } else {
                                        Icons.Default.Visibility
                                    },
                                    contentDescription = if (passwordVisible) "Hide password" else "Show password"
                                )
                            }
                        },
                        isError = passwordError != null,
                        supportingText = passwordError?.let { { Text(it) } },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Role (Reporter or Technician only)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        AdminValidator.MANAGED_ROLES.forEach { role ->
                            FilterChip(
                                selected = selectedRole == role,
                                onClick = { if (!isSaving) selectedRole = role },
                                label = { Text(role.displayName) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val nErr = AdminValidator.validateName(name)
                    val eErr = AdminValidator.validateEmail(email)
                    val pErr = if (isEdit) null else AdminValidator.validateNewUserPassword(password)
                    nameError = nErr
                    emailError = eErr
                    passwordError = pErr

                    if (nErr == null && eErr == null && pErr == null) {
                        if (editingUser != null) {
                            onSubmitEdit(editingUser.id, name.trim(), email.trim(), selectedRole)
                        } else {
                            onSubmitCreate(name.trim(), email.trim(), password, selectedRole)
                        }
                    }
                },
                enabled = !isSaving
            ) {
                if (isSaving) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                } else {
                    Text(text = if (isEdit) "SAVE CHANGES" else "CREATE USER")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text(text = "CANCEL")
            }
        }
    )
}
