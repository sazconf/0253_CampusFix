package com.sazconf.campusfix.feature.auth

import com.sazconf.campusfix.core.common.Resource
import com.sazconf.campusfix.domain.model.AuthSession
import com.sazconf.campusfix.domain.model.User
import com.sazconf.campusfix.domain.model.UserRole
import com.sazconf.campusfix.domain.repository.AuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun loginViewModel_blocksInvalidInputWithoutCallingRepository() = runTest {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository)

        viewModel.onEmailChange("bad-email")
        viewModel.onPasswordChange("")
        viewModel.login()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.emailError)
        assertNotNull(viewModel.uiState.value.passwordError)
        assertEquals(0, repository.loginCalls)
    }

    @Test
    fun loginViewModel_updatesSessionOnValidCredentials() = runTest {
        val repository = FakeAuthRepository()
        val viewModel = LoginViewModel(repository)

        viewModel.onEmailChange("admin@umy.ac.id")
        viewModel.onPasswordChange("AdminPass123")
        viewModel.login()
        advanceUntilIdle()

        assertEquals(1, repository.loginCalls)
        assertNull(viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals("", viewModel.uiState.value.password)
    }

    @Test
    fun loginViewModel_surfacesBackendErrorOnFailure() = runTest {
        val repository = FakeAuthRepository(
            loginResult = Resource.Error("Invalid email or password.")
        )
        val viewModel = LoginViewModel(repository)

        viewModel.onEmailChange("reporter@umy.ac.id")
        viewModel.onPasswordChange("WrongPass123")
        viewModel.login()
        advanceUntilIdle()

        assertEquals("Invalid email or password.", viewModel.uiState.value.errorMessage)
        assertFalse(viewModel.uiState.value.isLoading)
    }

    @Test
    fun registerViewModel_validatesFieldsAndMarksSuccess() = runTest {
        val repository = FakeAuthRepository()
        val viewModel = RegisterViewModel(repository)

        viewModel.onNameChange("Ahmad Fauzan")
        viewModel.onEmailChange("ahmad@umy.ac.id")
        viewModel.onPasswordChange("SecurePass123")
        viewModel.onConfirmPasswordChange("Mismatch123")
        viewModel.register()
        advanceUntilIdle()

        assertNotNull(viewModel.uiState.value.confirmPasswordError)
        assertEquals(0, repository.registerCalls)

        viewModel.onConfirmPasswordChange("SecurePass123")
        viewModel.register()
        advanceUntilIdle()

        assertEquals(1, repository.registerCalls)
        assertTrue(viewModel.uiState.value.isRegistrationSuccess)
        assertEquals("ahmad@umy.ac.id", viewModel.uiState.value.registeredEmail)
    }

    @Test
    fun sessionViewModel_transitionsBetweenAuthenticatedAndUnauthenticatedOnLogout() = runTest {
        val initialSession = AuthSession(
            accessToken = "jwt-token",
            refreshToken = "refresh-token",
            user = User(
                id = 7,
                name = "Budi Technician",
                email = "budi@umy.ac.id",
                role = UserRole.TECHNICIAN
            )
        )
        val repository = FakeAuthRepository(initialSession = initialSession)
        val sessionViewModel = SessionViewModel(repository)

        val collectorJob = backgroundScope.launch {
            sessionViewModel.sessionState.collect()
        }
        advanceUntilIdle()

        val authenticated = sessionViewModel.sessionState.value as SessionUiState.Authenticated
        assertEquals(UserRole.TECHNICIAN, authenticated.session.user.role)

        sessionViewModel.logout()
        advanceUntilIdle()

        assertEquals(1, repository.logoutCalls)
        assertEquals(SessionUiState.Unauthenticated, sessionViewModel.sessionState.value)
        collectorJob.cancel()
    }

    private class FakeAuthRepository(
        initialSession: AuthSession? = null,
        private val loginResult: Resource<AuthSession>? = null
    ) : AuthRepository {
        private val _session = MutableStateFlow(initialSession)
        override val sessionFlow: Flow<AuthSession?> = _session

        var loginCalls = 0
        var registerCalls = 0
        var logoutCalls = 0

        override suspend fun login(email: String, password: String): Resource<AuthSession> {
            loginCalls++
            if (loginResult != null) return loginResult
            val session = AuthSession(
                accessToken = "test-jwt",
                refreshToken = "test-refresh",
                user = User(
                    id = 1,
                    name = "Test User",
                    email = email,
                    role = UserRole.ADMIN
                )
            )
            _session.value = session
            return Resource.Success(session)
        }

        override suspend fun register(
            name: String,
            email: String,
            password: String,
            passwordConfirmation: String
        ): Resource<User> {
            registerCalls++
            return Resource.Success(
                User(
                    id = 2,
                    name = name,
                    email = email.lowercase(),
                    role = UserRole.REPORTER
                )
            )
        }

        override suspend fun refreshSession(): Resource<AuthSession> {
            val current = _session.value ?: return Resource.Error("No session")
            return Resource.Success(current)
        }

        override suspend fun logout(): Resource<Unit> {
            logoutCalls++
            _session.value = null
            return Resource.Success(Unit)
        }

        override suspend fun clearLocalSession() {
            _session.value = null
        }
    }
}
