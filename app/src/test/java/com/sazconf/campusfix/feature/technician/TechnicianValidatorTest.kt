package com.sazconf.campusfix.feature.technician

import com.sazconf.campusfix.core.navigation.Screen
import com.sazconf.campusfix.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TechnicianValidatorTest {

    @Test
    fun validateCompletionRemark_enforcesRequiredMinAndMaxLength() {
        assertNotNull(TechnicianValidator.validateCompletionRemark(""))
        assertNotNull(TechnicianValidator.validateCompletionRemark("   "))
        assertNotNull(TechnicianValidator.validateCompletionRemark("x"))
        assertNotNull(
            TechnicianValidator.validateCompletionRemark("a".repeat(TechnicianValidator.MAX_REMARK_LENGTH + 1))
        )

        assertNull(TechnicianValidator.validateCompletionRemark("OK"))
        assertNull(
            TechnicianValidator.validateCompletionRemark(
                "Replaced the burnt LED ballast and tested the switch in Room 101."
            )
        )
    }

    @Test
    fun validateCompletionPhoto_requiresNonBlankPath() {
        assertNotNull(TechnicianValidator.validateCompletionPhoto(null))
        assertNotNull(TechnicianValidator.validateCompletionPhoto(""))
        assertNotNull(TechnicianValidator.validateCompletionPhoto("   "))
        assertNull(TechnicianValidator.validateCompletionPhoto("/app/photos/completion_1.jpg"))
    }

    @Test
    fun screenRbacGuard_enforcesStrictTechnicianRouteIsolation() {
        assertTrue(Screen.isRouteAllowedForRole(Screen.TechnicianDashboard.route, UserRole.TECHNICIAN))
        assertTrue(Screen.isRouteAllowedForRole(Screen.TechnicianTaskDetail.createRoute(14), UserRole.TECHNICIAN))
        assertTrue(
            Screen.isRouteAllowedForRole(
                Screen.TechnicianSubmitReport.createRoute(14, "Broken Classroom Light"),
                UserRole.TECHNICIAN
            )
        )
        assertTrue(
            Screen.isRouteAllowedForRole(
                Screen.TechnicianReportSubmitted.createRoute(14, "Broken Classroom Light"),
                UserRole.TECHNICIAN
            )
        )

        // Technician cannot enter Reporter or Admin routes
        assertFalse(Screen.isRouteAllowedForRole(Screen.ReporterDashboard.route, UserRole.TECHNICIAN))
        assertFalse(Screen.isRouteAllowedForRole(Screen.ReporterSubmitComplaint.createRoute(), UserRole.TECHNICIAN))
        assertFalse(Screen.isRouteAllowedForRole(Screen.AdminDashboard.route, UserRole.TECHNICIAN))
        assertFalse(Screen.isRouteAllowedForRole(Screen.AdminComplaintDetail.createRoute(14), UserRole.TECHNICIAN))

        // Reporter and Admin cannot enter Technician routes
        assertFalse(Screen.isRouteAllowedForRole(Screen.TechnicianDashboard.route, UserRole.REPORTER))
        assertFalse(Screen.isRouteAllowedForRole(Screen.TechnicianTaskDetail.createRoute(14), UserRole.REPORTER))
        assertFalse(Screen.isRouteAllowedForRole(Screen.TechnicianSubmitReport.createRoute(14, "Light"), UserRole.ADMIN))
        assertFalse(Screen.isRouteAllowedForRole(Screen.TechnicianReportSubmitted.createRoute(14, "Light"), UserRole.ADMIN))
    }

    @Test
    fun screenQueryParamCodec_roundTripsSpecialCharactersSafely() {
        val rawTitle = "AC Unit #2 & Drain Pipe (Building B / Room 202)"
        val encoded = Screen.encodeQueryParam(rawTitle)
        assertEquals(rawTitle, Screen.decodeQueryParam(encoded))
        assertEquals("", Screen.decodeQueryParam(null))
    }
}
