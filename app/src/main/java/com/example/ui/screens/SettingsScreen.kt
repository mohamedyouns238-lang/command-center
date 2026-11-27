package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.*
import coil.compose.AsyncImage
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.model.StaffRole
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.tr

@Composable
fun SettingsScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val flag = android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                context.contentResolver.takePersistableUriPermission(uri, flag)
            } catch (e: Exception) {
                // Ignore if content provider doesn't support persistable permissions
            }
            viewModel.setCustomAvatarUri(uri)
        }
    }

    val isEnglish = uiState.isEnglish

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Interface Language Switcher Card (Arabic RTL <-> English LTR)
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MshLeadershipBlue,
                border = BorderStroke(1.4.dp, MshChampagneGold),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_settings_language")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MshPetroleumBlue,
                                border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.65f)),
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Translate,
                                        contentDescription = null,
                                        tint = MshChampagneGoldLight,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Column {
                                Text(
                                    text = tr(isEnglish, "لغة الواجهة واتجاه العرض", "Interface Language & Layout"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "تبديل فوري ومحفوظ بين العربية (RTL) والإنجليزية (LTR)",
                                        "Instant, saved switch between Arabic (RTL) and English (LTR)"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MshChampagneGoldLight
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { viewModel.setAppLanguage("ar") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!isEnglish) MshChampagneGold else MshPetroleumBlue,
                                contentColor = if (!isEnglish) MshLeadershipAnchor else PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_settings_lang_ar")
                        ) {
                            Text(
                                text = "العربية (RTL)",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        Button(
                            onClick = { viewModel.setAppLanguage("en") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isEnglish) MshChampagneGold else MshPetroleumBlue,
                                contentColor = if (isEnglish) MshLeadershipAnchor else PureWhite
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_settings_lang_en")
                        ) {
                            Text(
                                text = "English (LTR)",
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = { viewModel.toggleAppLanguage() },
                        border = BorderStroke(1.dp, MshChampagneGoldLight),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MshChampagneGoldLight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_settings_language_toggle")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Language,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isEnglish, "التبديل إلى English (LTR)", "Switch to العربية (RTL)"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Profile Image Customization Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.6f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "تخصيص الصورة الشخصية والهوية البصرية",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Surface(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .border(2.5.dp, GoldPrimary, CircleShape),
                        color = NavyDark
                    ) {
                        if (uiState.customAvatarUri != null) {
                            AsyncImage(
                                model = uiState.customAvatarUri,
                                contentDescription = "الصورة الحالية",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_hanafy_bio_portrait),
                                contentDescription = "الصورة الرسمية المعتمدة للمستشار د. محمد صالح حنفي",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    if (uiState.currentStaffRole?.isOwner == true) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .testTag("btn_settings_pick_image")
                            ) {
                                Icon(imageVector = Icons.Default.PhotoLibrary, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("اختيار صورة من الهاتف", style = MaterialTheme.typography.labelSmall)
                            }

                            if (uiState.customAvatarUri != null) {
                                OutlinedButton(
                                    onClick = { viewModel.setCustomAvatarUri(null) },
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.height(44.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Text("استعادة الافتراضية", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    } else {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "تعديل الصورة الرسمية مقتصر حصرياً على مالك المركز والمكتب التنفيذي",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Staff Roles and Permissions Section
        item {
            var showAddStaffDialog by remember { mutableStateOf(false) }

            SectionHeader(
                title = "هيكل الصلاحيات وأدوار طاقم العمل",
                subtitle = "المستويات الإدارية المعتمدة لمركز القيادة والتواصل"
            )

            if (uiState.currentStaffRole?.isOwner == true) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.dp, GoldPrimary),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "لوحة تحكم المالك: إدارة طاقم العمل",
                                style = MaterialTheme.typography.titleSmall,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "يمكنك إضافة موظفين بالـ UID أو تعديل تفعيل حساباتهم",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }

                        Button(
                            onClick = { showAddStaffDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("btn_open_add_staff_dialog")
                        ) {
                            Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة موظف", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (showAddStaffDialog) {
                AddStaffDialog(
                    isSubmitting = uiState.isManagingStaff,
                    errorMessage = uiState.staffManagementError,
                    onDismiss = { showAddStaffDialog = false },
                    onConfirm = { uid, role, title, name, dept ->
                        viewModel.createStaffRole(
                            uid = uid,
                            role = role,
                            title = title,
                            holderName = name,
                            department = dept,
                            onSuccess = { showAddStaffDialog = false }
                        )
                    }
                )
            }
        }

        items(uiState.staffRoles) { role ->
            StaffRoleCard(
                role = role,
                isViewerOwner = uiState.currentStaffRole?.isOwner == true,
                currentUserId = uiState.currentFirebaseUser?.uid ?: "",
                onToggleActive = { viewModel.toggleStaffRoleActive(role.id) }
            )
        }

        // Background Music Control Card
        item {
            SectionHeader(
                title = "الموسيقى المصاحبة للمركز",
                subtitle = "المقطوعة الرسمية المعتمدة: «حين يعود الحنين يترك أثر الغياب» (Suno)"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.dp, CardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyDark,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (!uiState.isBackgroundMusicMuted) Icons.Default.VolumeUp else Icons.Default.VolumeOff,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "المقطوعة الموسيقية الخلفية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (!uiState.isBackgroundMusicMuted) SuccessGreenContainer else AmberPendingContainer
                                ) {
                                    Text(
                                        text = if (!uiState.isBackgroundMusicMuted) "نشطة (هادئة)" else "مكتومة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (!uiState.isBackgroundMusicMuted) SuccessGreenText else AmberPendingText,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "حين يعود الحنين يترك أثر الغياب (إنتاج Suno)",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Switch(
                            checked = !uiState.isBackgroundMusicMuted,
                            onCheckedChange = { viewModel.toggleBackgroundMusic(context) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldPrimary,
                                checkedTrackColor = NavyDeep,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = WhiteSurfaceVariant
                            ),
                            modifier = Modifier.testTag("switch_bg_music_toggle")
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "تعمل المقطوعة تلقائياً في الخلفية الصوتية للتطبيق عند فتحه، وتتكرر بسلاسة أثناء التنقل بين كافة الشاشات، وتتوقف فوراً عند الخروج أو الانتقال لتطبيقات أخرى مع مراعاة المكالمات الهاتفية (Audio Focus).",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        // Daily Wisdom Notification Settings Card
        item {
            SectionHeader(
                title = "إشعارات قسم حكمة اليوم",
                subtitle = "إشعار يومي واحد بتوقيت مصر (${com.example.util.DailyWisdomSelector.formatTimeArabic(uiState.wisdomNotificationSettings.notificationHour, uiState.wisdomNotificationSettings.notificationMinute)})"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.6f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavyDark,
                            modifier = Modifier.size(42.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "استقبال إشعار حكمة اليوم",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (uiState.isUserWisdomNotificationsEnabled) "مفعل على هذا الجهاز" else "متوقف على هذا الجهاز",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }

                        Switch(
                            checked = uiState.isUserWisdomNotificationsEnabled,
                            onCheckedChange = { viewModel.toggleUserWisdomNotifications(it, context) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldPrimary,
                                checkedTrackColor = NavyDeep
                            ),
                            modifier = Modifier.testTag("switch_settings_wisdom_notif")
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.navigateTo(AppDestination.DAILY_WISDOM) },
                        border = BorderStroke(1.dp, NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("btn_settings_open_daily_wisdom")
                    ) {
                        Icon(imageVector = Icons.Default.AutoAwesome, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("فتح قسم حكمة اليوم وإدارة الإشعارات", color = NavyDeep, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Privacy Policy Card
        item {
            SectionHeader(
                title = tr(isEnglish, "سياسة الخصوصية وحماية البيانات", "Privacy Policy & Data Protection"),
                subtitle = tr(
                    isEnglish,
                    "الالتزام بالمعايير المهنية المعتمدة وسرية مراسلات المواطنين",
                    "Commitment to approved standards and citizen confidentiality"
                )
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.dp, CardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = NavyDark,
                            modifier = Modifier.size(38.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.PrivacyTip,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(isEnglish, "وثيقة سياسة الخصوصية وسرية البيانات", "Official Privacy Policy Document"),
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    isEnglish,
                                    "توضح البيانات المجمعة، أغراض المعالجة، وسرية الشكاوى",
                                    "Explains collected data, usage scope, and complaint confidentiality"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedButton(
                        onClick = { viewModel.navigateTo(AppDestination.PRIVACY_POLICY) },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_view_privacy_policy")
                    ) {
                        Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = tr(isEnglish, "استعراض الوثيقة الكاملة للخصوصية", "View Full Privacy Policy"),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Diagnostics and System Specs
        item {
            SectionHeader(
                title = "تشخيص النظام والنسخ الاحتياطي",
                subtitle = "فحص التخزين السحابي وحالة السجلات الإدارية"
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DiagnosticRow(
                        title = "البيئة البرمجية والواجهة",
                        value = "Jetpack Compose Native Android (Kotlin)"
                    )
                    HorizontalDivider(color = CardBorder)
                    DiagnosticRow(
                        title = "حالة التخزين السحابي",
                        value = "Google Cloud Firestore (نشط وموثق)"
                    )
                    HorizontalDivider(color = CardBorder)
                    DiagnosticRow(
                        title = "صلاحيات الوصول",
                        value = if (uiState.currentStaffRole?.isOwner == true) "المالك المعتمد (تحكم كامل)" else uiState.currentStaffRole?.displayRoleArabic ?: "زائر"
                    )
                    HorizontalDivider(color = CardBorder)
                    DiagnosticRow(
                        title = tr(isEnglish, "اتجاه الواجهة واللغة", "Language & Layout Direction"),
                        value = if (isEnglish) "English (Left-to-Right LTR)" else "العربية (Right-to-Left RTL)"
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = {
                            viewModel.exportDataSummary(context)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .testTag("btn_export_system_report")
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تصدير تقرير السجلات والبيانات للحافظة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun StaffRoleCard(
    role: StaffRole,
    isViewerOwner: Boolean = false,
    currentUserId: String = "",
    onToggleActive: () -> Unit = {},
    onSendPasswordReset: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, if (role.isActive) CardBorder else UrgentRed.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = role.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (role.isActive) NavyDeep else TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "شاغل المنصب: ${role.holderName} • ${role.department}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    if (role.email.isNotBlank()) {
                        Text(
                            text = "البريد الإلكتروني: ${role.email}",
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDark,
                            fontWeight = FontWeight.Medium
                        )
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "النطاق: ${role.accessScope}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "UID: ${role.id}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyMedium
                        )
                        Surface(
                            color = if (role.isTotpEnrolled) SuccessGreenContainer else AmberPendingContainer,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = if (role.isTotpEnrolled) "TOTP مفعل" else "TOTP بانتظار الإعداد",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (role.isTotpEnrolled) SuccessGreenText else AmberPendingText,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Surface(
                    color = if (role.isActive) GoldContainer else UrgentRedContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (role.isActive) "حساب مفعل" else "موقف مؤقتاً",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (role.isActive) OnGoldContainer else UrgentRedText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            if (isViewerOwner && role.id != currentUserId && !role.isOwner) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (role.email.isNotBlank()) {
                        OutlinedButton(
                            onClick = onSendPasswordReset,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Email, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "إرسال رابط كلمة المرور",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onToggleActive,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (role.isActive) UrgentRedText else SuccessGreenText
                        ),
                        modifier = Modifier.testTag("btn_toggle_active_${role.id}")
                    ) {
                        Text(
                            text = if (role.isActive) "إيقاف التفعيل" else "إعادة التفعيل",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddStaffDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirmEmail: (email: String, role: String, title: String, name: String, dept: String) -> Unit = { _, _, _, _, _ -> },
    onConfirm: (uid: String, role: String, title: String, name: String, dept: String) -> Unit = { _, _, _, _, _ -> }
) {
    var isEmailMode by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var uid by remember { mutableStateOf("") }
    var selectedRole by remember { mutableStateOf("SECRETARY") }
    var title by remember { mutableStateOf("سكرتير تنفيذي") }
    var holderName by remember { mutableStateOf("") }
    var department by remember { mutableStateOf(com.example.model.OfficialDepartments.EXECUTIVE_OFFICE) }

    val approvedRoles = listOf(
        "SECRETARY" to "سكرتير تنفيذي (SECRETARY)",
        "DEPARTMENT_MANAGER" to "مدير قسم (DEPARTMENT_MANAGER)",
        "EDITORIAL_MANAGER" to "مدير التحرير (EDITORIAL_MANAGER)",
        "EDITOR" to "محرر معتمد (EDITOR)"
    )

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Text(
                text = "إنشاء وتوثيق حساب موظف جديد",
                style = MaterialTheme.typography.titleLarge,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Mode Toggle Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = isEmailMode,
                        onClick = { isEmailMode = true },
                        label = { Text("إنشاء تلقائي بالبريد (موصى به)") },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = !isEmailMode,
                        onClick = { isEmailMode = false },
                        label = { Text("ربط يدوي بالـ UID") },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (isEmailMode) {
                    Text(
                        text = "يتم إنشاء الحساب في Firebase Auth واستخراج الـ UID تلقائياً وإرسال رابط تعيين كلمة المرور لإيميل الموظف:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني الرسمي للموظف *") },
                        placeholder = { Text("employee@domain.com") },
                        modifier = Modifier.fillMaxWidth().testTag("input_staff_email"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )
                } else {
                    Text(
                        text = "أدخل المعرف الرقمي (UID) الخاص بحساب الموظف المنشأ مسبقاً في Firebase Console:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = uid,
                        onValueChange = { uid = it },
                        label = { Text("معرف الموظف (UID) *") },
                        placeholder = { Text("e.g. abcd1234efgh5678...") },
                        modifier = Modifier.fillMaxWidth().testTag("input_staff_uid"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )
                }

                Text(
                    text = "الرتبة الإدارية المعتمدة:",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                approvedRoles.forEach { (roleCode, roleName) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedRole == roleCode,
                            onClick = {
                                selectedRole = roleCode
                                title = when (roleCode) {
                                    "SECRETARY" -> "سكرتير تنفيذي"
                                    "DEPARTMENT_MANAGER" -> "مدير قسم معتمد"
                                    "EDITORIAL_MANAGER" -> "مدير التحرير والمطبوعات"
                                    "EDITOR" -> "محرر صحفي معتمد"
                                    else -> title
                                }
                                department = when (roleCode) {
                                    "SECRETARY" -> com.example.model.OfficialDepartments.EXECUTIVE_OFFICE
                                    "DEPARTMENT_MANAGER" -> com.example.model.OfficialDepartments.MEDIA_CONSULTING
                                    "EDITORIAL_MANAGER" -> com.example.model.OfficialDepartments.NEWS_PUBLISHING
                                    "EDITOR" -> com.example.model.OfficialDepartments.NEWS_PUBLISHING
                                    else -> department
                                }
                            },
                            enabled = !isSubmitting
                        )
                        Text(
                            text = roleName,
                            style = MaterialTheme.typography.bodySmall,
                            color = NavyDeep
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("المسمى الوظيفي *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isSubmitting
                )

                OutlinedTextField(
                    value = holderName,
                    onValueChange = { holderName = it },
                    label = { Text("اسم الموظف / شاغل المنصب *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isSubmitting
                )

                // Select Department from 6 Official Departments
                var deptExpanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = deptExpanded,
                    onExpandedChange = { if (!isSubmitting) deptExpanded = !deptExpanded }
                ) {
                    OutlinedTextField(
                        value = department,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("القسم التشغيلي المعتمد (من الأقسام الـ 6) *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = deptExpanded) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(),
                        enabled = !isSubmitting
                    )
                    ExposedDropdownMenu(
                        expanded = deptExpanded,
                        onDismissRequest = { deptExpanded = false }
                    ) {
                        com.example.model.OfficialDepartments.list.forEach { deptItem ->
                            DropdownMenuItem(
                                text = { Text(deptItem) },
                                onClick = {
                                    department = deptItem
                                    deptExpanded = false
                                }
                            )
                        }
                    }
                }

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.labelSmall,
                        color = UrgentRedText
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isEmailMode) {
                        onConfirmEmail(email, selectedRole, title, holderName, department)
                    } else {
                        onConfirm(uid, selectedRole, title, holderName, department)
                    }
                },
                enabled = !isSubmitting && title.isNotBlank() && (if (isEmailMode) email.contains("@") else uid.isNotBlank()),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("btn_confirm_add_staff")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = GoldPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جاري الإنشاء والتوثيق...")
                } else {
                    Text(if (isEmailMode) "إنشاء وإرسال الدعوة" else "اعتماد وتوثيق", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("إلغاء", color = TextMuted)
            }
        }
    )
}

@Composable
fun DiagnosticRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.labelMedium, color = TextMuted)
        Text(text = value, style = MaterialTheme.typography.bodySmall, color = NavyDeep, fontWeight = FontWeight.Bold)
    }
}
