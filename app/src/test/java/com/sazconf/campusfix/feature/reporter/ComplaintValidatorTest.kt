package com.sazconf.campusfix.feature.reporter

import com.sazconf.campusfix.core.navigation.Screen
import com.sazconf.campusfix.domain.model.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ComplaintValidatorTest {

    @Test
    fun validateTitle_enforcesMinAndMaxLength() {
        assertNotNull(ComplaintValidator.validateTitle(""))
        assertNotNull(ComplaintValidator.validateTitle("  ab  "))
        assertNotNull(ComplaintValidator.validateTitle("a".repeat(201)))
        assertNull(ComplaintValidator.validateTitle("Broken Classroom Light"))
    }

    @Test
    fun validateCategory_requiresPositiveCategoryId() {
        assertNotNull(ComplaintValidator.validateCategory(null))
        assertNotNull(ComplaintValidator.validateCategory(0))
        assertNotNull(ComplaintValidator.validateCategory(-2))
        assertNull(ComplaintValidator.validateCategory(1))
    }

    @Test
    fun validateDescription_enforcesMinAndMaxLength() {
        assertNotNull(ComplaintValidator.validateDescription(""))
        assertNotNull(ComplaintValidator.validateDescription("ok"))
        assertNotNull(ComplaintValidator.validateDescription("x".repeat(5001)))
        assertNull(ComplaintValidator.validateDescription("The overhead fluorescent lamp flickers continuously."))
    }

    @Test
    fun validateLocation_enforcesMinAndMaxLength() {
        assertNotNull(ComplaintValidator.validateLocation(" "))
        assertNotNull(ComplaintValidator.validateLocation("A"))
        assertNotNull(ComplaintValidator.validateLocation("L".repeat(201)))
        assertNull(ComplaintValidator.validateLocation("Building A - Room 101"))
    }

    @Test
    fun screenRoleGuard_allowsReporterSubRoutesAndBlocksCrossRoleAccess() {
        assertTrue(Screen.isRouteAllowedForRole(Screen.ReporterDashboard.route, UserRole.REPORTER))
        assertTrue(Screen.isRouteAllowedForRole(Screen.ReporterSubmitComplaint.route, UserRole.REPORTER))
        assertTrue(Screen.isRouteAllowedForRole(Screen.ReporterComplaintDetail.route, UserRole.REPORTER))

        assertFalse(Screen.isRouteAllowedForRole(Screen.AdminDashboard.route, UserRole.REPORTER))
        assertFalse(Screen.isRouteAllowedForRole(Screen.TechnicianDashboard.route, UserRole.REPORTER))
        assertFalse(Screen.isRouteAllowedForRole(Screen.ReporterSubmitComplaint.route, UserRole.ADMIN))
        assertFalse(Screen.isRouteAllowedForRole(Screen.ReporterComplaintDetail.route, UserRole.TECHNICIAN))
    }
}
