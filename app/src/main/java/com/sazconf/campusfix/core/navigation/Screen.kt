package com.sazconf.campusfix.core.navigation

import com.sazconf.campusfix.domain.model.UserRole

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object ReporterDashboard : Screen("reporter_dashboard")
    data object AdminDashboard : Screen("admin_dashboard")
    data object TechnicianDashboard : Screen("technician_dashboard")

    companion object {
        fun dashboardForRole(role: UserRole): Screen = when (role) {
            UserRole.REPORTER -> ReporterDashboard
            UserRole.ADMIN -> AdminDashboard
            UserRole.TECHNICIAN -> TechnicianDashboard
        }

        fun isRouteAllowedForRole(route: String?, role: UserRole): Boolean {
            if (route.isNullOrBlank()) return false
            return when (role) {
                UserRole.REPORTER -> route == ReporterDashboard.route
                UserRole.ADMIN -> route == AdminDashboard.route
                UserRole.TECHNICIAN -> route == TechnicianDashboard.route
            }
        }
    }
}
