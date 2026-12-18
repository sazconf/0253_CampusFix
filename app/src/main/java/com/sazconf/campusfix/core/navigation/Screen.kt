package com.sazconf.campusfix.core.navigation

import com.sazconf.campusfix.domain.model.UserRole

sealed class Screen(val route: String) {
    data object Splash : Screen("splash")
    data object Login : Screen("login")
    data object Register : Screen("register")
    data object ReporterDashboard : Screen("reporter_dashboard")
    data object ReporterSubmitComplaint : Screen("reporter_submit_complaint?draftId={draftId}") {
        const val ARG_DRAFT_ID = "draftId"
        fun createRoute(draftId: Long? = null): String =
            if (draftId != null) "reporter_submit_complaint?draftId=$draftId"
            else "reporter_submit_complaint"
    }

    data object ReporterComplaintDetail : Screen("reporter_complaint_detail/{complaintId}") {
        const val ARG_COMPLAINT_ID = "complaintId"
        fun createRoute(complaintId: Int): String = "reporter_complaint_detail/$complaintId"
    }

    data object AdminDashboard : Screen("admin_dashboard")
    data object AdminComplaintForm : Screen("admin_complaint_form?complaintId={complaintId}") {
        const val ARG_COMPLAINT_ID = "complaintId"
        fun createRoute(complaintId: Int? = null): String =
            if (complaintId != null) "admin_complaint_form?complaintId=$complaintId"
            else "admin_complaint_form"
    }

    data object AdminComplaintDetail : Screen("admin_complaint_detail/{complaintId}") {
        const val ARG_COMPLAINT_ID = "complaintId"
        fun createRoute(complaintId: Int): String = "admin_complaint_detail/$complaintId"
    }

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
                UserRole.REPORTER -> route == ReporterDashboard.route ||
                    route.startsWith("reporter_submit_complaint") ||
                    route.startsWith("reporter_complaint_detail")
                UserRole.ADMIN -> route == AdminDashboard.route ||
                    route.startsWith("admin_complaint_form") ||
                    route.startsWith("admin_complaint_detail")
                UserRole.TECHNICIAN -> route == TechnicianDashboard.route
            }
        }
    }
}
