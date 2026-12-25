package com.sazconf.campusfix.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.sazconf.campusfix.core.ui.components.ConnectivityStatusBanner
import com.sazconf.campusfix.core.ui.components.TAG_OFFLINE_BANNER
import com.sazconf.campusfix.core.ui.theme.CampusFixTheme
import com.sazconf.campusfix.feature.auth.LoginScreenContent
import com.sazconf.campusfix.feature.auth.LoginUiState
import com.sazconf.campusfix.feature.auth.RegisterScreenContent
import com.sazconf.campusfix.feature.auth.RegisterUiState
import com.sazconf.campusfix.feature.technician.ReportSubmittedScreen
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CampusFixComposeUiTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun connectivityStatusBanner_isVisibleOnlyWhenOffline() {
        composeRule.setContent {
            CampusFixTheme {
                ConnectivityStatusBanner(isOnline = false)
            }
        }
        composeRule.onNodeWithTag(TAG_OFFLINE_BANNER).assertIsDisplayed()
    }

    @Test
    fun connectivityStatusBanner_isHiddenWhenOnline() {
        composeRule.setContent {
            CampusFixTheme {
                ConnectivityStatusBanner(isOnline = true)
            }
        }
        composeRule.onNodeWithTag(TAG_OFFLINE_BANNER).assertDoesNotExist()
    }

    @Test
    fun loginScreenContent_displaysValidationErrorsAndTriggersLoginCallback() {
        var loginClicked = false
        var registerClicked = false

        composeRule.setContent {
            CampusFixTheme {
                LoginScreenContent(
                    uiState = LoginUiState(
                        email = "invalid-email",
                        emailError = "Please enter a valid email address.",
                        errorMessage = "Invalid email or password."
                    ),
                    onEmailChange = {},
                    onPasswordChange = {},
                    onLoginClick = { loginClicked = true },
                    onNavigateToRegister = { registerClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Please enter a valid email address.").assertIsDisplayed()
        composeRule.onNodeWithText("Invalid email or password.").assertIsDisplayed()

        composeRule.onNode(hasText("LOGIN") and hasClickAction()).performClick()
        assertTrue(loginClicked)

        composeRule.onNodeWithText("REGISTER HERE").performClick()
        assertTrue(registerClicked)
    }

    @Test
    fun registerScreenContent_displaysValidationFeedbackAndTriggersSubmit() {
        var registerClicked = false

        composeRule.setContent {
            CampusFixTheme {
                RegisterScreenContent(
                    uiState = RegisterUiState(
                        name = "Ahmad Fauzan",
                        email = "ahmad@umy.ac.id",
                        confirmPasswordError = "Passwords do not match."
                    ),
                    onNameChange = {},
                    onEmailChange = {},
                    onPasswordChange = {},
                    onConfirmPasswordChange = {},
                    onRegisterClick = { registerClicked = true },
                    onNavigateToLogin = {}
                )
            }
        }

        composeRule.onNodeWithText("REPORTER REGISTRATION").assertIsDisplayed()
        composeRule.onNodeWithText("Passwords do not match.").assertIsDisplayed()

        composeRule.onNodeWithText("CREATE ACCOUNT").performClick()
        assertTrue(registerClicked)
    }

    @Test
    fun reportSubmittedScreen_showsPendingReviewStatusAndTriggersNavigationCallbacks() {
        var backToTasksClicked = false
        var viewDashboardClicked = false

        composeRule.setContent {
            CampusFixTheme {
                ReportSubmittedScreen(
                    complaintId = 14,
                    complaintTitle = "Broken Classroom Light",
                    onBackToTasks = { backToTasksClicked = true },
                    onViewDashboard = { viewDashboardClicked = true }
                )
            }
        }

        composeRule.onNodeWithText("Report Submitted!").assertIsDisplayed()
        composeRule.onNodeWithText("SUBMITTED FOR ADMIN REVIEW").assertIsDisplayed()

        composeRule.onNodeWithText("BACK TO TASKS").performClick()
        assertTrue(backToTasksClicked)

        composeRule.onNodeWithText("VIEW DASHBOARD").performClick()
        assertTrue(viewDashboardClicked)
    }
}
