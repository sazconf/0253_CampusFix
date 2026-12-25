package com.sazconf.campusfix.feature.reporter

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

/**
 * Full 5-tab Reporter shell (Home, Complaints, Drafts, Notifications, Account)
 * matching 02_Reporter_Wireframes.puml.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReporterDashboardScreen(
    user: User,
    isLoggingOut: Boolean,
    dashboardViewModel: ReporterDashboardViewModel,
    myComplaintsViewModel: MyComplaintsViewModel,
    draftListViewModel: DraftListViewModel,
    notificationsViewModel: NotificationsViewModel,
    requestedTab: ReporterTab? = null,
    refreshSignal: Int = 0,
    onRequestedTabConsumed: () -> Unit = {},
    onNavigateToSubmitComplaint: () -> Unit,
    onNavigateToEditDraft: (Long) -> Unit,
    onNavigateToComplaintDetail: (Int) -> Unit,
    onLogoutClick: () -> Unit,
    modifier: Modifier = Modifier,
    isOnline: Boolean = true
) {
    var selectedTab by rememberSaveable { mutableStateOf(ReporterTab.HOME) }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            selectedTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    val dashboardState by dashboardViewModel.uiState.collectAsState()
    val complaintsState by myComplaintsViewModel.uiState.collectAsState()
    val draftsState by draftListViewModel.uiState.collectAsState()
    val notificationsState by notificationsViewModel.uiState.collectAsState()

    // Fetch data on tab entry or when returning from Submit/Edit screens
    LaunchedEffect(selectedTab, user.id, refreshSignal) {
        when (selectedTab) {
            ReporterTab.HOME -> dashboardViewModel.loadDashboard(user.id)
            ReporterTab.COMPLAINTS -> myComplaintsViewModel.loadInitial()
            ReporterTab.DRAFTS -> {
                draftListViewModel.loadDrafts(user.id)
                dashboardViewModel.refreshLocalDraftCount(user.id)
            }
            ReporterTab.NOTIFICATIONS -> notificationsViewModel.loadNotifications()
            ReporterTab.ACCOUNT -> Unit
        }
    }

    val topBarTitle = when (selectedTab) {
        ReporterTab.HOME -> "CampusFix · Reporter"
        ReporterTab.COMPLAINTS -> "My Complaints"
        ReporterTab.DRAFTS -> "My Drafts"
        ReporterTab.NOTIFICATIONS -> "Notifications"
        ReporterTab.ACCOUNT -> "Account & Settings"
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
            ReporterBottomNavigationBar(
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
                    ReporterTab.HOME -> {
                        ReporterHomeTab(
                            user = user,
                            uiState = dashboardState,
                            onRefresh = { dashboardViewModel.loadDashboard(user.id) },
                            onSubmitComplaintClick = onNavigateToSubmitComplaint,
                            onMyComplaintsClick = { selectedTab = ReporterTab.COMPLAINTS },
                            onMyDraftsClick = { selectedTab = ReporterTab.DRAFTS },
                            onComplaintClick = onNavigateToComplaintDetail
                        )
                    }

                    ReporterTab.COMPLAINTS -> {
                        MyComplaintsTab(
                            uiState = complaintsState,
                            onSearchQueryChange = myComplaintsViewModel::onSearchQueryChange,
                            onApplySearch = myComplaintsViewModel::applySearch,
                            onStatusSelected = myComplaintsViewModel::onStatusFilterSelected,
                            onCategorySelected = myComplaintsViewModel::onCategoryFilterSelected,
                            onClearFilters = myComplaintsViewModel::clearFilters,
                            onRefresh = myComplaintsViewModel::refreshComplaints,
                            onComplaintClick = onNavigateToComplaintDetail
                        )
                    }

                    ReporterTab.DRAFTS -> {
                        DraftListTab(
                            uiState = draftsState,
                            isOnline = isOnline,
                            onSearchQueryChange = { query ->
                                draftListViewModel.onSearchQueryChange(user.id, query)
                            },
                            onCreateDraftClick = onNavigateToSubmitComplaint,
                            onEditDraftClick = onNavigateToEditDraft,
                            onDeleteDraftConfirmed = { draftId ->
                                draftListViewModel.deleteDraft(user.id, draftId)
                                dashboardViewModel.refreshLocalDraftCount(user.id)
                            },
                            onSubmitDraftClick = { draftId ->
                                draftListViewModel.submitDraft(user.id, draftId)
                                dashboardViewModel.refreshLocalDraftCount(user.id)
                            },
                            onSyncAllDraftsClick = {
                                draftListViewModel.syncAllDrafts(user.id) {
                                    dashboardViewModel.refreshLocalDraftCount(user.id)
                                }
                            }
                        )
                    }

                    ReporterTab.NOTIFICATIONS -> {
                        NotificationsTab(
                            uiState = notificationsState,
                            onRefresh = notificationsViewModel::loadNotifications,
                            onMarkAsRead = notificationsViewModel::markAsRead,
                            onOpenComplaint = onNavigateToComplaintDetail
                        )
                    }

                    ReporterTab.ACCOUNT -> {
                        ReporterAccountTab(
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
