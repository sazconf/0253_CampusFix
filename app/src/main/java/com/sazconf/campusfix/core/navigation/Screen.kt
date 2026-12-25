package com.sazconf.campusfix.core.navigation

import com.sazconf.campusfix.domain.model.UserRole
import java.net.URLDecoder
import java.net.URLEncoder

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
    data object TechnicianTaskDetail : Screen("technician_task_detail/{complaintId}") {
        const val ARG_COMPLAINT_ID = "complaintId"
        fun createRoute(complaintId: Int): String = "technician_task_detail/$complaintId"
    }

    data object TechnicianSubmitReport : Screen("technician_submit_report/{complaintId}?title={title}") {
        const val ARG_COMPLAINT_ID = "complaintId"
        const val ARG_TITLE = "title"
        fun createRoute(complaintId: Int, title: String = ""): String =
            "technician_submit_report/$complaintId?title=${encodeQueryParam(title)}"
    }

    data object TechnicianReportSubmitted : Screen("technician_report_submitted/{complaintId}?title={title}") {
        const val ARG_COMPLAINT_ID = "complaintId"
        const val ARG_TITLE = "title"
        fun createRoute(complaintId: Int, title: String = ""): String =
            "technician_report_submitted/$complaintId?title=${encodeQueryParam(title)}"
    }

    companion object {
        fun encodeQueryParam(value: String): String =
            URLEncoder.encode(value, Charsets.UTF_8.name())

        fun decodeQueryParam(value: String?): String {
            if (value.isNullOrEmpty()) return ""
            return runCatching { URLDecoder.decode(value, Charsets.UTF_8.name()) }.getOrDefault(value)
        }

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
                UserRole.TECHNICIAN -> route == TechnicianDashboard.route ||
                    route.startsWith("technician_task_detail") ||
                    route.startsWith("technician_submit_report") ||
                    route.startsWith("technician_report_submitted")
            }
        }
    }
}
