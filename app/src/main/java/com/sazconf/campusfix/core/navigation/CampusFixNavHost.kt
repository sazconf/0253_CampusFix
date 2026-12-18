package com.sazconf.campusfix.core.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.navArgument
import com.sazconf.campusfix.core.di.AppContainer
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.feature.admin.AdminComplaintDetailScreen
import com.sazconf.campusfix.feature.admin.AdminComplaintDetailViewModel
import com.sazconf.campusfix.feature.admin.AdminComplaintFormScreen
import com.sazconf.campusfix.feature.admin.AdminComplaintFormViewModel
import com.sazconf.campusfix.feature.admin.AdminComplaintsViewModel
import com.sazconf.campusfix.feature.admin.AdminDashboardScreen
import com.sazconf.campusfix.feature.admin.AdminDashboardViewModel
import com.sazconf.campusfix.feature.admin.AdminTab
import com.sazconf.campusfix.feature.admin.AdminUsersViewModel
import com.sazconf.campusfix.feature.auth.LoginScreen
import com.sazconf.campusfix.feature.auth.LoginViewModel
import com.sazconf.campusfix.feature.auth.RegisterScreen
import com.sazconf.campusfix.feature.auth.RegisterViewModel
import com.sazconf.campusfix.feature.auth.SessionUiState
import com.sazconf.campusfix.feature.auth.SessionViewModel
import com.sazconf.campusfix.feature.reporter.ComplaintDetailScreen
import com.sazconf.campusfix.feature.reporter.ComplaintDetailViewModel
import com.sazconf.campusfix.feature.reporter.DraftListViewModel
import com.sazconf.campusfix.feature.reporter.MyComplaintsViewModel
import com.sazconf.campusfix.feature.reporter.NotificationsViewModel
import com.sazconf.campusfix.feature.reporter.ReporterDashboardScreen
import com.sazconf.campusfix.feature.reporter.ReporterDashboardViewModel
import com.sazconf.campusfix.feature.reporter.ReporterTab
import com.sazconf.campusfix.feature.reporter.SubmitComplaintScreen
import com.sazconf.campusfix.feature.reporter.SubmitComplaintViewModel

private const val KEY_REGISTERED_EMAIL = "registered_email"
private const val KEY_REPORTER_TARGET_TAB = "reporter_target_tab"
private const val KEY_REPORTER_REFRESH_SIGNAL = "reporter_refresh_signal"
private const val KEY_ADMIN_TARGET_TAB = "admin_target_tab"
private const val KEY_ADMIN_REFRESH_SIGNAL = "admin_refresh_signal"
private const val KEY_ADMIN_DETAIL_REFRESH_SIGNAL = "admin_detail_refresh_signal"

