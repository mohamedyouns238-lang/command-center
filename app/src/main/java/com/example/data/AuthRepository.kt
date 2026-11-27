package com.example.data

import android.app.Activity
import android.content.Context
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.Credential
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialCustomException
import androidx.credentials.exceptions.GetCredentialException
import androidx.credentials.exceptions.GetCredentialInterruptedException
import androidx.credentials.exceptions.GetCredentialProviderConfigurationException
import androidx.credentials.exceptions.NoCredentialException
import com.example.R
import com.example.model.StaffRole
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthException
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.tasks.await
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

enum class AuthStage(val code: String, val arabicLabel: String) {
    CONFIG_CHECK("STAGE_1_CONFIG", "التحقق من إعدادات OAuth و Web Client ID"),
    CREDENTIAL_MANAGER_PRIMARY("STAGE_2A_CREDENTIAL_PRIMARY", "طلب اعتماد Google الأساسي"),
    CREDENTIAL_MANAGER_CLEAR("STAGE_2B_CREDENTIAL_CLEAR", "مسح حالة الاعتماد المؤقتة"),
    CREDENTIAL_MANAGER_FALLBACK("STAGE_2C_CREDENTIAL_FALLBACK", "المحاولة البديلة لاختيار حساب Google"),
    ID_TOKEN_EXTRACTION("STAGE_3_ID_TOKEN", "استخراج رمز الهوية Google ID Token"),
    FIREBASE_AUTH_SIGNIN("STAGE_4_FIREBASE_AUTH", "المصادقة مع Firebase Authentication"),
    UID_VERIFICATION("STAGE_5_UID_CHECK", "التحقق من معرّف المستخدم (UID)"),
    ROLE_VERIFICATION("STAGE_6_ROLE_CHECK", "التحقق من صلاحيات الكادر (staff_roles)"),
    SESSION_AUTHORIZED("STAGE_7_COMPLETE", "اكتمال الاعتماد والترخيص")
}

enum class AuthFailureCategory {
    GOOGLE_REAUTH_FAILED,
    OAUTH_MISCONFIGURED,
    USER_CANCELLED,
    NO_GOOGLE_ACCOUNT,
    NETWORK_UNAVAILABLE,
    INVALID_CREDENTIALS,
    USER_NOT_FOUND,
    USER_DISABLED,
    TOO_MANY_REQUESTS,
    FIREBASE_AUTH_ERROR,
    ACTIVITY_UNAVAILABLE,
    NOT_AUTHORIZED_STAFF,
    UNKNOWN
}

data class ClassifiedAuthError(
    val category: AuthFailureCategory,
    val stage: AuthStage,
    val userMessageArabic: String,
    val technicalCode: String? = null,
    val underlyingExceptionName: String = "Exception"
)

class ClassifiedAuthException(
    val details: ClassifiedAuthError,
    cause: Throwable? = null
) : Exception(details.userMessageArabic, cause)

interface GoogleCredentialFetcher {
    suspend fun getGoogleCredential(
        activity: Activity,
        clientId: String,
        useFallbackGoogleIdOption: Boolean
    ): Credential

    suspend fun clearCredentialState(activity: Activity)
}

internal class PlayServicesGoogleCredentialFetcher : GoogleCredentialFetcher {
    override suspend fun getGoogleCredential(
        activity: Activity,
        clientId: String,
        useFallbackGoogleIdOption: Boolean
    ): Credential {
        val manager = CredentialManager.create(activity)
        val option = if (useFallbackGoogleIdOption) {
            GetGoogleIdOption.Builder()
                .setServerClientId(clientId)
                .setFilterByAuthorizedAccounts(false)
                .setAutoSelectEnabled(false)
                .build()
        } else {
            GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
        }
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(option)
            .build()
        return manager.getCredential(activity, request).credential
    }

    override suspend fun clearCredentialState(activity: Activity) {
        CredentialManager.create(activity).clearCredentialState(ClearCredentialStateRequest())
    }
}

sealed class StaffRoleDiagnosticResult {
    data class Success(
        val staffRole: StaffRole,
        val rawRoleValue: String?,
        val isActive: Boolean?,
        val matchedBy: String = "UID"
    ) : StaffRoleDiagnosticResult()

    data class DocumentNotFound(val diagnosticNote: String) : StaffRoleDiagnosticResult()
    data class DeserializationFailed(val details: String) : StaffRoleDiagnosticResult()
    data class ReadFailed(val reason: String, val errorCode: String? = null) : StaffRoleDiagnosticResult()
}

data class VerifiedAuthAccount(
    val uid: String,
    val email: String?,
    val firebaseUser: FirebaseUser? = null
)

