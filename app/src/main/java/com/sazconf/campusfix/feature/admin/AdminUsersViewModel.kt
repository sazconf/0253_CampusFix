package com.sazconf.campusfix.feature.admin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.UserRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminUsersUiState(
    val isLoading: Boolean = false,
    val users: List<User> = emptyList(),
    val searchQuery: String = "",
    val selectedRoleFilter: UserRole? = null,
    val mutatingUserId: Int? = null,
    val isSavingForm: Boolean = false,
    val formErrorMessage: String? = null,
    val errorMessage: String? = null,
    val infoMessage: String? = null,
    val lastSavedNonce: Int = 0
) {
    val hasActiveFilters: Boolean
        get() = searchQuery.isNotBlank() || selectedRoleFilter != null
}

class AdminUsersViewModel(
    private val userRepository: UserRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdminUsersUiState())
    val uiState: StateFlow<AdminUsersUiState> = _uiState.asStateFlow()

    fun loadUsers() {
        val current = _uiState.value
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            when (
                val result = userRepository.getUsers(
                    search = current.searchQuery,
                    role = current.selectedRoleFilter,
                    page = 1,
                    perPage = 100
                )
            ) {
                is Resource.Success -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            users = result.data.orEmpty(),
                            errorMessage = null
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = result.message ?: "Failed to load users."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun applySearch() {
        loadUsers()
    }

    fun onRoleFilterSelected(role: UserRole?) {
        if (role == UserRole.ADMIN) return
        _uiState.update { it.copy(selectedRoleFilter = role) }
        loadUsers()
    }

    fun clearFilters() {
        _uiState.update { it.copy(searchQuery = "", selectedRoleFilter = null) }
        loadUsers()
    }

    fun createUser(
        name: String,
        email: String,
        password: String,
        role: UserRole
    ) {
        val validationError = AdminValidator.validateName(name)
            ?: AdminValidator.validateEmail(email)
            ?: AdminValidator.validateNewUserPassword(password)
            ?: AdminValidator.validateManagedRole(role)

        if (validationError != null) {
            _uiState.update { it.copy(formErrorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingForm = true, formErrorMessage = null, errorMessage = null, infoMessage = null)
            }
            when (
                val result = userRepository.createUser(
                    name = name.trim(),
                    email = email.trim(),
                    password = password,
                    role = role
                )
            ) {
                is Resource.Success -> {
                    val created = result.data
                    _uiState.update { state ->
                        state.copy(
                            isSavingForm = false,
                            formErrorMessage = null,
                            infoMessage = "Created ${created?.role?.displayName ?: role.displayName} account for ${created?.name ?: name.trim()}.",
                            lastSavedNonce = state.lastSavedNonce + 1
                        )
                    }
                    loadUsers()
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isSavingForm = false,
                            formErrorMessage = result.message ?: "Failed to create user."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun updateUser(
        userId: Int,
        name: String,
        email: String,
        role: UserRole
    ) {
        val validationError = AdminValidator.validateName(name)
            ?: AdminValidator.validateEmail(email)
            ?: AdminValidator.validateManagedRole(role)

        if (validationError != null) {
            _uiState.update { it.copy(formErrorMessage = validationError) }
            return
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(isSavingForm = true, formErrorMessage = null, errorMessage = null, infoMessage = null)
            }
            when (
                val result = userRepository.updateUser(
                    userId = userId,
                    name = name.trim(),
                    email = email.trim(),
                    role = role
                )
            ) {
                is Resource.Success -> {
                    val updated = result.data
                    _uiState.update { state ->
                        state.copy(
                            isSavingForm = false,
                            formErrorMessage = null,
                            users = if (updated != null) {
                                state.users.map { if (it.id == updated.id) updated else it }
                            } else {
                                state.users
                            },
                            infoMessage = "Updated account for ${updated?.name ?: name.trim()}.",
                            lastSavedNonce = state.lastSavedNonce + 1
                        )
                    }
                    loadUsers()
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            isSavingForm = false,
                            formErrorMessage = result.message ?: "Failed to update user."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun toggleUserActiveStatus(user: User) {
        val nextActive = !user.isActive
        viewModelScope.launch {
            _uiState.update {
                it.copy(mutatingUserId = user.id, errorMessage = null, infoMessage = null)
            }
            when (val result = userRepository.updateUserStatus(user.id, nextActive)) {
                is Resource.Success -> {
                    val updated = result.data ?: user.copy(isActive = nextActive)
                    val message = if (nextActive) {
                        "${updated.name} has been reactivated."
                    } else {
                        "${updated.name} has been disabled and all active tokens were revoked."
                    }
                    _uiState.update { state ->
                        state.copy(
                            mutatingUserId = null,
                            users = state.users.map { if (it.id == updated.id) updated else it },
                            infoMessage = message
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            mutatingUserId = null,
                            errorMessage = result.message ?: "Failed to update user status."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun softDeleteUser(user: User) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(mutatingUserId = user.id, errorMessage = null, infoMessage = null)
            }
            when (val result = userRepository.softDeleteUser(user.id)) {
                is Resource.Success -> {
                    _uiState.update { state ->
                        state.copy(
                            mutatingUserId = null,
                            users = state.users.filterNot { it.id == user.id },
                            infoMessage = "${user.name} was soft-deleted. Active tokens revoked and email permanently reserved."
                        )
                    }
                }
                is Resource.Error -> {
                    _uiState.update {
                        it.copy(
                            mutatingUserId = null,
                            errorMessage = result.message ?: "Failed to delete user."
                        )
                    }
                }
                is Resource.Loading -> Unit
            }
        }
    }

    fun clearFormError() {
        _uiState.update { it.copy(formErrorMessage = null) }
    }

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    companion object {
        fun factory(
            userRepository: UserRepository
        ): ViewModelProvider.Factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminUsersViewModel(userRepository = userRepository) as T
            }
        }
    }
}