@Composable
fun CampusFixNavHost(
    navController: NavHostController,
    appContainer: AppContainer,
    modifier: Modifier = Modifier
) {
    val authRepository = appContainer.authRepository
    val sessionViewModel: SessionViewModel = viewModel(
        factory = SessionViewModel.factory(authRepository)
    )
    val sessionState by sessionViewModel.sessionState.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(sessionState, currentRoute) {
        when (val state = sessionState) {
            SessionUiState.Loading -> Unit
            SessionUiState.Unauthenticated -> {
                val isAuthRoute = currentRoute == Screen.Login.route ||
                    currentRoute == Screen.Register.route
                if (!isAuthRoute) {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
            is SessionUiState.Authenticated -> {
                val role = state.session.user.role
                if (!Screen.isRouteAllowedForRole(currentRoute, role)) {
                    val targetRoute = Screen.dashboardForRole(role).route
                    navController.navigate(targetRoute) {
                        popUpTo(0) { inclusive = true }
                        launchSingleTop = true
                    }
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Splash.route,
        modifier = modifier
    ) {
        composable(Screen.Splash.route) {
            AuthLoadingScreen()
        }

        composable(Screen.Login.route) { backStackEntry ->
            val loginViewModel: LoginViewModel = viewModel(
                factory = LoginViewModel.factory(authRepository)
            )
            val registeredEmail = backStackEntry.savedStateHandle.get<String>(KEY_REGISTERED_EMAIL)
            LaunchedEffect(registeredEmail) {
                if (registeredEmail != null) {
                    loginViewModel.applyRegistrationNotice(
                        email = registeredEmail,
                        message = "Registration successful! Please sign in with your new account."
                    )
                    backStackEntry.savedStateHandle.remove<String>(KEY_REGISTERED_EMAIL)
                }
            }

            LoginScreen(
                viewModel = loginViewModel,
                onNavigateToRegister = {
                    navController.navigate(Screen.Register.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Register.route) {
            val registerViewModel: RegisterViewModel = viewModel(
                factory = RegisterViewModel.factory(authRepository)
            )
            RegisterScreen(
                viewModel = registerViewModel,
                onRegistrationSuccess = { registeredEmail ->
                    navController.previousBackStackEntry
                        ?.savedStateHandle
                        ?.set(KEY_REGISTERED_EMAIL, registeredEmail.orEmpty())
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                },
                onNavigateToLogin = {
                    val popped = navController.popBackStack()
                    if (!popped) {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                            launchSingleTop = true
                        }
                    }
                }
            )
        }

        composable(Screen.ReporterDashboard.route) { backStackEntry ->
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.REPORTER) {
                val dashboardViewModel: ReporterDashboardViewModel = viewModel(
                    factory = ReporterDashboardViewModel.factory(
                        complaintRepository = appContainer.complaintRepository,
                        draftRepository = appContainer.draftRepository,
                        categoryRepository = appContainer.categoryRepository,
                        notificationRepository = appContainer.notificationRepository
                    )
                )
                val myComplaintsViewModel: MyComplaintsViewModel = viewModel(
                    factory = MyComplaintsViewModel.factory(
                        complaintRepository = appContainer.complaintRepository,
                        categoryRepository = appContainer.categoryRepository
                    )
                )
                val draftListViewModel: DraftListViewModel = viewModel(
                    factory = DraftListViewModel.factory(
                        draftRepository = appContainer.draftRepository,
                        categoryRepository = appContainer.categoryRepository
                    )
                )
                val notificationsViewModel: NotificationsViewModel = viewModel(
                    factory = NotificationsViewModel.factory(
                        notificationRepository = appContainer.notificationRepository
                    )
                )

                val requestedTabName by backStackEntry.savedStateHandle
                    .getStateFlow<String?>(KEY_REPORTER_TARGET_TAB, null)
                    .collectAsState()
                val refreshSignal by backStackEntry.savedStateHandle
                    .getStateFlow(KEY_REPORTER_REFRESH_SIGNAL, 0)
                    .collectAsState()
                val requestedTab = requestedTabName?.let { name ->
                    ReporterTab.entries.firstOrNull { it.name == name }
                }

                ReporterDashboardScreen(
                    user = authenticated.session.user,
                    isLoggingOut = authenticated.isLoggingOut,
                    dashboardViewModel = dashboardViewModel,
                    myComplaintsViewModel = myComplaintsViewModel,
                    draftListViewModel = draftListViewModel,
                    notificationsViewModel = notificationsViewModel,
                    requestedTab = requestedTab,
                    refreshSignal = refreshSignal,
                    onRequestedTabConsumed = {
                        backStackEntry.savedStateHandle[KEY_REPORTER_TARGET_TAB] = null
                    },
                    onNavigateToSubmitComplaint = {
                        navController.navigate(Screen.ReporterSubmitComplaint.createRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToEditDraft = { draftId ->
                        navController.navigate(Screen.ReporterSubmitComplaint.createRoute(draftId)) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToComplaintDetail = { complaintId ->
                        navController.navigate(Screen.ReporterComplaintDetail.createRoute(complaintId)) {
                            launchSingleTop = true
                        }
                    },
                    onLogoutClick = sessionViewModel::logout
                )
            } else {
                AuthLoadingScreen()
            }
        }

        composable(
            route = Screen.ReporterSubmitComplaint.route,
            arguments = listOf(
                navArgument(Screen.ReporterSubmitComplaint.ARG_DRAFT_ID) {
                    type = NavType.LongType
                    defaultValue = -1L
                }
            )
        ) { backStackEntry ->
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.REPORTER) {
                val rawDraftId = backStackEntry.arguments?.getLong(Screen.ReporterSubmitComplaint.ARG_DRAFT_ID) ?: -1L
                val draftId = rawDraftId.takeIf { it > 0L }
                val submitViewModel: SubmitComplaintViewModel = viewModel(
                    factory = SubmitComplaintViewModel.factory(
                        categoryRepository = appContainer.categoryRepository,
                        complaintRepository = appContainer.complaintRepository,
                        draftRepository = appContainer.draftRepository,
                        localPhotoStorage = appContainer.localPhotoStorage
                    )
                )

                SubmitComplaintScreen(
                    userId = authenticated.session.user.id,
                    draftId = draftId,
                    viewModel = submitViewModel,
                    onDraftSaved = {
                        val previousHandle = navController.previousBackStackEntry?.savedStateHandle
                        previousHandle?.set(KEY_REPORTER_TARGET_TAB, ReporterTab.DRAFTS.name)
                        val prevSignal = previousHandle?.get<Int>(KEY_REPORTER_REFRESH_SIGNAL) ?: 0
                        previousHandle?.set(KEY_REPORTER_REFRESH_SIGNAL, prevSignal + 1)
                        navController.popBackStack()
                    },
                    onComplaintSubmitted = {
                        val previousHandle = navController.previousBackStackEntry?.savedStateHandle
                        previousHandle?.set(KEY_REPORTER_TARGET_TAB, ReporterTab.COMPLAINTS.name)
                        val prevSignal = previousHandle?.get<Int>(KEY_REPORTER_REFRESH_SIGNAL) ?: 0
                        previousHandle?.set(KEY_REPORTER_REFRESH_SIGNAL, prevSignal + 1)
                        navController.popBackStack()
                    },
                    onCancel = {
                        navController.popBackStack()
                    }
                )
            } else {
                AuthLoadingScreen()
            }
        }

        composable(
            route = Screen.ReporterComplaintDetail.route,
            arguments = listOf(
                navArgument(Screen.ReporterComplaintDetail.ARG_COMPLAINT_ID) {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.REPORTER) {
                val complaintId = backStackEntry.arguments?.getInt(Screen.ReporterComplaintDetail.ARG_COMPLAINT_ID) ?: 0
                val detailViewModel: ComplaintDetailViewModel = viewModel(
                    factory = ComplaintDetailViewModel.factory(
                        complaintRepository = appContainer.complaintRepository
                    )
                )

                ComplaintDetailScreen(
                    complaintId = complaintId,
                    viewModel = detailViewModel,
                    onBackClick = {
                        navController.popBackStack()
                    }
                )
            } else {
                AuthLoadingScreen()
            }
        }

        composable(Screen.AdminDashboard.route) { backStackEntry ->
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.ADMIN) {
                val dashboardViewModel: AdminDashboardViewModel = viewModel(
                    factory = AdminDashboardViewModel.factory(
                        complaintRepository = appContainer.complaintRepository,
                        categoryRepository = appContainer.categoryRepository,
                        notificationRepository = appContainer.notificationRepository
                    )
                )
                val complaintsViewModel: AdminComplaintsViewModel = viewModel(
                    factory = AdminComplaintsViewModel.factory(
                        complaintRepository = appContainer.complaintRepository,
                        categoryRepository = appContainer.categoryRepository
                    )
                )
                val usersViewModel: AdminUsersViewModel = viewModel(
                    factory = AdminUsersViewModel.factory(
                        userRepository = appContainer.userRepository
                    )
                )
                val notificationsViewModel: NotificationsViewModel = viewModel(
                    factory = NotificationsViewModel.factory(
                        notificationRepository = appContainer.notificationRepository
                    )
                )

                val requestedTabName by backStackEntry.savedStateHandle
                    .getStateFlow<String?>(KEY_ADMIN_TARGET_TAB, null)
                    .collectAsState()
                val refreshSignal by backStackEntry.savedStateHandle
                    .getStateFlow(KEY_ADMIN_REFRESH_SIGNAL, 0)
                    .collectAsState()
                val requestedTab = requestedTabName?.let { name ->
                    AdminTab.entries.firstOrNull { it.name == name }
                }

                AdminDashboardScreen(
                    user = authenticated.session.user,
                    isLoggingOut = authenticated.isLoggingOut,
                    dashboardViewModel = dashboardViewModel,
                    complaintsViewModel = complaintsViewModel,
                    usersViewModel = usersViewModel,
                    notificationsViewModel = notificationsViewModel,
                    requestedTab = requestedTab,
                    refreshSignal = refreshSignal,
                    onRequestedTabConsumed = {
                        backStackEntry.savedStateHandle[KEY_ADMIN_TARGET_TAB] = null
                    },
                    onNavigateToCreateComplaint = {
                        navController.navigate(Screen.AdminComplaintForm.createRoute()) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToEditComplaint = { complaintId ->
                        navController.navigate(Screen.AdminComplaintForm.createRoute(complaintId)) {
                            launchSingleTop = true
                        }
                    },
                    onNavigateToComplaintDetail = { complaintId ->
                        navController.navigate(Screen.AdminComplaintDetail.createRoute(complaintId)) {
                            launchSingleTop = true
                        }
                    },
                    onLogoutClick = sessionViewModel::logout
                )
            } else {
                AuthLoadingScreen()
            }
        }

        composable(
            route = Screen.AdminComplaintForm.route,
            arguments = listOf(
                navArgument(Screen.AdminComplaintForm.ARG_COMPLAINT_ID) {
                    type = NavType.IntType
                    defaultValue = -1
                }
            )
        ) { backStackEntry ->
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.ADMIN) {
                val rawComplaintId = backStackEntry.arguments?.getInt(Screen.AdminComplaintForm.ARG_COMPLAINT_ID) ?: -1
                val complaintId = rawComplaintId.takeIf { it > 0 }
                val formViewModel: AdminComplaintFormViewModel = viewModel(
                    factory = AdminComplaintFormViewModel.factory(
                        categoryRepository = appContainer.categoryRepository,
                        complaintRepository = appContainer.complaintRepository,
                        localPhotoStorage = appContainer.localPhotoStorage
                    )
                )

                AdminComplaintFormScreen(
                    complaintId = complaintId,
                    viewModel = formViewModel,
                    onSaved = {
                        val previousHandle = navController.previousBackStackEntry?.savedStateHandle
                        val previousRoute = navController.previousBackStackEntry?.destination?.route
                        if (previousRoute == Screen.AdminDashboard.route) {
                            previousHandle?.set(KEY_ADMIN_TARGET_TAB, AdminTab.COMPLAINTS.name)
                            val prevSignal = previousHandle?.get<Int>(KEY_ADMIN_REFRESH_SIGNAL) ?: 0
                            previousHandle?.set(KEY_ADMIN_REFRESH_SIGNAL, prevSignal + 1)
                        } else {
                            val prevSignal = previousHandle?.get<Int>(KEY_ADMIN_DETAIL_REFRESH_SIGNAL) ?: 0
                            previousHandle?.set(KEY_ADMIN_DETAIL_REFRESH_SIGNAL, prevSignal + 1)
                        }
                        navController.popBackStack()
                    },
                    onCancel = {
                        navController.popBackStack()
                    }
                )
            } else {
                AuthLoadingScreen()
            }
        }

        composable(
            route = Screen.AdminComplaintDetail.route,
            arguments = listOf(
                navArgument(Screen.AdminComplaintDetail.ARG_COMPLAINT_ID) {
                    type = NavType.IntType
                }
            )
        ) { backStackEntry ->
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.ADMIN) {
                val complaintId = backStackEntry.arguments?.getInt(Screen.AdminComplaintDetail.ARG_COMPLAINT_ID) ?: 0
                val detailViewModel: AdminComplaintDetailViewModel = viewModel(
                    factory = AdminComplaintDetailViewModel.factory(
                        complaintRepository = appContainer.complaintRepository,
                        userRepository = appContainer.userRepository
                    )
                )
                val detailRefreshSignal by backStackEntry.savedStateHandle
                    .getStateFlow(KEY_ADMIN_DETAIL_REFRESH_SIGNAL, 0)
                    .collectAsState()

                LaunchedEffect(detailRefreshSignal) {
                    if (detailRefreshSignal > 0) {
                        detailViewModel.loadComplaint(complaintId)
                    }
                }

                AdminComplaintDetailScreen(
                    complaintId = complaintId,
                    viewModel = detailViewModel,
                    onEditClick = { editId ->
                        navController.navigate(Screen.AdminComplaintForm.createRoute(editId)) {
                            launchSingleTop = true
                        }
                    },
                    onDeleted = {
                        val previousHandle = navController.previousBackStackEntry?.savedStateHandle
                        val prevSignal = previousHandle?.get<Int>(KEY_ADMIN_REFRESH_SIGNAL) ?: 0
                        previousHandle?.set(KEY_ADMIN_REFRESH_SIGNAL, prevSignal + 1)
                        navController.popBackStack()
                    },
                    onBackClick = {
                        val previousHandle = navController.previousBackStackEntry?.savedStateHandle
                        val prevSignal = previousHandle?.get<Int>(KEY_ADMIN_REFRESH_SIGNAL) ?: 0
                        previousHandle?.set(KEY_ADMIN_REFRESH_SIGNAL, prevSignal + 1)
                        navController.popBackStack()
                    }
                )
            } else {
                AuthLoadingScreen()
            }
        }

        composable(Screen.TechnicianDashboard.route) {
            val authenticated = sessionState as? SessionUiState.Authenticated
            if (authenticated != null && authenticated.session.user.role == UserRole.TECHNICIAN) {
                RoleDashboardPlaceholder(
                    title = "Technician Dashboard",
                    user = authenticated.session.user,
                    isLoggingOut = authenticated.isLoggingOut,
                    onLogout = sessionViewModel::logout
                )
            } else {
                AuthLoadingScreen()
            }
        }
    }
}

@Composable
private fun AuthLoadingScreen() {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Build,
                contentDescription = "CampusFix",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(56.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "CampusFix",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator()
        }
    }
}

@Composable
private fun RoleDashboardPlaceholder(
    title: String,
    user: User,
    isLoggingOut: Boolean,
    onLogout: () -> Unit
) {
    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${user.name} (${user.email})",
                style = MaterialTheme.typography.bodyLarge
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = onLogout,
                enabled = !isLoggingOut,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (isLoggingOut) "Signing out..." else "Sign Out")
            }
        }
    }
}