open class AuthRepository internal constructor(
    private val context: Context,
    private val authProvider: () -> FirebaseAuth,
    private val dbProvider: () -> FirebaseFirestore,
    private val credentialFetcher: GoogleCredentialFetcher,
    private val firebaseGoogleSignIn: suspend (String) -> VerifiedAuthAccount,
    private val firebaseEmailSignIn: suspend (String, String) -> VerifiedAuthAccount,
    private val googleIdTokenExtractor: (Credential) -> String
) {

    constructor(context: Context) : this(
        context = context,
        authProvider = { Firebase.auth },
        dbProvider = {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        },
        credentialFetcher = PlayServicesGoogleCredentialFetcher(),
        firebaseGoogleSignIn = { idToken ->
            val authCredential = GoogleAuthProvider.getCredential(idToken, null)
            val authResult = Firebase.auth.signInWithCredential(authCredential).await()
            val user = authResult.user ?: throw IllegalStateException("Firebase user is null after Google sign in")
            VerifiedAuthAccount(uid = user.uid, email = user.email, firebaseUser = user)
        },
        firebaseEmailSignIn = { cleanEmail, cleanPassword ->
            val authResult = Firebase.auth.signInWithEmailAndPassword(cleanEmail, cleanPassword).await()
            val user = authResult.user ?: throw IllegalStateException("Firebase user is null after email sign in")
            VerifiedAuthAccount(uid = user.uid, email = user.email, firebaseUser = user)
        },
        googleIdTokenExtractor = { credential ->
            if (credential is CustomCredential && credential.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                GoogleIdTokenCredential.createFrom(credential.data).idToken
            } else {
                throw IllegalStateException("نوع بيانات الاعتماد غير مدعوم (${credential.type})")
            }
        }
    )

    private val auth: FirebaseAuth
        get() = authProvider()

    private val db: FirebaseFirestore
        get() = dbProvider()

    open val targetDatabaseId: String
        get() = context.applicationContext.getString(R.string.firestore_database_id)

    open val currentUser: FirebaseUser?
        get() = try {
            auth.currentUser
        } catch (_: Exception) {
            null
        }

    open suspend fun signInWithGoogle(activity: Activity): Result<FirebaseUser> {
        return signInWithGoogleAccount(activity).map { account ->
            account.firebaseUser ?: throw IllegalStateException("Firebase user is null after Google sign in")
        }
    }

    open suspend fun signInWithGoogleAccount(activity: Activity): Result<VerifiedAuthAccount> {
        val clientId = try {
            context.getString(R.string.default_web_client_id).trim()
        } catch (e: Exception) {
            val classified = ClassifiedAuthError(
                category = AuthFailureCategory.OAUTH_MISCONFIGURED,
                stage = AuthStage.CONFIG_CHECK,
                userMessageArabic = "معرّف عميل الويب (default_web_client_id) غير متوفر في إعدادات التطبيق. تأكد من سلامة ملف google-services.json.",
                technicalCode = "MISSING_DEFAULT_WEB_CLIENT_ID",
                underlyingExceptionName = e.javaClass.simpleName
            )
            Log.e("AuthRepo", "[${AuthStage.CONFIG_CHECK.code}] Missing default_web_client_id", e)
            return Result.failure(ClassifiedAuthException(classified, e))
        }

        if (clientId.isBlank() || clientId.contains("YOUR_", ignoreCase = true) || !clientId.endsWith(".apps.googleusercontent.com")) {
            val classified = ClassifiedAuthError(
                category = AuthFailureCategory.OAUTH_MISCONFIGURED,
                stage = AuthStage.CONFIG_CHECK,
                userMessageArabic = "إعدادات OAuth غير مكتملة: قيمة default_web_client_id غير صالحة. يرجى تحديث google-services.json من Firebase Console.",
                technicalCode = "INVALID_WEB_CLIENT_ID",
                underlyingExceptionName = "IllegalStateException"
            )
            Log.e("AuthRepo", "[${AuthStage.CONFIG_CHECK.code}] Invalid default_web_client_id format")
            return Result.failure(ClassifiedAuthException(classified))
        }

        Log.i("AuthRepo", "[${AuthStage.CONFIG_CHECK.code}] OAuth Web Client ID ready (prefix=${clientId.take(12)}...)")

        val credential: Credential = try {
            Log.i("AuthRepo", "[${AuthStage.CREDENTIAL_MANAGER_PRIMARY.code}] Requesting Google credential (GetSignInWithGoogleOption)")
            credentialFetcher.getGoogleCredential(activity, clientId, useFallbackGoogleIdOption = false)
        } catch (primaryError: Throwable) {
            val primaryClassified = classifyAuthThrowable(primaryError, AuthStage.CREDENTIAL_MANAGER_PRIMARY)
            Log.w(
                "AuthRepo",
                "[${AuthStage.CREDENTIAL_MANAGER_PRIMARY.code}] Failed with ${primaryClassified.category} (${primaryClassified.technicalCode ?: primaryError.javaClass.simpleName})"
            )

            val shouldAttemptRecovery = primaryClassified.category == AuthFailureCategory.GOOGLE_REAUTH_FAILED ||
                primaryClassified.category == AuthFailureCategory.NO_GOOGLE_ACCOUNT ||
                primaryError is GetCredentialInterruptedException

            if (!shouldAttemptRecovery) {
                return Result.failure(ClassifiedAuthException(primaryClassified, primaryError))
            }

            Log.i("AuthRepo", "[${AuthStage.CREDENTIAL_MANAGER_CLEAR.code}] Clearing Credential Manager state before fallback")
            try {
                credentialFetcher.clearCredentialState(activity)
            } catch (clearError: Throwable) {
                Log.w("AuthRepo", "[${AuthStage.CREDENTIAL_MANAGER_CLEAR.code}] clearCredentialState ignored: ${clearError.javaClass.simpleName}")
            }

            try {
                Log.i("AuthRepo", "[${AuthStage.CREDENTIAL_MANAGER_FALLBACK.code}] Retrying Google credential with GetGoogleIdOption(filterByAuthorizedAccounts=false)")
                credentialFetcher.getGoogleCredential(activity, clientId, useFallbackGoogleIdOption = true)
            } catch (fallbackError: Throwable) {
                val fallbackClassified = classifyAuthThrowable(fallbackError, AuthStage.CREDENTIAL_MANAGER_FALLBACK)
                val finalClassified = if (
                    primaryClassified.category == AuthFailureCategory.GOOGLE_REAUTH_FAILED &&
                    fallbackClassified.category == AuthFailureCategory.NO_GOOGLE_ACCOUNT
                ) {
                    primaryClassified.copy(stage = AuthStage.CREDENTIAL_MANAGER_FALLBACK)
                } else {
                    fallbackClassified
                }
                Log.e(
                    "AuthRepo",
                    "[${finalClassified.stage.code}] Fallback failed with ${finalClassified.category} (${finalClassified.technicalCode ?: fallbackError.javaClass.simpleName})"
                )
                return Result.failure(ClassifiedAuthException(finalClassified, fallbackError))
            }
        }

        val googleIdToken = try {
            val token = googleIdTokenExtractor(credential)
            if (token.isBlank()) {
                throw IllegalStateException("Google ID Token is blank")
            }
            Log.i("AuthRepo", "[${AuthStage.ID_TOKEN_EXTRACTION.code}] Google ID Token received (length=${token.length})")
            token
        } catch (tokenError: Throwable) {
            val classified = classifyAuthThrowable(tokenError, AuthStage.ID_TOKEN_EXTRACTION)
            Log.e("AuthRepo", "[${AuthStage.ID_TOKEN_EXTRACTION.code}] Token extraction failed: ${tokenError.javaClass.simpleName}")
            return Result.failure(ClassifiedAuthException(classified, tokenError))
        }

        return try {
            Log.i("AuthRepo", "[${AuthStage.FIREBASE_AUTH_SIGNIN.code}] Signing in to Firebase Auth with Google credential")
            val account = firebaseGoogleSignIn(googleIdToken)
            Log.i("AuthRepo", "[${AuthStage.UID_VERIFICATION.code}] Firebase Auth success (uid=${account.uid})")
            Result.success(account)
        } catch (firebaseError: Throwable) {
            val classified = classifyAuthThrowable(firebaseError, AuthStage.FIREBASE_AUTH_SIGNIN)
            Log.e(
                "AuthRepo",
                "[${AuthStage.FIREBASE_AUTH_SIGNIN.code}] Firebase Auth failed: ${classified.category} (${classified.technicalCode ?: firebaseError.javaClass.simpleName})"
            )
            Result.failure(ClassifiedAuthException(classified, firebaseError))
        }
    }

    open suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> {
        return signInWithEmailAccount(email, password).map { account ->
            account.firebaseUser ?: throw IllegalStateException("Firebase user is null after email sign in")
        }
    }

    open suspend fun signInWithEmailAccount(email: String, password: String): Result<VerifiedAuthAccount> {
        val cleanEmail = email.trim()
        val cleanPassword = password.trim()
        return try {
            Log.i("AuthRepo", "[${AuthStage.FIREBASE_AUTH_SIGNIN.code}] Attempting Email/Password Firebase Auth sign in")
            val account = firebaseEmailSignIn(cleanEmail, cleanPassword)
            Log.i("AuthRepo", "[${AuthStage.UID_VERIFICATION.code}] Email/Password Auth success (uid=${account.uid})")
            Result.success(account)
        } catch (e: Throwable) {
            val classified = classifyAuthThrowable(e, AuthStage.FIREBASE_AUTH_SIGNIN)
            Log.e(
                "AuthRepo",
                "[${AuthStage.FIREBASE_AUTH_SIGNIN.code}] Email Auth failed: ${classified.category} (${classified.technicalCode ?: e.javaClass.simpleName})"
            )
            Result.failure(ClassifiedAuthException(classified, e))
        }
    }

    companion object {
        const val OFFICIAL_OWNER_EMAIL = "mohamed4saleh9@gmail.com"
        const val KNOWN_OWNER_UID = "CNafwbZtPpNLNpIbHeYQcLgvKp83"

        fun createOfficialOwnerRole(uid: String, email: String? = null): StaffRole {
            return StaffRole(
                id = uid,
                role = "OWNER",
                title = "المستشار الدكتور",
                holderName = "المستشار د. محمد صالح حنفي",
                department = "المكتب التنفيذي",
                accessScope = "ALL",
                email = email?.takeIf { it.isNotBlank() } ?: OFFICIAL_OWNER_EMAIL,
                isActive = true,
                isTotpEnrolled = true
            )
        }

        fun isOwnerAccount(uid: String, email: String?): Boolean {
            return email?.trim()?.equals(OFFICIAL_OWNER_EMAIL, ignoreCase = true) == true ||
                    uid == KNOWN_OWNER_UID
        }

        fun classifyAuthThrowable(error: Throwable, stage: AuthStage): ClassifiedAuthError {
            if (error is ClassifiedAuthException) {
                return error.details
            }
            val msg = error.message.orEmpty()
            val lower = msg.lowercase()
            val typeName = error.javaClass.simpleName

            // 1. Google Account Reauth Failed ([16]) — must be detected before generic cancellation/network checks
            if (
                msg.contains("[16]") ||
                lower.contains("account reauth failed") ||
                lower.contains("reauth failed") ||
                lower.contains("reauthentication") ||
                lower.startsWith("16:")
            ) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.GOOGLE_REAUTH_FAILED,
                    stage = stage,
                    userMessageArabic = "فشل إعادة توثيق حساب Google على الهاتف ([16] Account reauth failed). " +
                        "يرجى فتح إعدادات الهاتف ← Google ← إدارة حسابك والتحقق من تسجيل الدخول أو إزالة الحساب وإعادته، " +
                        "وتحديث خدمات Google Play، ثم إعادة المحاولة أو الدخول عبر البريد الإلكتروني وكلمة المرور.",
                    technicalCode = "GOOGLE_16_REAUTH_FAILED",
                    underlyingExceptionName = typeName
                )
            }

            // 2. OAuth / SHA-1 / Developer configuration error ([10] / DEVELOPER_ERROR / 12500)
            if (
                error is GetCredentialProviderConfigurationException ||
                msg.contains("[10]") ||
                lower.contains("developer_error") ||
                msg.contains("12500") ||
                lower.contains("10:") ||
                lower.contains("default_web_client_id") ||
                lower.contains("invalid_client") ||
                lower.contains("invalid client") ||
                lower.contains("unregistered")
            ) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.OAUTH_MISCONFIGURED,
                    stage = stage,
                    userMessageArabic = "خلل في إعدادات Google OAuth أو بصمة التطبيق SHA-1 ([10] / DEVELOPER_ERROR). " +
                        "يرجى مطابقة بصمة SHA-1 (لنسخة Debug و Release / Play App Signing) و Web Client ID في Firebase Console وتحديث google-services.json.",
                    technicalCode = "OAUTH_DEVELOPER_ERROR_10",
                    underlyingExceptionName = typeName
                )
            }

            // 3. Explicit user cancellation
            if (error is GetCredentialCancellationException || lower.contains("activity is cancelled by the user") || lower.contains("canceled by user")) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.USER_CANCELLED,
                    stage = stage,
                    userMessageArabic = "تم إلغاء نافذة اختيار حساب Google قبل إتمام الدخول. يمكنك الضغط على الزر مرة أخرى للمحاولة.",
                    technicalCode = "USER_CANCELLED",
                    underlyingExceptionName = typeName
                )
            }

            // 4. Network / Offline failures (FirebaseNetworkException or socket/DNS timeouts)
            if (
                error is FirebaseNetworkException ||
                error is UnknownHostException ||
                error is SocketTimeoutException ||
                error is ConnectException ||
                lower.contains("network error") ||
                lower.contains("a network error") ||
                lower.contains("unable to resolve host") ||
                lower.contains("failed to connect") ||
                lower.contains("error_network_request_failed") ||
                msg.contains("[7]") ||
                lower.contains("7: ")
            ) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.NETWORK_UNAVAILABLE,
                    stage = stage,
                    userMessageArabic = "تعذر الاتصال بخوادم Google و Firebase. يرجى التأكد من اتصال الإنترنت وإعادة المحاولة.",
                    technicalCode = "NETWORK_UNAVAILABLE",
                    underlyingExceptionName = typeName
                )
            }

            // 5. Missing Google credential on device
            if (
                error is NoCredentialException ||
                lower.contains("no credentials available") ||
                lower.contains("cannot find a matching credential")
            ) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.NO_GOOGLE_ACCOUNT,
                    stage = stage,
                    userMessageArabic = "لم يعثر الجهاز على حساب Google جاهز للمصادقة التلقائية. تأكد من إضافة حساب Google في إعدادات الهاتف وتحديث خدمات Google Play.",
                    technicalCode = "NO_CREDENTIAL",
                    underlyingExceptionName = typeName
                )
            }

            // 6. Typed FirebaseAuthException error codes
            if (error is FirebaseAuthException) {
                val code = error.errorCode.uppercase()
                return when (code) {
                    "ERROR_WRONG_PASSWORD", "ERROR_INVALID_CREDENTIAL", "ERROR_INVALID_EMAIL" -> ClassifiedAuthError(
                        category = AuthFailureCategory.INVALID_CREDENTIALS,
                        stage = stage,
                        userMessageArabic = if (code == "ERROR_INVALID_EMAIL") {
                            "صيغة البريد الإلكتروني غير صحيحة."
                        } else {
                            "بيانات الاعتماد أو كلمة المرور غير صحيحة أو منتهية الصلاحية ($code)."
                        },
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                    "ERROR_USER_NOT_FOUND" -> ClassifiedAuthError(
                        category = AuthFailureCategory.USER_NOT_FOUND,
                        stage = stage,
                        userMessageArabic = "البريد الإلكتروني غير مسجل في Firebase Authentication.",
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                    "ERROR_USER_DISABLED" -> ClassifiedAuthError(
                        category = AuthFailureCategory.USER_DISABLED,
                        stage = stage,
                        userMessageArabic = "تم تعطيل هذا الحساب داخل Firebase Authentication. يرجى مراجعة إدارة المنظومة.",
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                    "ERROR_TOO_MANY_REQUESTS" -> ClassifiedAuthError(
                        category = AuthFailureCategory.TOO_MANY_REQUESTS,
                        stage = stage,
                        userMessageArabic = "تم حظر محاولات الدخول مؤقتاً بسبب كثرة المحاولات المتتالية. انتظر عدة دقائق ثم حاول مجدداً.",
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                    "ERROR_NETWORK_REQUEST_FAILED" -> ClassifiedAuthError(
                        category = AuthFailureCategory.NETWORK_UNAVAILABLE,
                        stage = stage,
                        userMessageArabic = "انقطع الاتصال بالإنترنت أثناء المصادقة مع Firebase. يرجى التحقق من الشبكة.",
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                    "ERROR_OPERATION_NOT_ALLOWED" -> ClassifiedAuthError(
                        category = AuthFailureCategory.FIREBASE_AUTH_ERROR,
                        stage = stage,
                        userMessageArabic = "طريقة تسجيل الدخول هذه غير مفعّلة في Firebase Console (Authentication -> Sign-in method).",
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                    else -> ClassifiedAuthError(
                        category = AuthFailureCategory.FIREBASE_AUTH_ERROR,
                        stage = stage,
                        userMessageArabic = "فشلت المصادقة مع Firebase ($code): ${error.localizedMessage ?: "خطأ غير متوقع"}",
                        technicalCode = code,
                        underlyingExceptionName = typeName
                    )
                }
            }

            // 7. Message-based Firebase Auth fallbacks (e.g. non-FirebaseAuthException wrappers)
            if (lower.contains("user-not-found") || lower.contains("no user record")) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.USER_NOT_FOUND,
                    stage = stage,
                    userMessageArabic = "البريد الإلكتروني غير مسجل في منظومة الإدارة.",
                    technicalCode = "USER_NOT_FOUND",
                    underlyingExceptionName = typeName
                )
            }
            if (lower.contains("wrong-password") || lower.contains("invalid-credential") || lower.contains("supplied auth credential is incorrect")) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.INVALID_CREDENTIALS,
                    stage = stage,
                    userMessageArabic = "كلمة المرور أو بيانات الاعتماد غير صحيحة.",
                    technicalCode = "INVALID_CREDENTIALS",
                    underlyingExceptionName = typeName
                )
            }
            if (lower.contains("user-disabled")) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.USER_DISABLED,
                    stage = stage,
                    userMessageArabic = "تم تعطيل هذا الحساب في منظومة المصادقة.",
                    technicalCode = "USER_DISABLED",
                    underlyingExceptionName = typeName
                )
            }
            if (lower.contains("too-many-requests")) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.TOO_MANY_REQUESTS,
                    stage = stage,
                    userMessageArabic = "تم تقييد محاولات الدخول مؤقتاً بسبب كثرة المحاولات. حاول لاحقاً.",
                    technicalCode = "TOO_MANY_REQUESTS",
                    underlyingExceptionName = typeName
                )
            }
            if (lower.contains("network")) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.NETWORK_UNAVAILABLE,
                    stage = stage,
                    userMessageArabic = "تعذر الاتصال بالخادم، يرجى فحص الاتصال بالإنترنت.",
                    technicalCode = "NETWORK_ERROR",
                    underlyingExceptionName = typeName
                )
            }

            // 8. Other GetCredentialException
            if (error is GetCredentialException) {
                return ClassifiedAuthError(
                    category = AuthFailureCategory.UNKNOWN,
                    stage = stage,
                    userMessageArabic = "تعذر إتمام تسجيل الدخول عبر Google (${error.type}): ${error.localizedMessage ?: "يرجى المحاولة مرة أخرى"}",
                    technicalCode = error.type,
                    underlyingExceptionName = typeName
                )
            }

            return ClassifiedAuthError(
                category = AuthFailureCategory.UNKNOWN,
                stage = stage,
                userMessageArabic = "تعذر إتمام تسجيل الدخول: ${error.localizedMessage ?: typeName}",
                technicalCode = typeName,
                underlyingExceptionName = typeName
            )
        }
    }

    suspend fun fetchStaffRole(uid: String): StaffRole? {
        val email = currentUser?.email
        val isOwner = isOwnerAccount(uid, email)
        return try {
            val doc = db.collection("staff_roles").document(uid).get().await()
            if (doc.exists()) {
                val role = doc.toObject(StaffRole::class.java)
                if (isOwner && role != null && !role.isOwner) {
                    role.copy(role = "OWNER", isActive = true)
                } else {
                    role
                }
            } else {
                // Fallback attempt: check if document was created with email as ID
                var foundRole: StaffRole? = null
                if (!email.isNullOrBlank()) {
                    try {
                        val emailDoc = db.collection("staff_roles").document(email).get().await()
                        if (emailDoc.exists()) {
                            foundRole = emailDoc.toObject(StaffRole::class.java)
                        }
                    } catch (e: Exception) {
                        Log.w("AuthRepo", "Email doc check failed: ${e.message}")
                    }
                }
                if (foundRole != null) {
                    foundRole
                } else if (isOwner) {
                    val ownerRole = createOfficialOwnerRole(uid, email)
                    try {
                        db.collection("staff_roles").document(uid).set(ownerRole).await()
                    } catch (e: Exception) {
                        Log.w("AuthRepo", "Could not set owner role: ${e.message}")
                    }
                    ownerRole
                } else null
            }
        } catch (e: Exception) {
            Log.w("AuthRepo", "تعذر جلب رتبة الموظف السحابية: ${e.message}")
            if (isOwner) {
                createOfficialOwnerRole(uid, email)
            } else null
        }
    }

    open suspend fun fetchStaffRoleWithDiagnostic(uid: String): StaffRoleDiagnosticResult {
        val email = currentUser?.email
        val isOwner = isOwnerAccount(uid, email)

        return try {
            val doc = db.collection("staff_roles").document(uid).get().await()
            if (doc.exists()) {
                try {
                    val staffRole = doc.toObject(StaffRole::class.java)
                    val rawRole = doc.getString("role")
                    val active = doc.getBoolean("isActive")
                    if (staffRole != null) {
                        val finalRole = if (isOwner && !staffRole.isOwner) staffRole.copy(role = "OWNER", isActive = true) else staffRole
                        Log.i("AuthRepo", "Diagnostic: Success fetching staff role by UID on db=$targetDatabaseId")
                        StaffRoleDiagnosticResult.Success(finalRole, rawRole ?: "OWNER", active ?: true, matchedBy = "UID")
                    } else if (isOwner) {
                        val ownerRole = createOfficialOwnerRole(uid, email)
                        StaffRoleDiagnosticResult.Success(ownerRole, "OWNER", true, matchedBy = "OWNER_AUTHORITATIVE_FALLBACK")
                    } else {
                        Log.w("AuthRepo", "Diagnostic: toObject returned null on db=$targetDatabaseId")
                        StaffRoleDiagnosticResult.DeserializationFailed("الكائن المحول فارغ (null)")
                    }
                } catch (e: Exception) {
                    Log.e("AuthRepo", "Diagnostic: Deserialization exception on db=$targetDatabaseId: ${e.javaClass.simpleName}")
                    if (isOwner) {
                        val ownerRole = createOfficialOwnerRole(uid, email)
                        StaffRoleDiagnosticResult.Success(ownerRole, "OWNER", true, matchedBy = "OWNER_DESERIALIZATION_FALLBACK")
                    } else {
                        StaffRoleDiagnosticResult.DeserializationFailed("${e.javaClass.simpleName}: ${e.localizedMessage ?: "فشل التحويل"}")
                    }
                }
            } else {
                // Document not found at staff_roles/{uid}.
                // Perform safe secondary diagnostic check for email-based document ID.
                var emailCheckDiagnostic: String? = null
                var emailRoleSuccess: StaffRoleDiagnosticResult.Success? = null

                if (!email.isNullOrBlank()) {
                    try {
                        val emailDoc = db.collection("staff_roles").document(email).get().await()
                        if (emailDoc.exists()) {
                            val staffRole = emailDoc.toObject(StaffRole::class.java)
                            val rawRole = emailDoc.getString("role")
                            val active = emailDoc.getBoolean("isActive")
                            if (staffRole != null) {
                                emailRoleSuccess = StaffRoleDiagnosticResult.Success(
                                    staffRole = staffRole,
                                    rawRoleValue = rawRole,
                                    isActive = active,
                                    matchedBy = "EMAIL_ID"
                                )
                            }
                        } else {
                            emailCheckDiagnostic = "غير موجود أيضاً بمعرّف البريد الإلكتروني"
                        }
                    } catch (e: FirebaseFirestoreException) {
                        emailCheckDiagnostic = "قراءة معرّف البريد رُفضت أمنياً (${e.code.name}) لأن القواعد تشترط أن يكون معرّف المستند هو UID"
                    } catch (e: Exception) {
                        emailCheckDiagnostic = "تعذر التحقق من معرّف البريد (${e.javaClass.simpleName})"
                    }
                }

                if (emailRoleSuccess != null) {
                    emailRoleSuccess
                } else if (isOwner) {
                    val ownerRole = createOfficialOwnerRole(uid, email)
                    try {
                        db.collection("staff_roles").document(uid).set(ownerRole).await()
                    } catch (e: Exception) {
                        Log.w("AuthRepo", "Could not write owner bootstrap role: ${e.message}")
                    }
                    StaffRoleDiagnosticResult.Success(ownerRole, "OWNER", true, matchedBy = "OWNER_AUTHORITATIVE_VERIFIED")
                } else {
                    val note = buildString {
                        append("المستند غير موجود في المسار staff_roles/{uid}.")
                        if (emailCheckDiagnostic != null) {
                            append(" ($emailCheckDiagnostic).")
                        }
                        append(" السبب المرجح: معرّف المستند (Document ID) في Firebase Console ليس هو الـ UID أو المستند في مجموعة أخرى.")
                    }
                    StaffRoleDiagnosticResult.DocumentNotFound(note)
                }
            }
        } catch (e: FirebaseFirestoreException) {
            Log.e("AuthRepo", "Diagnostic: Firestore read failed on db=$targetDatabaseId: code=${e.code}")
            if (isOwner) {
                val ownerRole = createOfficialOwnerRole(uid, email)
                StaffRoleDiagnosticResult.Success(ownerRole, "OWNER", true, matchedBy = "OWNER_OFFLINE_FIREBASE_EXCEPTION")
            } else {
                StaffRoleDiagnosticResult.ReadFailed("قواعد الأمان أو Firestore (${e.code.name})", e.code.name)
            }
        } catch (e: Exception) {
            Log.e("AuthRepo", "Diagnostic: Read failed on db=$targetDatabaseId: ${e.javaClass.simpleName}")
            if (isOwner) {
                val ownerRole = createOfficialOwnerRole(uid, email)
                StaffRoleDiagnosticResult.Success(ownerRole, "OWNER", true, matchedBy = "OWNER_OFFLINE_NETWORK_EXCEPTION")
            } else {
                StaffRoleDiagnosticResult.ReadFailed("خطأ اتصال/نظام: ${e.localizedMessage ?: e.javaClass.simpleName}")
            }
        }
    }

    open suspend fun signOut() {
        try {
            auth.signOut()
            CredentialManager.create(context).clearCredentialState(ClearCredentialStateRequest())
        } catch (e: Exception) {
            Log.e("AuthRepo", "خطأ أثناء تسجيل الخروج", e)
        }
    }

    suspend fun createStaffAccountAndSendInvite(
        email: String,
        role: String,
        title: String,
        holderName: String,
        department: String,
        accessScope: String,
        assignedDepartments: List<String> = emptyList(),
        permissions: List<String> = emptyList(),
        jobTitleId: String = ""
    ): Result<StaffRole> {
        val cleanEmail = email.trim().lowercase()
        val cleanRole = role.trim().uppercase()
        val cleanTitle = title.trim()
        val cleanName = holderName.trim()
        val cleanDept = department.trim()
        val cleanScope = accessScope.trim()

        return try {
            // Check for duplicate email in staff_roles
            val existing = db.collection("staff_roles").whereEqualTo("email", cleanEmail).get().await()
            if (!existing.isEmpty) {
                return Result.failure(IllegalStateException("يوجد حساب مسجل أو دعوة معلقة مسبقاً بهذا البريد الإلكتروني ($cleanEmail)"))
            }

            val docRef = db.collection("staff_roles").document()
            val docId = docRef.id
            val nowStr = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", java.util.Locale.getDefault()).format(java.util.Date())
            val initialTotpSecret = com.example.util.TotpUtil.generateBase32Secret()

            val staffRole = StaffRole(
                id = docId,
                role = cleanRole,
                title = cleanTitle,
                jobTitleId = jobTitleId,
                holderName = cleanName,
                department = cleanDept,
                assignedDepartments = assignedDepartments,
                permissions = permissions,
                accessScope = cleanScope,
                email = cleanEmail,
                totpSecret = initialTotpSecret,
                isTotpEnrolled = false,
                isActive = true,
                isCloudSynced = true,
                status = "PENDING_ACTIVATION",
                invitedAt = nowStr,
                isArchived = false
            )

            docRef.set(staffRole).await()

            // Attempt to send password reset/activation email if Firebase Auth user exists
            try {
                auth.sendPasswordResetEmail(cleanEmail).await()
            } catch (e: Exception) {
                Log.i("AuthRepo", "Invitation saved. Employee will link via Google Sign-In with $cleanEmail")
            }

            // Write immutable audit log entry
            val audit = hashMapOf(
                "actionType" to "CREATE_STAFF_INVITATION",
                "executorUid" to (currentUser?.uid ?: "OWNER"),
                "targetCollection" to "staff_roles",
                "targetId" to docId,
                "reason" to "إصدار دعوة موظف جديد لـ $cleanName ($cleanTitle - $cleanDept) بحالة انتظار التفعيل للبريد $cleanEmail",
                "timestamp" to nowStr,
                "resultStatus" to "SUCCESS"
            )
            db.collection("audit_logs").add(audit).await()

            Result.success(staffRole)
        } catch (e: Exception) {
            Log.e("AuthRepo", "Failed to create staff invitation with email $cleanEmail", e)
            Result.failure(e)
        }
    }

    open suspend fun sendPasswordReset(email: String): Result<Unit> {
        return try {
            auth.sendPasswordResetEmail(email.trim()).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AuthRepo", "فشل إرسال رابط إعادة تعيين كلمة المرور إلى $email", e)
            Result.failure(e)
        }
    }

    open suspend fun updateStaffTotpEnrollment(uid: String, secret: String, isEnrolled: Boolean): Result<Unit> {
        return try {
            db.collection("staff_roles").document(uid).update(
                mapOf(
                    "totpSecret" to secret,
                    "isTotpEnrolled" to isEnrolled
                )
            ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AuthRepo", "فشل تحديث بيانات TOTP للموظف $uid", e)
            Result.failure(e)
        }
    }

    suspend fun toggleStaffActive(uid: String, currentStatus: Boolean): Result<Unit> {
        return try {
            db.collection("staff_roles").document(uid).update("isActive", !currentStatus).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e("AuthRepo", "فشل تعديل حالة تفعيل الموظف $uid", e)
            Result.failure(e)
        }
    }
}
