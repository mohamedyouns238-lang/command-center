package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.MainViewModel
import com.example.UiState
import com.example.data.AttachmentValidationResult
import com.example.data.SelectedLocalAttachment
import com.example.data.StorageUploadManager
import com.example.model.*
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.tr

@Composable
fun ServicesScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var showCitizenFormPreview by remember { mutableStateOf(false) }

    BackHandler(enabled = (!uiState.isAdminLoggedIn || showCitizenFormPreview) && uiState.selectedServiceSubView != null) {
        viewModel.setSelectedServiceSubView(null)
    }

    // Admin Triage Dialog States
    var selectedConsultationForTriage by remember { mutableStateOf<ConsultationRequest?>(null) }
    var selectedAdvertisingForTriage by remember { mutableStateOf<AdvertisingRequest?>(null) }
    var selectedArticleForTriage by remember { mutableStateOf<ArticleSubmission?>(null) }
    var selectedEnrollmentForTriage by remember { mutableStateOf<CourseEnrollment?>(null) }
    var selectedEnrollmentForCert by remember { mutableStateOf<CourseEnrollment?>(null) }
    var showAddCourseDialog by remember { mutableStateOf(false) }
    var selectedCourseToEdit by remember { mutableStateOf<CourseItem?>(null) }
    var selectedNewsPublishingForTriage by remember { mutableStateOf<NewsPublishingRequest?>(null) }

    val isEnglish = uiState.isEnglish

    val serviceTabs = listOf(
        ServiceTabItem(tr(isEnglish, "استشارة إعلامية", "Media Consultation"), Icons.Default.RecordVoiceOver),
        ServiceTabItem(tr(isEnglish, "إعلان وترويج", "Advertising & Sponsorship"), Icons.Default.Campaign),
        ServiceTabItem(tr(isEnglish, "طلب نشر أخبار ENN", "ENN News Publishing"), Icons.Default.Newspaper),
        ServiceTabItem(tr(isEnglish, "إرسال مقال", "Submit Article"), Icons.Default.Article),
        ServiceTabItem(tr(isEnglish, "الدورات التدريبية", "Training Courses"), Icons.Default.School),
        ServiceTabItem(tr(isEnglish, "شكاوى المواطنين", "Citizen Complaints"), Icons.Default.ContactSupport)
    )

    val listState = key(uiState.homeScrollResetToken) {
        rememberLazyListState(
            initialFirstVisibleItemIndex = uiState.servicesScrollIndex,
            initialFirstVisibleItemScrollOffset = uiState.servicesScrollOffset
        )
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling) {
                    viewModel.updateServicesScrollPosition(
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset
                    )
                }
            }
    }

    DisposableEffect(listState) {
        onDispose {
            viewModel.updateServicesScrollPosition(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(PetroleumDark),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Administrative Mode Switch Header (When Admin Logged In)
        if (uiState.isAdminLoggedIn) {
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.2.dp, GoldPrimary),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (showCitizenFormPreview) "وضع معاينة نموذج المواطن العام" else "لوحة إدارة وتوجيه الطلبات والخدمات الواردة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    softWrap = true
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (showCitizenFormPreview)
                                    "أنت تشاهد حالياً الواجهة كما تظهر للجمهور العام لتقديم الطلبات."
                                else
                                    "استعراض كافة الملفات والطلبات الواردة من المواطنين مع إمكانية التكليف وتغيير الحالة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }

                        Button(
                            onClick = { showCitizenFormPreview = !showCitizenFormPreview },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (showCitizenFormPreview) GoldPrimary else NavyMedium,
                                contentColor = if (showCitizenFormPreview) NavyDeep else GoldLight
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier.testTag("btn_toggle_service_preview")
                        ) {
                            Icon(
                                imageVector = if (showCitizenFormPreview) Icons.Default.AdminPanelSettings else Icons.Default.Visibility,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (showCitizenFormPreview) "العودة للإدارة" else "معاينة النموذج",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Navigation Control: Tab Row for Admin, Breadcrumb Bar for Citizen Sub-view
        if (uiState.isAdminLoggedIn && !showCitizenFormPreview) {
            item {
                ScrollableTabRow(
                    selectedTabIndex = uiState.activeServiceTab,
                    containerColor = WhiteSurface,
                    contentColor = NavyDeep,
                    edgePadding = 0.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
                ) {
                    serviceTabs.forEachIndexed { index, tab ->
                        Tab(
                            selected = uiState.activeServiceTab == index,
                            onClick = { viewModel.setActiveServiceTab(index) },
                            text = {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (uiState.activeServiceTab == index) GoldDark else TextMuted
                                    )
                                    Text(
                                        text = tab.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (uiState.activeServiceTab == index) FontWeight.Bold else FontWeight.Normal,
                                        color = if (uiState.activeServiceTab == index) NavyDeep else TextMuted,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            },
                            modifier = Modifier.testTag("tab_service_$index")
                        )
                    }
                }
            }
        } else if (uiState.selectedServiceSubView != null) {
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.2.dp, GoldPrimary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { viewModel.setSelectedServiceSubView(null) }
                        .testTag("btn_back_to_services_hub")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "عودة",
                                tint = GoldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = tr(isEnglish, "العودة لبوابة الخدمات الرئيسية", "Back to Services Portal"),
                                style = MaterialTheme.typography.labelLarge,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                        Text(
                            text = serviceTabs.getOrNull(uiState.selectedServiceSubView ?: 0)?.label ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        // Services Content: Separate Citizen Forms from Administrative Operations
        if (uiState.isAdminLoggedIn && !showCitizenFormPreview) {
            when (uiState.activeServiceTab) {
                0 -> {
                    // TAB 0: Consultations Admin Management
                    item {
                        SectionHeader(
                            title = "إدارة طلبات الاستشارات الإعلامية",
                            subtitle = "إجمالي الوارد (${uiState.submittedConsultations.size}) • جلسات واستشارات الأزمات",
                            titleColor = PureWhite,
                            subtitleColor = RoyalGoldLight,
                            actionColor = RoyalGold
                        )
                    }
                    if (uiState.submittedConsultations.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد طلبات استشارات إعلامية واردة حالياً في النظام.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(uiState.submittedConsultations) { consultation ->
                            ConsultationAdminCard(
                                consultation = consultation,
                                canUpdate = true,
                                onOpenTriage = { selectedConsultationForTriage = consultation },
                                onDelete = { viewModel.deleteConsultation(consultation.id) }
                            )
                        }
                    }
                }
                1 -> {
                    // TAB 1: Advertising & Sponsorship Admin Management
                    item {
                        SectionHeader(
                            title = "إدارة طلبات الإعلانات والرعايات",
                            subtitle = "إجمالي الوارد (${uiState.submittedAdvertising.size}) • دراسة الجدوى وتحديد الباقات",
                            titleColor = PureWhite,
                            subtitleColor = RoyalGoldLight,
                            actionColor = RoyalGold
                        )
                    }
                    if (uiState.submittedAdvertising.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد طلبات إعلانات أو رعايات واردة حالياً.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(uiState.submittedAdvertising) { ad ->
                            AdvertisingAdminCard(
                                advertising = ad,
                                canUpdate = true,
                                onOpenTriage = { selectedAdvertisingForTriage = ad },
                                onDelete = { viewModel.deleteAdvertising(ad.id) }
                            )
                        }
                    }
                }
                2 -> {
                    // TAB 2: News Publishing Admin Management
                    item {
                        SectionHeader(
                            title = "إدارة طلبات نشر الأخبار بشبكة أخبار مصر الآن ENN",
                            subtitle = "إجمالي الوارد (${uiState.submittedNewsPublishing.size}) • التدقيق الصحفي والتحكيم",
                            titleColor = PureWhite,
                            subtitleColor = RoyalGoldLight,
                            actionColor = RoyalGold
                        )
                    }
                    if (uiState.submittedNewsPublishing.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد طلبات نشر أخبار واردة حالياً من المؤسسات أو المواطنين.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(uiState.submittedNewsPublishing) { req ->
                            NewsPublishingAdminCard(
                                request = req,
                                canUpdate = true,
                                onOpenTriage = { selectedNewsPublishingForTriage = req },
                                onDelete = { viewModel.deleteNewsPublishing(req.id) }
                            )
                        }
                    }
                }
                3 -> {
                    // TAB 3: Articles Submissions Admin Management
                    item {
                        SectionHeader(
                            title = "تدقيق وفرز مقالات المواطنين والكتّاب",
                            subtitle = "إجمالي الوارد (${uiState.submittedArticles.size}) • التدقيق التحريري والتحكيم",
                            titleColor = PureWhite,
                            subtitleColor = RoyalGoldLight,
                            actionColor = RoyalGold
                        )
                    }
                    if (uiState.submittedArticles.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد مقالات قيد الفرز والتحكيم حالياً.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(uiState.submittedArticles) { article ->
                            ArticleAdminCard(
                                article = article,
                                canUpdate = true,
                                onOpenTriage = { selectedArticleForTriage = article },
                                onDelete = { viewModel.deleteArticleSubmission(article.id) }
                            )
                        }
                    }
                }
                4 -> {
                    // TAB 4: Courses & Enrollments Admin Management
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeader(
                                title = "إدارة البرامج التدريبية والتأهيل القيادي",
                                subtitle = "البرامج النشطة (${uiState.coursesList.size}) • قيود المتدربين (${uiState.submittedCourseEnrollments.size})",
                                modifier = Modifier.weight(1f),
                                titleColor = PureWhite,
                                subtitleColor = RoyalGoldLight,
                                actionColor = RoyalGold
                            )
                            Button(
                                onClick = {
                                    selectedCourseToEdit = null
                                    showAddCourseDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoyalGold,
                                    contentColor = PetroleumDeep
                                ),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_services_add_course")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = PetroleumDeep, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إضافة دورة", style = MaterialTheme.typography.labelSmall, color = PetroleumDeep, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    // Courses List
                    items(uiState.coursesList) { course ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(course.title, style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    val feeLabel = com.example.ui.util.formatCourseFee(course.fees, course.currency, isEnglish = false)
                                    Text("الرسوم: $feeLabel • المدة: ${course.hours} ساعة", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            selectedCourseToEdit = course
                                            showAddCourseDialog = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = GoldDark, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteCourse(course.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Enrollments Sub-section
                    item {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(
                            title = "سجل قيود المتدربين والشهادات",
                            subtitle = "طلبات الالتحاق وإصدار وثائق التخرج الرسمية",
                            titleColor = PureWhite,
                            subtitleColor = RoyalGoldLight,
                            actionColor = RoyalGold
                        )
                    }
                    if (uiState.submittedCourseEnrollments.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد تسجيلات متدربين واردة حالياً.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(uiState.submittedCourseEnrollments) { enrollment ->
                            CourseEnrollmentAdminCard(
                                enrollment = enrollment,
                                canUpdate = true,
                                onOpenTriage = { selectedEnrollmentForTriage = enrollment },
                                onOpenCertificate = { selectedEnrollmentForCert = enrollment },
                                onDelete = { viewModel.deleteCourseEnrollment(enrollment.id) }
                            )
                        }
                    }
                }
                5 -> {
                    // TAB 5: Citizen Complaints Admin Management
                    item {
                        SectionHeader(
                            title = "سجل شكاوى واستغاثات المواطنين",
                            subtitle = "إجمالي البلاغات (${uiState.submittedComplaints.size}) • الحالات الإنسانية العاجلة (${uiState.submittedComplaints.count { it.isUrgent }})",
                            titleColor = PureWhite,
                            subtitleColor = RoyalGoldLight,
                            actionColor = RoyalGold
                        )
                    }
                    if (uiState.submittedComplaints.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                            ) {
                                Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                    Text("لا توجد شكاوى أو استغاثات مسجلة حالياً.", color = TextMuted)
                                }
                            }
                        }
                    } else {
                        items(uiState.submittedComplaints) { complaint ->
                            ComplaintAdminCard(
                                complaint = complaint,
                                canViewSensitive = true,
                                onStatusChange = { newStatus ->
                                    viewModel.updateComplaintStatus(complaint.id, newStatus)
                                }
                            )
                        }
                    }
                }
            }
        } else {
            // Public Citizen Form View or Services Hub
            if (uiState.selectedServiceSubView == null) {
                // RENDER SERVICES HUB: 6 Prominent M3 Cards
                item {
                    ServicesHubHeader(isEnglish = isEnglish)
                }
                item {
                    ServicesHubCard(
                        title = tr(isEnglish, "الاستشارات الإعلامية وإدارة الأزمات", "Media Consulting & Crisis Management"),
                        badge = tr(isEnglish, "سرية تامة ومباشرة", "Strictly Confidential"),
                        subtitle = tr(isEnglish, "تحت إشراف المستشار د. محمد صالح حنفي", "Supervised by Counselor Dr. Mohamed Saleh Hanafy"),
                        description = tr(
                            isEnglish,
                            "جلسات واستراتيجيات متخصصة للتعامل مع الأزمات الإعلامية وصناعة الصورة الذهنية وإدارة السمعة للأفراد والمؤسسات الوطنية.",
                            "Specialized advisory sessions for media crisis response, strategic reputation management, and institutional image building."
                        ),
                        points = if (isEnglish) {
                            listOf(
                                "Strategic crisis analysis and action roadmaps",
                                "Drafting approved press statements and messaging",
                                "Official reference code for direct follow-up"
                            )
                        } else {
                            listOf(
                                "تحليل استراتيجي للأزمة وسيناريوهات التعامل الميداني",
                                "صياغة الخطاب والبيانات الصحفية المعتمدة",
                                "كود مرجعي رسمي لمتابعة نتائج الاستشارة"
                            )
                        },
                        icon = Icons.Default.RecordVoiceOver,
                        buttonText = tr(isEnglish, "بدء طلب الاستشارة", "Request Consultation"),
                        buttonTag = "btn_hub_service_0",
                        onClick = { viewModel.navigateToServiceSubView(0) }
                    )
                }
                item {
                    ServicesHubCard(
                        title = tr(isEnglish, "خدمات الإعلان والرعاية المؤسسية", "Institutional Advertising & Sponsorship"),
                        badge = tr(isEnglish, "تغطية نخبوية واسعة", "High-Reach Coverage"),
                        subtitle = tr(isEnglish, "باقات تسويقية للفعاليات والمؤتمرات", "Event & Conference Promotion Packages"),
                        description = tr(
                            isEnglish,
                            "حزم ترويجية معتمدة عبر المنصات الرقمية والمواقع الإخبارية للوصول إلى أوسع شريحة من النخب الثقافية وصناع القرار.",
                            "Approved institutional promotion packages across official news portals and digital platforms for events and conferences."
                        ),
                        points = if (isEnglish) {
                            listOf(
                                "Official coverage of national conferences and events",
                                "Approved institutional placements on ENN",
                                "Structured campaign review and coordination"
                            )
                        } else {
                            listOf(
                                "رعاية وتغطية المؤتمرات والفعاليات الوطنية",
                                "نشر الإعلانات الرسمية عبر الشبكة المعتمدة",
                                "عقود رسمية ودراسة جدوى تسويقية متكاملة"
                            )
                        },
                        icon = Icons.Default.Campaign,
                        buttonText = tr(isEnglish, "طلب رعاية أو إعلان", "Request Sponsorship"),
                        buttonTag = "btn_hub_service_1",
                        onClick = { viewModel.navigateToServiceSubView(1) }
                    )
                }
                item {
                    ServicesHubCard(
                        title = tr(isEnglish, "طلب نشر أخبار بشبكة أخبار مصر الآن ENN", "ENN Press Release & News Publishing"),
                        badge = tr(isEnglish, "تغطية إعلامية موثقة", "Verified Press Desk"),
                        subtitle = tr(isEnglish, "منصة النشر الإخباري والصحفي المعتمد", "Approved Editorial & Press Publishing Portal"),
                        description = tr(
                            isEnglish,
                            "استقبال ونشر البيانات الصحفية والأخبار الرسمية وتغطية الفعاليات والمؤتمرات وإحالتها لهيئة التحرير للتدقيق الصحفي.",
                            "Submit official press releases, event coverage, and institutional statements for editorial review on Egypt Now News (ENN)."
                        ),
                        points = if (isEnglish) {
                            listOf(
                                "Professional journalistic review and editing",
                                "Publishing on the official ENN news portal",
                                "Official reference code for review tracking"
                            )
                        } else {
                            listOf(
                                "صياغة وتدقيق المواد الصحفية وفق المعايير المهنية",
                                "نشر على البوابة الرسمية لشبكة أخبار مصر الآن ENN",
                                "كود مرجعي رسمي لمتابعة مراحل التدقيق والاعتماد"
                            )
                        },
                        icon = Icons.Default.Newspaper,
                        buttonText = tr(isEnglish, "طلب نشر خبر صحفي", "Submit Press Release"),
                        buttonTag = "btn_hub_service_2",
                        onClick = { viewModel.navigateToServiceSubView(2) }
                    )
                }
                item {
                    ServicesHubCard(
                        title = tr(isEnglish, "نافذة المقالات وإسهامات الرأي العام", "Opinion Articles & Public Contributions"),
                        badge = tr(isEnglish, "منبر فكري رصين", "Editorial Desk"),
                        subtitle = tr(isEnglish, "إشراف هيئة التحرير والتدقيق الصحفي", "Supervised by the Editorial Review Board"),
                        description = tr(
                            isEnglish,
                            "مساحة تتيح للكتاب والمفكرين وأصحاب الأقلام إرسال مقالاتهم للتحكيم الصحفي والاعتماد للنشر عبر المنصات الرسمية.",
                            "An editorial platform enabling writers and thinkers to submit opinion articles for review and official publication."
                        ),
                        points = if (isEnglish) {
                            listOf(
                                "Editorial and linguistic review of submissions",
                                "Full author attribution and intellectual credit",
                                "Clear status updates upon editorial approval"
                            )
                        } else {
                            listOf(
                                "تدقيق لغوي وصحفي مهني للمواد المقدمة",
                                "حماية حقوق الملكية الفكرية ونسب المقال لكاتبه",
                                "إشعار فوري بعد الفرز وموعد النشر المعتمد"
                            )
                        },
                        icon = Icons.Default.Article,
                        buttonText = tr(isEnglish, "إرسال مقال للنشر", "Submit Opinion Article"),
                        buttonTag = "btn_hub_service_3",
                        onClick = { viewModel.navigateToServiceSubView(3) }
                    )
                }
                item {
                    ServicesHubCard(
                        title = tr(isEnglish, "الأكاديمية والبرامج التدريبية المعتمدة", "Leadership & Media Training Academy"),
                        badge = tr(isEnglish, "شهادات معتمدة برقم قيد", "Verified Certificates"),
                        subtitle = tr(isEnglish, "تأهيل قيادي وصحفي متقدم", "Executive Media & Spokesperson Training"),
                        description = tr(
                            isEnglish,
                            "دورات متخصصة في الخطاب الإعلامي، صناعة المحتوى الرقمي، وفنون المتحدث الرسمي بإشراف نخبة من كبار الخبراء.",
                            "Specialized training courses in media discourse, digital journalism, and official spokesperson skills led by senior experts."
                        ),
                        points = if (isEnglish) {
                            listOf(
                                "Practical workshops and interactive curricula",
                                "Official graduation certificates with serial verification",
                                "Structured evaluation and participant follow-up"
                            )
                        } else {
                            listOf(
                                "حقائب تدريبية تفاعلية وتطبيقات عملية",
                                "شهادات تخرج رسمية معتمدة برقم كود موثق",
                                "متابعة مستمرة وتقييم عملي للمتدربين"
                            )
                        },
                        icon = Icons.Default.School,
                        buttonText = tr(isEnglish, "استعراض الدورات والتسجيل", "Browse Courses & Enroll"),
                        buttonTag = "btn_hub_service_4",
                        onClick = { viewModel.navigateToServiceSubView(4) }
                    )
                }
                item {
                    ServicesHubCard(
                        title = tr(isEnglish, "بوابة شكاوى واستغاثات المواطنين", "Citizen Complaints & Appeals Portal"),
                        badge = tr(isEnglish, "متابعة مباشرة وموثقة", "Confidential & Tracked"),
                        subtitle = tr(isEnglish, "قناة تواصل إنسانية ومؤسسية", "Direct Humanitarian & Civic Channel"),
                        description = tr(
                            isEnglish,
                            "منظومة موثقة لتلقي شكاوى واستغاثات المواطنين وإيصال صوتهم للجهات المعنية بكل جدية وشفافية وسرية تامة.",
                            "A confidential, documented channel to submit citizen complaints and humanitarian appeals with immediate reference tracking."
                        ),
                        points = if (isEnglish) {
                            listOf(
                                "Priority triage for urgent humanitarian appeals",
                                "Immediate official reference code for tracking",
                                "Confidential handling by authorized office staff"
                            )
                        } else {
                            listOf(
                                "أولوية قصوى للحالات الإنسانية العاجلة",
                                "رقم قيد رسمي فوري لتتبع مسار الشكوى إلكترونياً",
                                "متابعة دورية مباشرة من مكتب المستشار"
                            )
                        },
                        icon = Icons.Default.ContactSupport,
                        buttonText = tr(isEnglish, "تسجيل شكوى أو استغاثة", "File Complaint or Appeal"),
                        buttonTag = "btn_hub_service_5",
                        onClick = { viewModel.navigateToServiceSubView(5) }
                    )
                }
            } else {
                // Dedicated Sub-View Form
                item {
                    when (uiState.selectedServiceSubView ?: uiState.activeServiceTab) {
                        0 -> MediaConsultationForm(uiState, viewModel)
                        1 -> AdvertisingRequestForm(uiState, viewModel)
                        2 -> NewsPublishingForm(uiState, viewModel)
                        3 -> ArticleSubmissionForm(uiState, viewModel)
                        4 -> CoursesBrowser(uiState.coursesList, uiState, viewModel)
                        5 -> CitizenComplaintForm(uiState, viewModel)
                        else -> MediaConsultationForm(uiState, viewModel)
                    }
                }
                item {
                    Button(
                        onClick = { viewModel.setSelectedServiceSubView(null) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(top = 8.dp)
                            .testTag("btn_bottom_back_to_hub"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PetroleumDeep,
                            contentColor = PureWhite
                        ),
                        border = BorderStroke(1.5.dp, RoyalGold)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isEnglish, "العودة إلى بوابة الخدمات والاستشارات", "Back to Services & Consultations Portal"),
                            fontWeight = FontWeight.Bold,
                            color = PureWhite
                        )
                    }
                }
            }
        }
    }

    // Administrative Dialogs
    selectedConsultationForTriage?.let { consultation ->
        TriageConsultationDialog(
            consultation = consultation,
            staffRoles = uiState.staffRoles,
            onDismiss = { selectedConsultationForTriage = null },
            onSave = { status, reply, officer, notes ->
                viewModel.updateConsultationTriage(consultation.id, status, reply, officer, notes)
                selectedConsultationForTriage = null
            },
            onDelete = {
                viewModel.deleteConsultation(consultation.id)
                selectedConsultationForTriage = null
            }
        )
    }

    selectedAdvertisingForTriage?.let { ad ->
        TriageAdvertisingDialog(
            advertising = ad,
            staffRoles = uiState.staffRoles,
            onDismiss = { selectedAdvertisingForTriage = null },
            onSave = { status, reply, officer, notes ->
                viewModel.updateAdvertisingTriage(ad.id, status, reply, officer, notes)
                selectedAdvertisingForTriage = null
            },
            onDelete = {
                viewModel.deleteAdvertising(ad.id)
                selectedAdvertisingForTriage = null
            }
        )
    }

    selectedNewsPublishingForTriage?.let { req ->
        TriageNewsPublishingDialog(
            request = req,
            staffRoles = uiState.staffRoles,
            onDismiss = { selectedNewsPublishingForTriage = null },
            onSave = { status, notes, editor ->
                viewModel.updateNewsPublishingTriage(req.id, status, notes, editor)
                selectedNewsPublishingForTriage = null
            },
            onDelete = {
                viewModel.deleteNewsPublishing(req.id)
                selectedNewsPublishingForTriage = null
            }
        )
    }

    selectedArticleForTriage?.let { article ->
        TriageArticleDialog(
            article = article,
            staffRoles = uiState.staffRoles,
            onDismiss = { selectedArticleForTriage = null },
            onSave = { status, reply, officer, notes ->
                viewModel.updateArticleTriage(article.id, status, reply, officer, notes)
                selectedArticleForTriage = null
            },
            onDelete = {
                viewModel.deleteArticleSubmission(article.id)
                selectedArticleForTriage = null
            }
        )
    }

    selectedEnrollmentForTriage?.let { enrollment ->
        TriageEnrollmentDialog(
            enrollment = enrollment,
            staffRoles = uiState.staffRoles,
            onDismiss = { selectedEnrollmentForTriage = null },
            onSave = { status, paymentStatus, attendanceStatus, reply, officer, notes ->
                viewModel.updateCourseEnrollmentTriage(
                    id = enrollment.id,
                    status = status,
                    paymentStatus = paymentStatus,
                    attendanceStatus = attendanceStatus,
                    certificateIssued = enrollment.certificateIssued,
                    certificateDate = enrollment.certificateDate,
                    officialReply = reply,
                    officerAssigned = officer,
                    internalNotes = notes
                )
                selectedEnrollmentForTriage = null
            },
            onDelete = {
                viewModel.deleteCourseEnrollment(enrollment.id)
                selectedEnrollmentForTriage = null
            }
        )
    }

    selectedEnrollmentForCert?.let { enrollment ->
        OfficialCertificateDialog(
            enrollment = enrollment,
            context = LocalContext.current,
            onDismiss = { selectedEnrollmentForCert = null },
            onIssueCertificate = { code, date ->
                viewModel.updateCourseEnrollmentTriage(
                    id = enrollment.id,
                    status = "تم التخرج وإصدار الشهادة",
                    paymentStatus = enrollment.paymentStatus,
                    attendanceStatus = "أتم متطلبات الدورة",
                    certificateIssued = true,
                    certificateDate = date,
                    officialReply = "تم إصدار الشهادة الرسمية برقم قيد $code",
                    officerAssigned = uiState.currentFirebaseUser?.email ?: "المكتب التنفيذي",
                    internalNotes = "تم اعتماد التخرج وتوثيق الشهادة المعتمدة"
                )
                selectedEnrollmentForCert = null
            }
        )
    }

    if (showAddCourseDialog) {
        com.example.ui.components.AddEditCourseDialog(
            course = selectedCourseToEdit,
            onDismiss = {
                showAddCourseDialog = false
                selectedCourseToEdit = null
            },
            onSave = { course ->
                viewModel.saveCourse(course)
                showAddCourseDialog = false
                selectedCourseToEdit = null
            }
        )
    }
}

private fun isValidEmail(email: String): Boolean {
    val trimmed = email.trim()
    if (trimmed.isEmpty()) return false
    val regex = "^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$".toRegex()
    return trimmed.matches(regex)
}

private fun isValidPhone(phone: String): Boolean {
    val clean = phone.trim()
    val digits = clean.count { it.isDigit() }
    val validChars = clean.all { it.isDigit() || it == '+' || it == ' ' || it == '-' }
    return validChars && digits >= 8
}

data class ServiceTabItem(val label: String, val icon: ImageVector)

// 1. Media Consultation Form (Multi-select specialties, zero demo badges)
@Composable
fun MediaConsultationForm(uiState: UiState, viewModel: MainViewModel) {
    var selectedTypes by remember { mutableStateOf(setOf(ConsultationType.CRISIS_MANAGEMENT)) }
    var clientName by remember { mutableStateOf("") }
    var entityName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val orderedSelectedTypes = remember(selectedTypes) {
        ConsultationType.entries.filter { it in selectedTypes }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "طلب استشارة إعلامية واستراتيجية",
                style = MaterialTheme.typography.titleLarge,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = "جلسات استشارية متخصصة تحت إشراف المستشار الدكتور محمد صالح حنفي لمعالجة الأزمات الإعلامية والظهور المهني.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            Text(
                text = "اختر تخصصات الاستشارة المطلوبة (يمكنك اختيار تخصص واحد أو أكثر):",
                style = MaterialTheme.typography.labelLarge,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )

            ConsultationType.entries.forEach { type ->
                val isChecked = type in selectedTypes
                Surface(
                    color = if (isChecked) GoldContainer else WhiteSurfaceVariant,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(
                        width = if (isChecked) 1.5.dp else 1.dp,
                        color = if (isChecked) GoldPrimary else CardBorder
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            selectedTypes = if (isChecked) {
                                selectedTypes - type
                            } else {
                                selectedTypes + type
                            }
                        }
                        .testTag("consultation_type_${type.name}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = isChecked,
                            onCheckedChange = { checked ->
                                selectedTypes = if (checked) {
                                    selectedTypes + type
                                } else {
                                    selectedTypes - type
                                }
                            },
                            colors = CheckboxDefaults.colors(
                                checkedColor = NavyDeep,
                                checkmarkColor = GoldPrimary
                            ),
                            modifier = Modifier.testTag("chk_consultation_type_${type.name}")
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = type.titleArabic,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Normal,
                            color = if (isChecked) OnGoldContainer else TextPrimary
                        )
                    }
                }
            }

            // Clear summary of all selected consultation specialties before submission
            Surface(
                color = if (orderedSelectedTypes.isNotEmpty()) NavyDeep.copy(alpha = 0.06f) else UrgentRedContainer.copy(alpha = 0.35f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(
                    1.dp,
                    if (orderedSelectedTypes.isNotEmpty()) GoldPrimary.copy(alpha = 0.7f) else UrgentRedText.copy(alpha = 0.5f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("consultation_selected_summary")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (orderedSelectedTypes.isNotEmpty())
                            "ملخص التخصصات المختارة (${orderedSelectedTypes.size}):"
                        else
                            "لم يتم اختيار أي تخصص استشارة بعد *",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (orderedSelectedTypes.isNotEmpty()) NavyDeep else UrgentRedText,
                        fontWeight = FontWeight.Bold
                    )
                    if (orderedSelectedTypes.isNotEmpty()) {
                        Text(
                            text = orderedSelectedTypes.joinToString(" • ") { it.titleArabic },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            OutlinedTextField(
                value = clientName,
                onValueChange = { clientName = it },
                label = { Text("الاسم الكامل للمستفيد / المسؤول *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_consultation_name"),
                singleLine = true
            )

            OutlinedTextField(
                value = entityName,
                onValueChange = { entityName = it },
                label = { Text("الجهة / المؤسسة (اختياري)") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الهاتف للتواصل المعتمد *") },
                colors = officialLightTextFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_consultation_phone"),
                singleLine = true
            )

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("البريد الإلكتروني *") },
                colors = officialLightTextFieldColors(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text("ملخص الاستشارة والمحاور المطلوبة *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .testTag("input_consultation_details"),
                maxLines = 4
            )

            val displayError = errorMessage ?: uiState.serviceSubmissionError
            if (displayError != null) {
                Text(
                    text = displayError,
                    color = UrgentRedText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (orderedSelectedTypes.isEmpty()) {
                        errorMessage = "يرجى اختيار تخصص استشارة واحد على الأقل"
                    } else if (clientName.isBlank() || phone.isBlank() || details.isBlank() || email.isBlank()) {
                        errorMessage = "يرجى تعبئة جميع الحقول المطلوبة الإلزامية (*)"
                    } else if (!isValidPhone(phone)) {
                        errorMessage = "يرجى إدخال رقم هاتف صحيح (أرقام فقط بحد أدنى 8 أرقام)"
                    } else if (!isValidEmail(email)) {
                        errorMessage = "يرجى إدخال بريد إلكتروني صالح (مثال: name@domain.com)"
                    } else {
                        errorMessage = null
                        viewModel.submitConsultation(
                            type = orderedSelectedTypes.first(),
                            selectedTypes = orderedSelectedTypes,
                            clientName = clientName.trim(),
                            entity = entityName.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            details = details.trim(),
                            onSuccess = {
                                clientName = ""
                                entityName = ""
                                phone = ""
                                email = ""
                                details = ""
                                selectedTypes = setOf(ConsultationType.CRISIS_MANAGEMENT)
                            }
                        )
                    }
                },
                enabled = !uiState.isSubmittingService,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = WhiteSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_consultation"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isSubmittingService) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = GoldPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("جاري الإرسال والتوثيق السحابي...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إرسال طلب الاستشارة وتوثيق القيد", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 2. Advertising and Promotion Form (4 Fixed Packages + Independent Phone & WhatsApp Contact Selection)
@Composable
fun AdvertisingRequestForm(uiState: UiState, viewModel: MainViewModel) {
    var applicantName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var contactViaPhone by remember { mutableStateOf(true) }
    var contactViaWhatsApp by remember { mutableStateOf(false) }
    var selectedPackageId by remember { mutableStateOf(AdvertisingPackages.list.first().id) }
    var title by remember { mutableStateOf("") }
    var entity by remember { mutableStateOf("") }
    var adDetails by remember { mutableStateOf("") }
    var channel by remember { mutableStateOf("تغطية منصات رقمية وحسابات معتمدة") }
    var notes by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var attachedImageName by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val selectedPackage = remember(selectedPackageId) {
        AdvertisingPackages.findById(selectedPackageId) ?: AdvertisingPackages.list.first()
    }

    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            when (val res = StorageUploadManager.inspectAndValidateUri(context, uri, imagesOnly = true)) {
                is AttachmentValidationResult.Valid -> {
                    attachedImageUri = res.attachment.uri
                    attachedImageName = res.attachment.fileName
                    errorMessage = null
                }
                is AttachmentValidationResult.Invalid -> {
                    errorMessage = res.errorMessageArabic
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "طلب خدمات الإعلان والرعاية المؤسسية",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                PrototypeBadge(text = "خدمة معتمدة")
            }

            Text(
                text = "باقات رعاية وإعلان سنوية رسمية للمؤسسات والفعاليات الوطنية عبر المنظومة الإعلامية المعتمدة.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Applicant Info
            OutlinedTextField(
                value = applicantName,
                onValueChange = { applicantName = it },
                label = { Text("اسم صاحب الإعلان / المفوض *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_ad_applicant_name"),
                singleLine = true
            )

            // Phone field (Full width, never cramped)
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text("رقم الهاتف للتواصل *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_ad_phone"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
            )

            // Independent Dual Contact Methods (Phone + WhatsApp simultaneously selectable)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "وسائل التواصل المفضلة (يمكن اختيار وسيلة واحدة أو كلتيهما معاً) *",
                    style = MaterialTheme.typography.labelLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (contactViaPhone) NavyDeep else WhiteSurfaceVariant,
                        border = BorderStroke(
                            width = if (contactViaPhone) 1.5.dp else 1.dp,
                            color = if (contactViaPhone) GoldPrimary else CardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clickable { contactViaPhone = !contactViaPhone }
                            .testTag("toggle_ad_contact_phone")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (contactViaPhone) Icons.Default.CheckCircle else Icons.Default.Phone,
                                contentDescription = "اتصال هاتفي",
                                tint = if (contactViaPhone) GoldPrimary else NavyDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "اتصال هاتفي",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (contactViaPhone) PureWhite else NavyDeep,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (contactViaWhatsApp) NavyDeep else WhiteSurfaceVariant,
                        border = BorderStroke(
                            width = if (contactViaWhatsApp) 1.5.dp else 1.dp,
                            color = if (contactViaWhatsApp) GoldPrimary else CardBorder
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 52.dp)
                            .clickable { contactViaWhatsApp = !contactViaWhatsApp }
                            .testTag("toggle_ad_contact_whatsapp")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (contactViaWhatsApp) Icons.Default.CheckCircle else Icons.Default.Chat,
                                contentDescription = "واتساب",
                                tint = if (contactViaWhatsApp) GoldPrimary else NavyDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "واتساب",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (contactViaWhatsApp) PureWhite else NavyDeep,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            // 4 Fixed Official Advertising Packages
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "اختر باقة الإعلان والرعاية المعتمدة *",
                    style = MaterialTheme.typography.labelLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                AdvertisingPackages.list.forEach { pkg ->
                    val isSelected = selectedPackage.id == pkg.id
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isSelected) GoldContainer else WhiteSurfaceVariant,
                        border = BorderStroke(
                            width = if (isSelected) 1.8.dp else 1.dp,
                            color = if (isSelected) GoldPrimary else CardBorder
                        ),
                        shadowElevation = if (isSelected) 3.dp else 0.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedPackageId = pkg.id }
                            .testTag("ad_package_${pkg.id}")
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedPackageId = pkg.id },
                                        colors = RadioButtonDefaults.colors(selectedColor = NavyDeep)
                                    )
                                    Column {
                                        Text(
                                            text = pkg.nameArabic,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isSelected) OnGoldContainer else NavyDeep,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = pkg.durationLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) NavyDeep else WhiteSurface,
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.7f))
                                ) {
                                    Text(
                                        text = pkg.formattedPrice,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) GoldLight else NavyDeep,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }

                            // Clean extensible slot for approved future package perks (no fabricated perks)
                            Text(
                                text = pkg.approvedPerksNote,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                // Auto-filled read-only duration badge
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = NavyDeep.copy(alpha = 0.06f),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("ad_fixed_duration_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.EventAvailable,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "الباقة المختارة: ${selectedPackage.nameArabic} (${selectedPackage.formattedPrice}) • المدة: ${selectedPackage.durationLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان الحملة أو الفعالية المعلن عنها *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_ad_title"),
                singleLine = true
            )

            OutlinedTextField(
                value = entity,
                onValueChange = { entity = it },
                label = { Text("اسم الشركة أو الجهة الراعية *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_ad_entity"),
                singleLine = true
            )

            OutlinedTextField(
                value = adDetails,
                onValueChange = { adDetails = it },
                label = { Text("تفاصيل ونص الإعلان المطلوب نشره *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("input_ad_details"),
                maxLines = 4
            )

            OutlinedTextField(
                value = channel,
                onValueChange = { channel = it },
                label = { Text("القناة أو الوسيط المفضل") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("شروط ومتطلبات إضافية") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier.fillMaxWidth(),
                maxLines = 2
            )

            // Image Attachment Section
            Surface(
                color = WhiteSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "إرفاق صورة أو تصميم الإعلان (اختياري، أقل من 5 ميجابايت):",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (attachedImageUri != null) {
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
                                AsyncImage(
                                    model = attachedImageUri,
                                    contentDescription = "معاينة صورة الإعلان",
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column {
                                    Text(
                                        text = attachedImageName ?: "صورة مرفقة جاهزة للرفع",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "تم فحص الصورة بنجاح",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreenText
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    attachedImageUri = null
                                    attachedImageName = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "إزالة الصورة",
                                    tint = UrgentRedText
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_pick_ad_image"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null, tint = GoldDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختيار صورة الإعلان من المعرض", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            val displayError = errorMessage ?: uiState.serviceSubmissionError
            if (displayError != null) {
                Text(
                    text = displayError,
                    color = UrgentRedText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    val methodsSummary = buildList {
                        if (contactViaPhone) add("اتصال هاتفي")
                        if (contactViaWhatsApp) add("واتساب")
                    }.joinToString(" + ")

                    if (title.isBlank() || entity.isBlank() || applicantName.isBlank() || phone.isBlank()) {
                        errorMessage = "يرجى تعبئة الحقول الإلزامية المطلوبة (*)"
                    } else if (!isValidPhone(phone)) {
                        errorMessage = "يرجى إدخال رقم هاتف صحيح (أرقام فقط بحد أدنى 8 أرقام)"
                    } else if (!contactViaPhone && !contactViaWhatsApp) {
                        errorMessage = "يرجى اختيار وسيلة تواصل واحدة على الأقل (اتصال هاتفي أو واتساب أو كليهما)"
                    } else {
                        errorMessage = null
                        viewModel.submitAdvertising(
                            campaignTitle = title.trim(),
                            entity = entity.trim(),
                            audience = "نخب ومجتمع أعمال",
                            channel = channel.trim(),
                            duration = selectedPackage.durationLabel,
                            budget = "${selectedPackage.nameArabic} — ${selectedPackage.formattedPrice}",
                            selectedPackage = selectedPackage,
                            notes = notes.trim(),
                            applicantName = applicantName.trim(),
                            phone = phone.trim(),
                            contactMethod = methodsSummary,
                            contactViaPhone = contactViaPhone,
                            contactViaWhatsApp = contactViaWhatsApp,
                            adDetails = adDetails.trim(),
                            imageAttachmentUri = attachedImageUri?.toString(),
                            imageAttachmentName = attachedImageName,
                            onSuccess = {
                                applicantName = ""
                                phone = ""
                                title = ""
                                entity = ""
                                adDetails = ""
                                notes = ""
                                attachedImageUri = null
                                attachedImageName = null
                                contactViaPhone = true
                                contactViaWhatsApp = false
                            }
                        )
                    }
                },
                enabled = !uiState.isSubmittingService,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = WhiteSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_advertising"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isSubmittingService) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = GoldPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("جاري الإرسال والتوثيق...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.Campaign, contentDescription = null, tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إرسال طلب الإعلان والاعتماد", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 3. Submit Article Form (Mandatory 6-Option Article Type Dropdown)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArticleSubmissionForm(uiState: UiState, viewModel: MainViewModel) {
    var author by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var bio by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var selectedArticleType by remember { mutableStateOf("") }
    var articleTypeExpanded by remember { mutableStateOf(false) }
    var body by remember { mutableStateOf("") }
    var attachedImageUri by remember { mutableStateOf<Uri?>(null) }
    var attachedImageName by remember { mutableStateOf<String?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            when (val res = StorageUploadManager.inspectAndValidateUri(context, uri, imagesOnly = true)) {
                is AttachmentValidationResult.Valid -> {
                    attachedImageUri = res.attachment.uri
                    attachedImageName = res.attachment.fileName
                    errorMessage = null
                }
                is AttachmentValidationResult.Invalid -> {
                    errorMessage = res.errorMessageArabic
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "إرسال مقال للنشر والمراجعة التحريرية",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                PrototypeBadge(text = "مراجعة تحريرية")
            }

            Text(
                text = "نرحب بالمساهمات الفكرية والمقالات التحليلية الرصينة. تخضع جميع المواد للتدقيق التحريري ولا يتم النشر إلا بعد الموافقة والاعتماد.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            OutlinedTextField(
                value = author,
                onValueChange = { author = it },
                label = { Text("اسم الكاتب / الباحث الثلاثي *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_article_author"),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف للتواصل *") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_article_phone"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                )

                OutlinedTextField(
                    value = bio,
                    onValueChange = { bio = it },
                    label = { Text("الصفة الأكاديمية أو المهنية *") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_article_bio"),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("عنوان المقال المقترح *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_article_title"),
                singleLine = true
            )

            // Mandatory Article Type Dropdown (Exact 6 Approved Types)
            ExposedDropdownMenuBox(
                expanded = articleTypeExpanded,
                onExpandedChange = { articleTypeExpanded = !articleTypeExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedArticleType,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("نوع المقال *") },
                    placeholder = { Text("اختر نوع المقال من القائمة...") },
                    trailingIcon = {
                        ExposedDropdownMenuDefaults.TrailingIcon(expanded = articleTypeExpanded)
                    },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("dropdown_article_type"),
                    singleLine = true
                )
                ExposedDropdownMenu(
                    expanded = articleTypeExpanded,
                    onDismissRequest = { articleTypeExpanded = false }
                ) {
                    ArticleSubmissionTypes.list.forEach { option ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    text = option,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selectedArticleType == option) FontWeight.Bold else FontWeight.Normal,
                                    color = NavyDeep
                                )
                            },
                            onClick = {
                                selectedArticleType = option
                                articleTypeExpanded = false
                            },
                            modifier = Modifier.testTag("dropdown_article_type_option_$option")
                        )
                    }
                }
            }

            OutlinedTextField(
                value = body,
                onValueChange = { body = it },
                label = { Text("نص المقال الكامل *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .testTag("input_article_body"),
                maxLines = 10
            )

            // Article Image Attachment Section
            Surface(
                color = WhiteSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        text = "إرفاق صورة مصاحبة للمقال (اختياري، أقل من 5 ميجابايت):",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    if (attachedImageUri != null) {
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
                                AsyncImage(
                                    model = attachedImageUri,
                                    contentDescription = "معاينة صورة المقال",
                                    modifier = Modifier
                                        .size(50.dp)
                                        .clip(RoundedCornerShape(8.dp)),
                                    contentScale = ContentScale.Crop
                                )
                                Column {
                                    Text(
                                        text = attachedImageName ?: "صورة مرفقة جاهزة للرفع",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "تم فحص الحجم بنجاح (مقبول)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreenText
                                    )
                                }
                            }

                            IconButton(
                                onClick = {
                                    attachedImageUri = null
                                    attachedImageName = null
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "إزالة الصورة",
                                    tint = UrgentRedText
                                )
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_pick_article_image"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null, tint = GoldDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختيار صورة للمقال من المعرض", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            val displayError = errorMessage ?: uiState.serviceSubmissionError
            if (displayError != null) {
                Text(
                    text = displayError,
                    color = UrgentRedText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (selectedArticleType.isBlank()) {
                        errorMessage = "يرجى اختيار نوع المقال من القائمة الإلزامية قبل الإرسال"
                    } else if (author.isBlank() || title.isBlank() || body.isBlank() || phone.isBlank()) {
                        errorMessage = "يرجى استكمال الحقول الإلزامية لنص المقال ورقم الهاتف (*)"
                    } else if (!isValidPhone(phone)) {
                        errorMessage = "يرجى إدخال رقم هاتف صحيح (أرقام فقط بحد أدنى 8 أرقام)"
                    } else {
                        errorMessage = null
                        viewModel.submitArticle(
                            author = author.trim(),
                            bio = bio.trim(),
                            title = title.trim(),
                            field = selectedArticleType,
                            articleType = selectedArticleType,
                            body = body.trim(),
                            phone = phone.trim(),
                            imageAttachmentUri = attachedImageUri?.toString(),
                            imageAttachmentName = attachedImageName,
                            onSuccess = {
                                author = ""
                                phone = ""
                                bio = ""
                                title = ""
                                selectedArticleType = ""
                                body = ""
                                attachedImageUri = null
                                attachedImageName = null
                            }
                        )
                    }
                },
                enabled = !uiState.isSubmittingService,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = WhiteSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_article"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isSubmittingService) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = GoldPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("جاري الإرسال والتوثيق...", fontWeight = FontWeight.Bold)
                } else {
                    Icon(imageVector = Icons.Default.PostAdd, contentDescription = null, tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إيداع المقال في سلة التدقيق التحريري", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// 4. Journalism & Media Courses Browser
@Composable
fun CoursesBrowser(
    courses: List<CourseItem>,
    uiState: UiState,
    viewModel: MainViewModel
) {
    var selectedCourseForEnrollment by remember { mutableStateOf<CourseItem?>(null) }

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = NavyDark,
            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الدورات والبرامج التدريبية المعتمدة",
                        style = MaterialTheme.typography.titleMedium,
                        color = GoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    PrototypeBadge(text = "برامج معتمدة")
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "برامج مكثفة يقدمها المستشار ونخبة من الأكاديميين المعتمدين لصقل المهارات الإعلامية القيادية.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextOnDarkSecondary
                )
            }
        }

        courses.forEach { course ->
            CourseCard(
                course = course,
                onEnrollClick = { selectedCourseForEnrollment = course }
            )
        }
    }

    selectedCourseForEnrollment?.let { course ->
        CourseEnrollmentDialog(
            course = course,
            isSubmitting = uiState.isSubmittingEnrollment,
            onDismiss = { selectedCourseForEnrollment = null },
            onSubmit = { name, phone, email, qualification, notes ->
                viewModel.submitCourseEnrollment(
                    courseId = course.id,
                    courseTitle = course.title,
                    traineeName = name,
                    phone = phone,
                    email = email,
                    qualification = qualification,
                    notes = notes,
                    onSuccess = { selectedCourseForEnrollment = null }
                )
            }
        )
    }
}

@Composable
fun CourseCard(
    course: CourseItem,
    onEnrollClick: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (course.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = course.imageUrl,
                    contentDescription = "غلاف دورة ${course.title}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
                Spacer(modifier = Modifier.height(10.dp))
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusTag(
                        text = course.level,
                        color = BlueInfoText,
                        backgroundColor = BlueInfoContainer
                    )
                    StatusTag(
                        text = course.enrollmentStatus,
                        color = if (course.enrollmentStatus == "متاح للتسجيل") SuccessGreenText else UrgentRedText,
                        backgroundColor = if (course.enrollmentStatus == "متاح للتسجيل") SuccessGreenContainer else UrgentRedContainer
                    )
                }

                val feeLabel = com.example.ui.util.formatCourseFee(course.fees, course.currency, isEnglish = false)
                Text(
                    text = "${course.hours} ساعة • $feeLabel",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = course.title,
                style = MaterialTheme.typography.titleLarge,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "المدرب: ${course.instructor}",
                style = MaterialTheme.typography.labelMedium,
                color = GoldDark,
                fontWeight = FontWeight.SemiBold
            )

            if (course.certificateType.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "🏆 ${course.certificateType}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = course.description,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                lineHeight = 20.sp
            )

            if (expanded) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "محاور البرنامج المعتمدة:",
                    style = MaterialTheme.typography.labelLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                course.syllabus.forEach { item ->
                    Row(
                        modifier = Modifier.padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(GoldPrimary)
                        )
                        Text(
                            text = item,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = { expanded = !expanded }
                ) {
                    Text(
                        text = if (expanded) "طي المحاور ↑" else "عرض محاور الدورة ↓",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextMuted
                    )
                }

                Button(
                    onClick = onEnrollClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = WhiteSurface
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("btn_enroll_${course.id}")
                ) {
                    Icon(imageVector = Icons.Default.School, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("طلب الالتحاق بالدورة", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun CourseEnrollmentDialog(
    course: CourseItem,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String, String, String) -> Unit
) {
    var traineeName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var qualification by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Column {
                Text(
                    text = "طلب الالتحاق بالدورة التدريبية",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldDark,
                    fontWeight = FontWeight.Medium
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
                OutlinedTextField(
                    value = traineeName,
                    onValueChange = { traineeName = it },
                    label = { Text("اسم المتدرب الرباعي *") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("input_trainee_name"),
                    singleLine = true,
                    enabled = !isSubmitting
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف المحمول للتواصل *") },
                    placeholder = { Text("01xxxxxxxxx") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("input_trainee_phone"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    enabled = !isSubmitting
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني (اختياري)") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("input_trainee_email"),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    enabled = !isSubmitting
                )
                OutlinedTextField(
                    value = qualification,
                    onValueChange = { qualification = it },
                    label = { Text("المؤهل العلمي / جهة العمل (اختياري)") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !isSubmitting
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات أو مواعيد مفضلة (اختياري)") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 3,
                    enabled = !isSubmitting
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(traineeName, phone, email, qualification, notes) },
                enabled = !isSubmitting && traineeName.isNotBlank() && phone.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("btn_confirm_course_enrollment")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = GoldPrimary, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("جاري الحفظ...")
                } else {
                    Text("تأكيد التسجيل السحابي", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isSubmitting
            ) {
                Text("إلغاء", color = TextMuted)
            }
        }
    )
}

// 5. Citizen Complaints and Assistance Requests Form (Up to 3 Validated Attachments + Firebase Storage Upload)
@Composable
fun CitizenComplaintForm(uiState: UiState, viewModel: MainViewModel) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var governorate by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var isUrgent by remember { mutableStateOf(false) }
    var selectedAttachments by remember { mutableStateOf<List<SelectedLocalAttachment>>(emptyList()) }
    var replaceIndex by remember { mutableStateOf<Int?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current

    fun handlePickedUri(uri: Uri?, imagesOnly: Boolean) {
        val targetReplaceIndex = replaceIndex
        replaceIndex = null
        if (uri == null) return

        if (targetReplaceIndex == null && selectedAttachments.size >= StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS) {
            errorMessage = "الحد الأقصى للمرفقات هو ${StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS} ملفات أو صور فقط."
            return
        }

        when (val result = StorageUploadManager.inspectAndValidateUri(context, uri, imagesOnly = imagesOnly)) {
            is AttachmentValidationResult.Valid -> {
                errorMessage = null
                selectedAttachments = if (targetReplaceIndex != null && targetReplaceIndex in selectedAttachments.indices) {
                    selectedAttachments.toMutableList().apply { set(targetReplaceIndex, result.attachment) }
                } else {
                    selectedAttachments + result.attachment
                }
            }
            is AttachmentValidationResult.Invalid -> {
                errorMessage = result.errorMessageArabic
            }
        }
    }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        handlePickedUri(uri, imagesOnly = true)
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        handlePickedUri(uri, imagesOnly = false)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.7f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "بوابة شكاوى وطلبات المواطنين الرسمية",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = NavyDark,
                    modifier = Modifier.wrapContentWidth()
                ) {
                    Text(
                        text = "خدمة رسمية موثقة",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            Surface(
                color = NavyDark.copy(alpha = 0.05f),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = GoldDark,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        text = "يتم توثيق الشكاوى والاستغاثات في المنظومة الرسمية وإصدار رقم قيد مرجعي فوري لمتابعة الإجراءات الإدارية، وسرية البيانات مكفولة بالكامل.",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyDeep,
                        lineHeight = 20.sp
                    )
                }
            }

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("الاسم الكامل للمواطن *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_complaint_name"),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف للتواصل *") },
                    colors = officialLightTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_complaint_phone"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = governorate,
                    onValueChange = { governorate = it },
                    label = { Text("المحافظة / المدينة *") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_complaint_governorate"),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = subject,
                onValueChange = { subject = it },
                label = { Text("موضوع الشكوى أو الالتماس باختصار *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_complaint_subject"),
                singleLine = true
            )

            OutlinedTextField(
                value = details,
                onValueChange = { details = it },
                label = { Text("تفاصيل الشكوى والوقائع والجهات المعنية *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .testTag("input_complaint_details"),
                maxLines = 6
            )

            // Complaint Attachments Section (Up to 3 Images / PDF / DOC files)
            Surface(
                color = WhiteSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("complaint_attachments_section")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مرفقات ومستندات الشكوى (اختياري)",
                                style = MaterialTheme.typography.labelLarge,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "يمكنك إرفاق حتى ${StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS} ملفات أو صور (JPG/PNG/WEBP/PDF/DOC — حتى 8 م.ب للملف)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (selectedAttachments.size >= StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS) NavyDeep else GoldContainer
                        ) {
                            Text(
                                text = "${selectedAttachments.size} / ${StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selectedAttachments.size >= StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS) GoldLight else OnGoldContainer,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                                    .testTag("complaint_attachments_counter")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val canAddMore = selectedAttachments.size < StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS && !uiState.isSubmittingService
                        OutlinedButton(
                            onClick = {
                                replaceIndex = null
                                imagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = canAddMore,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_complaint_pick_image")
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرفاق صورة", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = {
                                replaceIndex = null
                                documentPickerLauncher.launch(
                                    arrayOf(
                                        "application/pdf",
                                        "application/msword",
                                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                        "image/*"
                                    )
                                )
                            },
                            enabled = canAddMore,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("btn_complaint_pick_file")
                        ) {
                            Icon(imageVector = Icons.Default.AttachFile, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("إرفاق ملف", style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }

                    if (selectedAttachments.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            selectedAttachments.forEachIndexed { index, attachment ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = WhiteSurface,
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("complaint_attachment_item_$index")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        if (attachment.isImage) {
                                            AsyncImage(
                                                model = attachment.uri,
                                                contentDescription = "معاينة مرفق الشكوى",
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(8.dp)),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .size(48.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(NavyDeep.copy(alpha = 0.08f)),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Default.Description,
                                                    contentDescription = "مستند مرفق",
                                                    tint = NavyDeep,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }

                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = attachment.fileName,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = NavyDeep,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${attachment.formattedSize} • جاهز للرفع السحابي",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SuccessGreenText
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                replaceIndex = index
                                                if (attachment.isImage) {
                                                    imagePickerLauncher.launch(
                                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                                    )
                                                } else {
                                                    documentPickerLauncher.launch(
                                                        arrayOf(
                                                            "application/pdf",
                                                            "application/msword",
                                                            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                                                            "image/*"
                                                        )
                                                    )
                                                }
                                            },
                                            enabled = !uiState.isSubmittingService,
                                            modifier = Modifier.testTag("btn_complaint_replace_attachment_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.SwapHoriz,
                                                contentDescription = "استبدال المرفق",
                                                tint = NavyDeep
                                            )
                                        }

                                        IconButton(
                                            onClick = {
                                                selectedAttachments = selectedAttachments.filterIndexed { i, _ -> i != index }
                                            },
                                            enabled = !uiState.isSubmittingService,
                                            modifier = Modifier.testTag("btn_complaint_remove_attachment_$index")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Delete,
                                                contentDescription = "حذف المرفق",
                                                tint = UrgentRedText
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Upload Progress Bar
                    if (uiState.attachmentUploadProgress != null) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complaint_upload_progress")
                        ) {
                            Text(
                                text = uiState.attachmentUploadStatusText.orEmpty().ifBlank { "جاري رفع المرفقات إلى السحابة..." },
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { uiState.attachmentUploadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = GoldPrimary,
                                trackColor = CardBorder
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { isUrgent = !isUrgent }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = isUrgent,
                    onCheckedChange = { isUrgent = it },
                    colors = CheckboxDefaults.colors(checkedColor = UrgentRed)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "تصنيف الحالة كحالة إنسانية عاجلة تستوجب النظر الفوري",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isUrgent) UrgentRedText else TextPrimary,
                    fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Normal
                )
            }

            val displayError = errorMessage ?: uiState.serviceSubmissionError
            if (displayError != null) {
                Text(
                    text = displayError,
                    color = UrgentRedText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (name.isBlank() || phone.isBlank() || subject.isBlank() || details.isBlank()) {
                        errorMessage = "يرجى استكمال جميع بيانات الشكوى الإلزامية (*)"
                    } else if (!isValidPhone(phone)) {
                        errorMessage = "يرجى إدخال رقم هاتف صحيح (أرقام فقط بحد أدنى 8 أرقام)"
                    } else {
                        errorMessage = null
                        viewModel.submitComplaint(
                            name = name.trim(),
                            phone = phone.trim(),
                            governorate = governorate.ifBlank { "القاهرة / المركز" }.trim(),
                            subject = subject.trim(),
                            details = details.trim(),
                            isUrgent = isUrgent,
                            selectedAttachments = selectedAttachments,
                            onSuccess = {
                                name = ""
                                phone = ""
                                governorate = ""
                                subject = ""
                                details = ""
                                isUrgent = false
                                selectedAttachments = emptyList()
                            }
                        )
                    }
                },
                enabled = !uiState.isSubmittingService,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = WhiteSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_complaint"),
                shape = RoundedCornerShape(12.dp)
            ) {
                if (uiState.isSubmittingService) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = GoldPrimary,
                        strokeWidth = 2.dp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.attachmentUploadStatusText.orEmpty().ifBlank { "جاري الإرسال والتوثيق السحابي..." },
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(imageVector = Icons.Default.Send, contentDescription = null, tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("تسجيل الشكوى وإصدار رقم قيد مرجعي", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ServicesHubHeader(
    modifier: Modifier = Modifier,
    isEnglish: Boolean = false
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PetroleumDeep,
        border = BorderStroke(1.5.dp, RoyalGold),
        shadowElevation = 5.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AccountBalance,
                        contentDescription = null,
                        tint = PetroleumDeep,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Text(
                    text = tr(isEnglish, "بوابة الخدمات والاستشارات", "Services & Consultations Portal"),
                    style = MaterialTheme.typography.titleLarge,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    softWrap = true
                )
                Surface(
                    color = RoyalGold,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = tr(isEnglish, "مباشر", "Direct"),
                        style = MaterialTheme.typography.labelSmall,
                        color = PetroleumDeep,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                    )
                }
            }
            Text(
                text = tr(
                    isEnglish,
                    "اختر المسار أو الخدمة المطلوبة للبدء في تعبئة النموذج واستلام كود المتابعة الرسمي المعتمد.",
                    "Select a service track below to complete the official form and receive your verified tracking reference code."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText
            )
        }
    }
}

@Composable
fun ServicesHubCard(
    title: String,
    badge: String,
    subtitle: String,
    description: String,
    points: List<String>,
    icon: ImageVector,
    buttonText: String,
    buttonTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = PetroleumSurface,
        border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.55f)),
        shadowElevation = 4.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusTag(text = badge, isPositive = true)
                Surface(
                    color = PetroleumDeep,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RoyalGold)
                ) {
                    Text(
                        text = "خدمة معتمدة",
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = PetroleumDeep,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.Bold,
                        softWrap = true,
                        maxLines = 2,
                        lineHeight = 24.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.SemiBold,
                        softWrap = true,
                        maxLines = 2
                    )
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText,
                lineHeight = 22.sp
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PetroleumDeep, RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                points.forEach { pt ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(RoyalGold)
                        )
                        Text(
                            text = pt,
                            style = MaterialTheme.typography.labelSmall,
                            color = PureWhite,
                            maxLines = 2,
                            softWrap = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoyalGold,
                    contentColor = PetroleumDeep
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag(buttonTag)
            ) {
                Text(
                    text = buttonText,
                    fontWeight = FontWeight.ExtraBold,
                    color = PetroleumDeep,
                    style = MaterialTheme.typography.labelLarge
                )
                Spacer(modifier = Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(PetroleumDeep),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun NewsPublishingForm(uiState: UiState, viewModel: MainViewModel) {
    var submitterName by remember { mutableStateOf("") }
    var entityName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var articleTitle by remember { mutableStateOf("") }
    var articleContent by remember { mutableStateOf("") }
    var sourceOrReference by remember { mutableStateOf("") }
    var selectedFeaturedImage by remember { mutableStateOf<SelectedLocalAttachment?>(null) }
    var agreedToPolicy by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val featuredImagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            when (val res = StorageUploadManager.inspectAndValidateUri(context, uri, imagesOnly = true)) {
                is AttachmentValidationResult.Valid -> {
                    selectedFeaturedImage = res.attachment
                    errorMessage = null
                }
                is AttachmentValidationResult.Invalid -> {
                    errorMessage = res.errorMessageArabic
                }
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "طلب نشر خبر على شبكة أخبار مصر الآن ENN",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                PrototypeBadge(text = "مراجعة تحريرية")
            }

            Text(
                text = "قناة رسمية مخصصة لاستقبال طلبات نشر الأخبار والبيانات الصحفية وتغطية الفعاليات. تخضع كافة المواد للتدقيق التحريري والتحقق المهني قبل الاعتماد والنشر.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            OutlinedTextField(
                value = submitterName,
                onValueChange = { submitterName = it },
                label = { Text("اسم صاحب الطلب / المسؤول الإعلامي *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_news_submitter_name"),
                singleLine = true
            )

            OutlinedTextField(
                value = entityName,
                onValueChange = { entityName = it },
                label = { Text("الجهة أو المؤسسة المصدرة للخبر") },
                placeholder = { Text("مثال: جمعية / نقابة / مؤسسة...") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_news_entity_name"),
                singleLine = true
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("رقم الهاتف *") },
                    colors = officialLightTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_news_phone"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("البريد الإلكتروني") },
                    colors = officialLightTextFieldColors(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("input_news_email"),
                    singleLine = true
                )
            }

            OutlinedTextField(
                value = articleTitle,
                onValueChange = { articleTitle = it },
                label = { Text("عنوان الخبر الصحفي المقترح *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_news_title"),
                singleLine = false,
                maxLines = 3
            )

            OutlinedTextField(
                value = sourceOrReference,
                onValueChange = { sourceOrReference = it },
                label = { Text("مصدر الخبر أو الرابط المرجعي") },
                placeholder = { Text("https://...") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_news_source"),
                singleLine = true
            )

            // Featured Image Upload Section (Replaces manual URL text input)
            Surface(
                color = WhiteSurfaceVariant,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("news_featured_image_section")
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "الصورة البارزة للخبر (اختياري — من معرض الصور حتى 5 م.ب)",
                        style = MaterialTheme.typography.labelLarge,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )

                    val chosenImage = selectedFeaturedImage
                    if (chosenImage != null) {
                        AsyncImage(
                            model = chosenImage.uri,
                            contentDescription = "معاينة الصورة البارزة للخبر",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(168.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .border(1.dp, GoldPrimary.copy(alpha = 0.7f), RoundedCornerShape(10.dp)),
                            contentScale = ContentScale.Crop
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = chosenImage.fileName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${chosenImage.formattedSize} • سيتم رفعها تلقائياً مع الطلب",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreenText
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        featuredImagePickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    enabled = !uiState.isSubmittingService,
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.testTag("btn_replace_news_featured_image")
                                ) {
                                    Text("تغيير", style = MaterialTheme.typography.labelSmall)
                                }
                                IconButton(
                                    onClick = { selectedFeaturedImage = null },
                                    enabled = !uiState.isSubmittingService,
                                    modifier = Modifier.testTag("btn_remove_news_featured_image")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Delete,
                                        contentDescription = "حذف الصورة البارزة",
                                        tint = UrgentRedText
                                    )
                                }
                            }
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                featuredImagePickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !uiState.isSubmittingService,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("btn_pick_news_featured_image")
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null, tint = GoldDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختيار الصورة البارزة من المعرض", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    if (uiState.attachmentUploadProgress != null) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = uiState.attachmentUploadStatusText.orEmpty().ifBlank { "جاري رفع الصورة البارزة..." },
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            LinearProgressIndicator(
                                progress = { uiState.attachmentUploadProgress.coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = GoldPrimary,
                                trackColor = CardBorder
                            )
                        }
                    }
                }
            }

            OutlinedTextField(
                value = articleContent,
                onValueChange = { articleContent = it },
                label = { Text("نص وتفاصيل الخبر الصحفي الكاملة *") },
                colors = officialLightTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_news_content"),
                minLines = 6,
                maxLines = 14
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = agreedToPolicy,
                    onCheckedChange = { agreedToPolicy = it },
                    modifier = Modifier.testTag("check_news_policy")
                )
                Text(
                    text = "أتعهد بصحة البيانات والمعلومات الواردة بالخبر وأوافق على خضوعها لمراجعة هيئة التحرير.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }

            val displayError = errorMessage ?: uiState.serviceSubmissionError
            if (displayError != null) {
                Text(
                    text = displayError,
                    color = UrgentRedText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold
                )
            }

            Button(
                onClick = {
                    if (!isValidPhone(phone)) {
                        errorMessage = "يرجى إدخال رقم هاتف صحيح (أرقام فقط بحد أدنى 8 أرقام)"
                    } else {
                        errorMessage = null
                        viewModel.submitNewsPublishing(
                            submitterName = submitterName.trim(),
                            entityName = entityName.trim(),
                            phone = phone.trim(),
                            email = email.trim(),
                            articleTitle = articleTitle.trim(),
                            articleContent = articleContent.trim(),
                            sourceOrReference = sourceOrReference.trim(),
                            attachmentUrl = "",
                            selectedFeaturedImage = selectedFeaturedImage,
                            onSuccess = {
                                submitterName = ""
                                entityName = ""
                                phone = ""
                                email = ""
                                articleTitle = ""
                                articleContent = ""
                                sourceOrReference = ""
                                selectedFeaturedImage = null
                                agreedToPolicy = false
                            }
                        )
                    }
                },
                enabled = !uiState.isSubmittingService && agreedToPolicy && submitterName.isNotBlank() && phone.isNotBlank() && articleTitle.isNotBlank() && articleContent.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDark,
                    contentColor = WhiteSurface,
                    disabledContainerColor = NavyMedium.copy(alpha = 0.45f),
                    disabledContentColor = WhiteSurface.copy(alpha = 0.8f)
                ),
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("btn_submit_news_publishing")
            ) {
                if (uiState.isSubmittingService) {
                    CircularProgressIndicator(color = GoldPrimary, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = uiState.attachmentUploadStatusText.orEmpty().ifBlank { "جاري الإرسال والرفع السحابي..." },
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("إرسال طلب النشر للتدقيق التحريري", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun NewsPublishingAdminCard(
    request: NewsPublishingRequest,
    canUpdate: Boolean,
    onOpenTriage: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(
                        color = GoldPrimary.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = request.referenceCode,
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        text = request.dateSubmitted,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
                StatusTag(
                    text = request.status,
                    isPositive = request.status == "معتمد للنشر" || request.status == "منشور"
                )
            }

            if (request.effectiveFeaturedImageUrl.isNotBlank()) {
                AsyncImage(
                    model = request.effectiveFeaturedImageUrl,
                    contentDescription = "الصورة البارزة للخبر المقترح",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .clip(RoundedCornerShape(10.dp)),
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = request.articleTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NavyDeep
            )

            Text(
                text = "مقدم الطلب: ${request.submitterName} ${if (request.entityName.isNotBlank()) "(${request.entityName})" else ""} • هاتف: ${request.phone}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (request.reviewerNotes.isNotBlank()) {
                Surface(
                    color = WhiteSurfaceVariant,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "ملاحظات التحرير: ${request.reviewerNotes}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyDeep,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الطلب", tint = UrgentRedText)
                }
                Spacer(modifier = Modifier.width(6.dp))
                Button(
                    onClick = onOpenTriage,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp), tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("فرز واعتماد", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                }
            }
        }
    }
}

@Composable
fun TriageNewsPublishingDialog(
    request: NewsPublishingRequest,
    staffRoles: List<StaffRole>,
    onDismiss: () -> Unit,
    onSave: (status: String, notes: String, editor: String) -> Unit,
    onDelete: () -> Unit
) {
    var status by remember { mutableStateOf(request.status) }
    var notes by remember { mutableStateOf(request.reviewerNotes) }
    var assignedEditor by remember { mutableStateOf(request.assignedEditor) }
    val context = LocalContext.current

    val statusOptions = listOf("قيد المراجعة التحريرية", "معتمد للنشر", "منشور", "مرفوض")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "فرز وتحكيم طلب نشر الخبر (${request.referenceCode})",
                fontWeight = FontWeight.Bold,
                color = NavyDeep
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (request.effectiveFeaturedImageUrl.isNotBlank()) {
                    AsyncImage(
                        model = request.effectiveFeaturedImageUrl,
                        contentDescription = "الصورة البارزة المرفوعة",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(request.effectiveFeaturedImageUrl)))
                                }
                            },
                        contentScale = ContentScale.Crop
                    )
                }
                Text(
                    text = "العنوان: ${request.articleTitle}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep
                )
                Text(
                    text = "مقدم الخبر: ${request.submitterName} • الجهة: ${request.entityName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Surface(
                    color = WhiteSurfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = request.articleContent,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        modifier = Modifier.padding(10.dp),
                        maxLines = 6
                    )
                }

                Text(
                    text = "تغيير حالة الطلب:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(statusOptions) { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات هيئة التحرير / توجيهات المراجعة") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(status, notes, assignedEditor) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
            ) {
                Text("حفظ القرار التحريري", color = GoldPrimary, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

