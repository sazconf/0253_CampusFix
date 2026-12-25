package com.sazconf.campusfix.feature.admin

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.sazconf.campusfix.core.ui.components.ConnectivityStatusBanner
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.feature.reporter.NotificationsTab
import com.sazconf.campusfix.feature.reporter.NotificationsViewModel

/**
 * Full 5-tab Admin shell (Dashboard, Complaints, Users, Notifications, Account)
 * matching 03_Admin_Wireframes.puml.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboardScreen(
    user: User,
    isLoggingOut: Boolean,
    dashboardViewModel: AdminDashboardViewModel,
    complaintsViewModel: AdminComplaintsViewModel,
    usersViewModel: AdminUsersViewModel,
    notificationsViewModel: NotificationsViewModel,
    requestedTab: AdminTab? = null,
    refreshSignal: Int = 0,
    onRequestedTabConsumed: () -> Unit = {},
    onNavigateToCreateComplaint: () -> Unit,
    onNavigateToEditComplaint: (Int) -> Unit,
    onNavigateToComplaintDetail: (Int) -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOnline: Boolean = true
) {
    var selectedTab by rememberSaveable { mutableStateOf(AdminTab.DASHBOARD) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            selectedTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    val dashboardState by dashboardViewModel.uiState.collectAsState()
    val complaintsState by complaintsViewModel.uiState.collectAsState()
    val usersState by usersViewModel.uiState.collectAsState()
    val notificationsState by notificationsViewModel.uiState.collectAsState()

    LaunchedEffect(selectedTab, refreshSignal) {
        when (selectedTab) {
            AdminTab.DASHBOARD -> dashboardViewModel.loadDashboard()
            AdminTab.COMPLAINTS -> complaintsViewModel.loadInitial()
            AdminTab.USERS -> usersViewModel.loadUsers()
            AdminTab.NOTIFICATIONS -> notificationsViewModel.loadNotifications()
            AdminTab.ACCOUNT -> Unit
        }
    }

    val topBarTitle = when (selectedTab) {
        AdminTab.DASHBOARD -> "CampusFix · Admin"
        AdminTab.COMPLAINTS -> "Complaint Management"
        AdminTab.USERS -> "User Management"
        AdminTab.NOTIFICATIONS -> "Notifications"
        AdminTab.ACCOUNT -> "Admin Account"
    }

    val badgeUnreadCount = maxOf(
        dashboardState.unreadNotificationsCount,
        notificationsState.unreadCount
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = topBarTitle) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        },
        bottomBar = {
            AdminBottomNavigationBar(
                selectedTab = selectedTab,
                unreadNotificationsCount = badgeUnreadCount,
                onTabSelected = { selectedTab = it }
            )
        },
        modifier = modifier.fillMaxSize()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ConnectivityStatusBanner(isOnline = isOnline)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
            when (selectedTab) {
                AdminTab.DASHBOARD -> {
                    AdminHomeTab(
                        user = user,
                        uiState = dashboardState,
                        onRefresh = dashboardViewModel::loadDashboard,
                        onManageComplaintsClick = { selectedTab = AdminTab.COMPLAINTS },
                        onManageUsersClick = { selectedTab = AdminTab.USERS },
                        onCreateComplaintClick = onNavigateToCreateComplaint,
                        onComplaintClick = onNavigateToComplaintDetail
                    )
                }

                AdminTab.COMPLAINTS -> {
                    AdminComplaintsTab(
                        uiState = complaintsState,
                        onSearchQueryChange = complaintsViewModel::onSearchQueryChange,
                        onApplySearch = complaintsViewModel::applySearch,
                        onStatusSelected = complaintsViewModel::onStatusFilterSelected,
                        onCategorySelected = complaintsViewModel::onCategoryFilterSelected,
                        onClearFilters = complaintsViewModel::clearFilters,
                        onRefresh = complaintsViewModel::refreshComplaints,
                        onCreateComplaintClick = onNavigateToCreateComplaint,
                        onViewComplaintClick = onNavigateToComplaintDetail,
                        onEditComplaintClick = onNavigateToEditComplaint,
                        onDeleteComplaintConfirmed = complaintsViewModel::deleteComplaint
                    )
                }

                AdminTab.USERS -> {
                    AdminUsersTab(
                        uiState = usersState,
                        onSearchQueryChange = usersViewModel::onSearchQueryChange,
                        onApplySearch = usersViewModel::applySearch,
                        onRoleFilterSelected = usersViewModel::onRoleFilterSelected,
                        onClearFilters = usersViewModel::clearFilters,
                        onRefresh = usersViewModel::loadUsers,
                        onCreateUser = usersViewModel::createUser,
                        onUpdateUser = usersViewModel::updateUser,
                        onToggleUserStatusConfirmed = usersViewModel::toggleUserActiveStatus,
                        onSoftDeleteUserConfirmed = usersViewModel::softDeleteUser,
                        onClearFormError = usersViewModel::clearFormError
                    )
                }

                AdminTab.NOTIFICATIONS -> {
                    NotificationsTab(
                        uiState = notificationsState,
                        onRefresh = notificationsViewModel::loadNotifications,
                        onMarkAsRead = notificationsViewModel::markAsRead,
                        onOpenComplaint = onNavigateToComplaintDetail
                    )
                }

                AdminTab.ACCOUNT -> {
                    AdminAccountTab(
                        user = user,
                        isLoggingOut = isLoggingOut,
                        onLogoutClick = onLogoutClick
                    )
                }
            }
            }
        }
    }
}
