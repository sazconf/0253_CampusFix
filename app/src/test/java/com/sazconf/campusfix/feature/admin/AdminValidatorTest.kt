package com.sazconf.campusfix.feature.admin

import com.sazconf.campusfix.core.navigation.Screen
import com.sazconf.campusfix.domain.model.UserRole
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminValidatorTest {

    @Test
    fun validateManagedRole_permitsReporterAndTechnicianOnly() {
        assertNull(AdminValidator.validateManagedRole(UserRole.REPORTER))
        assertNull(AdminValidator.validateManagedRole(UserRole.TECHNICIAN))
        assertNotNull(AdminValidator.validateManagedRole(UserRole.ADMIN))
        assertNotNull(AdminValidator.validateManagedRole(null))
        assertFalse(UserRole.ADMIN in AdminValidator.MANAGED_ROLES)
    }

    @Test
    fun validateReworkRemark_requiresNonBlankMinimumLength() {
        assertNotNull(AdminValidator.validateReworkRemark(""))
        assertNotNull(AdminValidator.validateReworkRemark("   "))
        assertNotNull(AdminValidator.validateReworkRemark("x"))
        assertNull(AdminValidator.validateReworkRemark("Light still flickers; inspect wiring."))
    }

    @Test
    fun validateClosureRemark_requiresNonBlankMinimumLength() {
        assertNotNull(AdminValidator.validateClosureRemark(""))
        assertNotNull(AdminValidator.validateClosureRemark(" "))
        assertNotNull(AdminValidator.validateClosureRemark("a"))
        assertNull(AdminValidator.validateClosureRemark("Duplicate report already handled."))
    }

    @Test
    fun screenRbacGuard_enforcesStrictAdminRouteIsolation() {
        assertTrue(Screen.isRouteAllowedForRole(Screen.AdminDashboard.route, UserRole.ADMIN))
        assertTrue(Screen.isRouteAllowedForRole(Screen.AdminComplaintForm.createRoute(), UserRole.ADMIN))
        assertTrue(Screen.isRouteAllowedForRole(Screen.AdminComplaintForm.createRoute(12), UserRole.ADMIN))
        assertTrue(Screen.isRouteAllowedForRole(Screen.AdminComplaintDetail.createRoute(12), UserRole.ADMIN))

        // Admin cannot enter Reporter or Technician routes
        assertFalse(Screen.isRouteAllowedForRole(Screen.ReporterDashboard.route, UserRole.ADMIN))
        assertFalse(Screen.isRouteAllowedForRole(Screen.TechnicianDashboard.route, UserRole.ADMIN))

        // Reporter and Technician cannot enter any Admin route
        assertFalse(Screen.isRouteAllowedForRole(Screen.AdminDashboard.route, UserRole.REPORTER))
        assertFalse(Screen.isRouteAllowedForRole(Screen.AdminComplaintForm.createRoute(), UserRole.REPORTER))
        assertFalse(Screen.isRouteAllowedForRole(Screen.AdminComplaintDetail.createRoute(5), UserRole.TECHNICIAN))
    }
}
