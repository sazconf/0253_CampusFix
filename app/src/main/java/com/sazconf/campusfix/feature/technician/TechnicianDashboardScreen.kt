package com.sazconf.campusfix.feature.technician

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
 * Full 4-tab Technician shell (Dashboard, My Tasks, Alerts, Account)
 * matching 04_Technician_Wireframes.puml.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TechnicianDashboardScreen(
    user: User,
    isLoggingOut: Boolean,
    dashboardViewModel: TechnicianDashboardViewModel,
    tasksViewModel: TechnicianTasksViewModel,
    notificationsViewModel: NotificationsViewModel,
    onNavigateToTaskDetail: (Int) -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    requestedTab: TechnicianTab? = null,
    refreshSignal: Int = 0,
    onRequestedTabConsumed: () -> Unit = {},
    isOnline: Boolean = true
) {
    var selectedTab by rememberSaveable { mutableStateOf(TechnicianTab.DASHBOARD) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            selectedTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    val dashboardState by dashboardViewModel.uiState.collectAsState()
    val tasksState by tasksViewModel.uiState.collectAsState()
    val notificationsState by notificationsViewModel.uiState.collectAsState()

    LaunchedEffect(selectedTab, refreshSignal) {
        when (selectedTab) {
            TechnicianTab.DASHBOARD -> dashboardViewModel.loadDashboard()
            TechnicianTab.TASKS -> tasksViewModel.loadTasks()
            TechnicianTab.NOTIFICATIONS -> notificationsViewModel.loadNotifications()
            TechnicianTab.ACCOUNT -> Unit
        }
    }

    val topBarTitle = when (selectedTab) {
        TechnicianTab.DASHBOARD -> "CampusFix · Technician"
        TechnicianTab.TASKS -> "Assigned Tasks"
        TechnicianTab.NOTIFICATIONS -> "Notifications"
        TechnicianTab.ACCOUNT -> "Technician Account"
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
            TechnicianBottomNavigationBar(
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
                    TechnicianTab.DASHBOARD -> {
                        TechnicianHomeTab(
                            user = user,
                            uiState = dashboardState,
                            onRefresh = dashboardViewModel::loadDashboard,
                            onViewAssignedTasksClick = { selectedTab = TechnicianTab.TASKS },
                            onTaskClick = onNavigateToTaskDetail
                        )
                    }

                    TechnicianTab.TASKS -> {
                        TechnicianTasksTab(
                            uiState = tasksState,
                            onSearchQueryChange = tasksViewModel::onSearchQueryChange,
                            onApplySearch = tasksViewModel::applySearch,
                            onClearSearch = tasksViewModel::clearSearch,
                            onRefresh = tasksViewModel::loadTasks,
                            onTaskClick = onNavigateToTaskDetail
                        )
                    }

                    TechnicianTab.NOTIFICATIONS -> {
                        NotificationsTab(
                            uiState = notificationsState,
                            onRefresh = notificationsViewModel::loadNotifications,
                            onMarkAsRead = notificationsViewModel::markAsRead,
                            onOpenComplaint = onNavigateToTaskDetail
                        )
                    }

                    TechnicianTab.ACCOUNT -> {
                        TechnicianAccountTab(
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
