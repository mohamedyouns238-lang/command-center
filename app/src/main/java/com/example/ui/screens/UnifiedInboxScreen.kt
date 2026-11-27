package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.*
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

data class UnifiedInboxItem(
    val id: String,
    val type: String,
    val senderName: String,
    val title: String,
    val details: String,
    val date: String,
    val status: String,
    val isUrgent: Boolean,
    val categoryIcon: ImageVector,
    val accentColor: Color,
    val originalObject: Any
)

@Composable
fun UnifiedInboxScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var activeTab by remember { mutableStateOf(0) } // 0 = الوارد الموحد, 1 = مركز الموافقات الإدارية
    var searchQuery by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("الكل") }

    // Dialog state
    var selectedConsultationForTriage by remember { mutableStateOf<ConsultationRequest?>(null) }
    var selectedAdvertisingForTriage by remember { mutableStateOf<AdvertisingRequest?>(null) }
    var selectedArticleForTriage by remember { mutableStateOf<ArticleSubmission?>(null) }
    var selectedEnrollmentForTriage by remember { mutableStateOf<CourseEnrollment?>(null) }

    // Compile all incoming streams into unified items
    val unifiedItems = remember(
        uiState.submittedConsultations,
        uiState.submittedAdvertising,
        uiState.submittedArticles,
        uiState.submittedCourseEnrollments,
        uiState.submittedComplaints,
        uiState.submittedInquiries
    ) {
        val list = mutableListOf<UnifiedInboxItem>()

        uiState.submittedConsultations.forEach {
            list.add(
                UnifiedInboxItem(
                    id = it.id,
                    type = "استشارة إعلامية",
                    senderName = it.clientName.ifBlank { "مواطن / جهة" },
                    title = "استشارة: ${it.type.titleArabic}",
                    details = it.details,
                    date = it.createdAt,
                    status = it.status.ifBlank { "قيد المراجعة" },
                    isUrgent = it.type == ConsultationType.CRISIS_MANAGEMENT,
                    categoryIcon = Icons.Default.RecordVoiceOver,
                    accentColor = GoldDark,
                    originalObject = it
                )
            )
        }

        uiState.submittedAdvertising.forEach {
            list.add(
                UnifiedInboxItem(
                    id = it.id,
                    type = "طلب إعلان ورعاية",
                    senderName = it.applicantName.ifBlank { "معلن / راعي" },
                    title = "إعلان: ${it.campaignTitle}",
                    details = "${it.adDetails} • الميزانية: ${it.budgetRange}",
                    date = it.createdAt,
                    status = it.status.ifBlank { "قيد الدراسة" },
                    isUrgent = false,
                    categoryIcon = Icons.Default.Campaign,
                    accentColor = AmberPendingText,
                    originalObject = it
                )
            )
        }

        uiState.submittedArticles.forEach {
            list.add(
                UnifiedInboxItem(
                    id = it.id,
                    type = "مقال للنشر",
                    senderName = it.authorName.ifBlank { "كاتب / باحث" },
                    title = "مقال: ${it.title}",
                    details = it.articleBody,
                    date = it.createdAt,
                    status = it.status.ifBlank { "قيد التحكيم" },
                    isUrgent = false,
                    categoryIcon = Icons.Default.Article,
                    accentColor = BlueInfoText,
                    originalObject = it
                )
            )
        }

        uiState.submittedCourseEnrollments.forEach {
            list.add(
                UnifiedInboxItem(
                    id = it.id,
                    type = "تسجيل دورة",
                    senderName = it.traineeName.ifBlank { "متدرب" },
                    title = "دورة: ${it.courseTitle}",
                    details = "رقم الهاتف: ${it.phone} • السداد: ${it.paymentStatus}",
                    date = it.createdAt,
                    status = it.status.ifBlank { "مسجل جديد" },
                    isUrgent = false,
                    categoryIcon = Icons.Default.School,
                    accentColor = SuccessGreenText,
                    originalObject = it
                )
            )
        }

        uiState.submittedComplaints.forEach {
            list.add(
                UnifiedInboxItem(
                    id = it.id,
                    type = "شكوى واستغاثة",
                    senderName = it.citizenName.ifBlank { "مواطن" },
                    title = "شكوى: ${it.subject}",
                    details = "${it.details} • المحافظة: ${it.governorate}",
                    date = it.createdAt,
                    status = it.status.ifBlank { "مفتوحة وقيد المتابعة" },
                    isUrgent = it.isUrgent,
                    categoryIcon = Icons.Default.ContactSupport,
                    accentColor = UrgentRedText,
                    originalObject = it
                )
            )
        }

        uiState.submittedInquiries.forEach {
            list.add(
                UnifiedInboxItem(
                    id = it.id,
                    type = "استفسار ومراسلة",
                    senderName = it.senderName.ifBlank { "مواطن" },
                    title = "مراسلة: ${it.subject}",
                    details = it.message,
                    date = it.createdAt,
                    status = it.status.ifBlank { "وارد جديد" },
                    isUrgent = false,
                    categoryIcon = Icons.Default.Mail,
                    accentColor = NavyMedium,
                    originalObject = it
                )
            )
        }

        list.sortedByDescending { it.date }
    }

    // Filter items based on active tab and query
    val displayedItems = remember(unifiedItems, activeTab, searchQuery, filterStatus) {
        unifiedItems.filter { item ->
            val matchesTab = if (activeTab == 1) {
                item.isUrgent || item.status.contains("قيد") || item.status.contains("دراسة") || item.status.contains("تحكيم") || item.status.contains("جديد")
            } else true

            val matchesSearch = if (searchQuery.isBlank()) true else {
                item.senderName.contains(searchQuery, ignoreCase = true) ||
                    item.title.contains(searchQuery, ignoreCase = true) ||
                    item.details.contains(searchQuery, ignoreCase = true) ||
                    item.type.contains(searchQuery, ignoreCase = true)
            }

            val matchesFilter = when (filterStatus) {
                "عاجل" -> item.isUrgent
                "قيد الإجراء" -> item.status.contains("قيد") || item.status.contains("مفتوحة") || item.status.contains("جديد")
                "منجز / معتمد" -> item.status.contains("معتمد") || item.status.contains("مغلقة") || item.status.contains("تم")
                else -> true
            }

            matchesTab && matchesSearch && matchesFilter
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = NavyDeep,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.navigateBack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = GoldLight)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = "صندوق الوارد الموحد والموافقات",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = "مركز الفرز والتوجيه الموحد لكافة الطلبات والواردات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                        PrototypeBadge(text = "الوارد (${unifiedItems.size})")
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Tab Selector
                    TabRow(
                        selectedTabIndex = activeTab,
                        containerColor = NavyMedium,
                        contentColor = GoldPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    ) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = {
                                Text(
                                    "صندوق الوارد الشامل (${unifiedItems.size})",
                                    fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = {
                                val pendingCount = unifiedItems.count { it.isUrgent || it.status.contains("قيد") }
                                Text(
                                    "مركز الموافقات ($pendingCount)",
                                    fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal,
                                    color = if (activeTab == 1) UrgentRedText else TextOnDarkSecondary,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(WhiteBackground),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Search & Filter Card
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("بحث في الوارد بالاسم أو الموضوع أو التفاصيل...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NavyDeep) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح", tint = TextMuted)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("الكل", "عاجل", "قيد الإجراء", "منجز / معتمد").forEach { label ->
                                val isSelected = filterStatus == label
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { filterStatus = label },
                                    label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = WhiteSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Overview Stats
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("إجمالي الوارد", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${unifiedItems.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = UrgentRedContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, UrgentRed.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("عاجل وإنساني", style = MaterialTheme.typography.labelSmall, color = UrgentRedText)
                            Text("${unifiedItems.count { it.isUrgent }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = UrgentRedText)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = AmberPendingContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, AmberPendingText.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("قيد الفرز والقرار", style = MaterialTheme.typography.labelSmall, color = AmberPendingText)
                            Text("${unifiedItems.count { it.status.contains("قيد") }}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = AmberPendingText)
                        }
                    }
                }
            }

            // Results count
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "الطلبات والملفات المعروضة (${displayedItems.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "التحديث فوري عبر السحابة",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }

            if (displayedItems.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.Inbox, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("لا توجد مراسلات أو طلبات مطابقة للمعايير المحددة", style = MaterialTheme.typography.titleSmall, color = TextMuted)
                        }
                    }
                }
            } else {
                items(displayedItems, key = { "${it.type}_${it.id}" }) { item ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.2.dp, if (item.isUrgent) UrgentRed.copy(alpha = 0.6f) else CardBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(
                                        imageVector = item.categoryIcon,
                                        contentDescription = null,
                                        tint = item.accentColor,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = item.type,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = item.accentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (item.isUrgent) {
                                        StatusTag(
                                            text = "عاجل ومحوري",
                                            color = UrgentRedText,
                                            backgroundColor = UrgentRedContainer
                                        )
                                    }
                                }
                                StatusTag(
                                    text = item.status,
                                    color = if (item.status.contains("معتمد") || item.status.contains("مغلقة")) SuccessGreenText else AmberPendingText,
                                    backgroundColor = if (item.status.contains("معتمد") || item.status.contains("مغلقة")) SuccessGreenContainer else AmberPendingContainer
                                )
                            }

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "المرسل / الجهة: ${item.senderName} • التاريخ: ${item.date}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = item.details,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                maxLines = 3
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            // Action Bar
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            when (item.originalObject) {
                                                is ConsultationRequest -> selectedConsultationForTriage = item.originalObject
                                                is AdvertisingRequest -> selectedAdvertisingForTriage = item.originalObject
                                                is ArticleSubmission -> selectedArticleForTriage = item.originalObject
                                                is CourseEnrollment -> selectedEnrollmentForTriage = item.originalObject
                                                is CitizenComplaint -> {
                                                    viewModel.updateComplaintStatus(item.id, "معتمدة وقيد التحقيق الإداري")
                                                }
                                                else -> {
                                                    viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
                                                }
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("btn_action_item_${item.id}")
                                    ) {
                                        Icon(Icons.Default.Rule, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("معالجة وقرار إداري", style = MaterialTheme.typography.labelSmall, color = WhiteSurface, maxLines = 1, softWrap = false)
                                    }

                                    if (activeTab == 1) {
                                        FilledTonalButton(
                                            onClick = {
                                                when (item.originalObject) {
                                                    is ConsultationRequest -> viewModel.updateConsultationTriage(item.id, "معتمد ومجدول", "تمت الموافقة الرسمية واعتماد الطلب", uiState.currentFirebaseUser?.email ?: "المكتب التنفيذي", "موافقة سريعة عبر مركز الموافقات")
                                                    is AdvertisingRequest -> viewModel.updateAdvertisingTriage(item.id, "معتمد ومجدول", "تمت الموافقة على خطة الإعلان", uiState.currentFirebaseUser?.email ?: "المكتب التنفيذي", "موافقة سريعة")
                                                    is ArticleSubmission -> viewModel.updateArticleTriage(item.id, "تم النشر والتعميم", "تم تدقيق ونشر المقال", uiState.currentFirebaseUser?.email ?: "المكتب التنفيذي", "اعتماد فوري")
                                                    is CourseEnrollment -> viewModel.updateCourseEnrollmentTriage(
                                                        id = item.id,
                                                        status = "تم التحقق والسداد",
                                                        paymentStatus = "مسدد بالكامل",
                                                        attendanceStatus = "منتظم",
                                                        certificateIssued = false,
                                                        certificateDate = "",
                                                        officialReply = "تم تأكيد المقعد التدريبي",
                                                        officerAssigned = uiState.currentFirebaseUser?.email ?: "المكتب التنفيذي",
                                                        internalNotes = "اعتماد سداد عبر مركز الموافقات"
                                                    )
                                                    is CitizenComplaint -> viewModel.updateComplaintStatus(item.id, "تم التوجيه والحل الإداري")
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SuccessGreenContainer, contentColor = SuccessGreenText)
                                        ) {
                                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("اعتماد فوري", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = {
                                        when (item.originalObject) {
                                            is ConsultationRequest -> viewModel.deleteConsultation(item.id)
                                            is AdvertisingRequest -> viewModel.deleteAdvertising(item.id)
                                            is ArticleSubmission -> viewModel.deleteArticleSubmission(item.id)
                                            is CourseEnrollment -> viewModel.deleteCourseEnrollment(item.id)
                                            is CitizenComplaint -> viewModel.deleteComplaint(item.id)
                                        }
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Dialogs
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
}
