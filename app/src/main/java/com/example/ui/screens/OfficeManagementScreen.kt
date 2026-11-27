package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.MainViewModel
import com.example.UiState
import com.example.model.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

@Composable
fun OfficeManagementScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedTab by remember(uiState.officeManagementSelectedTab) { mutableStateOf(uiState.officeManagementSelectedTab) }
    var showCreateDecisionDialog by remember { mutableStateOf(false) }
    var showCreateTaskDialog by remember { mutableStateOf(false) }
    var showAddAppointmentDialog by remember { mutableStateOf(false) }
    var showAddCourseDialog by remember { mutableStateOf(false) }
    var courseToEdit by remember { mutableStateOf<CourseItem?>(null) }
    var showEditBioDialog by remember { mutableStateOf(false) }
    var showEditWelcomeDialog by remember { mutableStateOf(false) }
    var departmentToEdit by remember { mutableStateOf<DepartmentProfile?>(null) }
    var showAddStaffDialog by remember { mutableStateOf(false) }
    var showAddBanDialog by remember { mutableStateOf(false) }
    var staffToRemove by remember { mutableStateOf<Pair<String, String>?>(null) }
    var userToUnbanId by remember { mutableStateOf<String?>(null) }
    var showAddPaymentDialog by remember { mutableStateOf(false) }
    var projectToUpdate by remember { mutableStateOf<ProjectItem?>(null) }

    // Admin Triage & Certificate Dialog States
    var selectedConsultationForTriage by remember { mutableStateOf<ConsultationRequest?>(null) }
    var selectedAdvertisingForTriage by remember { mutableStateOf<AdvertisingRequest?>(null) }
    var selectedArticleForTriage by remember { mutableStateOf<ArticleSubmission?>(null) }
    var selectedEnrollmentForTriage by remember { mutableStateOf<CourseEnrollment?>(null) }
    var selectedEnrollmentForCertificate by remember { mutableStateOf<CourseEnrollment?>(null) }
    var itemToDeleteConfirmation by remember { mutableStateOf<Triple<String, String, () -> Unit>?>(null) }

    val currentRole = uiState.currentStaffRole
    val isOwner = currentRole?.isOwner == true
    val isSecretary = currentRole?.isSecretary == true
    val isEditorialManager = currentRole?.isEditorialManager == true

    val tabs = remember(isOwner, isSecretary) {
        buildList {
            add("المهام والتكليفات")
            add("القرارات الإدارية")
            add("إدارة الدورات والمشتركين")
            add("السيرة ومحتوى الأقسام")
            add("المشروعات والمبادرات")
            add("السجل المالي والمتحصلات")
            add("طلبات الاستشارة والإعلان")
            add("المقالات والشكاوى والرسائل")
            add("سجلات المتعاملين")
            add("المواعيد الرسمية")
            if (isOwner) {
                add("إدارة المستخدمين والحظر")
            }
            if (isSecretary || isOwner) {
                add("سجل التدقيق الإداري")
            }
        }
    }
    val activeTabIndex = selectedTab.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Operational Status Banner
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.6f)),
                shadowElevation = 2.dp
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
                        Icon(imageVector = Icons.Default.Workspaces, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(28.dp))
                        Column {
                            Text(
                                text = "منظومة القيادة وإدارة العمليات التنفيذية",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            val statusSubtitle = if (uiState.currentFirebaseUser != null) {
                                "متصل بالسحابة • الصلاحية: ${currentRole?.displayRoleArabic ?: "طاقم العمل"}"
                            } else {
                                "بوابة الإدارة التنفيذية الرسمية"
                            }
                            Text(
                                text = statusSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (uiState.currentFirebaseUser != null) SuccessGreenText else TextMuted
                            )
                        }
                    }
                }
            }
        }

        // Sub-tabs navigation bar
        item {
            ScrollableTabRow(
                selectedTabIndex = activeTabIndex,
                containerColor = WhiteSurfaceVariant,
                contentColor = NavyDeep,
                edgePadding = 0.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = activeTabIndex == index,
                        onClick = {
                            selectedTab = index
                            viewModel.setOfficeManagementTab(index)
                        },
                        text = {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (activeTabIndex == index) FontWeight.Bold else FontWeight.Normal,
                                color = if (activeTabIndex == index) NavyDeep else TextMuted,
                                maxLines = 1,
                                softWrap = false
                            )
                        },
                        modifier = Modifier.testTag("tab_office_$index")
                    )
                }
            }
        }

        when (tabs.getOrNull(activeTabIndex)) {
            // TAB: Office Tasks
            "المهام والتكليفات" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionHeader(
                                title = "المهام التنفيذية والتكليفات",
                                subtitle = "متابعة إنجاز الفريق الفني والإعلامي (${uiState.tasksList.size} مهمة)"
                            )
                        }
                        Button(
                            onClick = { showCreateTaskDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.wrapContentWidth().testTag("btn_add_office_task")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("مهمة جديدة", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }
                }

                if (uiState.tasksList.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد مهام مسجلة حاليًا، يمكنك إضافة مهمة جديدة للبدء.")
                    }
                } else {
                    items(uiState.tasksList) { task ->
                        TaskItemCard(
                            task = task,
                            onToggle = { viewModel.toggleTaskCompletion(task.id) },
                            onDelete = { viewModel.deleteOfficeTask(task.id) }
                        )
                    }
                }
            }

            // TAB: Executive Decisions
            "القرارات الإدارية" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionHeader(
                                title = "سجل القرارات والتوجيهات الإدارية",
                                subtitle = "القرارات المعتمدة رسمياً (${uiState.decisionsList.size} قرار)"
                            )
                        }
                        if (isOwner) {
                            Button(
                                onClick = { showCreateDecisionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.wrapContentWidth().testTag("btn_add_executive_decision")
                            ) {
                                Icon(imageVector = Icons.Default.Gavel, contentDescription = null, tint = WhiteSurface, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إصدار قرار", style = MaterialTheme.typography.labelSmall, color = WhiteSurface, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                if (!isOwner && uiState.currentFirebaseUser != null) {
                    item {
                        Surface(
                            color = AmberPendingContainer.copy(alpha = 0.5f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ملاحظة أمنية: الاطلاع على القرارات متاح لجميع الأطراف، بينما يقتصر إصدار القرارات الرسمية وتعديلها حصرًا على حساب المالك المعتمد (المستشار د. محمد صالح حنفي).",
                                style = MaterialTheme.typography.bodySmall,
                                color = AmberPendingText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                if (uiState.decisionsList.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد قرارات إدارية منشورة حالياً.")
                    }
                } else {
                    items(uiState.decisionsList) { decision ->
                        DecisionItemCard(
                            decision = decision,
                            onExport = { viewModel.exportExecutiveDecisionDocument(context, decision) },
                            onDelete = if (isOwner) { { viewModel.deleteExecutiveDecision(decision.id) } } else null
                        )
                    }
                }
            }

            // TAB: Courses & Enrolled Trainees CRUD
            "إدارة الدورات والمشتركين" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionHeader(
                                title = "إدارة الدورات التدريبية المعتمدة",
                                subtitle = "إدارة وتوثيق البرامج والرسوم وتأكيد قيد المشتركين (${uiState.coursesList.size} دورة)"
                            )
                        }
                        if (isOwner || isEditorialManager) {
                            Button(
                                onClick = {
                                    courseToEdit = null
                                    showAddCourseDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.wrapContentWidth().testTag("btn_add_course")
                            ) {
                                Icon(imageVector = Icons.Default.School, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("إضافة دورة", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                if (uiState.coursesList.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد دورات تدريبية مسجلة حالياً.")
                    }
                } else {
                    items(uiState.coursesList) { course ->
                        AdminCourseItemCard(
                            course = course,
                            canManage = isOwner || isEditorialManager,
                            onEdit = {
                                courseToEdit = course
                                showAddCourseDialog = true
                            },
                            onToggleRegistration = { viewModel.toggleCourseRegistration(course.id, !course.isRegistrationOpen) },
                            onToggleArchive = { viewModel.archiveCourse(course.id, !course.isArchived) },
                            onDelete = {
                                itemToDeleteConfirmation = Triple("دورة تدريبية", course.title) {
                                    viewModel.deleteCourse(course.id)
                                }
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "طلبات التسجيل وحجوزات المشتركين",
                        subtitle = "مراجعة وتأكيد قيود المتدربين المسجلين عبر التطبيق (${uiState.submittedCourseEnrollments.size} متدرب)"
                    )
                }

                if (uiState.submittedCourseEnrollments.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد طلبات تسجيل متدربين جديدة.")
                    }
                } else {
                    items(uiState.submittedCourseEnrollments) { enrollment ->
                        CourseEnrollmentAdminCard(
                            enrollment = enrollment,
                            canUpdate = isOwner || isSecretary || isEditorialManager,
                            onOpenTriage = { selectedEnrollmentForTriage = enrollment },
                            onOpenCertificate = { selectedEnrollmentForCertificate = enrollment },
                            onDelete = {
                                itemToDeleteConfirmation = Triple("قيد متدرب", "${enrollment.traineeName} - ${enrollment.courseTitle}") {
                                    viewModel.deleteCourseEnrollment(enrollment.id)
                                }
                            }
                        )
                    }
                }
            }

            // TAB: Official Biography & 6 Departments Content
            "السيرة ومحتوى الأقسام" -> {
                item {
                    SectionHeader(
                        title = "رسالة الترحيب والنهج المؤسسي المعتمد",
                        subtitle = "إدارة النص الترحيبي والركائز المؤسسية والصورة المرفقة في Firestore"
                    )
                }

                item {
                    com.example.ui.components.WelcomeMessageAdminCard(
                        welcomeMessage = uiState.welcomeMessage,
                        canEdit = isOwner,
                        onEdit = { showEditWelcomeDialog = true }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader(
                        title = "السيرة الرسمية للمستشار ومحتوى الأقسام",
                        subtitle = "إدارة وتوثيق السيرة الذاتية والأقسام الستة الرسمية في Firestore"
                    )
                }

                item {
                    OfficialBiographyAdminCard(
                        biography = uiState.officialBiography,
                        canEdit = isOwner,
                        onEdit = { showEditBioDialog = true }
                    )
                }

                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    SectionHeader(
                        title = "الأقسام والإدارات المعتمدة للمركز (6 أقسام)",
                        subtitle = "تعديل الوصف والمسؤولين والخدمات المقدمة لكل قسم"
                    )
                }

                items(uiState.departmentProfiles) { dept ->
                    DepartmentProfileAdminCard(
                        department = dept,
                        canEdit = isOwner,
                        onEdit = { departmentToEdit = dept }
                    )
                }
            }

            // TAB: Projects & National Initiatives
            "المشروعات والمبادرات" -> {
                item {
                    SectionHeader(
                        title = "المشروعات التنفيذية ومؤشرات الإنجاز",
                        subtitle = "متابعة نسب إنجاز المشروعات الجارية والمتأخرة (${uiState.projectsList.size})"
                    )
                }

                items(uiState.projectsList) { proj ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.2.dp, CardBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth().testTag("proj_card_${proj.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = proj.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusTag(
                                    text = proj.status,
                                    color = if (proj.status == "مكتملة") SuccessGreenText else if (proj.status == "متأخرة") UrgentRedText else AmberPendingText,
                                    backgroundColor = if (proj.status == "مكتملة") SuccessGreenContainer else if (proj.status == "متأخرة") UrgentRedContainer else AmberPendingContainer
                                )
                            }

                            Text(
                                text = proj.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )

                            // Progress
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "نسبة الإنجاز المحققة: ${proj.completionPercentage}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (proj.completionPercentage >= 80) SuccessGreenText else NavyDeep
                                    )
                                    Text(
                                        text = "المهام الفرعية: ${proj.completedSubtasksCount} من ${proj.subtasksCount}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { proj.completionPercentage / 100f },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = if (proj.status == "متأخرة") UrgentRed else GoldPrimary,
                                    trackColor = WhiteSurfaceVariant
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "المشرف: ${proj.manager}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "الموعد المستهدف: ${proj.deadline}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (proj.status == "متأخرة") UrgentRedText else TextMuted,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (proj.notes.isNotBlank()) {
                                Surface(
                                    color = WhiteSurfaceVariant,
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "ملاحظات المتابعة: ${proj.notes}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }

                            if (isSecretary || isOwner) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            val nextPerc = (proj.completionPercentage + 15).coerceAtMost(100)
                                            val newStatus = if (nextPerc >= 100) "مكتملة" else "قيد التنفيذ"
                                            viewModel.updateProjectProgress(proj.id, newStatus, nextPerc)
                                        },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("btn_advance_proj_${proj.id}")
                                    ) {
                                        Text("+15% تقدم", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "المبادرات التنموية والمجتمعية السبع",
                        subtitle = "البرامج الوطنية التي يرعاها ويقودها المستشار د. محمد صالح حنفي"
                    )
                }

                items(uiState.initiativesList) { initItem ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.5f)),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth().testTag("init_card_${initItem.id}")
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.MilitaryTech, contentDescription = null, tint = GoldDark)
                                    Text(
                                        text = "مبادرة «${initItem.name}»",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                }
                                Surface(
                                    color = SuccessGreenContainer,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = initItem.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreenText,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Text(
                                text = initItem.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )

                            Text(
                                text = "المستهدفات: ${initItem.objectives}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "الأثر المجتمعي: ${initItem.beneficiariesCount}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldDark,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "سجل تسجيلات وطلبات الانضمام للمبادرات الوطنية",
                        subtitle = "الطلبات الواردة من المواطنين والمتطوعين (${uiState.initiativeRegistrations.size})"
                    )
                }

                if (uiState.initiativeRegistrations.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                        ) {
                            Box(modifier = Modifier.padding(20.dp), contentAlignment = Alignment.Center) {
                                Text("لا توجد طلبات انضمام للمبادرات مسجلة حتى الآن.", color = TextMuted)
                            }
                        }
                    }
                } else {
                    items(uiState.initiativeRegistrations) { reg ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.2.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = reg.applicantName,
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyDeep
                                        )
                                        Text(
                                            text = "المبادرة: ${reg.initiativeName} • الكود: ${reg.referenceCode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = GoldDark
                                        )
                                    }
                                    StatusTag(
                                        text = reg.status,
                                        color = if (reg.status.contains("مقبول") || reg.status.contains("معتمد")) SuccessGreenText else AmberPendingText,
                                        backgroundColor = if (reg.status.contains("مقبول") || reg.status.contains("معتمد")) SuccessGreenContainer else AmberPendingContainer
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "الهاتف: ${reg.phone} • المحافظة: ${reg.nationalIdOrCity}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = reg.submittedAt,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }

                                Text(
                                    text = "نوع المشاركة: ${reg.contributionType}",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextPrimary
                                )

                                if (reg.notes.isNotBlank()) {
                                    Text(
                                        text = "ملاحظات المشارك: ${reg.notes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // TAB: Financial Records & Manual Receipts
            "السجل المالي والمتحصلات" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionHeader(
                                title = "السجل المالي والمتحصلات اليدوية",
                                subtitle = "توثيق عمليات السداد المباشر (إنستاباي / المحافظ الإلكترونية) (${uiState.paymentsList.size})"
                            )
                        }
                        if (isSecretary || isOwner) {
                            Button(
                                onClick = { showAddPaymentDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.wrapContentWidth().testTag("btn_add_payment_record")
                            ) {
                                Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تسجيل إيصال", style = MaterialTheme.typography.labelSmall, color = WhiteSurface, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                if (uiState.paymentsList.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد معاملات مالية مسجلة حالياً.")
                    }
                } else {
                    items(uiState.paymentsList) { pay ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.2.dp, CardBorder),
                            shadowElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth().testTag("payment_card_${pay.id}")
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = pay.serviceType,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    StatusTag(
                                        text = pay.status,
                                        color = if (pay.status == "معتمد") SuccessGreenText else AmberPendingText,
                                        backgroundColor = if (pay.status == "معتمد") SuccessGreenContainer else AmberPendingContainer
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "المبلغ: ${pay.amount} ${pay.currency}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = GoldDark
                                    )
                                    Text(
                                        text = "طريقة السداد: ${pay.paymentMethod}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = NavyMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "رقم المعاملة / المرجع: ${pay.referenceNumber}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextPrimary
                                    )
                                    Text(
                                        text = pay.date,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted
                                    )
                                }

                                if (pay.notes.isNotBlank()) {
                                    Text(
                                        text = "ملاحظات: ${pay.notes}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted
                                    )
                                }

                                if (isSecretary || isOwner) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        if (pay.status != "معتمد") {
                                            Button(
                                                onClick = { viewModel.updatePaymentStatus(pay.id, "معتمد") },
                                                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreenText),
                                                shape = RoundedCornerShape(8.dp),
                                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                                modifier = Modifier.testTag("btn_approve_pay_${pay.id}")
                                            ) {
                                                Text("اعتماد المعاملة", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // TAB: Consultations & Advertising
            "طلبات الاستشارة والإعلان" -> {
                item {
                    SectionHeader(
                        title = "طلبات الاستشارة الإعلامية الواردة",
                        subtitle = "طلبات جلسات إدارة الأزمات والظهور الإعلامي (${uiState.submittedConsultations.size})"
                    )
                }

                if (uiState.submittedConsultations.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد طلبات استشارة إعلامية واردة حالياً.")
                    }
                } else {
                    items(uiState.submittedConsultations) { consultation ->
                        ConsultationAdminCard(
                            consultation = consultation,
                            canUpdate = isSecretary || isOwner,
                            onOpenTriage = { selectedConsultationForTriage = consultation },
                            onDelete = {
                                itemToDeleteConfirmation = Triple("طلب استشارة إعلامية", "${consultation.clientName} - ${consultation.type.titleArabic}") {
                                    viewModel.deleteConsultation(consultation.id)
                                }
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "طلبات الإعلان والرعاية المؤسسية",
                        subtitle = "عروض الرعاية والحملات الترويجية (${uiState.submittedAdvertising.size})"
                    )
                }

                if (uiState.submittedAdvertising.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد طلبات إعلان أو رعاية واردة حالياً.")
                    }
                } else {
                    items(uiState.submittedAdvertising) { ad ->
                        AdvertisingAdminCard(
                            advertising = ad,
                            canUpdate = isSecretary || isOwner,
                            onOpenTriage = { selectedAdvertisingForTriage = ad },
                            onDelete = {
                                itemToDeleteConfirmation = Triple("طلب إعلان ورعاية", "${ad.entityName} - ${ad.campaignTitle}") {
                                    viewModel.deleteAdvertising(ad.id)
                                }
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "طلبات الالتحاق بالدورات التدريبية المعتمدة",
                        subtitle = "تسجيلات المتدربين والتحقق الإداري (${uiState.submittedCourseEnrollments.size})"
                    )
                }

                if (uiState.submittedCourseEnrollments.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد طلبات تسجيل بالدورات واردة حالياً.")
                    }
                } else {
                    items(uiState.submittedCourseEnrollments) { enrollment ->
                        CourseEnrollmentAdminCard(
                            enrollment = enrollment,
                            canUpdate = isSecretary || isOwner,
                            onOpenTriage = { selectedEnrollmentForTriage = enrollment },
                            onOpenCertificate = { selectedEnrollmentForCertificate = enrollment },
                            onDelete = {
                                itemToDeleteConfirmation = Triple("قيد متدرب", "${enrollment.traineeName} - ${enrollment.courseTitle}") {
                                    viewModel.deleteCourseEnrollment(enrollment.id)
                                }
                            }
                        )
                    }
                }
            }

            // TAB: Articles, Complaints & Inquiries
            "المقالات والشكاوى والرسائل" -> {
                item {
                    SectionHeader(
                        title = "مقالات الرأي والتحكيم التحريري",
                        subtitle = "المواد الفكرية المودعة للتدقيق والنشر (${uiState.submittedArticles.size})"
                    )
                }

                if (uiState.submittedArticles.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد مقالات قيد التدقيق التحريري حالياً.")
                    }
                } else {
                    items(uiState.submittedArticles) { article ->
                        ArticleAdminCard(
                            article = article,
                            canUpdate = isEditorialManager || isOwner,
                            onOpenTriage = { selectedArticleForTriage = article },
                            onDelete = {
                                itemToDeleteConfirmation = Triple("مقال تحكيم", "${article.authorName} - ${article.title}") {
                                    viewModel.deleteArticleSubmission(article.id)
                                }
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "شكاوى واستغاثات المواطنين الرسمية",
                        subtitle = "الملفات والطلبات الإنسانية المودعة عبر البوابة (${uiState.submittedComplaints.size})"
                    )
                }

                if (uiState.submittedComplaints.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد شكاوى أو استغاثات مسجلة حالياً.")
                    }
                } else {
                    items(uiState.submittedComplaints) { complaint ->
                        ComplaintAdminCard(
                            complaint = complaint,
                            canViewSensitive = isSecretary || isOwner,
                            onStatusChange = { newStatus ->
                                viewModel.updateComplaintStatus(complaint.id, newStatus)
                            }
                        )
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    SectionHeader(
                        title = "رسائل التواصل والاستفسارات العامة الواردة",
                        subtitle = "المعاملات والاستفسارات الموجهة لإدارة المركز (${uiState.submittedInquiries.size})"
                    )
                }

                if (uiState.submittedInquiries.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد رسائل أو استفسارات عامة واردة حالياً.")
                    }
                } else {
                    items(uiState.submittedInquiries) { inquiry ->
                        InquiryAdminCard(
                            inquiry = inquiry,
                            canUpdate = isSecretary || isOwner,
                            isOwner = isOwner,
                            onStatusChange = { newStatus ->
                                viewModel.updateInquiryStatus(inquiry.id, newStatus)
                            },
                            onArchiveToggle = {
                                viewModel.toggleArchiveRequest(
                                    collectionName = "general_inquiries",
                                    id = inquiry.id,
                                    currentArchived = inquiry.isArchived
                                )
                            },
                            onDeleteRequest = { isSoftDelete ->
                                viewModel.setPendingDelete(
                                    com.example.PendingDeleteData(
                                        collectionName = "general_inquiries",
                                        documentId = inquiry.id,
                                        title = inquiry.subject,
                                        recordCategory = "المراسلات والاستفسارات العامة",
                                        referenceCode = inquiry.referenceCode
                                    )
                                )
                            }
                        )
                    }
                }
            }

            // TAB: Client Records
            "سجلات المتعاملين" -> {
                item {
                    SectionHeader(
                        title = "سجلات المتعاملين وعروض الأسعار والتحصيل",
                        subtitle = "متابعة الطلبات، عروض الأسعار، مراجعة إيصالات الدفع، وحالة التنفيذ"
                    )
                }

                items(uiState.clientRecordsList) { record ->
                    ClientRecordCard(record = record)
                }
            }

            // TAB: Appointments
            "المواعيد الرسمية" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(end = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            SectionHeader(
                                title = "جدول المقابلات والمواعيد الرسمية",
                                subtitle = "المواعيد المعتمدة في مقر المركز والقاعات الافتراضية (${uiState.appointmentsList.size} موعد)"
                            )
                        }
                        Button(
                            onClick = { showAddAppointmentDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.wrapContentWidth().testTag("btn_add_office_appointment")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("إضافة موعد جديد", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }
                }

                if (uiState.appointmentsList.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد مواعيد رسمية مجدولة حالياً، يمكنك النقر على «إضافة موعد جديد» لبدء الجدولة.")
                    }
                } else {
                    items(uiState.appointmentsList) { apt ->
                        AppointmentCard(
                            apt = apt,
                            onDelete = if (isOwner || isSecretary) { { viewModel.deleteOfficialAppointment(apt.id) } } else null
                        )
                    }
                }
            }

            // TAB: User & Ban Management (Owner Only)
            "إدارة المستخدمين والحظر" -> {
                userManagementSection(
                    uiState = uiState,
                    viewModel = viewModel,
                    onOpenAddStaff = { showAddStaffDialog = true },
                    onOpenAddBan = { showAddBanDialog = true },
                    onOpenRemoveStaff = { staffToRemove = it },
                    onOpenUnban = { userToUnbanId = it }
                )
            }

            // TAB: Administrative Audit Trail
            "سجل التدقيق الإداري" -> {
                auditLogsSection(uiState = uiState)
            }

            else -> {
                item {
                    EmptyStateCard(message = "القسم المطلوب غير متاح حالياً.")
                }
            }
        }
    }

    // Dialog for creating new Executive Decision (Owner Only)
    if (showCreateDecisionDialog) {
        CreateDecisionDialog(
            isCreating = uiState.isCreatingDecision,
            errorMessage = uiState.decisionCreationError,
            onDismiss = { showCreateDecisionDialog = false },
            onSubmit = { number, title, category, summary ->
                viewModel.createExecutiveDecision(
                    decisionNumber = number,
                    title = title,
                    category = category,
                    summary = summary,
                    onSuccess = { showCreateDecisionDialog = false }
                )
            }
        )
    }

    // Dialog for creating new Office Task
    if (showCreateTaskDialog) {
        CreateTaskDialog(
            onDismiss = { showCreateTaskDialog = false },
            onSubmit = { title, assignee, deadline, priority, department ->
                viewModel.createOfficeTask(
                    title = title,
                    assignee = assignee,
                    deadline = deadline,
                    priority = priority,
                    department = department,
                    onSuccess = { showCreateTaskDialog = false }
                )
            }
        )
    }

    // Dialog for creating new Appointment
    if (showAddAppointmentDialog) {
        CreateAppointmentDialog(
            onDismiss = { showAddAppointmentDialog = false },
            onSubmit = { title, guestName, organization, date, time, location, status ->
                viewModel.createOfficialAppointment(
                    title = title,
                    guestName = guestName,
                    organization = organization,
                    date = date,
                    time = time,
                    location = location,
                    status = status,
                    onSuccess = { showAddAppointmentDialog = false }
                )
            }
        )
    }

    // Dialog for recording manual payment (InstaPay / Mobile Wallets)
    if (showAddPaymentDialog) {
        var serviceType by remember { mutableStateOf("استشارة إعلامية وتدريب") }
        var amountStr by remember { mutableStateOf("2500") }
        var paymentMethod by remember { mutableStateOf("إنستاباي (InstaPay)") }
        var referenceNumber by remember { mutableStateOf("") }
        var notes by remember { mutableStateOf("") }

        Dialog(onDismissRequest = { showAddPaymentDialog = false }) {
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
                        text = "تسجيل إيصال سداد يدوي (إنستاباي / محفظة)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    OutlinedTextField(
                        value = serviceType,
                        onValueChange = { serviceType = it },
                        label = { Text("نوع الخدمة / المعاملة") },
                        modifier = Modifier.fillMaxWidth().testTag("input_pay_service"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = amountStr,
                        onValueChange = { amountStr = it },
                        label = { Text("المبلغ (بالجنيه المصري)") },
                        modifier = Modifier.fillMaxWidth().testTag("input_pay_amount"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = paymentMethod,
                        onValueChange = { paymentMethod = it },
                        label = { Text("طريقة السداد (إنستاباي / محفظة إلكترونية)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = referenceNumber,
                        onValueChange = { referenceNumber = it },
                        label = { Text("رقم العملية / المرجع المالي") },
                        modifier = Modifier.fillMaxWidth().testTag("input_pay_ref"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات التدقيق والمطابقة") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 2
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { showAddPaymentDialog = false }) {
                            Text("إلغاء", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                val amount = amountStr.toDoubleOrNull() ?: 0.0
                                viewModel.addPaymentRecord(
                                    serviceType = serviceType,
                                    amount = amount,
                                    paymentMethod = paymentMethod,
                                    referenceNumber = referenceNumber.ifBlank { "REF-${System.currentTimeMillis().toString().takeLast(6)}" },
                                    notes = notes
                                )
                                showAddPaymentDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("btn_confirm_add_payment")
                        ) {
                            Text("توثيق الإيصال", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }

    // Dialog for adding a staff member (Owner Only)
    if (showAddStaffDialog) {
        AddStaffDialog(
            isSubmitting = uiState.isAddingStaff,
            errorMessage = uiState.staffManagementError,
            onDismiss = { showAddStaffDialog = false },
            onConfirm = { uid, role, title, name, dept ->
                viewModel.addStaffMember(
                    uid = uid,
                    role = role,
                    title = title,
                    name = name,
                    department = dept,
                    onSuccess = { showAddStaffDialog = false }
                )
            }
        )
    }

    // Dialog for adding a ban (Owner Only)
    if (showAddBanDialog) {
        AddBanDialog(
            isSubmitting = uiState.isBanningUser,
            errorMessage = uiState.banManagementError,
            onDismiss = { showAddBanDialog = false },
            onConfirm = { targetIdentifier, targetType, targetName, reason, scope, isPermanent, durationDays ->
                viewModel.banUser(
                    targetIdentifier = targetIdentifier,
                    targetType = targetType,
                    targetName = targetName,
                    reason = reason,
                    scope = scope,
                    isPermanent = isPermanent,
                    durationDays = durationDays,
                    onSuccess = { showAddBanDialog = false }
                )
            }
        )
    }

    // Dialog for removing staff role
    staffToRemove?.let { (uid, title) ->
        RemoveStaffConfirmDialog(
            targetRoleTitle = title,
            onDismiss = { staffToRemove = null },
            onConfirm = { reason ->
                viewModel.removeStaffRole(uid, reason)
                staffToRemove = null
            }
        )
    }

    // Dialog for unbanning user
    userToUnbanId?.let { uid ->
        UnbanDialog(
            onDismiss = { userToUnbanId = null },
            onConfirm = { reason ->
                viewModel.unbanUser(uid, reason)
                userToUnbanId = null
            }
        )
    }

    // Dialog for Adding / Editing Course
    if (showAddCourseDialog) {
        AddEditCourseDialog(
            course = courseToEdit,
            onDismiss = {
                showAddCourseDialog = false
                courseToEdit = null
            },
            onSave = { course ->
                viewModel.saveCourse(course)
                showAddCourseDialog = false
                courseToEdit = null
            }
        )
    }

    // Dialog for Editing Counselor Biography
    if (showEditBioDialog) {
        EditBiographyDialog(
            biography = uiState.officialBiography,
            onDismiss = { showEditBioDialog = false },
            onSave = { updatedBio ->
                viewModel.saveOfficialBiography(updatedBio)
                showEditBioDialog = false
            }
        )
    }

    // Dialog for Editing Welcome Message & Institutional Approach
    if (showEditWelcomeDialog) {
        com.example.ui.components.EditWelcomeMessageDialog(
            welcomeMessage = uiState.welcomeMessage,
            onDismiss = { showEditWelcomeDialog = false },
            onSave = { updatedWelcome ->
                viewModel.saveWelcomeMessage(updatedWelcome)
                showEditWelcomeDialog = false
            }
        )
    }

    // Dialog for Editing Department Profile
    departmentToEdit?.let { dept ->
        EditDepartmentProfileDialog(
            department = dept,
            onDismiss = { departmentToEdit = null },
            onSave = { updatedDept ->
                viewModel.saveDepartmentProfile(updatedDept)
                departmentToEdit = null
            }
        )
    }

    // Dialog for Consultation Triage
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

    // Dialog for Advertising Triage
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

    // Dialog for Article Triage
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

    // Dialog for Course Enrollment Triage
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

    // Dialog for Official Certificate Preview and Issue
    selectedEnrollmentForCertificate?.let { enrollment ->
        OfficialCertificateDialog(
            enrollment = enrollment,
            context = context,
            onDismiss = { selectedEnrollmentForCertificate = null },
            onIssueCertificate = { code, date ->
                viewModel.updateCourseEnrollmentTriage(
                    id = enrollment.id,
                    status = "تم إصدار الشهادة",
                    paymentStatus = enrollment.paymentStatus.ifBlank { "مسدد بالكامل" },
                    attendanceStatus = "أتم متطلبات الدورة",
                    certificateIssued = true,
                    certificateDate = date,
                    officialReply = "تم اعتماد وإصدار شهادة اجتياز الدورة بنجاح برقم توثيق: $code",
                    officerAssigned = enrollment.officerAssigned.ifBlank { "المستشار د. محمد صالح حنفي" },
                    internalNotes = enrollment.internalNotes
                )
                selectedEnrollmentForCertificate = null
            }
        )
    }

    // Confirmation dialog for deleting items
    itemToDeleteConfirmation?.let { (itemType, itemTitle, onConfirmDelete) ->
        ConfirmDeleteGenericDialog(
            itemType = itemType,
            itemTitle = itemTitle,
            onDismiss = { itemToDeleteConfirmation = null },
            onConfirm = {
                onConfirmDelete()
                itemToDeleteConfirmation = null
            }
        )
    }
}

@Composable
fun TaskItemCard(
    task: OfficeTask,
    onToggle: () -> Unit,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("task_item_${task.id}")
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = GoldDark)
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.isCompleted) TextMuted else NavyDeep,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المكلف: ${task.assignee}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                    Text(
                        text = "• الموعد: ${task.deadline}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                if (task.department.isNotBlank()) {
                    Text(
                        text = "القسم: ${task.department}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            StatusTag(
                text = task.priority,
                color = if (task.priority.contains("عاجل")) UrgentRedText else BlueInfoText,
                backgroundColor = if (task.priority.contains("عاجل")) UrgentRedContainer else BlueInfoContainer
            )

            if (onDelete != null) {
                IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                    Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف المهمة", tint = TextMuted, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

@Composable
fun DecisionItemCard(
    decision: DecisionItem,
    onExport: () -> Unit = {},
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusTag(
                    text = decision.decisionNumber,
                    color = OnGoldContainer,
                    backgroundColor = GoldContainer
                )

                Text(
                    text = decision.date,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = decision.title,
                style = MaterialTheme.typography.titleMedium,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = decision.summary,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                lineHeight = 18.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "صادر عن: ${decision.issuedBy}",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDark,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = decision.category,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onExport,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldPrimary),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep),
                    modifier = Modifier.testTag("btn_export_decision_${decision.id}")
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير وطباعة الوثيقة الرسمية", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }

                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف القرار", tint = UrgentRedText)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCourseItemCard(
    course: CourseItem,
    canManage: Boolean,
    onEdit: () -> Unit,
    onToggleRegistration: () -> Unit,
    onToggleArchive: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, if (course.isArchived) CardBorder else GoldPrimary.copy(alpha = 0.5f)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = course.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (course.isRegistrationOpen) {
                        StatusTag(text = "التسجيل مفتوح", color = SuccessGreenText, backgroundColor = SuccessGreenContainer)
                    } else {
                        StatusTag(text = "التسجيل مغلق", color = UrgentRedText, backgroundColor = UrgentRedContainer)
                    }
                    if (course.isArchived) {
                        StatusTag(text = "مؤرشفة", color = TextMuted, backgroundColor = WhiteSurfaceVariant)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "المحاضر: ${course.instructor}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                val feeLabel = com.example.ui.util.formatCourseFee(course.fees, course.currency, isEnglish = false)
                Text(
                    text = "الرسوم: $feeLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = GoldDark,
                    fontWeight = FontWeight.Bold
                )
            }

            if (course.startDate.isNotBlank()) {
                Text(
                    text = "تاريخ البدء: ${course.startDate} • التصنيف: ${course.category}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            if (course.syllabus.isNotEmpty()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "المحاور: ${course.syllabus.joinToString(" • ")}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (canManage) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onEdit) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyDeep)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل", style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                    }

                    TextButton(onClick = onToggleRegistration) {
                        Text(
                            text = if (course.isRegistrationOpen) "إغلاق التسجيل" else "فتح التسجيل",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (course.isRegistrationOpen) UrgentRedText else SuccessGreenText
                        )
                    }

                    TextButton(onClick = onToggleArchive) {
                        Text(
                            text = if (course.isArchived) "إلغاء الأرشفة" else "أرشفة",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDark
                        )
                    }

                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف الدورة", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialBiographyAdminCard(
    biography: CounselorBiography,
    canEdit: Boolean,
    onEdit: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, GoldPrimary),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = biography.fullTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = biography.officialRole,
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (canEdit) {
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_edit_bio")
                    ) {
                        Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل السيرة", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider(color = GoldPrimary.copy(alpha = 0.3f))

            Text(
                text = biography.briefBio,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                lineHeight = 20.sp
            )

            if (biography.academicDegrees.isNotEmpty()) {
                Text(
                    text = "المؤهلات العلمية:",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                biography.academicDegrees.forEach { edu ->
                    Text(text = "• $edu", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
            }

            if (biography.officialMotto.isNotBlank()) {
                Surface(
                    color = GoldContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "الرؤية والرسالة:",
                            style = MaterialTheme.typography.labelSmall,
                            color = OnGoldContainer,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = biography.officialMotto,
                            style = MaterialTheme.typography.bodySmall,
                            color = OnGoldContainer
                        )
                    }
                }
            }

            HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "العناصر: ${biography.academicDegrees.size} مؤهلات • ${biography.officialAppointments.size} مناصب • ${biography.strategicPillars.size} مبادرات • ${biography.customSections.size} أقسام مخصصة",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                if (biography.photoUrl.isNotBlank() && biography.isPhotoVisible) {
                    Text(
                        text = "• صورة رسمية مخصصة",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreenText
                    )
                }
            }
        }
    }
}

@Composable
fun DepartmentProfileAdminCard(
    department: DepartmentProfile,
    canEdit: Boolean,
    onEdit: () -> Unit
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = department.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    if (department.headerTitle.isNotBlank()) {
                        Text(
                            text = department.headerTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDark,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusTag(
                        text = if (department.isActive) "مفعّل" else "معطّل",
                        color = if (department.isActive) SuccessGreenText else UrgentRedText,
                        backgroundColor = if (department.isActive) SuccessGreenContainer else UrgentRedContainer
                    )
                    if (canEdit) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(34.dp)) {
                            Icon(imageVector = Icons.Default.Edit, contentDescription = "تعديل القسم", tint = GoldDark, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }

            if (department.supervisorTitle.isNotBlank() || department.supervisorName.isNotBlank()) {
                val supText = listOf(department.supervisorTitle, department.supervisorName).filter { it.isNotBlank() }.joinToString(" • ")
                Text(
                    text = "الإشراف: $supText",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            if (department.imageUrl.isNotBlank()) {
                coil.compose.AsyncImage(
                    model = department.imageUrl,
                    contentDescription = "صورة قسم ${department.name}",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop
                )
            }

            Text(
                text = department.summary,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                lineHeight = 20.sp
            )

            if (department.officialServices.isNotEmpty()) {
                Text(
                    text = "الخدمات المعتمدة (${department.officialServices.size}):",
                    style = MaterialTheme.typography.labelSmall,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    department.officialServices.take(3).forEach { srv ->
                        StatusTag(text = srv, color = NavyDeep, backgroundColor = WhiteSurfaceVariant)
                    }
                }
            }

            if (department.contactPhone.isNotBlank() || department.contactEmail.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (department.contactPhone.isNotBlank()) {
                        Text(text = "📞 ${department.contactPhone}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                    if (department.contactEmail.isNotBlank()) {
                        Text(text = "✉️ ${department.contactEmail}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    }
                }
            }
        }
    }
}

@Composable
fun AddEditCourseDialog(
    course: CourseItem?,
    onDismiss: () -> Unit,
    onSave: (CourseItem) -> Unit
) {
    com.example.ui.components.AddEditCourseDialog(
        course = course,
        onDismiss = onDismiss,
        onSave = onSave
    )
}

@Composable
fun EditBiographyDialog(
    biography: CounselorBiography,
    onDismiss: () -> Unit,
    onSave: (CounselorBiography) -> Unit
) {
    com.example.ui.components.EditBiographyDialog(
        biography = biography,
        onDismiss = onDismiss,
        onSave = onSave
    )
}

@Composable
fun EditDepartmentProfileDialog(
    department: DepartmentProfile,
    onDismiss: () -> Unit,
    onSave: (DepartmentProfile) -> Unit
) {
    com.example.ui.components.EditDepartmentProfileDialog(
        department = department,
        onDismiss = onDismiss,
        onSave = onSave
    )
}

@Composable
fun ConsultationAdminCard(
    consultation: ConsultationRequest,
    canUpdate: Boolean,
    onOpenTriage: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "طلب استشارة: ${consultation.formattedSelectedTypes}",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusTag(
                    text = consultation.status,
                    color = if (consultation.status.contains("معتمد") || consultation.status.contains("تمت")) SuccessGreenText else BlueInfoText,
                    backgroundColor = if (consultation.status.contains("معتمد") || consultation.status.contains("تمت")) SuccessGreenContainer else BlueInfoContainer
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "المستفيد: ${consultation.clientName} • ${consultation.entityName}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "الاتصال: ${consultation.phone} | البريد: ${consultation.email}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "التفاصيل: ${consultation.details}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (consultation.officerAssigned.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(imageVector = Icons.Default.Badge, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(14.dp))
                    Text(
                        text = "المستشار / المسؤول المكلف: ${consultation.officerAssigned}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (consultation.officialReply.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = SuccessGreenContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, SuccessGreenText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreenText, modifier = Modifier.size(14.dp))
                            Text(
                                text = "الرد الرسمي للمستفيد (${consultation.replyDate.ifBlank { "معتمد" }}):",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreenText,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = consultation.officialReply,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }

            if (consultation.internalNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = AmberPendingContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, AmberPendingText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = AmberPendingText, modifier = Modifier.size(14.dp))
                        Column {
                            Text("ملاحظات إدارية سرية (خاصة بالمكتب):", style = MaterialTheme.typography.labelSmall, color = AmberPendingText, fontWeight = FontWeight.Bold)
                            Text(text = consultation.internalNotes, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المرجع: ${consultation.referenceCode} • ${consultation.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (canUpdate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onOpenTriage,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("btn_triage_consultation_${consultation.id}")
                        ) {
                            Icon(imageVector = Icons.Default.EditCalendar, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("معالجة الطلب والتكليف", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                        }

                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف الطلب", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdvertisingAdminCard(
    advertising: AdvertisingRequest,
    canUpdate: Boolean,
    onOpenTriage: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = advertising.campaignTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusTag(
                    text = advertising.status,
                    color = if (advertising.status.contains("معتمد") || advertising.status.contains("نشطة")) SuccessGreenText else AmberPendingText,
                    backgroundColor = if (advertising.status.contains("معتمد") || advertising.status.contains("نشطة")) SuccessGreenContainer else AmberPendingContainer
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "الجهة: ${advertising.entityName} • المنصة: ${advertising.platformChannel}",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )
            Text(
                text = "الباقة: ${advertising.effectivePackageSummary}",
                style = MaterialTheme.typography.labelMedium,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "وسيلة التواصل: ${advertising.formattedContactMethods}${if (advertising.phone.isNotBlank()) " • ${advertising.phone}" else ""}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            if (advertising.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "الملاحظات: ${advertising.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (advertising.officerAssigned.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(imageVector = Icons.Default.Badge, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(14.dp))
                    Text(
                        text = "المسؤول المكلف بالمتابعة: ${advertising.officerAssigned}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (advertising.officialReply.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = SuccessGreenContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, SuccessGreenText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text(
                            text = "عرض السعر / الشروط الرسمية الصادرة (${advertising.replyDate.ifBlank { "معتمد" }}):",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreenText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(text = advertising.officialReply, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }

            if (advertising.internalNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = AmberPendingContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, AmberPendingText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = AmberPendingText, modifier = Modifier.size(14.dp))
                        Column {
                            Text("ملاحظات تسعير وتعاقد داخلية:", style = MaterialTheme.typography.labelSmall, color = AmberPendingText, fontWeight = FontWeight.Bold)
                            Text(text = advertising.internalNotes, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المرجع: ${advertising.referenceCode} • ${advertising.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (canUpdate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onOpenTriage,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("btn_triage_advertising_${advertising.id}")
                        ) {
                            Icon(imageVector = Icons.Default.Campaign, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("معالجة طلب الإعلان", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                        }

                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف الإعلان", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CourseEnrollmentAdminCard(
    enrollment: CourseEnrollment,
    canUpdate: Boolean,
    onOpenTriage: () -> Unit,
    onOpenCertificate: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = enrollment.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    StatusTag(
                        text = enrollment.status,
                        color = if (enrollment.status.contains("قبول") || enrollment.status.contains("تأكيد") || enrollment.status.contains("شهادة")) SuccessGreenText else BlueInfoText,
                        backgroundColor = if (enrollment.status.contains("قبول") || enrollment.status.contains("تأكيد") || enrollment.status.contains("شهادة")) SuccessGreenContainer else BlueInfoContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "المتدرب: ${enrollment.traineeName} • المؤهل: ${enrollment.qualification.ifBlank { "غير محدد" }}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                fontWeight = FontWeight.SemiBold
            )

            Text(
                text = "الاتصال: ${enrollment.phone} | البريد: ${enrollment.email.ifBlank { "غير مدخل" }}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                StatusTag(
                    text = "السداد: ${enrollment.paymentStatus}",
                    color = if (enrollment.paymentStatus.contains("مسدد") || enrollment.paymentStatus.contains("إعفاء")) SuccessGreenText else AmberPendingText,
                    backgroundColor = if (enrollment.paymentStatus.contains("مسدد") || enrollment.paymentStatus.contains("إعفاء")) SuccessGreenContainer else AmberPendingContainer
                )
                StatusTag(
                    text = "الحضور: ${enrollment.attendanceStatus}",
                    color = if (enrollment.attendanceStatus.contains("حاضر") || enrollment.attendanceStatus.contains("أتم")) SuccessGreenText else BlueInfoText,
                    backgroundColor = if (enrollment.attendanceStatus.contains("حاضر") || enrollment.attendanceStatus.contains("أتم")) SuccessGreenContainer else BlueInfoContainer
                )
            }

            if (enrollment.certificateIssued) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = GoldLight.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldDark.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                            Column {
                                Text("شهادة إتمام معتمدة صادرة", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.Bold)
                                Text("رقم التوثيق: ${enrollment.certificateCode} • ${enrollment.certificateDate}", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
                            }
                        }
                        TextButton(onClick = onOpenCertificate) {
                            Text("معاينة", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (enrollment.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "ملاحظات المتدرب: ${enrollment.notes}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            if (enrollment.officerAssigned.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(imageVector = Icons.Default.Badge, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(14.dp))
                    Text(
                        text = "مشرف الدورة المسؤول: ${enrollment.officerAssigned}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (enrollment.officialReply.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = SuccessGreenContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, SuccessGreenText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("الرد والتوجيه للمتدرب:", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText, fontWeight = FontWeight.Bold)
                        Text(text = enrollment.officialReply, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }

            if (enrollment.internalNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = AmberPendingContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, AmberPendingText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = AmberPendingText, modifier = Modifier.size(14.dp))
                        Column {
                            Text("ملاحظات إدارية ومتابعة الدفع:", style = MaterialTheme.typography.labelSmall, color = AmberPendingText, fontWeight = FontWeight.Bold)
                            Text(text = enrollment.internalNotes, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المرجع: ${enrollment.referenceCode} • ${enrollment.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (canUpdate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onOpenCertificate,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, GoldPrimary),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep),
                            modifier = Modifier.testTag("btn_certificate_enrollment_${enrollment.id}")
                        ) {
                            Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldDark, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (enrollment.certificateIssued) "عرض الشهادة" else "إصدار شهادة", style = MaterialTheme.typography.labelSmall)
                        }

                        Button(
                            onClick = onOpenTriage,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("btn_triage_enrollment_${enrollment.id}")
                        ) {
                            Icon(imageVector = Icons.Default.EditNote, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("معالجة القيد", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                        }

                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف القيد", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ArticleAdminCard(
    article: ArticleSubmission,
    canUpdate: Boolean,
    onOpenTriage: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                StatusTag(
                    text = article.status,
                    color = if (article.status.contains("إجازة") || article.status.contains("نشر")) SuccessGreenText else BlueInfoText,
                    backgroundColor = if (article.status.contains("إجازة") || article.status.contains("نشر")) SuccessGreenContainer else BlueInfoContainer
                )
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "الكاتب: ${article.authorName} (${article.authorBio}) • نوع المقال: ${article.effectiveArticleType}",
                style = MaterialTheme.typography.labelMedium,
                color = TextSecondary
            )

            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = article.articleBody.take(150) + if (article.articleBody.length > 150) "..." else "",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            if (article.officerAssigned.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(imageVector = Icons.Default.RateReview, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(14.dp))
                    Text(
                        text = "المحكّم / المحرر المسؤول: ${article.officerAssigned}",
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            if (article.officialReply.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = SuccessGreenContainer.copy(alpha = 0.4f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, SuccessGreenText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("قرار هيئة التحرير والرد للكاتب:", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText, fontWeight = FontWeight.Bold)
                        Text(text = article.officialReply, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }
            }

            if (article.internalNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = AmberPendingContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, AmberPendingText.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(8.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = AmberPendingText, modifier = Modifier.size(14.dp))
                        Column {
                            Text("تقرير التحكيم الداخلي والملاحظات التحريرية:", style = MaterialTheme.typography.labelSmall, color = AmberPendingText, fontWeight = FontWeight.Bold)
                            Text(text = article.internalNotes, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المرجع: ${article.referenceCode} • ${article.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (canUpdate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = onOpenTriage,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                            modifier = Modifier.testTag("btn_triage_article_${article.id}")
                        ) {
                            Icon(imageVector = Icons.Default.RateReview, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تحكيم وإدارة المقال", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                        }

                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = "حذف المقال", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ComplaintAdminCard(
    complaint: CitizenComplaint,
    canViewSensitive: Boolean,
    onStatusChange: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, if (complaint.isUrgent) UrgentRed.copy(alpha = 0.6f) else CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = complaint.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    if (complaint.isUrgent) {
                        StatusTag(
                            text = "عاجل وإنساني",
                            color = UrgentRedText,
                            backgroundColor = UrgentRedContainer
                        )
                    }
                }
                StatusTag(
                    text = complaint.status,
                    color = if (complaint.status.contains("مغلقة")) SuccessGreenText else AmberPendingText,
                    backgroundColor = if (complaint.status.contains("مغلقة")) SuccessGreenContainer else AmberPendingContainer
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "المواطن: ${complaint.citizenName} • المحافظة: ${complaint.governorate}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            // Strictly protect private sensitive details if unauthorized
            if (canViewSensitive) {
                val context = androidx.compose.ui.platform.LocalContext.current
                Text(
                    text = "رقم الهاتف للتواصل: ${complaint.contactPhone}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NavyDeep,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "التفاصيل والوقائع: ${complaint.details}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                val complaintFiles = complaint.effectiveAttachments
                if (complaintFiles.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        color = WhiteSurfaceVariant,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "المرفقات المرفوعة (${complaintFiles.size}):",
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            complaintFiles.forEachIndexed { idx, file ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            runCatching {
                                                val intent = android.content.Intent(
                                                    android.content.Intent.ACTION_VIEW,
                                                    android.net.Uri.parse(file.downloadUrl)
                                                )
                                                context.startActivity(intent)
                                            }
                                        }
                                        .padding(vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = if (file.mimeType.startsWith("image/")) Icons.Default.Image else Icons.Default.AttachFile,
                                        contentDescription = "فتح المرفق",
                                        tint = GoldDark,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "${idx + 1}. ${file.fileName.ifBlank { "مرفق رقم ${idx + 1}" }}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BlueInfoText,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Icon(
                                        imageVector = Icons.Default.OpenInNew,
                                        contentDescription = "عرض",
                                        tint = BlueInfoText,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Spacer(modifier = Modifier.height(4.dp))
                Surface(
                    color = AmberPendingContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "🔒 التفاصيل وبيانات الاتصال محجوبة لعدم كفاية الصلاحية (مقتصرة على السكرتارية والمالك طبقًا لسياسة الخصوصية).",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberPendingText,
                        modifier = Modifier.padding(8.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المرجع: ${complaint.referenceCode} • ${complaint.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (canViewSensitive) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(
                            onClick = { onStatusChange("أحيلت للجهة المختصة") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("إحالة للجهة", style = MaterialTheme.typography.labelSmall, color = BlueInfoText)
                        }
                        TextButton(
                            onClick = { onStatusChange("تم اتخاذ الإجراء ومغلقة") },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text("إغلاق الشكوى", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateDecisionDialog(
    isCreating: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onSubmit: (number: String, title: String, category: String, summary: String) -> Unit
) {
    var decisionNumber by remember { mutableStateOf("قرار رقم (${(89..150).random()}) لسنة 2026") }
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("توجيهات إدارية") }
    var summary by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "إصدار قرار وتوجيه إداري رسمي جديد",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "صادر عن: المستشار الدكتور محمد صالح حنفي (المالك المعتمد)",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDark,
                    fontWeight = FontWeight.SemiBold
                )

                OutlinedTextField(
                    value = decisionNumber,
                    onValueChange = { decisionNumber = it },
                    label = { Text("رقم القرار الرسمي *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان وموضوع القرار *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("تصنيف القرار (توجيهات إدارية / سياسة النشر / مبادرات)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("نص القرار والتوجيهات التنفيذية الصادرة *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(110.dp),
                    maxLines = 4
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        color = UrgentRedText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss, enabled = !isCreating) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmit(decisionNumber, title, category, summary) },
                        enabled = !isCreating,
                        colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
                    ) {
                        if (isCreating) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = WhiteSurface, strokeWidth = 2.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("جاري الحفظ...", style = MaterialTheme.typography.labelSmall)
                        } else {
                            Text("اعتماد وإصدار القرار", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CreateTaskDialog(
    onDismiss: () -> Unit,
    onSubmit: (title: String, assignee: String, deadline: String, priority: String, department: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var assignee by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("اليوم") }
    var priority by remember { mutableStateOf("عاجل") }
    var department by remember { mutableStateOf("الإدارة المركزية") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "تكليف بمهمة تنفيذية جديدة",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان المهمة والتكليف *") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = assignee,
                    onValueChange = { assignee = it },
                    label = { Text("المكلف بالتنفيذ (اسم الموظف أو الصفة)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = deadline,
                        onValueChange = { deadline = it },
                        label = { Text("موعد التسليم") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = priority,
                        onValueChange = { priority = it },
                        label = { Text("الأولوية (عاجل / متوسط)") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = department,
                    onValueChange = { department = it },
                    label = { Text("القسم / الإدارة المعنية") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = { onSubmit(title, assignee, deadline, priority, department) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                    ) {
                        Text("حفظ التكليف", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ClientRecordCard(record: ClientRecord) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = record.clientName,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                StatusTag(
                    text = record.approvalStatus,
                    color = if (record.approvalStatus.contains("معتمد")) SuccessGreenText else AmberPendingText,
                    backgroundColor = if (record.approvalStatus.contains("معتمد")) SuccessGreenContainer else AmberPendingContainer
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "الخدمة: ${record.serviceType}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(text = "رقم عرض السعر", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(text = record.quotationRef, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    Text(text = record.quotationAmount, style = MaterialTheme.typography.bodySmall, color = GoldDark, fontWeight = FontWeight.Bold)
                }

                Column {
                    Text(text = "مرجع الدفع والتحصيل", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(text = record.paymentRef, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    StatusTag(
                        text = record.paymentStatus,
                        color = if (record.paymentStatus.contains("مؤكد")) SuccessGreenText else AmberPendingText,
                        backgroundColor = if (record.paymentStatus.contains("مؤكد")) SuccessGreenContainer else AmberPendingContainer
                    )
                }

                Column {
                    Text(text = "حالة الإنجاز", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Text(text = record.deliveryStatus, style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun AppointmentCard(
    apt: AppointmentItem,
    onDelete: (() -> Unit)? = null
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth().testTag("appointment_card_${apt.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = apt.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusTag(
                        text = apt.status,
                        color = if (apt.status == "مؤكد") SuccessGreenText else AmberPendingText,
                        backgroundColor = if (apt.status == "مؤكد") SuccessGreenContainer else AmberPendingContainer
                    )
                    if (onDelete != null) {
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.size(28.dp).testTag("btn_delete_appointment_${apt.id}")
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "حذف الموعد", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "الطرف / الضيف: ${apt.guestName} ${if (apt.organization.isNotBlank()) "(${apt.organization})" else ""}",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GoldDark, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${apt.date} - ${apt.time}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = apt.location.ifBlank { "مقر المركز" },
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun CreateAppointmentDialog(
    onDismiss: () -> Unit,
    onSubmit: (title: String, guestName: String, organization: String, date: String, time: String, location: String, status: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var guestName by remember { mutableStateOf("") }
    var organization by remember { mutableStateOf("") }
    var date by remember { mutableStateOf("اليوم") }
    var time by remember { mutableStateOf("11:00 ص") }
    var location by remember { mutableStateOf("مقر مركز القيادة والتواصل") }
    var status by remember { mutableStateOf("مؤكد") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "جدولة موعد رسمي / مقابلة جديدة",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("موضوع المقابلة / الاجتماع *") },
                    modifier = Modifier.fillMaxWidth().testTag("input_appt_title"),
                    singleLine = true
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = guestName,
                        onValueChange = { guestName = it },
                        label = { Text("اسم الضيف / الجهة *") },
                        modifier = Modifier.weight(1f).testTag("input_appt_guest"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = organization,
                        onValueChange = { organization = it },
                        label = { Text("المؤسسة / الصفة") },
                        modifier = Modifier.weight(1f).testTag("input_appt_org"),
                        singleLine = true
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("التاريخ") },
                        modifier = Modifier.weight(1f).testTag("input_appt_date"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("التوقيت") },
                        modifier = Modifier.weight(1f).testTag("input_appt_time"),
                        singleLine = true
                    )
                }

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("المقر أو الرابط الافتراضي") },
                    modifier = Modifier.fillMaxWidth().testTag("input_appt_location"),
                    singleLine = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isNotBlank()) {
                                onSubmit(title, guestName, organization, date, time, location, status)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        modifier = Modifier.testTag("btn_submit_appointment")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حفظ وجدولة الموعد", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun InquiryAdminCard(
    inquiry: GeneralInquiry,
    canUpdate: Boolean,
    isOwner: Boolean,
    onStatusChange: (String) -> Unit,
    onArchiveToggle: () -> Unit,
    onDeleteRequest: (isSoftDelete: Boolean) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (inquiry.isArchived) WhiteSurfaceVariant else WhiteSurface,
        border = BorderStroke(1.dp, if (inquiry.isArchived) CardBorder.copy(alpha = 0.5f) else CardBorder),
        shadowElevation = if (inquiry.isArchived) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth().testTag("inquiry_admin_card_${inquiry.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = inquiry.subject,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (inquiry.isArchived) TextMuted else NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    if (inquiry.isArchived) {
                        StatusTag(
                            text = "مؤرشفة",
                            color = TextMuted,
                            backgroundColor = CardBorder.copy(alpha = 0.3f)
                        )
                    }
                }
                StatusTag(
                    text = inquiry.status,
                    color = if (inquiry.status.contains("تم الرد") || inquiry.status.contains("منجزة")) SuccessGreenText else BlueInfoText,
                    backgroundColor = if (inquiry.status.contains("تم الرد") || inquiry.status.contains("منجزة")) SuccessGreenContainer else BlueInfoContainer
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "المرسل: ${inquiry.senderName} • التصنيف: ${inquiry.category}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (canUpdate) {
                Text(
                    text = "الاتصال: ${inquiry.phone} | البريد: ${inquiry.email.ifBlank { "غير مدخل" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = NavyDeep,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "نص الرسالة: ${inquiry.message}",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "المرجع: ${inquiry.referenceCode} • ${inquiry.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (canUpdate) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            onClick = { onStatusChange("قيد المتابعة والتجهيز") },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("قيد المتابعة", style = MaterialTheme.typography.labelSmall, color = AmberPendingText)
                        }
                        TextButton(
                            onClick = { onStatusChange("تم الرد والإنجاز") },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text("تم الرد", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText)
                        }
                    }
                }
            }

            if (canUpdate) {
                Spacer(modifier = Modifier.height(6.dp))
                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onArchiveToggle,
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(
                            imageVector = if (inquiry.isArchived) Icons.Default.Unarchive else Icons.Default.Archive,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = NavyMedium
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = if (inquiry.isArchived) "إلغاء الأرشفة" else "أرشفة إدارية",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyMedium
                        )
                    }

                    TextButton(
                        onClick = { onDeleteRequest(true) },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Icon(imageVector = Icons.Default.VisibilityOff, contentDescription = null, modifier = Modifier.size(14.dp), tint = AmberPendingText)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف منطقي", style = MaterialTheme.typography.labelSmall, color = AmberPendingText)
                    }

                    if (isOwner) {
                        TextButton(
                            onClick = { onDeleteRequest(false) },
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Icon(imageVector = Icons.Default.DeleteForever, contentDescription = null, modifier = Modifier.size(14.dp), tint = UrgentRedText)
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("حذف نهائي (مالك)", style = MaterialTheme.typography.labelSmall, color = UrgentRedText)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageConsultationDialog(
    consultation: ConsultationRequest,
    staffRoles: List<StaffRole>,
    onDismiss: () -> Unit,
    onSave: (status: String, reply: String, officer: String, notes: String) -> Unit,
    onDelete: () -> Unit
) {
    var status by remember { mutableStateOf(consultation.status) }
    var officer by remember { mutableStateOf(consultation.officerAssigned) }
    var reply by remember { mutableStateOf(consultation.officialReply) }
    var notes by remember { mutableStateOf(consultation.internalNotes) }

    val statusOptions = listOf(
        "جديد وقيد المراجعة",
        "معتمد ومجدول",
        "قيد الدراسة والتحليل",
        "تمت الجلسة بنجاح",
        "اعتذار / غير متاح"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "إدارة ومعالجة طلب الاستشارة",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${consultation.clientName} • ${consultation.referenceCode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

                Text("حالة الطلب الإدارية:", style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusOptions.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldLight
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = officer,
                    onValueChange = { officer = it },
                    label = { Text("المستشار / المسؤول المكلف بالجلسة") },
                    placeholder = { Text("مثال: المستشار د. محمد صالح حنفي") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (staffRoles.isNotEmpty()) {
                    Text("اقتراح من الفريق الرسمي:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        staffRoles.filter { it.isActive }.take(4).forEach { s ->
                            SuggestionChip(
                                onClick = { officer = s.displayName },
                                label = { Text(s.displayName, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("الرد الرسمي الموجه للمستفيد (يظهر في التتبع) *") },
                    placeholder = { Text("أدخل تفاصيل موعد الجلسة أو الملاحظات الرسمية...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات إدارية سرية (خاصة بالمكتب)") },
                    placeholder = { Text("تقدير الموقف والملاحظات الداخلية...") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف الطلب", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = { onSave(status, reply, officer, notes) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                        ) {
                            Text("حفظ التحديث", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageAdvertisingDialog(
    advertising: AdvertisingRequest,
    staffRoles: List<StaffRole>,
    onDismiss: () -> Unit,
    onSave: (status: String, reply: String, officer: String, notes: String) -> Unit,
    onDelete: () -> Unit
) {
    var status by remember { mutableStateOf(advertising.status) }
    var officer by remember { mutableStateOf(advertising.officerAssigned) }
    var reply by remember { mutableStateOf(advertising.officialReply) }
    var notes by remember { mutableStateOf(advertising.internalNotes) }

    val statusOptions = listOf(
        "قيد الدراسة الفنية",
        "تم إرسال عرض السعر",
        "معتمد للبدء",
        "الحملة نشطة",
        "مكتملة ومؤرشفة",
        "مرفوض"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "معالجة طلب الإعلان والرعاية",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${advertising.entityName} • ${advertising.campaignTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

                Text("حالة طلب الإعلان:", style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusOptions.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldLight
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = officer,
                    onValueChange = { officer = it },
                    label = { Text("المسؤول المكلف بالمتابعة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("عرض السعر والشروط الرسمية المعتمدة") },
                    placeholder = { Text("أدخل تفاصيل باقة الرعاية وعرض السعر المعتمد...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات تسعير وتعاقد داخلية") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف الطلب", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = { onSave(status, reply, officer, notes) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                        ) {
                            Text("حفظ التحديث", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageArticleDialog(
    article: ArticleSubmission,
    staffRoles: List<StaffRole>,
    onDismiss: () -> Unit,
    onSave: (status: String, reply: String, officer: String, notes: String) -> Unit,
    onDelete: () -> Unit
) {
    var status by remember { mutableStateOf(article.status) }
    var officer by remember { mutableStateOf(article.officerAssigned) }
    var reply by remember { mutableStateOf(article.officialReply) }
    var notes by remember { mutableStateOf(article.internalNotes) }

    val statusOptions = listOf(
        "قيد التدقيق التحريري",
        "إجازة للنشر",
        "يتطلب تعديلات",
        "مرفوض تحريرياً"
    )

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "تحكيم وإجازة المقال التحريري",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "الكاتب: ${article.authorName} • ${article.title}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

                Text("قرار التحكيم والتدقيق:", style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusOptions.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyDeep,
                                selectedLabelColor = GoldLight
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = officer,
                    onValueChange = { officer = it },
                    label = { Text("المحكّم / المحرر المسؤول") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("قرار التحرير وتوجيهات النشر للكاتب") },
                    placeholder = { Text("ملاحظات الصياغة أو إشعار الإجازة للنشر...") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("تقرير التحكيم الداخلي والملاحظات التحريرية") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف المقال", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = { onSave(status, reply, officer, notes) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                        ) {
                            Text("اعتماد القرار", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TriageEnrollmentDialog(
    enrollment: CourseEnrollment,
    staffRoles: List<StaffRole>,
    onDismiss: () -> Unit,
    onSave: (status: String, paymentStatus: String, attendanceStatus: String, reply: String, officer: String, notes: String) -> Unit,
    onDelete: () -> Unit
) {
    var status by remember { mutableStateOf(enrollment.status) }
    var paymentStatus by remember { mutableStateOf(enrollment.paymentStatus) }
    var attendanceStatus by remember { mutableStateOf(enrollment.attendanceStatus) }
    var officer by remember { mutableStateOf(enrollment.officerAssigned) }
    var reply by remember { mutableStateOf(enrollment.officialReply) }
    var notes by remember { mutableStateOf(enrollment.internalNotes) }

    val statusOptions = listOf("جديد وقيد التدقيق", "تم التأكيد والقبول", "مسجل بقائمة الانتظار", "تم إصدار الشهادة", "اعتذار / غير مؤهل")
    val paymentOptions = listOf("معلق السداد", "مسدد بالكامل", "إعفاء رسمي", "سداد جزئي")
    val attendanceOptions = listOf("قيد المتابعة", "حاضر ومنتظم", "أتم متطلبات الدورة", "متغيب")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "معالجة وإدارة قيد المتدرب",
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${enrollment.traineeName} • ${enrollment.courseTitle}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

                Text("حالة القيد والقبول:", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    statusOptions.forEach { opt ->
                        FilterChip(
                            selected = status == opt,
                            onClick = { status = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyDeep, selectedLabelColor = GoldLight)
                        )
                    }
                }

                Text("حالة السداد والرسوم:", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    paymentOptions.forEach { opt ->
                        FilterChip(
                            selected = paymentStatus == opt,
                            onClick = { paymentStatus = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = GoldDark, selectedLabelColor = WhiteSurface)
                        )
                    }
                }

                Text("حالة الحضور والانتظام:", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    attendanceOptions.forEach { opt ->
                        FilterChip(
                            selected = attendanceStatus == opt,
                            onClick = { attendanceStatus = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = NavyMedium, selectedLabelColor = WhiteSurface)
                        )
                    }
                }

                OutlinedTextField(
                    value = officer,
                    onValueChange = { officer = it },
                    label = { Text("المشرف الإداري على الدورة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = reply,
                    onValueChange = { reply = it },
                    label = { Text("الرد والتوجيه للمتدرب (يظهر في تتبع الطلب)") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات إدارية ومتابعة الدفع") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Default.DeleteOutline, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف القيد", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = { onSave(status, paymentStatus, attendanceStatus, reply, officer, notes) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                        ) {
                            Text("توثيق القيد", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun OfficialCertificateDialog(
    enrollment: CourseEnrollment,
    context: android.content.Context,
    onDismiss: () -> Unit,
    onIssueCertificate: (code: String, date: String) -> Unit
) {
    val certificateCode = remember(enrollment) {
        if (enrollment.certificateCode.isNotBlank()) enrollment.certificateCode
        else "CERT-DRH-2026-${System.currentTimeMillis().toString().takeLast(6)}"
    }
    val issueDate = remember(enrollment) {
        if (enrollment.certificateDate.isNotBlank()) enrollment.certificateDate
        else java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = WhiteSurface,
            border = BorderStroke(2.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(imageVector = Icons.Default.WorkspacePremium, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(32.dp))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("جمهورية مصر العربية", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("مركز القيادة والتواصل لخدمة المواطنين", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                        Text("برئاسة المستشار الدكتور / محمد صالح حنفي", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.SemiBold)
                    }
                    Icon(imageVector = Icons.Default.Shield, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(30.dp))
                }

                HorizontalDivider(color = GoldPrimary, thickness = 1.5.dp)

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = "شهادة إتمام واجتياز معتمدة",
                    style = MaterialTheme.typography.titleLarge,
                    color = GoldDark,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    text = "يشهد مركز القيادة والتواصل بأن المتدرب:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = WhiteSurfaceVariant,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = enrollment.traineeName,
                            style = MaterialTheme.typography.titleLarge,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        if (enrollment.qualification.isNotBlank()) {
                            Text(text = "المؤهل: ${enrollment.qualification}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                    }
                }

                Text(
                    text = "قد اجتاز بنجاح واقتدار كافة متطلبات البرنامج التدريبي التخصصي:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Text(
                    text = enrollment.courseTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Surface(
                    color = GoldLight.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("رقم التوثيق المعتمد بالسجل الإلكتروني:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text(text = certificateCode, style = MaterialTheme.typography.titleMedium, color = GoldDark, fontWeight = FontWeight.Bold)
                        Text(text = "تاريخ الإصدار والاعتماد: $issueDate", style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                    }
                }

                // Official Seal & Sign
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = CircleShape,
                            color = GoldLight.copy(alpha = 0.25f),
                            border = BorderStroke(1.2.dp, GoldDark),
                            modifier = Modifier.size(60.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("الختم الرسمي\nالمعتمد", style = MaterialTheme.typography.labelSmall, color = GoldDark, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                            }
                        }
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("المشرف العام ورئيس مجلس الإدارة", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Text("المستشار د. محمد صالح حنفي", style = MaterialTheme.typography.bodyMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                        Text("عضو اتحاد كتاب مصر ورئيس تحرير عيون الشرق", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                    }
                }

                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val shareIntent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    android.content.Intent.EXTRA_TEXT,
                                    "شهادة إتمام معتمدة صادرة من مركز القيادة والتواصل برئاسة المستشار د. محمد صالح حنفي للمتدرب: ${enrollment.traineeName} لاجتياز دورة: ${enrollment.courseTitle} - رقم التوثيق: $certificateCode بتاريخ: $issueDate"
                                )
                            }
                            context.startActivity(android.content.Intent.createChooser(shareIntent, "مشاركة وثيقة الشهادة"))
                        }
                    ) {
                        Icon(imageVector = Icons.Default.Share, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("مشاركة")
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss) {
                            Text("إغلاق")
                        }
                        if (!enrollment.certificateIssued) {
                            Button(
                                onClick = { onIssueCertificate(certificateCode, issueDate) },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                            ) {
                                Text("اعتماد وإصدار الشهادة", color = WhiteSurface)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmDeleteGenericDialog(
    itemType: String,
    itemTitle: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تأكيد حذف $itemType",
                style = MaterialTheme.typography.titleMedium,
                color = UrgentRedText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Text(
                text = "هل أنت متأكد من رغبتك في حذف \"$itemTitle\" نهائياً من قاعدة البيانات والسجلات؟ لا يمكن التراجع عن هذا الإجراء.",
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(containerColor = UrgentRedText)
            ) {
                Text("تأكيد الحذف", color = WhiteSurface)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}


