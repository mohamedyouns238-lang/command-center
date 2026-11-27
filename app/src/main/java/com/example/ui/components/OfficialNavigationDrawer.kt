package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.ui.theme.*
import com.example.ui.util.tr

data class DrawerMenuItem(
    val title: String,
    val destination: AppDestination,
    val icon: ImageVector,
    val badge: String? = null,
    val officeTabIndex: Int? = null,
    val isOwnerOnly: Boolean = false,
    val isStaffOnly: Boolean = false
)

data class DrawerMenuGroup(
    val headerTitle: String,
    val headerIcon: ImageVector,
    val items: List<DrawerMenuItem>
)

@Composable
fun OfficialNavigationDrawerContent(
    uiState: UiState,
    viewModel: MainViewModel,
    onCloseDrawer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentRole = uiState.currentStaffRole
    val isOwner = uiState.isCurrentStaffOwner
    val isAdmin = uiState.isAdminLoggedIn
    val isEnglish = uiState.isEnglish

    // Build the Categorized Groups
    val drawerGroups = remember(isOwner, isAdmin, currentRole, isEnglish, uiState) {
        if (!isAdmin) {
            listOf(
                DrawerMenuGroup(
                    headerTitle = tr(isEnglish, "بوابة المواطن والتواصل المؤسسي", "Citizen Portal & Official Channels"),
                    headerIcon = Icons.Default.AccountBalance,
                    items = listOf(
                        DrawerMenuItem(tr(isEnglish, "الرئيسية", "Home"), AppDestination.PUBLIC_HOME, Icons.Default.Home),
                        DrawerMenuItem(tr(isEnglish, "حكمة اليوم", "Daily Wisdom"), AppDestination.DAILY_WISDOM, Icons.Default.AutoAwesome, badge = tr(isEnglish, "يومي", "Daily")),
                        DrawerMenuItem(tr(isEnglish, "السيرة المهنية ومن نحن", "Biography & About"), AppDestination.ABOUT_US, Icons.Default.Info),
                        DrawerMenuItem(tr(isEnglish, "بوابة الخدمات والاستشارات", "Services & Consultations"), AppDestination.PUBLIC_SERVICES, Icons.Default.DesignServices),
                        DrawerMenuItem(tr(isEnglish, "الأخبار والمقالات والبيانات", "News, Articles & Statements"), AppDestination.PUBLIC_NEWS, Icons.Default.Feed),
                        DrawerMenuItem(tr(isEnglish, "منظومة الكيانات الرسمية (12)", "Official Entities Directory (12)"), AppDestination.NATIONAL_INITIATIVES, Icons.Default.AccountBalance, badge = "${uiState.officialEntities.count { it.isVisible }}"),
                        DrawerMenuItem(tr(isEnglish, "بوابة اتحاد إعلاميين مصر", "Egyptian Media Union Portal"), AppDestination.MEDIA_UNION_PORTAL, Icons.Default.Groups, badge = tr(isEnglish, "عضوية", "Join")),
                        DrawerMenuItem(tr(isEnglish, "إذاعة راديو مصر الآن (RNN)", "Radio Egypt Now (RNN)"), AppDestination.RADIO_EGYPT_NOW, Icons.Default.Radio, badge = "RNN"),
                        DrawerMenuItem(tr(isEnglish, "أدواتي وخدمات المتابعة", "Citizen Tracking Tools"), AppDestination.CITIZEN_TOOLS, Icons.Default.Build),
                        DrawerMenuItem(tr(isEnglish, "قنوات الاتصال المعتمدة", "Official Contact Channels"), AppDestination.PUBLIC_CONTACT, Icons.Default.Call)
                    )
                ),
                DrawerMenuGroup(
                    headerTitle = tr(isEnglish, "الخصوصية والمعلومات العامة", "Privacy & Information"),
                    headerIcon = Icons.Default.Security,
                    items = listOf(
                        DrawerMenuItem(tr(isEnglish, "سياسة الخصوصية وسرية البيانات", "Privacy Policy & Data Protection"), AppDestination.PRIVACY_POLICY, Icons.Default.PrivacyTip),
                        DrawerMenuItem(tr(isEnglish, "محرك البحث الشامل", "Global Search"), AppDestination.GLOBAL_SEARCH, Icons.Default.Search)
                    )
                )
            )
        } else {
            listOf(
                DrawerMenuGroup(
                    headerTitle = "🏛️ منظومة القيادة والمكتب التنفيذي",
                    headerIcon = Icons.Default.AccountBalance,
                    items = buildList {
                        add(DrawerMenuItem("الرئيسية", AppDestination.PUBLIC_HOME, Icons.Default.Home))
                        add(DrawerMenuItem("حكمة اليوم", AppDestination.DAILY_WISDOM, Icons.Default.AutoAwesome, badge = "يومي"))
                        add(DrawerMenuItem("من نحن", AppDestination.ABOUT_US, Icons.Default.Info))
                        add(DrawerMenuItem("لوحة القيادة والمؤشرات", AppDestination.ADMIN_DASHBOARD, Icons.Default.Dashboard, badge = "إدارة"))
                        add(DrawerMenuItem("إدارة العمليات والمهام", AppDestination.OFFICE_MANAGEMENT, Icons.Default.Workspaces))
                        add(DrawerMenuItem("المهام والتكليفات التنفيذية", AppDestination.OFFICE_MANAGEMENT, Icons.AutoMirrored.Filled.Assignment, officeTabIndex = 0, badge = if (uiState.tasksList.isNotEmpty()) "${uiState.tasksList.size}" else null))
                        add(DrawerMenuItem("القرارات والتوجيهات الإدارية", AppDestination.OFFICE_MANAGEMENT, Icons.Default.Gavel, officeTabIndex = 1, badge = if (uiState.decisionsList.isNotEmpty()) "${uiState.decisionsList.size}" else null))
                        add(DrawerMenuItem("المشروعات والمبادرات", AppDestination.OFFICE_MANAGEMENT, Icons.Default.Lightbulb, officeTabIndex = 4, badge = if (uiState.initiativesList.isNotEmpty()) "${uiState.initiativesList.size}" else null))
                        add(DrawerMenuItem("المواعيد والاجتماعات الرسمية", AppDestination.OFFICE_MANAGEMENT, Icons.Default.CalendarToday, officeTabIndex = 9, badge = if (uiState.appointmentsList.isNotEmpty()) "${uiState.appointmentsList.size}" else null))
                    }
                ),

                DrawerMenuGroup(
                    headerTitle = "🤝 الخدمات والمعاملات العامة",
                    headerIcon = Icons.Default.DesignServices,
                    items = listOf(
                        DrawerMenuItem("بوابة الخدمات والاستشارات", AppDestination.PUBLIC_SERVICES, Icons.Default.DesignServices),
                        DrawerMenuItem("الاستشارات الإعلامية وإدارة الأزمات", AppDestination.PUBLIC_SERVICES, Icons.Default.Psychology, officeTabIndex = 0, badge = if (uiState.submittedConsultations.isNotEmpty()) "${uiState.submittedConsultations.size}" else null),
                        DrawerMenuItem("الإعلانات والرعايات الرسمية", AppDestination.PUBLIC_SERVICES, Icons.Default.Campaign, officeTabIndex = 1, badge = if (uiState.submittedAdvertising.isNotEmpty()) "${uiState.submittedAdvertising.size}" else null),
                        DrawerMenuItem("شكاوى واستغاثات المواطنين", AppDestination.PUBLIC_SERVICES, Icons.Default.SupportAgent, officeTabIndex = 5, badge = if (uiState.submittedComplaints.isNotEmpty()) "${uiState.submittedComplaints.size}" else null),
                        DrawerMenuItem("التدريب والدورات المعتمدة", AppDestination.PUBLIC_SERVICES, Icons.Default.School, officeTabIndex = 4, badge = if (uiState.coursesList.isNotEmpty()) "${uiState.coursesList.size}" else null),
                        DrawerMenuItem("قنوات التواصل والمقر المعتمد", AppDestination.PUBLIC_CONTACT, Icons.Default.Call)
                    )
                ),

                DrawerMenuGroup(
                    headerTitle = "📰 الإعلام والنشر الصحفي",
                    headerIcon = Icons.Default.Newspaper,
                    items = buildList {
                        add(DrawerMenuItem("الأخبار والمقالات والبيانات", AppDestination.PUBLIC_NEWS, Icons.Default.Feed, badge = if (uiState.newsList.isNotEmpty()) "${uiState.newsList.size}" else null))
                        add(DrawerMenuItem("منظومة الكيانات الرسمية (12)", AppDestination.NATIONAL_INITIATIVES, Icons.Default.AccountBalance, badge = "${uiState.officialEntities.count { it.isVisible }}"))
                        add(DrawerMenuItem("بوابة اتحاد إعلاميين مصر", AppDestination.MEDIA_UNION_PORTAL, Icons.Default.Groups, badge = if (uiState.mediaUnionApplications.isNotEmpty()) "${uiState.mediaUnionApplications.size}" else "عضوية"))
                        add(DrawerMenuItem("إذاعة راديو مصر الآن (RNN)", AppDestination.RADIO_EGYPT_NOW, Icons.Default.Radio, badge = "RNN"))
                        if (isOwner) {
                            add(DrawerMenuItem("مركز إدارة الكيانات الـ 12", AppDestination.ENTITY_ADMIN_CENTER, Icons.Default.AdminPanelSettings, badge = "للمالك", isOwnerOnly = true))
                        }
                        add(DrawerMenuItem("إدارة الأرشيف والتحرير الصحفي", AppDestination.NEWS_MANAGEMENT, Icons.AutoMirrored.Filled.Article, badge = "تحرير"))
                        add(DrawerMenuItem("مركز النشر واستوديو القوالب", AppDestination.SOCIAL_PUBLISHER, Icons.Default.Share, badge = "5 قوالب"))
                        add(DrawerMenuItem("التقويم الإعلامي وجدول الفعاليات", AppDestination.MEDIA_CALENDAR, Icons.Default.Event, badge = if (uiState.mediaCalendarEvents.isNotEmpty()) "${uiState.mediaCalendarEvents.size}" else null))
                    }
                ),

                DrawerMenuGroup(
                    headerTitle = "🗄️ المراسلات والعلاقات والوثائق",
                    headerIcon = Icons.Default.FolderShared,
                    items = buildList {
                        val totalIncoming = uiState.submittedConsultations.size + uiState.submittedComplaints.size + uiState.submittedAdvertising.size
                        add(DrawerMenuItem("صندوق الوارد الموحد والمعاملات", AppDestination.UNIFIED_INBOX, Icons.Default.AllInbox, badge = if (totalIncoming > 0) "$totalIncoming" else null))
                        add(DrawerMenuItem("دليل العلاقات المؤسسي CRM", AppDestination.CRM_DIRECTORY, Icons.Default.Contacts, badge = if (uiState.crmContacts.isNotEmpty()) "${uiState.crmContacts.size}" else null))
                        add(DrawerMenuItem("أرشيف الوثائق والمستندات", AppDestination.DOCUMENTS_MANAGEMENT, Icons.Default.Description, badge = if (uiState.officialDocuments.isNotEmpty()) "${uiState.officialDocuments.size}" else null))
                        add(DrawerMenuItem("محرك البحث الشامل", AppDestination.GLOBAL_SEARCH, Icons.Default.Search))
                    }
                ),

                DrawerMenuGroup(
                    headerTitle = "👥 الكوادر والصلاحيات والمراقبة",
                    headerIcon = Icons.Default.ManageAccounts,
                    items = buildList {
                        if (isOwner || currentRole?.isSecretary == true) {
                            add(DrawerMenuItem("إدارة الموظفين والمسميات الوظيفية", AppDestination.STAFF_MANAGEMENT, Icons.Default.Group, badge = if (uiState.staffRoles.isNotEmpty()) "${uiState.staffRoles.size}" else null))
                        }
                        if (isOwner) {
                            add(DrawerMenuItem("مراقبة نشاط الكوادر اللحظي", AppDestination.STAFF_ACTIVITY_TRACKER, Icons.Default.Sensors, isOwnerOnly = true))
                        }
                        add(DrawerMenuItem("سجل التدقيق الإداري والعمليات", AppDestination.OFFICE_MANAGEMENT, Icons.AutoMirrored.Filled.FactCheck, officeTabIndex = 11))
                    }
                ),

                DrawerMenuGroup(
                    headerTitle = "📊 الرقابة والتقارير والدعم والإعدادات",
                    headerIcon = Icons.Default.Assessment,
                    items = buildList {
                        add(DrawerMenuItem("مركز التقارير والتصدير (PDF/Excel)", AppDestination.REPORTS_EXPORT, Icons.Default.PictureAsPdf, badge = "تصدير"))
                        if (isOwner) {
                            add(DrawerMenuItem("إحصائيات الزيارات والمشاهدات", AppDestination.OWNER_ANALYTICS, Icons.Default.BarChart, badge = "للمالك", isOwnerOnly = true))
                            add(DrawerMenuItem("ملاحظاتي اليومية (للمالك فقط)", AppDestination.DAILY_NOTES, Icons.Default.EditNote, badge = if (uiState.dailyNotesList.isNotEmpty()) "${uiState.dailyNotesList.size}" else null, isOwnerOnly = true))
                        }
                        add(DrawerMenuItem("فحص وتشخيص النظام والأمان", AppDestination.SYSTEM_DIAGNOSTICS, Icons.Default.Dns))
                        if (isOwner) {
                            add(DrawerMenuItem("إدارة النسخ الاحتياطي السحابي", AppDestination.BACKUP_MANAGEMENT, Icons.Default.CloudSync, isOwnerOnly = true))
                        }
                        add(DrawerMenuItem("المساعد الإداري الذكي", AppDestination.SMART_ASSISTANT, Icons.Default.AutoAwesome))
                        add(DrawerMenuItem("الإعدادات وتخصيص الهوية", AppDestination.SETTINGS, Icons.Default.Settings))
                        add(DrawerMenuItem("سياسة الخصوصية وسرية البيانات", AppDestination.PRIVACY_POLICY, Icons.Default.PrivacyTip))
                    }
                )
            )
        }
    }

    ModalDrawerSheet(
        modifier = modifier
            .widthIn(max = 330.dp)
            .fillMaxHeight()
            .testTag("official_navigation_drawer_sheet"),
        drawerContainerColor = NavyDeep,
        drawerContentColor = WhiteSurface,
        drawerShape = RoundedCornerShape(topStart = 0.dp, bottomStart = 0.dp, topEnd = 20.dp, bottomEnd = 20.dp)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Institutional Header
            item {
                Surface(
                    color = NavyDark,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.2.dp, GoldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, GoldPrimary, RoundedCornerShape(12.dp))
                                    .background(NavySurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.msh_official_logo),
                                    contentDescription = "الشعار الرسمي MSH لمركز القيادة والتواصل",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(isEnglish, "مركز القيادة والتواصل", "Command & Citizen Hub"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = tr(isEnglish, "المستشار د. محمد صالح حنفي", "Counselor Dr. Mohamed S. Hanafy"),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = GoldLight,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Professional Title
                        Text(
                            text = tr(
                                isEnglish,
                                "مستشار إعلامي وإداري وخبير في إدارة الأزمات والاتصال الاستراتيجي.. رئيس شبكة أخبار مصر الآن (ENN) وإذاعة راديو مصر الآن (RNN)",
                                "Media & Management Consultant, Crisis & Strategic Communication Expert, Chair of Egypt Now News (ENN) & Radio Egypt Now (RNN)"
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = OffWhiteText,
                            fontSize = 11.sp,
                            lineHeight = 16.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        // Status Badge
                        Surface(
                            color = if (isAdmin) GoldContainer else NavySurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(0.8.dp, if (isAdmin) GoldDark else CardBorder)
                        ) {
                            Text(
                                text = when {
                                    isOwner -> tr(isEnglish, "المالك والمشرف العام (صلاحيات سيادية كاملة)", "Owner & General Supervisor")
                                    isAdmin -> tr(isEnglish, "كادر إداري معتمد • ${currentRole?.displayRoleArabic ?: "إدارة"}", "Authorized Staff • ${currentRole?.role ?: "Admin"}")
                                    else -> tr(isEnglish, "البوابة العامة • زائر", "Public Portal • Visitor")
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isAdmin) OnGoldContainer else GoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // Language Switcher Row (Arabic RTL <-> English LTR)
            item {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MshPetroleumBlue,
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.65f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = tr(isEnglish, "لغة الواجهة (AR / EN)", "Interface Language"),
                                style = MaterialTheme.typography.labelMedium,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        FilledTonalButton(
                            onClick = { viewModel.toggleAppLanguage() },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = GoldPrimary,
                                contentColor = NavyDeep
                            ),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier
                                .height(34.dp)
                                .testTag("btn_drawer_language_toggle")
                        ) {
                            Text(
                                text = if (isEnglish) "العربية" else "English",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }

            // Quick Music & Mode Toggles
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilledTonalButton(
                        onClick = { viewModel.toggleBackgroundMusic(context) },
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(containerColor = NavyMedium, contentColor = GoldLight),
                        modifier = Modifier.weight(1f).height(38.dp)
                    ) {
                        Icon(
                            imageVector = if (!uiState.isBackgroundMusicMuted) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = GoldPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (!uiState.isBackgroundMusicMuted) tr(isEnglish, "كتم الصوت", "Mute") else tr(isEnglish, "تشغيل الصوت", "Audio"),
                            style = MaterialTheme.typography.labelSmall
                        )
                    }

                    if (isAdmin) {
                        OutlinedButton(
                            onClick = {
                                viewModel.navigateTo(AppDestination.PUBLIC_HOME)
                                onCloseDrawer()
                            },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldPrimary),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldLight)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(isEnglish, "البوابة العامة", "Public Portal"), style = MaterialTheme.typography.labelSmall, color = GoldLight)
                        }
                    } else {
                        Button(
                            onClick = {
                                viewModel.navigateTo(AppDestination.ADMIN_LOGIN)
                                onCloseDrawer()
                            },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = PetroleumDeep),
                            modifier = Modifier.weight(1f).height(38.dp)
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(isEnglish, "دخول الإدارة", "Admin Login"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // Drawer Sections
            drawerGroups.forEach { group ->
                if (group.items.isNotEmpty()) {
                    item {
                        Surface(
                            color = Color.Transparent,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(vertical = 4.dp)
                            ) {
                                Text(
                                    text = group.headerTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = GoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    items(group.items.size) { idx ->
                        val item = group.items[idx]
                        val isSelected = uiState.currentDestination == item.destination

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) NavyMedium else Color.Transparent,
                            border = if (isSelected) BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f)) else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 2.dp)
                                .clickable {
                                    onCloseDrawer()
                                    when {
                                        item.officeTabIndex != null && item.destination == AppDestination.OFFICE_MANAGEMENT -> {
                                            viewModel.navigateToOfficeManagementTab(item.officeTabIndex)
                                        }
                                        item.officeTabIndex != null && item.destination == AppDestination.PUBLIC_SERVICES -> {
                                            viewModel.navigateToServiceSubView(item.officeTabIndex)
                                        }
                                        else -> {
                                            viewModel.navigateTo(item.destination)
                                        }
                                    }
                                }
                                .testTag("drawer_item_${item.title}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = item.title,
                                        tint = if (isSelected) GoldPrimary else TextOnDarkSecondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isSelected) WhiteSurface else WhiteSurface.copy(alpha = 0.85f),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (item.badge != null) {
                                    Surface(
                                        color = if (isSelected) GoldPrimary else NavyMedium,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = item.badge,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) NavyDeep else GoldLight,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        HorizontalDivider(
                            color = CardBorder.copy(alpha = 0.2f),
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Bottom session info
            if (isAdmin) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TextButton(
                            onClick = {
                                viewModel.logoutAdmin()
                                onCloseDrawer()
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = UrgentRedText)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(16.dp), tint = UrgentRedText)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("تسجيل الخروج من لوحة الإدارة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
