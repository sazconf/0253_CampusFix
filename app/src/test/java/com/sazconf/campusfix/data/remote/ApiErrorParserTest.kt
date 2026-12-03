package com.sazconf.campusfix.data.remote

import com.sazconf.campusfix.core.navigation.Screen
import com.sazconf.campusfix.domain.model.UserRole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApiErrorParserTest {

    @Test
    fun parse_extractsServerMessageForUnauthorized() {
        val raw = """
            {
              "success": false,
              "message": "Invalid email or password.",
              "errors": null
            }
        """.trimIndent()

        val parsed = ApiErrorParser.parse(401, raw)
        assertEquals("Invalid email or password.", parsed.message)
    }

    @Test
    fun parse_extractsFirstValidationFieldMessage() {
        val raw = """
            {
              "success": false,
              "message": "Validation failed.",
              "errors": {
                "email": ["The email field must be a valid email address."],
                "password": ["The password confirmation does not match."]
              }
            }
        """.trimIndent()

        val parsed = ApiErrorParser.parse(422, raw)
        assertEquals("The email field must be a valid email address.", parsed.message)
        assertEquals(2, parsed.fieldErrors.size)
    }

    @Test
    fun parse_fallsBackOnMalformedErrorBody() {
        val parsed = ApiErrorParser.parse(409, "<html>conflict</html>")
        assertEquals("This email address is already registered.", parsed.message)
    }

    @Test
    fun userRoleFromApiValue_handlesCanonicalRolesAndInvalidValues() {
        assertEquals(UserRole.REPORTER, UserRole.fromApiValue("REPORTER"))
        assertEquals(UserRole.ADMIN, UserRole.fromApiValue("admin"))
        assertEquals(UserRole.TECHNICIAN, UserRole.fromApiValue(" Technician "))
        assertNull(UserRole.fromApiValue("SUPERADMIN"))
        assertNull(UserRole.fromApiValue(null))
    }

    @Test
    fun screenDashboardForRole_mapsEachRoleToDistinctDestination() {
        assertEquals(Screen.ReporterDashboard, Screen.dashboardForRole(UserRole.REPORTER))
        assertEquals(Screen.AdminDashboard, Screen.dashboardForRole(UserRole.ADMIN))
        assertEquals(Screen.TechnicianDashboard, Screen.dashboardForRole(UserRole.TECHNICIAN))
    }
}
