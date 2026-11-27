package com.example

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.credentials.Credential
import androidx.credentials.CustomCredential
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.data.AuthFailureCategory
import com.example.data.AuthRepository
import com.example.data.AuthStage
import com.example.data.ClassifiedAuthException
import com.example.data.GoogleCredentialFetcher
import com.example.data.StaffRoleDiagnosticResult
import com.example.data.VerifiedAuthAccount
import com.example.model.StaffRole
import com.example.ui.screens.AdminLoginScreen
import com.example.ui.theme.OfficialCommandCenterTheme
import com.example.util.TotpUtil
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OwnerAuthDiagnosticTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        context.getSharedPreferences("command_center_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    private fun createTestableAuthRepo(
        context: Context,
        credentialFetcher: GoogleCredentialFetcher,
        firebaseGoogleSignIn: suspend (String) -> VerifiedAuthAccount = {
            VerifiedAuthAccount(
                uid = AuthRepository.KNOWN_OWNER_UID,
                email = AuthRepository.OFFICIAL_OWNER_EMAIL,
                firebaseUser = null
            )
        },
        firebaseEmailSignIn: suspend (String, String) -> VerifiedAuthAccount = { email, _ ->
            VerifiedAuthAccount(
                uid = AuthRepository.KNOWN_OWNER_UID,
                email = email,
                firebaseUser = null
            )
        },
        staffRoleLookup: suspend (String) -> StaffRoleDiagnosticResult = { uid ->
            if (AuthRepository.isOwnerAccount(uid, null)) {
                StaffRoleDiagnosticResult.Success(
                    staffRole = AuthRepository.createOfficialOwnerRole(uid, AuthRepository.OFFICIAL_OWNER_EMAIL),
                    rawRoleValue = "OWNER",
                    isActive = true,
                    matchedBy = "UID"
                )
            } else {
                StaffRoleDiagnosticResult.DocumentNotFound("المستند غير موجود في staff_roles/{uid}")
            }
        },
        onTotpEnrollmentUpdate: (uid: String, secret: String, enrolled: Boolean) -> Unit = { _, _, _ -> }
    ): AuthRepository {
        return object : AuthRepository(
            context = context,
            authProvider = { error("FirebaseAuth should not be accessed directly in isolated unit test") },
            dbProvider = { error("Firestore should not be accessed directly in isolated unit test") },
            credentialFetcher = credentialFetcher,
            firebaseGoogleSignIn = firebaseGoogleSignIn,
            firebaseEmailSignIn = firebaseEmailSignIn,
            googleIdTokenExtractor = { "valid.test.google.id.token" }
        ) {
            override val currentUser: FirebaseUser? = null
            override val targetDatabaseId: String = "ai-studio-android-6c554af4-1ed9-4190-91aa-59ea65fdb437"

            override suspend fun fetchStaffRoleWithDiagnostic(uid: String): StaffRoleDiagnosticResult {
                return staffRoleLookup(uid)
            }

            override suspend fun updateStaffTotpEnrollment(uid: String, secret: String, isEnrolled: Boolean): Result<Unit> {
                onTotpEnrollmentUpdate(uid, secret, isEnrolled)
                return Result.success(Unit)
            }

            override suspend fun signOut() {
                // No-op in isolated JVM test
            }
        }
    }

    @Test
    fun `google reauth 16 failure triggers clearCredentialState and GetGoogleIdOption fallback and succeeds for owner`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val calls = mutableListOf<String>()

        val fetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(
                activity: Activity,
                clientId: String,
                useFallbackGoogleIdOption: Boolean
            ): Credential {
                if (!useFallbackGoogleIdOption) {
                    calls += "PRIMARY"
                    throw GetCredentialCustomException(
                        type = "androidx.credentials.TYPE_CUSTOM",
                        errorMessage = "Google: [16] Account reauth failed"
                    )
                }
                calls += "FALLBACK"
                return CustomCredential(TYPE_GOOGLE_ID_TOKEN_CREDENTIAL, Bundle())
            }

            override suspend fun clearCredentialState(activity: Activity) {
                calls += "CLEAR_STATE"
            }
        }

        val authRepo = createTestableAuthRepo(app, fetcher)
        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = authRepo
        )
        try {
            advanceUntilIdle()
            viewModel.signInWithGoogle(activity)
            advanceUntilIdle()

            assertEquals(listOf("PRIMARY", "CLEAR_STATE", "FALLBACK"), calls)
            val state = viewModel.uiState.value
            assertTrue("Owner must be logged in after fallback recovery", state.isAdminLoggedIn)
            assertTrue("Owner role must be verified", state.isCurrentStaffOwner)
            assertFalse("Owner must NOT be blocked by TOTP challenge", state.isTotpVerificationRequired)
            assertNull("Owner must NOT have pending TOTP role", state.pendingTotpStaffRole)
            assertEquals(AuthRepository.OFFICIAL_OWNER_EMAIL, state.currentStaffRole?.email)
            assertEquals(AppDestination.ADMIN_DASHBOARD, state.currentDestination)
            assertNull("Auth error must be cleared on success", state.authErrorMessage)
            assertEquals(AuthStage.SESSION_AUTHORIZED.code, state.lastAuthDiagnosticStage)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `persistent google 16 reauth failure classifies clearly as GOOGLE_REAUTH_FAILED`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        val fetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(
                activity: Activity,
                clientId: String,
                useFallbackGoogleIdOption: Boolean
            ): Credential {
                if (!useFallbackGoogleIdOption) {
                    throw GetCredentialCustomException(
                        type = "androidx.credentials.TYPE_CUSTOM",
                        errorMessage = "Google: [16] Account reauth failed"
                    )
                }
                throw NoCredentialException("No credentials available")
            }

            override suspend fun clearCredentialState(activity: Activity) {}
        }

        val authRepo = createTestableAuthRepo(app, fetcher)
        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = authRepo
        )
        try {
            advanceUntilIdle()
            viewModel.signInWithGoogle(activity)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isAdminLoggedIn)
            assertEquals(AuthFailureCategory.GOOGLE_REAUTH_FAILED.name, state.lastAuthFailureCategory)
            assertEquals(AuthStage.CREDENTIAL_MANAGER_FALLBACK.code, state.lastAuthDiagnosticStage)
            assertNotNull(state.authErrorMessage)
            assertTrue(state.authErrorMessage!!.contains("[16]"))
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `error classification separates OAuth SHA1 error, offline network, user cancel, FirebaseAuth errors, and unauthorized user`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()

        // 1. OAuth / SHA-1 [10] DEVELOPER_ERROR
        val oauthClassified = AuthRepository.classifyAuthThrowable(
            GetCredentialProviderConfigurationException("Google: [10] DEVELOPER_ERROR"),
            AuthStage.CREDENTIAL_MANAGER_PRIMARY
        )
        assertEquals(AuthFailureCategory.OAUTH_MISCONFIGURED, oauthClassified.category)
        assertTrue(oauthClassified.userMessageArabic.contains("SHA-1"))

        // 2. Network / Offline error
        val networkClassified = AuthRepository.classifyAuthThrowable(
            FirebaseNetworkException("A network error (such as timeout, interrupted connection or unreachable host) has occurred."),
            AuthStage.FIREBASE_AUTH_SIGNIN
        )
        assertEquals(AuthFailureCategory.NETWORK_UNAVAILABLE, networkClassified.category)

        // 3. User Cancelled
        val cancelClassified = AuthRepository.classifyAuthThrowable(
            GetCredentialCancellationException("User canceled"),
            AuthStage.CREDENTIAL_MANAGER_PRIMARY
        )
        assertEquals(AuthFailureCategory.USER_CANCELLED, cancelClassified.category)

        // 4. FirebaseAuthException codes
        val wrongPassClassified = AuthRepository.classifyAuthThrowable(
            FirebaseAuthException("ERROR_INVALID_CREDENTIAL", "The supplied auth credential is incorrect."),
            AuthStage.FIREBASE_AUTH_SIGNIN
        )
        assertEquals(AuthFailureCategory.INVALID_CREDENTIALS, wrongPassClassified.category)

        val disabledClassified = AuthRepository.classifyAuthThrowable(
            FirebaseAuthException("ERROR_USER_DISABLED", "User disabled"),
            AuthStage.FIREBASE_AUTH_SIGNIN
        )
        assertEquals(AuthFailureCategory.USER_DISABLED, disabledClassified.category)

        // 5. Authenticated non-staff user is denied admin access
        val fetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(
                activity: Activity,
                clientId: String,
                useFallbackGoogleIdOption: Boolean
            ): Credential = CustomCredential(TYPE_GOOGLE_ID_TOKEN_CREDENTIAL, Bundle())

            override suspend fun clearCredentialState(activity: Activity) {}
        }
        val unauthorizedRepo = createTestableAuthRepo(
            context = app,
            credentialFetcher = fetcher,
            firebaseGoogleSignIn = {
                VerifiedAuthAccount(uid = "random-citizen-uid-999", email = "citizen@example.com")
            },
            staffRoleLookup = {
                StaffRoleDiagnosticResult.DocumentNotFound("غير مسجل في staff_roles")
            }
        )
        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = unauthorizedRepo
        )
        try {
            advanceUntilIdle()
            viewModel.signInWithGoogle(activity)
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse("Unauthorized authenticated user must NOT enter admin dashboard", state.isAdminLoggedIn)
            assertEquals(AuthFailureCategory.NOT_AUTHORIZED_STAFF.name, state.lastAuthFailureCategory)
            assertEquals(AuthStage.ROLE_VERIFICATION.code, state.lastAuthDiagnosticStage)
            assertNotNull(state.authErrorMessage)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `owner email and password sign-in succeeds and verifies OWNER role`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val unusedFetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(activity: Activity, clientId: String, useFallbackGoogleIdOption: Boolean): Credential {
                error("Google fetcher should not be invoked during email/password sign-in")
            }
            override suspend fun clearCredentialState(activity: Activity) {}
        }

        val authRepo = createTestableAuthRepo(app, unusedFetcher)
        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = authRepo
        )
        try {
            advanceUntilIdle()
            viewModel.signInWithEmail(AuthRepository.OFFICIAL_OWNER_EMAIL, "test-pass-unused")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertTrue("Owner must be logged in via email/password", state.isAdminLoggedIn)
            assertTrue("Role must be OWNER", state.isCurrentStaffOwner)
            assertEquals(AppDestination.ADMIN_DASHBOARD, state.currentDestination)
            assertNull(state.authErrorMessage)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `email sign-in failure surfaces classified Firebase error in UiState`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val unusedFetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(activity: Activity, clientId: String, useFallbackGoogleIdOption: Boolean): Credential {
                error("Not used")
            }
            override suspend fun clearCredentialState(activity: Activity) {}
        }

        val authRepo = createTestableAuthRepo(
            context = app,
            credentialFetcher = unusedFetcher,
            firebaseEmailSignIn = { _, _ ->
                throw FirebaseAuthException("ERROR_WRONG_PASSWORD", "The password is invalid.")
            }
        )
        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = authRepo
        )
        try {
            advanceUntilIdle()
            viewModel.signInWithEmail(AuthRepository.OFFICIAL_OWNER_EMAIL, "wrong-password")
            advanceUntilIdle()

            val state = viewModel.uiState.value
            assertFalse(state.isAdminLoggedIn)
            assertEquals(AuthFailureCategory.INVALID_CREDENTIALS.name, state.lastAuthFailureCategory)
            assertNotNull(state.authErrorMessage)
            assertTrue(state.authErrorMessage!!.contains("ERROR_WRONG_PASSWORD"))
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }

    @Test
    fun `AdminLoginScreen renders diagnostic error banner for Google 16 failure and dismisses cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val activity = Robolectric.buildActivity(Activity::class.java).create().get()
        val fetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(
                activity: Activity,
                clientId: String,
                useFallbackGoogleIdOption: Boolean
            ): Credential {
                throw GetCredentialCustomException(
                    type = "androidx.credentials.TYPE_CUSTOM",
                    errorMessage = "Google: [16] Account reauth failed"
                )
            }
            override suspend fun clearCredentialState(activity: Activity) {}
        }

        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = createTestableAuthRepo(app, fetcher)
        )

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                AdminLoginScreen(viewModel = viewModel)
            }
        }
        composeTestRule.waitForIdle()

        viewModel.signInWithGoogle(activity)
        testDispatcher.scheduler.advanceUntilIdle()
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("card_auth_error_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("فشل إعادة توثيق حساب Google على الجهاز ([16])").performScrollTo().assertIsDisplayed()

        composeTestRule.onNodeWithTag("btn_dismiss_auth_error").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("card_auth_error_banner").assertDoesNotExist()
        viewModel.viewModelScope.cancel()
    }

    @Test
    fun `TotpUtil verifies genuine RFC 6238 codes and rejects static 123456 and invalid inputs`() {
        var secret = TotpUtil.generateBase32Secret()
        while (TotpUtil.verifyTotpCode(secret, "123456")) {
            secret = TotpUtil.generateBase32Secret()
        }

        val genuineCode = TotpUtil.generateCurrentCode(secret)
        assertEquals("TOTP code must be 6 digits", 6, genuineCode.length)
        assertTrue("All characters must be digits", genuineCode.all { it.isDigit() })
        assertTrue("Genuine TOTP code must pass verification", TotpUtil.verifyTotpCode(secret, genuineCode))
        assertFalse("Static 123456 must NOT pass verification", TotpUtil.verifyTotpCode(secret, "123456"))
        assertFalse("Blank secret must fail verification", TotpUtil.verifyTotpCode("", genuineCode))
        assertFalse("Short code must fail verification", TotpUtil.verifyTotpCode(secret, "12345"))
        assertFalse("Non-numeric code must fail verification", TotpUtil.verifyTotpCode(secret, "abcdef"))

        val uri = TotpUtil.generateTotpUri(accountName = "staff@example.com", secret = secret)
        assertTrue(uri.startsWith("otpauth://totp/"))
        assertTrue(uri.contains("secret=$secret"))
        assertTrue(uri.contains("algorithm=SHA1"))
        assertTrue(uri.contains("digits=6"))
        assertTrue(uri.contains("period=30"))
    }

    @Test
    fun `staff TOTP verification rejects static 123456 bypass and accepts genuine Google Authenticator code`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val unusedFetcher = object : GoogleCredentialFetcher {
            override suspend fun getGoogleCredential(activity: Activity, clientId: String, useFallbackGoogleIdOption: Boolean): Credential {
                error("Not used")
            }
            override suspend fun clearCredentialState(activity: Activity) {}
        }

        var staffSecret = TotpUtil.generateBase32Secret()
        while (TotpUtil.verifyTotpCode(staffSecret, "123456")) {
            staffSecret = TotpUtil.generateBase32Secret()
        }

        val staffUid = "staff-secretary-uid-101"
        val staffEmail = "secretary@example.com"
        val staffRole = StaffRole(
            id = staffUid,
            role = "SECRETARY",
            title = "سكرتير تنفيذي",
            holderName = "أحمد السكرتير",
            department = "المكتب التنفيذي",
            email = staffEmail,
            totpSecret = staffSecret,
            isTotpEnrolled = false,
            isActive = true
        )

        var enrolledUidCaptured: String? = null
        var enrolledSecretCaptured: String? = null
        var enrolledFlagCaptured: Boolean? = null

        val authRepo = createTestableAuthRepo(
            context = app,
            credentialFetcher = unusedFetcher,
            firebaseEmailSignIn = { _, _ ->
                VerifiedAuthAccount(uid = staffUid, email = staffEmail, firebaseUser = null)
            },
            staffRoleLookup = { uid ->
                assertEquals(staffUid, uid)
                StaffRoleDiagnosticResult.Success(
                    staffRole = staffRole,
                    rawRoleValue = "SECRETARY",
                    isActive = true,
                    matchedBy = "UID"
                )
            },
            onTotpEnrollmentUpdate = { uid, secret, enrolled ->
                enrolledUidCaptured = uid
                enrolledSecretCaptured = secret
                enrolledFlagCaptured = enrolled
            }
        )

        val viewModel = MainViewModel(
            application = app,
            firestoreRepo = FakeSuccessFirestoreRepo(app),
            authRepo = authRepo
        )
        try {
            advanceUntilIdle()

            // 1. Staff completes primary auth -> TOTP challenge must be triggered
            viewModel.signInWithEmail(staffEmail, "valid-staff-password")
            advanceUntilIdle()

            val pendingState = viewModel.uiState.value
            assertTrue("Staff must be prompted for TOTP challenge", pendingState.isTotpVerificationRequired)
            assertFalse("Staff must NOT be logged in before valid TOTP", pendingState.isAdminLoggedIn)
            assertEquals(staffUid, pendingState.pendingTotpStaffRole?.id)

            // 2. Attempt static bypass code "123456" -> MUST BE REJECTED
            viewModel.submitTotpVerificationCode("123456")
            advanceUntilIdle()

            val rejectedState = viewModel.uiState.value
            assertFalse("Static 123456 must NOT grant admin login", rejectedState.isAdminLoggedIn)
            assertTrue("TOTP challenge must remain active after invalid code", rejectedState.isTotpVerificationRequired)
            assertNotNull("TOTP error message must be shown", rejectedState.totpVerificationError)
            assertTrue(rejectedState.currentDestination != AppDestination.ADMIN_DASHBOARD)

            // 3. Submit genuine Google Authenticator TOTP code -> MUST SUCCEED
            val genuineCode = TotpUtil.generateCurrentCode(staffSecret)
            viewModel.submitTotpVerificationCode(genuineCode)
            advanceUntilIdle()

            val authorizedState = viewModel.uiState.value
            assertTrue("Genuine TOTP code must authorize staff login", authorizedState.isAdminLoggedIn)
            assertFalse("TOTP dialog must close on success", authorizedState.isTotpVerificationRequired)
            assertNull("TOTP error must clear on success", authorizedState.totpVerificationError)
            assertNull("Pending TOTP role must be cleared", authorizedState.pendingTotpStaffRole)
            assertEquals(AppDestination.ADMIN_DASHBOARD, authorizedState.currentDestination)
            assertEquals(true, authorizedState.currentStaffRole?.isTotpEnrolled)
            assertEquals(staffUid, enrolledUidCaptured)
            assertEquals(staffSecret, enrolledSecretCaptured)
            assertEquals(true, enrolledFlagCaptured)
        } finally {
            viewModel.viewModelScope.cancel()
        }
    }
}
