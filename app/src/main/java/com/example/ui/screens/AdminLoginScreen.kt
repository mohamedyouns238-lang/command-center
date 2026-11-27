package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.animation.core.*
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppDestination
import com.example.BuildConfig
import com.example.MainViewModel
import com.example.R
import com.example.data.AuthFailureCategory
import com.example.ui.theme.*

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun AdminLoginScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var staffId by remember { mutableStateOf("") }
    var passkey by remember { mutableStateOf("") }
    var showForgotPasswordDialog by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val scrollState = rememberScrollState()

    if (uiState.isTotpVerificationRequired && uiState.pendingTotpStaffRole != null) {
        TotpVerificationChallengeDialog(
            staffRole = uiState.pendingTotpStaffRole!!,
            errorMessage = uiState.totpVerificationError,
            onConfirm = { code ->
                viewModel.submitTotpVerificationCode(code)
            },
            onDismiss = {
                viewModel.dismissTotpVerification()
            }
        )
    }

    if (showForgotPasswordDialog) {
        ForgotPasswordModal(
            onDismiss = { showForgotPasswordDialog = false },
            onSubmit = { email ->
                viewModel.sendStaffPasswordResetEmail(email)
                showForgotPasswordDialog = false
            }
        )
    }

    fun attemptEmailLogin() {
        if (staffId.isNotBlank() && passkey.isNotBlank()) {
            focusManager.clearFocus()
            viewModel.signInWithEmail(staffId.trim(), passkey.trim())
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
        val isLandscape = maxWidth > maxHeight && maxHeight < 600.dp
        val isTablet = maxWidth >= 600.dp

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .padding(horizontal = if (isTablet) 32.dp else 16.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.6f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .widthIn(max = if (isLandscape) 820.dp else 480.dp)
                    .fillMaxWidth()
            ) {
                if (isLandscape) {
                    // Landscape Mode: Side-by-side two columns layout
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalArrangement = Arrangement.spacedBy(20.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Left Column: Emblem & Institutional Titles
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .border(2.dp, GoldPrimary, RoundedCornerShape(16.dp))
                                    .background(NavyDark),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.msh_official_logo),
                                    contentDescription = "الشعار الرسمي MSH لمركز القيادة والتواصل لخدمة المواطنين",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            val infiniteTransition = rememberInfiniteTransition(label = "login_logo_live_pulse")
                            val alpha by infiniteTransition.animateFloat(
                                initialValue = 0.2f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(600, easing = LinearEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "login_live_dot_alpha"
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFE53935).copy(alpha = alpha))
                            )

                            Text(
                                text = "مركز القيادة والتواصل",
                                style = MaterialTheme.typography.titleLarge,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )

                            Text(
                                text = "لخدمة المواطنين",
                                style = MaterialTheme.typography.titleMedium,
                                color = GoldDark,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )

                            SecurityNoticeBanner()
                        }

                        // Right Column: Inputs & Action Buttons
                        Column(
                            modifier = Modifier.weight(1.2f),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            LoginCredentialsInputs(
                                staffId = staffId,
                                onStaffIdChange = {
                                    staffId = it
                                    if (uiState.authErrorMessage != null) viewModel.clearAuthError()
                                },
                                passkey = passkey,
                                onPasskeyChange = {
                                    passkey = it
                                    if (uiState.authErrorMessage != null) viewModel.clearAuthError()
                                },
                                onNext = { focusManager.moveFocus(FocusDirection.Down) },
                                onDone = { attemptEmailLogin() }
                            )

                            uiState.authErrorMessage?.let { errorMsg ->
                                AuthErrorDiagnosticBanner(
                                    errorMessage = errorMsg,
                                    failureCategory = uiState.lastAuthFailureCategory,
                                    diagnosticStage = uiState.lastAuthDiagnosticStage,
                                    onDismiss = { viewModel.clearAuthError() }
                                )
                            }

                            LoginActionButtons(
                                isLoading = uiState.isAuthLoading,
                                onEmailLogin = { attemptEmailLogin() },
                                onGoogleLogin = {
                                    if (activity != null) {
                                        viewModel.signInWithGoogle(activity)
                                    } else {
                                        viewModel.reportAuthUiError("تعذر فتح نافذة مصادقة Google لأن سياق الشاشة الحالي (Activity) غير متاح.")
                                    }
                                },
                                onForgotPassword = { showForgotPasswordDialog = true }
                            )
                        }
                    }
                } else {
                    // Portrait Mode: Single well-padded scrollable column
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        // Institutional Emblem
                        Box(
                            modifier = Modifier
                                .size(96.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(2.dp, GoldPrimary, RoundedCornerShape(18.dp))
                                .background(NavyDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.msh_official_logo),
                                contentDescription = "الشعار الرسمي MSH لمركز القيادة والتواصل لخدمة المواطنين",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Text(
                            text = "مركز القيادة والتواصل",
                            style = MaterialTheme.typography.headlineMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "لخدمة المواطنين",
                            style = MaterialTheme.typography.titleMedium,
                            color = GoldDark,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "الوصول مقتصر على مستشاري المكتب والكوادر الإدارية المصرح لها.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )

                        SecurityNoticeBanner()

                        LoginCredentialsInputs(
                            staffId = staffId,
                            onStaffIdChange = {
                                staffId = it
                                if (uiState.authErrorMessage != null) viewModel.clearAuthError()
                            },
                            passkey = passkey,
                            onPasskeyChange = {
                                passkey = it
                                if (uiState.authErrorMessage != null) viewModel.clearAuthError()
                            },
                            onNext = { focusManager.moveFocus(FocusDirection.Down) },
                            onDone = { attemptEmailLogin() }
                        )

                        uiState.authErrorMessage?.let { errorMsg ->
                            AuthErrorDiagnosticBanner(
                                errorMessage = errorMsg,
                                failureCategory = uiState.lastAuthFailureCategory,
                                diagnosticStage = uiState.lastAuthDiagnosticStage,
                                onDismiss = { viewModel.clearAuthError() }
                            )
                        }

                        LoginActionButtons(
                            isLoading = uiState.isAuthLoading,
                            onEmailLogin = { attemptEmailLogin() },
                            onGoogleLogin = {
                                if (activity != null) {
                                    viewModel.signInWithGoogle(activity)
                                } else {
                                    viewModel.reportAuthUiError("تعذر فتح نافذة مصادقة Google لأن سياق الشاشة الحالي (Activity) غير متاح.")
                                }
                            },
                            onForgotPassword = { showForgotPasswordDialog = true }
                        )

                        if (uiState.currentFirebaseUser != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = GoldContainer.copy(alpha = 0.8f),
                                border = BorderStroke(1.dp, GoldDark),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = "المستخدم الحالي: ${uiState.currentFirebaseUser?.email ?: "حساب مسجل"}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = OnGoldContainer,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = { viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD) },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth().testTag("btn_resume_dashboard")
                                    ) {
                                        Icon(imageVector = Icons.Default.Dashboard, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("الانتقال المباشر لمركز القيادة والتحكم", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        TextButton(
                            onClick = { viewModel.navigateTo(AppDestination.SYSTEM_DIAGNOSTICS) },
                            modifier = Modifier.testTag("btn_open_system_diagnostics")
                        ) {
                            Icon(imageVector = Icons.Default.Dns, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "فحص وتشخيص الصلاحيات وقاعدة البيانات",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldDark,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Text(
                            text = "ملاحظة: تصفح الخدمات وتقديم الطلبات العامة متاح للجميع دون الحاجة لتسجيل دخول.",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SecurityNoticeBanner() {
    Surface(
        color = GoldContainer.copy(alpha = 0.7f),
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, GoldDark.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Lock,
                    contentDescription = null,
                    tint = OnGoldContainer,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = "تنبيه الأمان والخصوصية",
                    style = MaterialTheme.typography.labelMedium,
                    color = OnGoldContainer,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "• يتاح تسجيل الدخول الإداري حصرياً عبر البريد المعتمد أو حساب Google الموثق.\n• لوحة التحكم مخصصة للموظفين وإدارة الطلبات الواردة.",
                style = MaterialTheme.typography.bodySmall,
                color = OnGoldContainer,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun AuthErrorDiagnosticBanner(
    errorMessage: String,
    failureCategory: String?,
    diagnosticStage: String?,
    onDismiss: () -> Unit
) {
    val categoryTitle = when (failureCategory) {
        AuthFailureCategory.GOOGLE_REAUTH_FAILED.name -> "فشل إعادة توثيق حساب Google على الجهاز ([16])"
        AuthFailureCategory.OAUTH_MISCONFIGURED.name -> "مشكلة في إعدادات Google OAuth أو SHA-1"
        AuthFailureCategory.NETWORK_UNAVAILABLE.name -> "تعذر الاتصال بالإنترنت"
        AuthFailureCategory.NOT_AUTHORIZED_STAFF.name -> "الحساب غير مصرح له إدارياً"
        AuthFailureCategory.USER_CANCELLED.name -> "تم إلغاء عملية تسجيل الدخول"
        AuthFailureCategory.NO_GOOGLE_ACCOUNT.name -> "لا يوجد حساب Google جاهز على الجهاز"
        AuthFailureCategory.INVALID_CREDENTIALS.name,
        AuthFailureCategory.USER_NOT_FOUND.name,
        AuthFailureCategory.USER_DISABLED.name,
        AuthFailureCategory.TOO_MANY_REQUESTS.name,
        AuthFailureCategory.FIREBASE_AUTH_ERROR.name -> "خطأ في المصادقة (Firebase Auth)"
        else -> "تعذر إتمام تسجيل الدخول"
    }

    Surface(
        color = UrgentRedContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.2.dp, UrgentRed),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_auth_error_banner")
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.ErrorOutline,
                        contentDescription = null,
                        tint = UrgentRedText,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = categoryTitle,
                        style = MaterialTheme.typography.labelLarge,
                        color = UrgentRedText,
                        fontWeight = FontWeight.Bold
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("btn_dismiss_auth_error")
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "إغلاق رسالة الخطأ",
                        tint = UrgentRedText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = UrgentRedText,
                lineHeight = 19.sp
            )

            if (!diagnosticStage.isNullOrBlank()) {
                Text(
                    text = "نقطة الفحص: $diagnosticStage",
                    style = MaterialTheme.typography.labelSmall,
                    color = UrgentRedText.copy(alpha = 0.85f),
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun LoginCredentialsInputs(
    staffId: String,
    onStaffIdChange: (String) -> Unit,
    passkey: String,
    onPasskeyChange: (String) -> Unit,
    onNext: () -> Unit,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = staffId,
            onValueChange = onStaffIdChange,
            label = { Text("البريد الإلكتروني الإداري") },
            placeholder = { Text("admin@dr-hanafi-center.org") },
            leadingIcon = {
                Icon(Icons.Default.Email, contentDescription = null, tint = GoldDark)
            },
            colors = officialLightTextFieldColors(),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_admin_staff_id"),
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            ),
            keyboardActions = KeyboardActions(onNext = { onNext() })
        )

        OutlinedTextField(
            value = passkey,
            onValueChange = onPasskeyChange,
            label = { Text("كلمة المرور الإدارية") },
            leadingIcon = {
                Icon(Icons.Default.Lock, contentDescription = null, tint = GoldDark)
            },
            colors = officialLightTextFieldColors(),
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { onDone() }),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("input_admin_passkey"),
            singleLine = true
        )
    }
}

@Composable
private fun LoginActionButtons(
    isLoading: Boolean,
    onEmailLogin: () -> Unit,
    onGoogleLogin: () -> Unit,
    onForgotPassword: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (isLoading) {
            CircularProgressIndicator(
                color = GoldPrimary,
                modifier = Modifier
                    .size(40.dp)
                    .padding(4.dp)
            )
        } else {
            // Primary Email/Password Login Button
            Button(
                onClick = onEmailLogin,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = GoldPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_admin_email_login"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, GoldPrimary)
            ) {
                Icon(
                    imageVector = Icons.Default.Login,
                    contentDescription = null,
                    tint = GoldPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تسجيل الدخول الإداري",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Google Sign-In for Admin & Staff
            OutlinedButton(
                onClick = onGoogleLogin,
                colors = ButtonDefaults.outlinedButtonColors(
                    contentColor = NavyDeep
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_google_signin"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.2.dp, GoldDark)
            ) {
                Icon(
                    imageVector = Icons.Default.Security,
                    contentDescription = null,
                    tint = GoldDark
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "تسجيل الدخول عبر Google",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            TextButton(
                onClick = onForgotPassword,
                modifier = Modifier.testTag("btn_forgot_password")
            ) {
                Text(
                    text = "نسيت كلمة المرور؟ (استعادة الحساب)",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyDeep
                )
            }
        }
    }
}

@Composable
fun TotpVerificationChallengeDialog(
    staffRole: com.example.model.StaffRole,
    errorMessage: String?,
    onConfirm: (code: String) -> Unit,
    onDismiss: () -> Unit
) {
    var code by remember { mutableStateOf("") }
    var showQrSetup by remember { mutableStateOf(false) }

    val accountLabel = if (staffRole.email.isNotBlank()) staffRole.email else staffRole.holderName
    val totpUri = remember(staffRole) {
        com.example.util.TotpUtil.generateTotpUri(
            accountName = accountLabel,
            secret = staffRole.totpSecret
        )
    }

    val qrBitmap = remember(totpUri) {
        try {
            com.example.util.TotpUtil.generateQrBitmap(totpUri, 400)
        } catch (_: Exception) {
            null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = GoldPrimary)
                Text(
                    text = "المصادقة الثنائية (Google Authenticator)",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "مرحباً ${staffRole.holderName} (${staffRole.displayRoleArabic})\nيرجى إدخال رمز التحقق المكون من 6 أرقام من تطبيق Google Authenticator لتأكيد هويتك الإدارية المعتمدة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    lineHeight = 20.sp
                )

                OutlinedTextField(
                    value = code,
                    onValueChange = { if (it.length <= 6 && it.all { char -> char.isDigit() }) code = it },
                    label = { Text("رمز التحقق (6 أرقام) *") },
                    placeholder = { Text("123456") },
                    colors = officialLightTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("input_totp_code")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = UrgentRedText,
                        fontWeight = FontWeight.Bold
                    )
                }

                HorizontalDivider(color = CardBorder)

                TextButton(
                    onClick = { showQrSetup = !showQrSetup },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = if (showQrSetup) Icons.Default.ExpandLess else Icons.Default.QrCode,
                        contentDescription = null,
                        tint = NavyMedium,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showQrSetup) "إخفاء بيانات إعداد Google Authenticator" else "عرض رمز QR والمفتاح السري للإعداد في هاتفك",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyMedium
                    )
                }

                if (showQrSetup) {
                    Surface(
                        color = WhiteSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (qrBitmap != null) {
                                Image(
                                    bitmap = qrBitmap.asImageBitmap(),
                                    contentDescription = "QR Code لإعداد Google Authenticator",
                                    modifier = Modifier
                                        .size(180.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                            }
                            Text(
                                text = "المفتاح السري (Secret Key):",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                            SelectionContainer {
                                Text(
                                    text = staffRole.totpSecret,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                Surface(
                    color = GoldLight.copy(alpha = 0.15f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = com.example.util.TotpUtil.GCIP_REQUIREMENT_DISCLOSURE,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary,
                        lineHeight = 16.sp,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(code) },
                enabled = code.length == 6,
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("btn_confirm_totp")
            ) {
                Text("تأكيد الدخول", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextMuted)
            }
        }
    )
}

@Composable
fun ForgotPasswordModal(
    onDismiss: () -> Unit,
    onSubmit: (email: String) -> Unit
) {
    var email by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "استعادة كلمة المرور الإدارية",
                style = MaterialTheme.typography.titleMedium,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "أدخل بريدك الإلكتروني الإداري المسجل وسيصلك رابط آمن من Firebase لتعيين كلمة مرور جديدة فوراً:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    placeholder = { Text("staff@domain.com") },
                    colors = officialLightTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(email.trim()) },
                enabled = email.contains("@") && email.contains("."),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
            ) {
                Text("إرسال الرابط")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء", color = TextMuted)
            }
        }
    )
}
