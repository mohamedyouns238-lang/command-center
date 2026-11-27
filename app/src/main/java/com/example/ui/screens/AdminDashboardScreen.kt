package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.ui.components.MetricCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

data class AdminOperation(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val accentColor: Color,
    val destination: AppDestination? = null,
    val serviceTabIndex: Int? = null,
    val officeTabIndex: Int? = null,
    val isReadyInPrototype: Boolean = true
)

@Composable
fun AdminDashboardScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var showQuickTaskDialog by remember { mutableStateOf(false) }
    var showQuickApptDialog by remember { mutableStateOf(false) }
    var showQuickProjectDialog by remember { mutableStateOf(false) }

    val isOwner = uiState.isCurrentStaffOwner
    val operations = remember(isOwner) {
        buildList {
            add(AdminOperation("صندوق الوارد والموافقات", "الفرز الشامل لكافة الطلبات والموافقات التنفيذية", Icons.Default.Inbox, GoldDark, destination = AppDestination.UNIFIED_INBOX))
            add(AdminOperation("إدارة المكتب والقرارات", "المهام، التوجيهات، وسجل القرارات", Icons.Default.Work, NavyDeep, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 0))
            if (isOwner) {
                add(AdminOperation("إحصائيات الزيارات والمشاهدات (للمالك)", "عدادات الأقسام والكيانات الـ 12 والأخبار بتجميع ذري سري", Icons.Default.BarChart, NavyDeep, destination = AppDestination.OWNER_ANALYTICS))
                add(AdminOperation("مركز إدارة الكيانات الرسمية (12)", "إدارة الكيانات، طلبات اتحاد الإعلاميين، راديو RNN، والحسابات الستة", Icons.Default.AccountBalance, GoldDark, destination = AppDestination.ENTITY_ADMIN_CENTER))
                add(AdminOperation("إدارة حكمة اليوم والإشعارات", "إضافة الحكم، جدولة التوقيت، ومعاينة الإشعار", Icons.Default.AutoAwesome, GoldDark, destination = AppDestination.DAILY_WISDOM))
            }
            add(AdminOperation("دليل العلاقات CRM", "إدارة جهات الاتصال والشخصيات والمؤسسات", Icons.Default.ContactPhone, NavyMedium, destination = AppDestination.CRM_DIRECTORY))
            add(AdminOperation("مركز الوثائق والمراسلات", "أرشفة الخطابات، الاتفاقيات، والتفويضات", Icons.Default.Description, NavyDeep, destination = AppDestination.DOCUMENTS_MANAGEMENT))
            add(AdminOperation("محرك البحث الشامل", "بحث فوري عبر 9 قواعد بيانات وسجلات", Icons.Default.Search, GoldPrimary, destination = AppDestination.GLOBAL_SEARCH))
            add(AdminOperation("مركز التقارير والتصدير", "توليد تقارير الأداء ومشاركتها عبر الواتساب", Icons.Default.Assessment, SuccessGreenText, destination = AppDestination.REPORTS_EXPORT))
            add(AdminOperation("المساعد الإداري الذكي", "تحليل تشغيلي لحظي ودعم اتخاذ القرار", Icons.Default.Psychology, GoldDark, destination = AppDestination.SMART_ASSISTANT))
            add(AdminOperation("مركز النشر الموحد", "صياغة البيانات والنشر الرقمي المعتمد", Icons.Default.Campaign, AmberPendingText, destination = AppDestination.SOCIAL_PUBLISHER))
            add(AdminOperation("التقويم الإعلامي", "جدولة اللقاءات والمؤتمرات والبيانات", Icons.Default.CalendarMonth, BlueInfoText, destination = AppDestination.MEDIA_CALENDAR))
            add(AdminOperation("مراقبة النشاط والإنذار", "تتبع نشاط الطاقم والإنذار المبكر بالأعطال", Icons.Default.MonitorHeart, UrgentRedText, destination = AppDestination.STAFF_ACTIVITY_TRACKER))
            add(AdminOperation("الاستشارات الإعلامية", "طلبات الجلسات وإدارة الأزمات", Icons.Default.RecordVoiceOver, GoldDark, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 6))
            add(AdminOperation("طلبات الإعلان والرعاية", "عروض الأسعار ودراسة الجدوى", Icons.Default.Campaign, AmberPendingText, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 6))
            add(AdminOperation("تدقيق مقالات النشر", "سلة الفرز والتحكيم التحريري", Icons.Default.Article, BlueInfoText, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 7))
            add(AdminOperation("الأرشيف الصحفي والإعلامي", "إدارة المواد الصحفية وروابط المصادر والتدقيق", Icons.Default.Newspaper, NavyMedium, destination = AppDestination.NEWS_MANAGEMENT))
            add(AdminOperation("المشروعات والمبادرات الوطنية", "متابعة نسب الإنجاز والمستهدفات", Icons.Default.MilitaryTech, GoldDark, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 4))
            add(AdminOperation("شكاوى واستغاثات المواطنين", "التدقيق الميداني والردود الرسمية", Icons.Default.ContactSupport, UrgentRedText, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 7))
            add(AdminOperation("الدورات والتأهيل القيادي", "إدارة البرامج والمسجلين والشهادات", Icons.Default.School, SuccessGreenText, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 2))
            add(AdminOperation("السجل المالي والمتحصلات", "توثيق إيصالات إنستاباي والمحافظ الإلكترونية", Icons.Default.AccountBalanceWallet, AmberPendingText, destination = AppDestination.OFFICE_MANAGEMENT, officeTabIndex = 5))
            add(AdminOperation("الملاحظات اليومية - Notes", "التدوين والمهام السريعة ومستويات الخصوصية", Icons.Default.NoteAlt, GoldDark, destination = AppDestination.DAILY_NOTES))
            add(AdminOperation("صلاحيات طاقم العمل", "الأدوار الخمسة المعتمدة والأقسام الستة", Icons.Default.People, NavyDark, destination = AppDestination.STAFF_MANAGEMENT))
            add(AdminOperation("فحص وتشخيص النظام", "حالة الاتصال والبيانات السحابية والتشخيص", Icons.Default.Dns, SuccessGreenText, destination = AppDestination.SYSTEM_DIAGNOSTICS))
            add(AdminOperation("النسخ الاحتياطي والأمان", "تأمين السجلات وسجل التدقيق الإداري", Icons.Default.Security, NavyMedium, destination = AppDestination.BACKUP_MANAGEMENT))
        }
    }

    // 14 Operational Indicators Calculations
    val todayTasksCount = uiState.tasksList.count { it.isToday && !it.isCompleted }
    val topPriorityTasksCount = uiState.tasksList.count { it.priority == "قصوى" && !it.isCompleted }
    val upcomingAppointmentsCount = uiState.appointmentsList.count { it.status != "منتهي" }
    val totalIncomingRequests = uiState.submittedConsultations.size +
        uiState.submittedAdvertising.size +
        uiState.submittedArticles.size +
        uiState.submittedComplaints.size +
        uiState.submittedCourseEnrollments.size +
        uiState.submittedInquiries.size
    val unreadMessagesCount = uiState.internalMessages.count { it.isUnread }
    val urgentComplaintsCount = uiState.submittedComplaints.count { it.isUrgent }
    val pendingConsultationsCount = uiState.submittedConsultations.count { it.status.contains("قيد") || it.status.isBlank() }
    val ongoingProjectsCount = uiState.projectsList.count { it.status == "قيد التنفيذ" }
    val overdueProjectsCount = uiState.projectsList.count { it.status == "متأخرة" }
    val pendingDecisionsCount = uiState.decisionsList.count { it.status.contains("معلق") || it.status.contains("قيد") }
    val overdueTasksCount = uiState.tasksList.count { it.status == "متأخرة" || (it.deadline.contains("أمس") && !it.isCompleted) }
    val recentActivitiesCount = uiState.auditLogs.size.coerceAtLeast(uiState.decisionsList.size + uiState.tasksList.size)
    val completedTasksCount = uiState.tasksList.count { it.isCompleted }
    val totalTasksCount = uiState.tasksList.size.coerceAtLeast(1)
    val taskCompletionRate = (completedTasksCount * 100) / totalTasksCount
    val avgProjectCompletion = if (uiState.projectsList.isNotEmpty()) {
        uiState.projectsList.sumOf { it.completionPercentage } / uiState.projectsList.size
    } else 0
    val ownerInterventionsCount = urgentComplaintsCount + overdueProjectsCount + overdueTasksCount

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Welcome and Prototype Mode Banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.2.dp, GoldPrimary),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "مركز القيادة والتحكم الإداري الموحد",
                            style = MaterialTheme.typography.titleLarge,
                            color = WhiteSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        val sessionDesc = if (uiState.currentFirebaseUser != null) {
                            val roleText = uiState.currentStaffRole?.displayRoleArabic ?: "مالك المركز"
                            "المشرف المعتمد: حساب Google متصل • الصلاحية: $roleText"
                        } else {
                            "الجلسة الإدارية: وضع الاستعراض التجريبي المعتمد للمكتب التنفيذي"
                        }
                        Text(
                            text = sessionDesc,
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldLight
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.logoutAdmin() },
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                        border = BorderStroke(1.dp, GoldPrimary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_admin_logout")
                    ) {
                        Text("خروج", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Owner Intervention Alert Banner (Indicator 14)
        if (ownerInterventionsCount > 0) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = UrgentRed.copy(alpha = 0.08f),
                    border = BorderStroke(1.5.dp, UrgentRed),
                    modifier = Modifier.fillMaxWidth().testTag("banner_owner_alerts")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(UrgentRed),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = WhiteSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "تنبيهات عاجلة تتطلب تدخل المالك ($ownerInterventionsCount إجراءات)",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = UrgentRedText
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "تشمل: $urgentComplaintsCount استغاثة عاجلة، $overdueProjectsCount مشروع متأخر، و$overdueTasksCount مهام متأخرة عن موعدها.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }

                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) },
                            colors = ButtonDefaults.buttonColors(containerColor = UrgentRed),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("معالجة الآن", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                        }
                    }
                }
            }
        }

        // Quick Actions Row (Shortcut creation)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "الإجراءات التشغيلية السريعة للمكتب:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (uiState.isCurrentStaffOwner) {
                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.DAILY_NOTES) },
                            modifier = Modifier.weight(1.1f).testTag("btn_quick_daily_notes"),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(vertical = 10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(18.dp), tint = WhiteSurface)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ملاحظاتي اليومية", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = WhiteSurface)
                        }
                    }

                    Button(
                        onClick = { showQuickTaskDialog = true },
                        modifier = Modifier.weight(0.9f).testTag("btn_quick_task"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مهمة جديدة", style = MaterialTheme.typography.labelSmall)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { showQuickApptDialog = true },
                        modifier = Modifier.weight(1f).testTag("btn_quick_appointment"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyMedium),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Event, contentDescription = null, modifier = Modifier.size(16.dp), tint = WhiteSurface)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("موعد رسمي", style = MaterialTheme.typography.labelSmall)
                    }

                    Button(
                        onClick = { showQuickProjectDialog = true },
                        modifier = Modifier.weight(1f).testTag("btn_quick_project"),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDark),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(vertical = 10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.AccountTree, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldLight)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مشروع جديد", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }

        // Dedicated Daily Notes Card (OWNER ONLY)
        if (uiState.isCurrentStaffOwner) {
            item {
                val privateNotesCount = uiState.dailyNotesList.count { it.privacyLevel == "OWNER_ONLY" }
                val pinnedNotesCount = uiState.dailyNotesList.count { it.isPinned }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.2.dp, GoldPrimary),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.navigateTo(AppDestination.DAILY_NOTES) }
                        .testTag("card_dashboard_daily_notes")
                ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(GoldLight.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EditNote,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "ملاحظاتي اليومية الشخصية",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                Surface(
                                    color = GoldPrimary.copy(alpha = 0.2f),
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "${uiState.dailyNotesList.size} ملاحظات",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldDark,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = "سجل التدوين السري والمتابعات ($privateNotesCount خاصة بي • $pinnedNotesCount مثبتة)",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "فتح الملاحظات",
                        tint = GoldDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
                }
            }
        }

        // Completion Rates Progress Card (Indicator 13)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, CardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "مؤشرات الإنجاز التشغيلي والمشروعات",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = NavyDeep
                        )
                        Text(
                            text = "تحديث فوري",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Tasks Progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("نسبة إنجاز المهام المكتبية ($completedTasksCount من $totalTasksCount)", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text("$taskCompletionRate%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                        LinearProgressIndicator(
                            progress = { taskCompletionRate / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = GoldPrimary,
                            trackColor = WhiteSurfaceVariant
                        )
                    }

                    // Projects Progress
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("متوسط إنجاز المشروعات الجارية (${uiState.projectsList.size} مشروعات)", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            Text("$avgProjectCompletion%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = SuccessGreenText)
                        }
                        LinearProgressIndicator(
                            progress = { avgProjectCompletion / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = SuccessGreenText,
                            trackColor = WhiteSurfaceVariant
                        )
                    }
                }
            }
        }

        // Dedicated 12 Official Entities Admin Center (OWNER ONLY)
        if (uiState.isCurrentStaffOwner) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.3.dp, GoldPrimary),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER) }
                        .testTag("btn_admin_manage_entities")
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(GoldPrimary.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AccountBalance,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "مركز إدارة الكيانات الرسمية (12)",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = WhiteSurface
                                    )
                                    Surface(
                                        color = GoldPrimary,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text(
                                            text = "المالك فقط",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = NavyDeep,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "إدارة الكيانات الاثني عشر، مراجعة طلبات اتحاد إعلاميين مصر (${uiState.mediaUnionApplications.size})، راديو RNN، والحسابات الشخصية الستة.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffWhiteText
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "فتح مركز إدارة الكيانات",
                            tint = GoldPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        // Contact Channels Management (Dedicated Owner Card)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (uiState.isCurrentStaffOwner) GoldContainer.copy(alpha = 0.85f) else WhiteSurface,
                border = BorderStroke(1.2.dp, GoldDark),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        if (uiState.isCurrentStaffOwner) {
                            viewModel.navigateTo(AppDestination.CONTACT_MANAGEMENT)
                        } else {
                            viewModel.showSnackbar("عفواً، قسم إدارة بيانات التواصل والروابط متاح للمالك صاحب الصلاحية الكاملة فقط.")
                        }
                    }
                    .testTag("btn_admin_manage_contacts")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(NavyDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContactPhone,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "إدارة بيانات التواصل والروابط",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                Surface(
                                    color = NavyDeep,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "صلاحية المالك",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "تعديل أرقام الهواتف، واتساب، والحسابات الشخصية دون الحاجة لإصدار APK جديد.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (uiState.isCurrentStaffOwner) {
                                viewModel.navigateTo(AppDestination.CONTACT_MANAGEMENT)
                            } else {
                                viewModel.showSnackbar("عفواً، قسم إدارة بيانات التواصل والروابط متاح للمالك صاحب الصلاحية الكاملة فقط.")
                            }
                        }
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "فتح", tint = NavyDeep)
                    }
                }
            }
        }

        // CMS Hub Card: منظومة إدارة المحتوى الديناميكية الموحدة
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT)
                    }
                    .testTag("btn_admin_cms_hub")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.DynamicFeed,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "منظومة إدارة المحتوى الموحدة (CMS)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                Surface(
                                    color = GoldPrimary,
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "التحكم الشامل",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "إدارة ديناميكية كاملة للدورات، الأخبار، السيرة الذاتية، رسالة الترحيب، والأقسام الستة الرسمية في Firestore.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    ) {
                        Icon(imageVector = Icons.Default.ArrowBack, contentDescription = "فتح CMS", tint = NavyDeep)
                    }
                }
            }
        }

        // Section: 14 Operational Indicators
        item {
            SectionHeader(
                title = "لوحة المؤشرات التشغيلية الـ 14 المعتمدة",
                subtitle = "متابعة شاملة وفورية لحركة المكتب، المواطنين، والمشروعات"
            )

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Indicators 1 & 2: مهام اليوم & الأولويات القصوى
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "1. مهام اليوم الميدانية",
                        value = "$todayTasksCount",
                        icon = Icons.Default.Today,
                        accentColor = NavyDeep,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                    MetricCard(
                        title = "2. الأولويات القصوى",
                        value = "$topPriorityTasksCount",
                        icon = Icons.Default.PriorityHigh,
                        accentColor = UrgentRedText,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                }

                // Indicators 3 & 4: المواعيد القادمة & الطلبات الجديدة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "3. المواعيد الرسمية",
                        value = "$upcomingAppointmentsCount",
                        icon = Icons.Default.Event,
                        accentColor = GoldDark,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                    MetricCard(
                        title = "4. إجمالي الطلبات الجديدة",
                        value = "$totalIncomingRequests",
                        icon = Icons.Default.Inbox,
                        accentColor = BlueInfoText,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                }

                // Indicators 5 & 6: الرسائل غير المجاب عنها & الشكاوى العاجلة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "5. رسائل تتطلب الرد",
                        value = "$unreadMessagesCount",
                        icon = Icons.Default.MarkChatUnread,
                        accentColor = AmberPendingText,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                    MetricCard(
                        title = "6. شكاوى واستغاثات عاجلة",
                        value = "$urgentComplaintsCount",
                        icon = Icons.Default.NotificationImportant,
                        accentColor = UrgentRed,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                }

                // Indicators 7 & 8: الاستشارات المنتظرة & المشروعات الجارية
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "7. استشارات تنتظر الرد",
                        value = "$pendingConsultationsCount",
                        icon = Icons.Default.RecordVoiceOver,
                        accentColor = NavyDeep,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                    MetricCard(
                        title = "8. مشروعات جارية",
                        value = "$ongoingProjectsCount",
                        icon = Icons.Default.AccountTree,
                        accentColor = SuccessGreenText,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                }

                // Indicators 9 & 10: المشروعات المتأخرة & القرارات المعلقة
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "9. مشروعات متأخرة",
                        value = "$overdueProjectsCount",
                        icon = Icons.Default.ReportProblem,
                        accentColor = UrgentRedText,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                    MetricCard(
                        title = "10. قرارات قيد الاعتماد",
                        value = "$pendingDecisionsCount",
                        icon = Icons.Default.Gavel,
                        accentColor = GoldDark,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                }

                // Indicators 11 & 12: المهام المتجاوزة & سجل التحديثات
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MetricCard(
                        title = "11. مهام تجاوزت الموعد",
                        value = "$overdueTasksCount",
                        icon = Icons.Default.AssignmentLate,
                        accentColor = AmberPendingText,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                    MetricCard(
                        title = "12. سجل الأنشطة والتدقيق",
                        value = "$recentActivitiesCount",
                        icon = Icons.Default.History,
                        accentColor = NavyMedium,
                        modifier = Modifier.weight(1f),
                        onClick = { viewModel.navigateTo(AppDestination.OFFICE_MANAGEMENT) }
                    )
                }
            }
        }

        // Section: Navigation to 13 Administrative Sectors
        item {
            Spacer(modifier = Modifier.height(8.dp))
            SectionHeader(
                title = "منظومات وإدارات مركز القيادة (13 قطاعاً)",
                subtitle = "الوصول المباشر إلى ملفات الإدارة، المبادرات، الشكاوى، والتحكيم"
            )
        }

        items(operations.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AdminOpCard(
                    op = pair[0],
                    modifier = Modifier.weight(1f),
                    onClick = {
                        if (pair[0].officeTabIndex != null) {
                            viewModel.navigateToOfficeManagementTab(pair[0].officeTabIndex!!)
                        } else if (pair[0].destination != null) {
                            if (pair[0].serviceTabIndex != null) {
                                viewModel.setActiveServiceTab(pair[0].serviceTabIndex!!)
                            }
                            viewModel.navigateTo(pair[0].destination!!)
                        } else {
                            viewModel.showSnackbar("قطاع ${pair[0].title}: محدد للربط السحابي مع قاعدة البيانات المركزية")
                        }
                    }
                )

                if (pair.size > 1) {
                    AdminOpCard(
                        op = pair[1],
                        modifier = Modifier.weight(1f),
                        onClick = {
                            if (pair[1].officeTabIndex != null) {
                                viewModel.navigateToOfficeManagementTab(pair[1].officeTabIndex!!)
                            } else if (pair[1].destination != null) {
                                if (pair[1].serviceTabIndex != null) {
                                    viewModel.setActiveServiceTab(pair[1].serviceTabIndex!!)
                                }
                                viewModel.navigateTo(pair[1].destination!!)
                            } else {
                                viewModel.showSnackbar("قطاع ${pair[1].title}: محدد للربط السحابي مع قاعدة البيانات المركزية")
                            }
                        }
                    )
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }

    // Quick Task Dialog
    if (showQuickTaskDialog) {
        var taskTitle by remember { mutableStateOf("") }
        var taskAssignee by remember { mutableStateOf("السكرتارية التنفيذية") }
        var taskPriority by remember { mutableStateOf("متوسط") }
        var taskDeadline by remember { mutableStateOf("اليوم - 5:00 م") }

        Dialog(onDismissRequest = { showQuickTaskDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "إضافة مهمة تنفيذية عاجلة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    OutlinedTextField(
                        value = taskTitle,
                        onValueChange = { taskTitle = it },
                        label = { Text("عنوان التكليف أو المهمة") },
                        modifier = Modifier.fillMaxWidth().testTag("input_quick_task_title"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = taskAssignee,
                        onValueChange = { taskAssignee = it },
                        label = { Text("المسؤول التنفيذي") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = taskDeadline,
                        onValueChange = { taskDeadline = it },
                        label = { Text("موعد التسليم") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("عادي", "متوسط", "عالية", "قصوى").forEach { prio ->
                            FilterChip(
                                selected = taskPriority == prio,
                                onClick = { taskPriority = prio },
                                label = { Text(prio, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showQuickTaskDialog = false }) {
                            Text("إلغاء", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.createQuickTask(
                                    title = taskTitle,
                                    assignee = taskAssignee,
                                    priority = taskPriority,
                                    deadline = taskDeadline,
                                    isToday = true
                                )
                                showQuickTaskDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("btn_save_quick_task")
                        ) {
                            Text("حفظ المهمة", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }

    // Quick Appointment Dialog
    if (showQuickApptDialog) {
        var apptTitle by remember { mutableStateOf("") }
        var apptPerson by remember { mutableStateOf("") }
        var apptDateTime by remember { mutableStateOf("غداً - 11:00 ص") }
        var apptLocation by remember { mutableStateOf("مقر مركز القيادة والتواصل") }

        Dialog(onDismissRequest = { showQuickApptDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "جدولة موعد رسمي جديد",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    OutlinedTextField(
                        value = apptTitle,
                        onValueChange = { apptTitle = it },
                        label = { Text("موضوع المقابلة / الاجتماع") },
                        modifier = Modifier.fillMaxWidth().testTag("input_quick_appt_title"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = apptPerson,
                        onValueChange = { apptPerson = it },
                        label = { Text("اسم الشخص أو الوفد الزائر") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = apptDateTime,
                        onValueChange = { apptDateTime = it },
                        label = { Text("التاريخ والتوقيت") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = apptLocation,
                        onValueChange = { apptLocation = it },
                        label = { Text("مكان الانعقاد") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showQuickApptDialog = false }) {
                            Text("إلغاء", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.createQuickAppointment(
                                    title = apptTitle,
                                    personOrEntity = apptPerson,
                                    dateTime = apptDateTime,
                                    location = apptLocation
                                )
                                showQuickApptDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("btn_save_quick_appt")
                        ) {
                            Text("تأكيد الموعد", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }

    // Quick Project Dialog
    if (showQuickProjectDialog) {
        var projName by remember { mutableStateOf("") }
        var projManager by remember { mutableStateOf("المستشار د. محمد صالح حنفي") }
        var projDeadline by remember { mutableStateOf("خلال شهر") }
        var projDesc by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showQuickProjectDialog = false }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "تدشين مشروع أو مبادرة جديدة",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    OutlinedTextField(
                        value = projName,
                        onValueChange = { projName = it },
                        label = { Text("اسم المشروع أو المبادرة") },
                        modifier = Modifier.fillMaxWidth().testTag("input_quick_proj_name"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = projManager,
                        onValueChange = { projManager = it },
                        label = { Text("المشرف / المسؤول") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = projDeadline,
                        onValueChange = { projDeadline = it },
                        label = { Text("الموعد النهائي المستهدف") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = projDesc,
                        onValueChange = { projDesc = it },
                        label = { Text("وصف مختصر للمستهدفات") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showQuickProjectDialog = false }) {
                            Text("إلغاء", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.createQuickProject(
                                    name = projName,
                                    manager = projManager,
                                    deadline = projDeadline,
                                    description = projDesc
                                )
                                showQuickProjectDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyMedium),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("btn_save_quick_proj")
                        ) {
                            Text("تدشين المشروع", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminOpCard(
    op: AdminOperation,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = modifier
            .height(118.dp)
            .clickable { onClick() }
            .testTag("admin_op_${op.title.take(6)}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(op.accentColor.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = op.icon,
                        contentDescription = null,
                        tint = op.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }

                if (!op.isReadyInPrototype) {
                    Surface(
                        color = WhiteSurfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "سحابي لاحق",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column {
                Text(
                    text = op.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = op.description,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
