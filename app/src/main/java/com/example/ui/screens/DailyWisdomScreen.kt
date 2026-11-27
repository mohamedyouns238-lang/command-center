package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.MainViewModel
import com.example.UiState
import com.example.model.DailyWisdom
import com.example.model.WisdomCategories
import com.example.model.WisdomChallengeTypes
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.util.tr
import com.example.util.DailyWisdomNotificationHelper
import com.example.util.DailyWisdomSelector

@Composable
fun DailyWisdomScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEnglish = uiState.isEnglish
    val isOwner = uiState.isCurrentStaffOwner
    val todayWisdom = uiState.todayWisdom
    val settings = uiState.wisdomNotificationSettings

    var selectedCategory by remember { mutableStateOf("الكل") }
    var selectedChallengeType by remember { mutableStateOf("الكل") }
    var editingWisdom by remember { mutableStateOf<DailyWisdom?>(null) }
    var showWisdomEditorDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }
    var pendingDeleteWisdom by remember { mutableStateOf<DailyWisdom?>(null) }
    var hasNotifPermission by remember {
        mutableStateOf(DailyWisdomNotificationHelper.hasNotificationPermission(context))
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        if (granted) {
            viewModel.toggleUserWisdomNotifications(true, context)
        } else {
            viewModel.showSnackbar("لم يتم منح إذن الإشعارات؛ يمكنك تفعيله لاحقاً من إعدادات التطبيق.")
        }
    }

    val filteredLibrary = remember(
        uiState.wisdomLibrary,
        selectedCategory,
        selectedChallengeType,
        isOwner
    ) {
        uiState.wisdomLibrary
            .filter { isOwner || it.isPublished }
            .filter { selectedCategory == "الكل" || it.category == selectedCategory }
            .filter { selectedChallengeType == "الكل" || it.effectiveChallengeCategory == selectedChallengeType }
            .sortedBy { it.sequenceOrder }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(RoyalNavyBg)
            .testTag("screen_daily_wisdom"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Unified 4-Part Integrated Daily Message & Challenge Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyDeep,
                border = BorderStroke(1.8.dp, RoyalGold),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_today_wisdom_hero")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(RoyalNavyDeep, RoyalNavyCard, RoyalNavyDeep)
                            )
                        )
                        .padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Metadata Row: Theme / Challenge Axis & Cairo Date
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            color = RoyalGold,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = RoyalNavyDeep,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = todayWisdom?.effectiveChallengeCategory ?: "رسالة وتحدي اليوم",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalNavyDeep,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }

                        Surface(
                            color = RoyalNavyDeep,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "${DailyWisdomSelector.getEgyptDisplayDate()} • توقيت مصر",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Gentle non-competitive progress note if user has completed challenges
                    if (uiState.isTodayChallengeCompleted || uiState.completedChallengesCount > 0) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (uiState.isTodayChallengeCompleted) {
                                    SuccessGreen.copy(alpha = 0.18f)
                                } else {
                                    RoyalGold.copy(alpha = 0.12f)
                                },
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (uiState.isTodayChallengeCompleted) SuccessGreen else RoyalGold.copy(alpha = 0.45f)
                                ),
                                modifier = Modifier.testTag("indicator_challenge_calm_status")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isTodayChallengeCompleted) Icons.Default.CheckCircle else Icons.Default.Spa,
                                        contentDescription = null,
                                        tint = if (uiState.isTodayChallengeCompleted) SuccessGreenContainer else RoyalGoldLight,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = buildString {
                                            if (uiState.isTodayChallengeCompleted) {
                                                append("تم إنجاز تحدي اليوم بهدوء وثبات")
                                            } else {
                                                append("خطوة عملية هادئة كل يوم")
                                            }
                                            if (uiState.completedChallengesCount > 0) {
                                                append(" • التحديات المنجزة: ${uiState.completedChallengesCount}")
                                            }
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (uiState.isTodayChallengeCompleted) SuccessGreenContainer else RoyalGoldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (todayWisdom != null) {
                        // Part 1: الحكمة
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(RoyalGold.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.FormatQuote,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = tr(isEnglish, "الحكمة", "Today's Wisdom"),
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalGoldLight,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = "«${todayWisdom.text}»",
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 32.sp,
                            modifier = Modifier.testTag("text_today_wisdom_quote")
                        )

                        if (todayWisdom.author.isNotBlank()) {
                            Surface(
                                color = RoyalNavyDeep.copy(alpha = 0.85f),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f))
                            ) {
                                Text(
                                    text = "— ${todayWisdom.author}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RoyalGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Part 2: رسالتك اليوم
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RoyalNavyDeep.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("section_today_daily_message")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MailOutline,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tr(isEnglish, "رسالتك اليوم", "Your Daily Message"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = RoyalGoldLight,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = todayWisdom.effectiveDailyMessage,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OffWhiteText,
                                    lineHeight = 24.sp
                                )
                            }
                        }

                        // Part 3: تحدي اليوم + Optional Completion Button
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = RoyalGold.copy(alpha = 0.11f),
                            border = BorderStroke(1.3.dp, RoyalGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("section_today_daily_challenge")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Flag,
                                        contentDescription = null,
                                        tint = RoyalGold,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = tr(isEnglish, "تحدي اليوم العملي", "Practical Daily Challenge"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = RoyalGoldLight,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Text(
                                    text = todayWisdom.effectiveDailyChallenge,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 25.sp
                                )

                                // Optional Action Button: أنجزت تحدي اليوم
                                Button(
                                    onClick = { viewModel.completeTodayWisdomChallenge() },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (uiState.isTodayChallengeCompleted) SuccessGreen else RoyalGold,
                                        contentColor = if (uiState.isTodayChallengeCompleted) PureWhite else RoyalNavyDeep
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_complete_today_challenge")
                                ) {
                                    Icon(
                                        imageVector = if (uiState.isTodayChallengeCompleted) {
                                            Icons.Default.CheckCircle
                                        } else {
                                            Icons.Default.TaskAlt
                                        },
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (uiState.isTodayChallengeCompleted) {
                                            tr(isEnglish, "تم إنجاز تحدي اليوم ✓", "Today's Challenge Completed ✓")
                                        } else {
                                            tr(isEnglish, "أنجزت تحدي اليوم", "Mark Challenge Done")
                                        },
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                AnimatedVisibility(
                                    visible = uiState.isTodayChallengeCompleted
                                ) {
                                    Surface(
                                        color = SuccessGreen.copy(alpha = 0.18f),
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.65f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("banner_challenge_encouraged")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.EmojiEvents,
                                                contentDescription = null,
                                                tint = RoyalGoldLight,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = uiState.lastChallengeEncouragement
                                                    ?: "أحسنت! خطوة عملية واحدة اليوم تصنع ثقةً حقيقية تبقى معك طويلاً.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = PureWhite,
                                                fontWeight = FontWeight.Medium,
                                                lineHeight = 20.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Part 4: الخاتمة التحفيزية
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RoyalNavyDeep,
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("section_today_motivational_closing")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = tr(isEnglish, "الخاتمة التحفيزية", "Motivational Closing"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "«${todayWisdom.effectiveMotivationalClosing}»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = RoyalGoldLight,
                                    fontWeight = FontWeight.ExtraBold,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    } else {
                        Text(
                            text = "لا توجد رسالة يومية منشورة حالياً",
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }

                    HorizontalDivider(
                        color = RoyalGold.copy(alpha = 0.35f),
                        modifier = Modifier.padding(horizontal = 24.dp)
                    )

                    // Share & Floating Banner Reopen Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                if (todayWisdom != null) {
                                    try {
                                        val shareBody = buildString {
                                            append("✦ حكمة اليوم ✦\n")
                                            append("«").append(todayWisdom.text).append("»\n\n")
                                            append("• رسالتك اليوم:\n").append(todayWisdom.effectiveDailyMessage).append("\n\n")
                                            append("• تحدي اليوم:\n").append(todayWisdom.effectiveDailyChallenge).append("\n\n")
                                            append("• ").append(todayWisdom.effectiveMotivationalClosing).append("\n\n")
                                            append("مركز القيادة والتواصل لخدمة المواطنين")
                                        }
                                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareBody)
                                        }
                                        context.startActivity(Intent.createChooser(sendIntent, "مشاركة حكمة وتحدي اليوم"))
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "تعذر مشاركة الرسالة", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = RoyalNavyDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_share_today_wisdom")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                tr(isEnglish, "مشاركة الرسالة والتحدي", "Share Message & Challenge"),
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (uiState.isWisdomBannerHidden) {
                            OutlinedButton(
                                onClick = { viewModel.reopenWisdomBanner() },
                                border = BorderStroke(1.2.dp, RoyalGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_reopen_banner_from_screen")
                            ) {
                                Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoyalGold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("إظهار البطاقة", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        // 2. Daily Notification Settings Card (Egypt Local Time)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RoyalNavyCard,
                border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.65f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NotificationsActive,
                                    contentDescription = null,
                                    tint = RoyalGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = tr(isEnglish, "الإشعار اليومي لحكمة اليوم", "Daily Wisdom Notification"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "الموعد المعتمد: ${DailyWisdomSelector.formatTimeArabic(settings.notificationHour, settings.notificationMinute)}",
                                        "Scheduled: ${DailyWisdomSelector.formatTimeArabic(settings.notificationHour, settings.notificationMinute)}"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight
                                )
                            }
                        }

                        Switch(
                            checked = uiState.isUserWisdomNotificationsEnabled && hasNotifPermission,
                            onCheckedChange = { wantEnable ->
                                if (wantEnable) {
                                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                                        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                    } else {
                                        viewModel.toggleUserWisdomNotifications(true, context)
                                    }
                                } else {
                                    viewModel.toggleUserWisdomNotifications(false, context)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = RoyalNavyDeep,
                                checkedTrackColor = RoyalGold,
                                uncheckedThumbColor = OffWhiteText,
                                uncheckedTrackColor = RoyalNavyDeep
                            ),
                            modifier = Modifier.testTag("switch_user_wisdom_notifications")
                        )
                    }

                    Text(
                        text = if (!settings.isEnabledGlobal) {
                            "تنبيه: تم إيقاف الإشعارات اليومية مؤقتاً من قبل إدارة المركز."
                        } else if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            "يلزم السماح بإذن الإشعارات على نظام أندرويد لتصلك حكمة اليوم وتنبيه تحديك مرة واحدة يومياً."
                        } else {
                            "يصلك إشعار يومي واحد يحمل حكمة اليوم ويدعوك لفتح التطبيق وقراءة رسالتك وتنفيذ تحديك (مع دعم العرض دون اتصال)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText,
                        lineHeight = 20.sp
                    )

                    if (!hasNotifPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        Button(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = RoyalNavyDeep
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_request_wisdom_notif_permission")
                        ) {
                            Icon(Icons.Default.Notifications, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("السماح بإشعارات حكمة اليوم", fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }
        }

        // 3. Owner-Only Administration Panel (Strictly restricted to OWNER)
        if (isOwner) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RoyalNavyDeep,
                    border = BorderStroke(1.6.dp, RoyalGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("panel_owner_wisdom_controls")
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "لوحة إدارة المالك • الرسائل والتحديات اليومية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "إضافة، تعديل، جدولة، ومعاينة الرسالة المتكاملة قبل النشر",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    editingWisdom = DailyWisdom(
                                        sequenceOrder = (uiState.wisdomLibrary.maxOfOrNull { it.sequenceOrder } ?: 0) + 1,
                                        isPublished = true,
                                        challengeCategory = WisdomChallengeTypes.list.first()
                                    )
                                    showWisdomEditorDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = RoyalNavyDeep
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_add_new_wisdom")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إضافة رسالة وتحدي", fontWeight = FontWeight.ExtraBold)
                            }

                            OutlinedButton(
                                onClick = { showScheduleDialog = true },
                                border = BorderStroke(1.2.dp, RoyalGold),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_edit_wisdom_schedule")
                            ) {
                                Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoyalGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("توقيت الإشعار", fontWeight = FontWeight.Bold)
                            }
                        }

                        OutlinedButton(
                            onClick = { viewModel.previewWisdomNotificationNow(context) },
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_preview_wisdom_notification")
                        ) {
                            Icon(Icons.Default.NotificationsPaused, contentDescription = null, modifier = Modifier.size(18.dp), tint = RoyalGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرسال إشعار معاينة تجريبي الآن", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 4. Curated Library Header & Category / Challenge Axis Filters
        item {
            SectionHeader(
                title = tr(
                    isEnglish,
                    "مكتبة الرسائل والتحديات (${filteredLibrary.size})",
                    "Wisdom & Challenges Library (${filteredLibrary.size})"
                ),
                subtitle = tr(
                    isEnglish,
                    "120+ رسالة يومية متكاملة تتجدد بتوقيت مصر دون تكرار",
                    "120+ daily reflections & challenges refreshed on Egypt time"
                ),
                titleColor = PureWhite,
                subtitleColor = RoyalGoldLight,
                actionColor = RoyalGold
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Filter by Theme Category
            val filterCategories = listOf("الكل") + WisdomCategories.list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                filterCategories.forEach { cat ->
                    val isSelected = selectedCategory == cat
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedCategory = cat },
                        label = {
                            Text(
                                text = if (cat == "الكل") tr(isEnglish, "الكل", "All") else cat,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalGold,
                            selectedLabelColor = RoyalNavyDeep,
                            containerColor = RoyalNavyDeep,
                            labelColor = OffWhiteText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = RoyalGold.copy(alpha = 0.5f),
                            selectedBorderColor = RoyalGold
                        ),
                        modifier = Modifier.testTag("chip_wisdom_cat_$cat")
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Filter by Practical Challenge Axis (8 Tracks)
            val challengeTracks = listOf("الكل") + WisdomChallengeTypes.list
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                challengeTracks.forEach { track ->
                    val isSelected = selectedChallengeType == track
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedChallengeType = track },
                        label = {
                            Text(
                                text = if (track == "الكل") tr(isEnglish, "كل التحديات", "All Tracks") else track,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MshPetroleumBlue,
                            selectedLabelColor = RoyalGoldLight,
                            containerColor = RoyalNavyCard,
                            labelColor = OffWhiteText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = RoyalGold.copy(alpha = 0.35f),
                            selectedBorderColor = RoyalGold
                        ),
                        modifier = Modifier.testTag("chip_challenge_track_$track")
                    )
                }
            }
        }

        // 5. Integrated 4-Part Library Cards
        items(filteredLibrary, key = { it.id }) { wisdom ->
            val isToday = todayWisdom?.id == wisdom.id
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (isToday) RoyalNavyDeep else RoyalNavyCard,
                border = BorderStroke(
                    width = if (isToday) 1.6.dp else 1.dp,
                    color = if (isToday) RoyalGold else RoyalGold.copy(alpha = 0.45f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("wisdom_item_${wisdom.id}")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Surface(
                                color = RoyalGold.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.55f))
                            ) {
                                Text(
                                    text = wisdom.effectiveChallengeCategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }

                            if (isToday) {
                                Surface(
                                    color = RoyalGold,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = if (wisdom.isPinnedToday) "مثبتة لليوم" else "رسالة اليوم",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalNavyDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }

                            if (isOwner && !wisdom.isPublished) {
                                Surface(
                                    color = AmberPendingContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "مسودة",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AmberPendingText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "#${wisdom.sequenceOrder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGoldLight.copy(alpha = 0.75f),
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // 1. الحكمة
                    Text(
                        text = "«${wisdom.text}»",
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 26.sp
                    )

                    // 2. رسالتك اليوم
                    Text(
                        text = "رسالتك: ${wisdom.effectiveDailyMessage}",
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText,
                        lineHeight = 20.sp
                    )

                    // 3. تحدي اليوم
                    Surface(
                        color = RoyalGold.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Flag,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier
                                    .size(16.dp)
                                    .padding(top = 2.dp)
                            )
                            Text(
                                text = "تحدي اليوم: ${wisdom.effectiveDailyChallenge}",
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 20.sp
                            )
                        }
                    }

                    // 4. الخاتمة التحفيزية
                    Text(
                        text = "✦ ${wisdom.effectiveMotivationalClosing}",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold
                    )

                    if (wisdom.author.isNotBlank() || wisdom.scheduledDate.isNotBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (wisdom.author.isNotBlank()) "— ${wisdom.author}" else "",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldLight.copy(alpha = 0.85f)
                            )
                            if (wisdom.scheduledDate.isNotBlank()) {
                                Text(
                                    text = "تاريخ: ${wisdom.scheduledDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OffWhiteText.copy(alpha = 0.8f)
                                )
                            }
                        }
                    }

                    if (isOwner) {
                        HorizontalDivider(color = RoyalGold.copy(alpha = 0.22f))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    editingWisdom = wisdom
                                    showWisdomEditorDialog = true
                                },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("btn_edit_wisdom_${wisdom.id}")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تعديل", style = MaterialTheme.typography.labelSmall)
                            }

                            OutlinedButton(
                                onClick = { viewModel.pinDailyWisdomForToday(wisdom) },
                                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = PureWhite),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("btn_pin_wisdom_${wisdom.id}")
                            ) {
                                Icon(Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoyalGold)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تثبيت اليوم", style = MaterialTheme.typography.labelSmall)
                            }

                            OutlinedButton(
                                onClick = { pendingDeleteWisdom = wisdom },
                                border = BorderStroke(1.dp, UrgentRed.copy(alpha = 0.7f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = UrgentRedContainer),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(40.dp)
                                    .testTag("btn_delete_wisdom_${wisdom.id}")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الرسالة", modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    // Owner Add / Edit Dialog with Full 4-Part Live Preview Before Publishing
    if (showWisdomEditorDialog && editingWisdom != null && isOwner) {
        WisdomEditorDialog(
            initialWisdom = editingWisdom!!,
            isSaving = uiState.isSavingWisdom,
            onDismiss = { showWisdomEditorDialog = false },
            onSave = { updated ->
                viewModel.saveDailyWisdom(updated) {
                    showWisdomEditorDialog = false
                }
            }
        )
    }

    // Owner Notification Schedule Dialog (Africa/Cairo)
    if (showScheduleDialog && isOwner) {
        WisdomScheduleDialog(
            initialSettings = settings,
            onDismiss = { showScheduleDialog = false },
            onSave = { enabledGlobal, hour, minute ->
                viewModel.saveWisdomNotificationSettings(
                    isEnabledGlobal = enabledGlobal,
                    hour = hour,
                    minute = minute,
                    context = context
                ) {
                    showScheduleDialog = false
                }
            }
        )
    }

    // Owner Delete Confirmation Dialog
    if (pendingDeleteWisdom != null && isOwner) {
        AlertDialog(
            onDismissRequest = { pendingDeleteWisdom = null },
            title = {
                Text(
                    text = "تأكيد حذف الرسالة اليومية",
                    color = RoyalNavyDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = "هل تريد حذف هذه الرسالة وتحديها من المكتبة؟\n«${pendingDeleteWisdom!!.text}»",
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteDailyWisdom(pendingDeleteWisdom!!.id)
                        pendingDeleteWisdom = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UrgentRed)
                ) {
                    Text("حذف", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteWisdom = null }) {
                    Text("إلغاء", color = TextMuted)
                }
            }
        )
    }
}

@Composable
private fun WisdomEditorDialog(
    initialWisdom: DailyWisdom,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (DailyWisdom) -> Unit
) {
    var text by remember { mutableStateOf(initialWisdom.text) }
    var dailyMessage by remember { mutableStateOf(initialWisdom.dailyMessage) }
    var dailyChallenge by remember { mutableStateOf(initialWisdom.dailyChallenge) }
    var motivationalClosing by remember { mutableStateOf(initialWisdom.motivationalClosing) }
    var author by remember { mutableStateOf(initialWisdom.author) }
    var category by remember { mutableStateOf(initialWisdom.category.ifBlank { WisdomCategories.list.first() }) }
    var challengeCategory by remember {
        mutableStateOf(initialWisdom.challengeCategory.ifBlank { WisdomChallengeTypes.list.first() })
    }
    var scheduledDate by remember { mutableStateOf(initialWisdom.scheduledDate) }
    var sequenceStr by remember { mutableStateOf(initialWisdom.sequenceOrder.coerceAtLeast(1).toString()) }
    var isPublished by remember { mutableStateOf(initialWisdom.isPublished) }
    var isPinnedToday by remember { mutableStateOf(initialWisdom.isPinnedToday) }
    var showPreview by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, RoyalGold),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 700.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (initialWisdom.id.isBlank()) "إضافة رسالة وتحدي يومي جديد" else "تعديل الرسالة اليومية",
                    style = MaterialTheme.typography.titleLarge,
                    color = RoyalNavyDeep,
                    fontWeight = FontWeight.ExtraBold
                )

                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("1. الحكمة *") },
                    placeholder = { Text("عبارة تحفيزية عصرية واضحة وقوية...") },
                    colors = officialLightTextFieldColors(),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wisdom_text")
                )

                OutlinedTextField(
                    value = dailyMessage,
                    onValueChange = { dailyMessage = it },
                    label = { Text("2. رسالتك اليوم") },
                    placeholder = { Text("فقرة إنسانية قصيرة تخاطب المستخدم وتربط الحكمة بواقعه...") },
                    colors = officialLightTextFieldColors(),
                    minLines = 2,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wisdom_daily_message")
                )

                OutlinedTextField(
                    value = dailyChallenge,
                    onValueChange = { dailyChallenge = it },
                    label = { Text("3. تحدي اليوم (مهمة عملية واحدة)") },
                    placeholder = { Text("مهمة محددة قابلة للتنفيذ والإنجاز خلال اليوم...") },
                    colors = officialLightTextFieldColors(),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wisdom_daily_challenge")
                )

                OutlinedTextField(
                    value = motivationalClosing,
                    onValueChange = { motivationalClosing = it },
                    label = { Text("4. الخاتمة التحفيزية") },
                    placeholder = { Text("جملة قصيرة تترك أثراً إيجابياً وتدفع للبدء...") },
                    colors = officialLightTextFieldColors(),
                    minLines = 1,
                    maxLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wisdom_closing")
                )

                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("القائل / المصدر (اختياري)") },
                    placeholder = { Text("اتركه فارغاً ما لم يكن موثقاً") },
                    colors = officialLightTextFieldColors(),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_wisdom_author")
                )

                Text(
                    text = "التصنيف الموضوعي:",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalNavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WisdomCategories.list.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text(
                    text = "نوع التحدي العملي:",
                    style = MaterialTheme.typography.labelMedium,
                    color = RoyalNavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WisdomChallengeTypes.list.forEach { track ->
                        FilterChip(
                            selected = challengeCategory == track,
                            onClick = { challengeCategory = track },
                            label = { Text(track, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = scheduledDate,
                        onValueChange = { scheduledDate = it },
                        label = { Text("تاريخ النشر (YYYY-MM-DD)") },
                        placeholder = { Text("2026-11-20") },
                        colors = officialLightTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OutlinedTextField(
                        value = sequenceStr,
                        onValueChange = { s -> sequenceStr = s.filter { it.isDigit() } },
                        label = { Text("الترتيب") },
                        colors = officialLightTextFieldColors(),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("منشورة للزوار", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Switch(checked = isPublished, onCheckedChange = { isPublished = it })
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تثبيت كرسالة اليوم فوراً", color = TextPrimary, fontWeight = FontWeight.Medium)
                    Switch(checked = isPinnedToday, onCheckedChange = { isPinnedToday = it })
                }

                // Live Preview Toggle (Shows full 4-part card before publishing)
                OutlinedButton(
                    onClick = { showPreview = !showPreview },
                    border = BorderStroke(1.dp, RoyalNavyDeep),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("btn_toggle_wisdom_preview")
                ) {
                    Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = RoyalNavyDeep)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (showPreview) "إخفاء المعاينة قبل النشر" else "معاينة الرسالة والتحدي قبل النشر",
                        color = RoyalNavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                }

                if (showPreview) {
                    val previewItem = DailyWisdom(
                        text = text,
                        dailyMessage = dailyMessage,
                        dailyChallenge = dailyChallenge,
                        motivationalClosing = motivationalClosing,
                        category = category,
                        challengeCategory = challengeCategory,
                        author = author
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RoyalNavyDeep,
                        border = BorderStroke(1.4.dp, RoyalGold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("card_wisdom_live_preview")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "معاينة الظهور الرسمي • $category • $challengeCategory",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldLight
                            )
                            Text(
                                text = if (text.isBlank()) "«سيظهر نص الحكمة هنا»" else "«${text.trim()}»",
                                style = MaterialTheme.typography.titleMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "رسالتك اليوم: ${previewItem.effectiveDailyMessage}",
                                style = MaterialTheme.typography.bodySmall,
                                color = OffWhiteText
                            )
                            Surface(
                                color = RoyalGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(0.8.dp, RoyalGold),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "تحدي اليوم: ${previewItem.effectiveDailyChallenge}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                            Text(
                                text = "✦ ${previewItem.effectiveMotivationalClosing}",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    TextButton(
                        onClick = onDismiss,
                        enabled = !isSaving,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Button(
                        onClick = {
                            onSave(
                                initialWisdom.copy(
                                    text = text,
                                    dailyMessage = dailyMessage,
                                    dailyChallenge = dailyChallenge,
                                    motivationalClosing = motivationalClosing,
                                    author = author,
                                    category = category,
                                    challengeCategory = challengeCategory,
                                    scheduledDate = scheduledDate,
                                    sequenceOrder = sequenceStr.toIntOrNull() ?: initialWisdom.sequenceOrder.coerceAtLeast(1),
                                    isPublished = isPublished,
                                    isPinnedToday = isPinnedToday
                                )
                            )
                        },
                        enabled = !isSaving && text.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalNavyDeep,
                            contentColor = RoyalGoldLight
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.4f)
                            .height(48.dp)
                            .testTag("btn_save_wisdom_confirm")
                    ) {
                        Text(if (isSaving) "جاري الحفظ..." else "حفظ واعتماد", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun WisdomScheduleDialog(
    initialSettings: com.example.model.WisdomNotificationSettings,
    onDismiss: () -> Unit,
    onSave: (enabledGlobal: Boolean, hour: Int, minute: Int) -> Unit
) {
    var enabledGlobal by remember { mutableStateOf(initialSettings.isEnabledGlobal) }
    var hour by remember { mutableIntStateOf(initialSettings.notificationHour.coerceIn(0, 23)) }
    var minute by remember { mutableIntStateOf(initialSettings.notificationMinute.coerceIn(0, 59)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, RoyalGold),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "إعداد موعد الإشعار اليومي (بتوقيت مصر)",
                    style = MaterialTheme.typography.titleMedium,
                    color = RoyalNavyDeep,
                    fontWeight = FontWeight.ExtraBold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تفعيل الإشعار اليومي لجميع المستخدمين",
                        color = TextPrimary,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = enabledGlobal,
                        onCheckedChange = { enabledGlobal = it },
                        modifier = Modifier.testTag("switch_admin_wisdom_global")
                    )
                }

                Surface(
                    color = RoyalNavyDeep,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoyalGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = DailyWisdomSelector.formatTimeArabic(hour, minute),
                            style = MaterialTheme.typography.titleMedium,
                            color = RoyalGoldLight,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الساعة", style = MaterialTheme.typography.labelSmall, color = OffWhiteText)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { hour = (hour + 23) % 24 }) {
                                        Icon(Icons.Default.Remove, contentDescription = "إنقاص الساعة", tint = RoyalGold)
                                    }
                                    Text(
                                        text = hour.toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { hour = (hour + 1) % 24 }) {
                                        Icon(Icons.Default.Add, contentDescription = "زيادة الساعة", tint = RoyalGold)
                                    }
                                }
                            }

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("الدقيقة", style = MaterialTheme.typography.labelSmall, color = OffWhiteText)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = { minute = (minute + 55) % 60 }) {
                                        Icon(Icons.Default.Remove, contentDescription = "إنقاص الدقائق", tint = RoyalGold)
                                    }
                                    Text(
                                        text = minute.toString().padStart(2, '0'),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                    IconButton(onClick = { minute = (minute + 5) % 60 }) {
                                        Icon(Icons.Default.Add, contentDescription = "زيادة الدقائق", tint = RoyalGold)
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSave(enabledGlobal, hour, minute) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = RoyalNavyDeep
                        ),
                        modifier = Modifier.testTag("btn_save_wisdom_schedule")
                    ) {
                        Text("حفظ الموعد", fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }
    }
}
