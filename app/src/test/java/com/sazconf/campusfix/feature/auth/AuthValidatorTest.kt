package com.sazconf.campusfix.feature.auth

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class AuthValidatorTest {

    @Test
    fun validateName_rejectsBlankAndTooShort() {
        assertNotNull(AuthValidator.validateName(""))
        assertNotNull(AuthValidator.validateName("   "))
        assertNotNull(AuthValidator.validateName("A"))
        assertNull(AuthValidator.validateName("Ahmad Fauzan"))
    }

    @Test
    fun validateEmail_enforcesFormatAndLength() {
        assertNotNull(AuthValidator.validateEmail(""))
        assertNotNull(AuthValidator.validateEmail("not-an-email"))
        assertNotNull(AuthValidator.validateEmail("missing@domain"))
        assertNull(AuthValidator.validateEmail("reporter@umy.ac.id"))
        assertNull(AuthValidator.validateEmail("  admin.user+1@campus.edu  "))
    }

    @Test
    fun validateRegistrationPassword_enforcesMinLength() {
        assertNotNull(AuthValidator.validateRegistrationPassword(""))
        assertNotNull(AuthValidator.validateRegistrationPassword("short7!"))
        assertNull(AuthValidator.validateRegistrationPassword("SecurePass123"))
    }

    @Test
    fun validateConfirmPassword_requiresExactMatch() {
        assertNotNull(AuthValidator.validateConfirmPassword("SecurePass123", ""))
        assertNotNull(AuthValidator.validateConfirmPassword("SecurePass123", "Different123"))
        assertNull(AuthValidator.validateConfirmPassword("SecurePass123", "SecurePass123"))
    }

    @Test
    fun validateLoginPassword_requiresNonEmpty() {
        assertNotNull(AuthValidator.validateLoginPassword(""))
        assertNull(AuthValidator.validateLoginPassword("any"))
    }
}
