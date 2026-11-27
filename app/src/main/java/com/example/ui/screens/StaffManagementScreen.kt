package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.*
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

@Composable
fun StaffManagementScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val isOwner = uiState.currentStaffRole?.isOwner == true

    var selectedMainTab by remember { mutableStateOf(0) } // 0: الكوادر والموظفون, 1: المسميات الوظيفية
    var selectedDeptFilter by remember { mutableStateOf("ALL") }
    var selectedStatusFilter by remember { mutableStateOf("ALL") } // ALL, ACTIVE, PENDING, SUSPENDED

    var showAddStaffDialog by remember { mutableStateOf(false) }
    var staffToEdit by remember { mutableStateOf<StaffRole?>(null) }
    var staffToLinkUid by remember { mutableStateOf<StaffRole?>(null) }
    var staffToArchive by remember { mutableStateOf<StaffRole?>(null) }

    var showAddJobTitleDialog by remember { mutableStateOf(false) }
    var jobTitleToEdit by remember { mutableStateOf<JobTitleItem?>(null) }
    var jobTitleToDelete by remember { mutableStateOf<JobTitleItem?>(null) }

    val filteredStaff = remember(uiState.staffRoles, selectedDeptFilter, selectedStatusFilter) {
        uiState.staffRoles.filter { staff ->
            val matchesDept = if (selectedDeptFilter == "ALL") true else {
                staff.canAccessDepartment(selectedDeptFilter)
            }
            val matchesStatus = when (selectedStatusFilter) {
                "ACTIVE" -> staff.isActive && staff.status == "ACTIVE"
                "PENDING" -> staff.isPendingActivation
                "SUSPENDED" -> staff.isSuspended
                else -> !staff.isArchived
            }
            matchesDept && matchesStatus
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            OfficialTopBar(
                title = "إدارة الكوادر والمسميات الوظيفية",
                subtitle = "هيكل الصلاحيات والأقسام الستة المعتمدة لمركز القيادة",
                showBackButton = true,
                onBackClick = { viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD) }
            )
        },
        floatingActionButton = {
            if (isOwner) {
                FloatingActionButton(
                    onClick = {
                        if (selectedMainTab == 0) showAddStaffDialog = true else showAddJobTitleDialog = true
                    },
                    containerColor = GoldPrimary,
                    contentColor = NavyDeep,
                    modifier = Modifier.testTag("fab_add_staff_or_title")
                ) {
                    Icon(
                        imageVector = if (selectedMainTab == 0) Icons.Default.PersonAdd else Icons.Default.Badge,
                        contentDescription = if (selectedMainTab == 0) "إضافة عضو إداري جديد" else "إضافة مسمى وظيفي جديد"
                    )
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(WhiteBackground),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Statistics Surface
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.2.dp, GoldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                            Text(
                                text = "الهيكل الإداري ومنظومة الصلاحيات المرنة",
                                style = MaterialTheme.typography.titleMedium,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))

                        Text(
                            text = "إدارة الكوادر المعتمدة عبر ٦ وحدات تنفيذية مع إمكانية استحداث المسميات الوظيفية وتحديد صلاحياتها وأقسامها وفصلها عن واجهات المواطنين العامة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WhiteSurface.copy(alpha = 0.9f),
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(12.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            StaffSummaryPill("الكوادر المسجلة", "${uiState.staffRoles.count { !it.isArchived }}")
                            StaffSummaryPill("الحسابات النشطة", "${uiState.staffRoles.count { it.isActive && !it.isArchived }}")
                            StaffSummaryPill("بانتظار التفعيل", "${uiState.staffRoles.count { it.isPendingActivation }}")
                            StaffSummaryPill("المسميات المتاحة", "${uiState.jobTitles.size}")
                        }
                    }
                }
            }

            // Main Section Tabs: الكوادر والموظفون vs دليل المسميات الوظيفية
            item {
                ScrollableTabRow(
                    selectedTabIndex = selectedMainTab,
                    containerColor = WhiteSurface,
                    contentColor = NavyDeep,
                    edgePadding = 8.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                ) {
                    Tab(
                        selected = selectedMainTab == 0,
                        onClick = { selectedMainTab = 0 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.People, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selectedMainTab == 0) GoldDark else TextMuted)
                                Text(
                                    "سجل الكوادر والموظفين (${uiState.staffRoles.count { !it.isArchived }})",
                                    fontWeight = if (selectedMainTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedMainTab == 0) NavyDeep else TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    )
                    Tab(
                        selected = selectedMainTab == 1,
                        onClick = { selectedMainTab = 1 },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Default.Badge, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selectedMainTab == 1) GoldDark else TextMuted)
                                Text(
                                    "دليل المسميات الوظيفية (${uiState.jobTitles.size})",
                                    fontWeight = if (selectedMainTab == 1) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selectedMainTab == 1) NavyDeep else TextMuted,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    )
                }
            }

            if (selectedMainTab == 0) {
                // TAB 0: STAFF MEMBERS & ACCOUNTS
                // Status Filter Chips
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        FilterChip(
                            selected = selectedStatusFilter == "ALL",
                            onClick = { selectedStatusFilter = "ALL" },
                            label = { Text("الكل") }
                        )
                        FilterChip(
                            selected = selectedStatusFilter == "ACTIVE",
                            onClick = { selectedStatusFilter = "ACTIVE" },
                            label = { Text("النشطة") }
                        )
                        FilterChip(
                            selected = selectedStatusFilter == "PENDING",
                            onClick = { selectedStatusFilter = "PENDING" },
                            label = { Text("بانتظار التفعيل") }
                        )
                        FilterChip(
                            selected = selectedStatusFilter == "SUSPENDED",
                            onClick = { selectedStatusFilter = "SUSPENDED" },
                            label = { Text("موقوفة مؤقتاً") }
                        )
                    }
                }

                // Department filter row
                item {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        item {
                            FilterChip(
                                selected = selectedDeptFilter == "ALL",
                                onClick = { selectedDeptFilter = "ALL" },
                                label = { Text("جميع الأقسام") }
                            )
                        }
                        items(OfficialDepartments.list) { dept ->
                            val count = uiState.staffRoles.count { it.canAccessDepartment(dept) && !it.isArchived }
                            FilterChip(
                                selected = selectedDeptFilter == dept,
                                onClick = { selectedDeptFilter = dept },
                                label = { Text("$dept ($count)") }
                            )
                        }
                    }
                }

                if (filteredStaff.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد حسابات أو كوادر مطابقة للفلتر المحدد.")
                    }
                } else {
                    items(filteredStaff, key = { it.id }) { staff ->
                        EnhancedStaffRoleCard(
                            staff = staff,
                            isViewerOwner = isOwner,
                            currentUserId = uiState.currentFirebaseUser?.uid ?: "",
                            onEdit = { staffToEdit = staff },
                            onToggleSuspension = { viewModel.toggleStaffSuspension(staff.id, !staff.isSuspended) },
                            onLinkUid = { staffToLinkUid = staff },
                            onArchive = { staffToArchive = staff },
                            onSendReset = { viewModel.sendStaffPasswordResetEmail(staff.email) }
                        )
                    }
                }
            } else {
                // TAB 1: DYNAMIC JOB TITLES
                item {
                    SectionHeader(
                        title = "قائمة المسميات الوظيفية المعتمدة",
                        subtitle = "تحديد مسمى كل وظيفة وأقسامها وصلاحياتها الافتراضية برمجياً"
                    )
                }

                if (uiState.jobTitles.isEmpty()) {
                    item {
                        EmptyStateCard(message = "لا توجد مسميات وظيفية مسجلة حالياً.")
                    }
                } else {
                    items(uiState.jobTitles, key = { it.id }) { titleItem ->
                        val assignedStaffCount = uiState.staffRoles.count {
                            (it.title == titleItem.name || it.jobTitleId == titleItem.id) && !it.isArchived
                        }
                        JobTitleCard(
                            titleItem = titleItem,
                            assignedStaffCount = assignedStaffCount,
                            isOwner = isOwner,
                            onEdit = { jobTitleToEdit = titleItem },
                            onToggleActive = { viewModel.toggleJobTitleActive(titleItem.id, !titleItem.isActive) },
                            onDelete = { jobTitleToDelete = titleItem }
                        )
                    }
                }
            }
        }
    }

    // Dialog: Add Staff Invitation
    if (showAddStaffDialog) {
        CreateStaffInvitationDialog(
            jobTitles = uiState.jobTitles.filter { it.isActive },
            isSubmitting = uiState.isManagingStaff,
            errorMessage = uiState.staffManagementError,
            onDismiss = { showAddStaffDialog = false },
            onConfirm = { name, email, titleName, titleId, role, primaryDept, assignedDepts, perms ->
                viewModel.provisionStaffAccountViaEmail(
                    email = email,
                    role = role,
                    title = titleName,
                    holderName = name,
                    department = primaryDept,
                    assignedDepartments = assignedDepts,
                    permissions = perms,
                    jobTitleId = titleId,
                    onSuccess = { showAddStaffDialog = false }
                )
            }
        )
    }

    // Dialog: Edit Staff Member
    staffToEdit?.let { staff ->
        EditStaffDetailsDialog(
            staff = staff,
            jobTitles = uiState.jobTitles.filter { it.isActive },
            onDismiss = { staffToEdit = null },
            onConfirm = { updatedStaff ->
                viewModel.updateStaffRoleFullDetails(
                    role = updatedStaff,
                    onSuccess = { staffToEdit = null }
                )
            }
        )
    }

    // Dialog: Link Firebase UID
    staffToLinkUid?.let { staff ->
        LinkUidDialog(
            staff = staff,
            onDismiss = { staffToLinkUid = null },
            onConfirm = { realUid ->
                viewModel.linkStaffUid(
                    invitationDocId = staff.id,
                    realUid = realUid,
                    onSuccess = { staffToLinkUid = null }
                )
            }
        )
    }

    // Dialog: Archive Staff Member Confirmation
    staffToArchive?.let { staff ->
        AlertDialog(
            onDismissRequest = { staffToArchive = null },
            title = { Text("إزالة الموظف من الهيكل الإداري", color = UrgentRed, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "هل أنت متأكد من إزالة الموظف «${staff.holderName}»؟ سيتم إيقاف صلاحياته وإزالته منطقياً من الهيكل مع الاحتفاظ بسجل عملياته التاريخية.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.archiveStaffMember(staff.id, onSuccess = { staffToArchive = null })
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UrgentRed)
                ) {
                    Text("تأكيد الإزالة")
                }
            },
            dismissButton = {
                TextButton(onClick = { staffToArchive = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Dialog: Add / Edit Job Title
    if (showAddJobTitleDialog || jobTitleToEdit != null) {
        JobTitleEditDialog(
            initialItem = jobTitleToEdit,
            onDismiss = {
                showAddJobTitleDialog = false
                jobTitleToEdit = null
            },
            onSave = { item ->
                viewModel.saveJobTitle(
                    jobTitle = item,
                    onSuccess = {
                        showAddJobTitleDialog = false
                        jobTitleToEdit = null
                    }
                )
            }
        )
    }

    // Dialog: Delete Job Title Confirmation
    jobTitleToDelete?.let { titleItem ->
        val assignedStaffCount = uiState.staffRoles.count {
            (it.title == titleItem.name || it.jobTitleId == titleItem.id) && !it.isArchived
        }
        AlertDialog(
            onDismissRequest = { jobTitleToDelete = null },
            title = {
                Text(
                    text = if (assignedStaffCount > 0) "تعذر حذف المسمى الوظيفي" else "حذف المسمى الوظيفي",
                    color = if (assignedStaffCount > 0) AmberPendingText else UrgentRed,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                if (assignedStaffCount > 0) {
                    Text("المسمى «${titleItem.name}» مرتبط حالياً بـ $assignedStaffCount من الموظفين المسجلين. يرجى تعديل وإعادة إسناد هؤلاء الموظفين إلى مسمى آخر أولاً قبل الحذف.")
                } else {
                    Text("هل أنت متأكد من حذف المسمى الوظيفي «${titleItem.name}» نهائياً من قاعدة البيانات؟")
                }
            },
            confirmButton = {
                if (assignedStaffCount == 0) {
                    Button(
                        onClick = {
                            viewModel.deleteJobTitle(titleItem.id, onSuccess = { jobTitleToDelete = null })
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = UrgentRed)
                    ) {
                        Text("حذف نهائي")
                    }
                } else {
                    Button(onClick = { jobTitleToDelete = null }) {
                        Text("حسناً، فهمت")
                    }
                }
            },
            dismissButton = {
                if (assignedStaffCount == 0) {
                    TextButton(onClick = { jobTitleToDelete = null }) {
                        Text("إلغاء")
                    }
                }
            }
        )
    }
}

@Composable
fun EnhancedStaffRoleCard(
    staff: StaffRole,
    isViewerOwner: Boolean,
    currentUserId: String,
    onEdit: () -> Unit,
    onToggleSuspension: () -> Unit,
    onLinkUid: () -> Unit,
    onArchive: () -> Unit,
    onSendReset: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, if (staff.isActive && !staff.isPendingActivation) CardBorder else UrgentRed.copy(alpha = 0.4f)),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            // Header Row: Name & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = staff.holderName.ifBlank { "موظف بدون اسم" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    Text(
                        text = "المسمى: ${staff.title.ifBlank { "غير محدد" }} • الدور: ${staff.displayRoleArabic}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                StatusTag(
                    text = when {
                        staff.isPendingActivation -> "بانتظار التفعيل"
                        staff.isSuspended -> "موقوف مؤقتاً"
                        staff.isActive -> "نشط ومفعل"
                        else -> "غير نشط"
                    },
                    color = when {
                        staff.isPendingActivation -> AmberPendingText
                        staff.isSuspended -> UrgentRedText
                        staff.isActive -> SuccessGreenText
                        else -> TextMuted
                    },
                    backgroundColor = when {
                        staff.isPendingActivation -> AmberPendingContainer
                        staff.isSuspended -> UrgentRedContainer
                        staff.isActive -> SuccessGreenContainer
                        else -> CardBorder
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Email and linked UID
            if (staff.email.isNotBlank()) {
                Text(
                    text = "البريد الرسمي: ${staff.email}",
                    style = MaterialTheme.typography.bodySmall,
                    color = NavyDark,
                    fontWeight = FontWeight.Medium
                )
            }

            Text(
                text = "القسم الرئيسي: ${staff.department}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            if (staff.assignedDepartments.isNotEmpty()) {
                Text(
                    text = "أقسام إضافية: ${staff.assignedDepartments.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueInfoText
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (staff.linkedUid.isNotBlank()) "UID: ${staff.linkedUid.take(12)}..." else "معرّف الدعوة: ${staff.id.take(12)}...",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (staff.isTotpEnrolled) {
                    Surface(color = SuccessGreenContainer, shape = RoundedCornerShape(4.dp)) {
                        Text("TOTP مفعل", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }

            // Admin Action Buttons
            if (isViewerOwner && staff.id != currentUserId && !staff.isOwner) {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onEdit,
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل", style = MaterialTheme.typography.labelSmall)
                    }

                    if (staff.isPendingActivation) {
                        Button(
                            onClick = onLinkUid,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(14.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("ربط بـ UID", style = MaterialTheme.typography.labelSmall)
                        }
                    } else {
                        OutlinedButton(
                            onClick = onToggleSuspension,
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = if (staff.isActive) UrgentRedText else SuccessGreenText
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text(
                                if (staff.isActive) "إيقاف مؤقت" else "إعادة تفعيل",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = onArchive,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "إزالة من الهيكل", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun JobTitleCard(
    titleItem: JobTitleItem,
    assignedStaffCount: Int,
    isOwner: Boolean,
    onEdit: () -> Unit,
    onToggleActive: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, if (titleItem.isActive) CardBorder else UrgentRed.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = titleItem.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    Text(
                        text = titleItem.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                StatusTag(
                    text = if (titleItem.isActive) "مسمى نشط" else "موقف مؤقتاً",
                    color = if (titleItem.isActive) SuccessGreenText else UrgentRedText,
                    backgroundColor = if (titleItem.isActive) SuccessGreenContainer else UrgentRedContainer
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "الدور الافتراضي: ${titleItem.defaultRole} • الكوادر المسندة إليه: $assignedStaffCount موظف",
                style = MaterialTheme.typography.labelSmall,
                color = GoldDark,
                fontWeight = FontWeight.SemiBold
            )

            if (titleItem.allowedDepartments.isNotEmpty()) {
                Text(
                    text = "الأقسام المتاحة: ${titleItem.allowedDepartments.joinToString(" • ")}",
                    style = MaterialTheme.typography.labelSmall,
                    color = BlueInfoText
                )
            }

            if (isOwner && titleItem.defaultRole != "OWNER") {
                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل المسمى", style = MaterialTheme.typography.labelSmall)
                    }

                    TextButton(onClick = onToggleActive) {
                        Text(
                            text = if (titleItem.isActive) "إيقاف مؤقت" else "تفعيل المسمى",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (titleItem.isActive) UrgentRedText else SuccessGreenText
                        )
                    }

                    TextButton(onClick = onDelete) {
                        Icon(Icons.Default.Delete, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("حذف", style = MaterialTheme.typography.labelSmall, color = UrgentRedText)
                    }
                }
            }
        }
    }
}

@Composable
fun CreateStaffInvitationDialog(
    jobTitles: List<JobTitleItem>,
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, email: String, titleName: String, titleId: String, role: String, primaryDept: String, assignedDepts: List<String>, perms: List<String>) -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var selectedJobTitle by remember { mutableStateOf(jobTitles.firstOrNull() ?: DefaultJobTitles.list.first()) }
    var selectedRole by remember(selectedJobTitle) { mutableStateOf(selectedJobTitle.defaultRole) }
    var primaryDept by remember(selectedJobTitle) {
        mutableStateOf(selectedJobTitle.allowedDepartments.firstOrNull() ?: OfficialDepartments.EXECUTIVE_OFFICE)
    }
    var assignedDepts by remember(selectedJobTitle) {
        mutableStateOf(selectedJobTitle.allowedDepartments)
    }

    val availablePermissions = listOf(
        "MANAGE_COMPLAINTS" to "إدارة الشكاوى والاستغاثات",
        "MANAGE_NEWS" to "تحرير وإدارة الأخبار",
        "MANAGE_COURSES" to "إدارة الدورات والشهادات",
        "MANAGE_CONSULTATIONS" to "إدارة طلبات الاستشارة",
        "MANAGE_ADVERTISING" to "إدارة الإعلانات والرعايات",
        "MANAGE_OFFICE" to "إدارة المهام والمواعيد"
    )
    var selectedPermissions by remember(selectedJobTitle) {
        mutableStateOf(selectedJobTitle.defaultPermissions.toSet())
    }

    Dialog(onDismissRequest = { if (!isSubmitting) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.2.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            LazyColumn(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(
                        text = "إصدار دعوة موظف رسمي جديد",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تسجيل ملف الموظف بحالة انتظار التفعيل؛ ويتم ربطه تلقائياً بـ UID عند تسجيل دخوله بالبريد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }

                if (!errorMessage.isNullOrBlank()) {
                    item {
                        Surface(
                            color = UrgentRedContainer,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = errorMessage,
                                color = UrgentRedText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Full Name
                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("الاسم الكامل للموظف *") },
                        placeholder = { Text("مثال: أ. أحمد مصطفى إبراهيم") },
                        modifier = Modifier.fillMaxWidth().testTag("input_staff_fullname"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )
                }

                // Official Email
                item {
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد الإلكتروني الرسمي *") },
                        placeholder = { Text("employee@domain.com") },
                        modifier = Modifier.fillMaxWidth().testTag("input_staff_email"),
                        singleLine = true,
                        enabled = !isSubmitting
                    )
                }

                // Job Title Dropdown / Selector
                item {
                    Text("المسمى الوظيفي المعتمد:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        items(jobTitles) { titleItem ->
                            FilterChip(
                                selected = selectedJobTitle.id == titleItem.id,
                                onClick = {
                                    selectedJobTitle = titleItem
                                    selectedRole = titleItem.defaultRole
                                    primaryDept = titleItem.allowedDepartments.firstOrNull() ?: OfficialDepartments.EXECUTIVE_OFFICE
                                    assignedDepts = titleItem.allowedDepartments
                                    selectedPermissions = titleItem.defaultPermissions.toSet()
                                },
                                label = { Text(titleItem.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Primary Department
                item {
                    Text("القسم الرئيسي التابع له:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        items(OfficialDepartments.list) { dept ->
                            FilterChip(
                                selected = primaryDept == dept,
                                onClick = { primaryDept = dept },
                                label = { Text(dept, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // Granular Permissions
                item {
                    Text("الصلاحيات الإدارية المسندة:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        availablePermissions.forEach { (permKey, permLabel) ->
                            val isChecked = selectedPermissions.contains(permKey)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedPermissions = if (checked) selectedPermissions + permKey else selectedPermissions - permKey
                                    }
                                )
                                Text(permLabel, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                // Action Buttons
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            enabled = !isSubmitting
                        ) {
                            Text("إلغاء")
                        }

                        Button(
                            onClick = {
                                onConfirm(
                                    fullName.trim(),
                                    email.trim(),
                                    selectedJobTitle.name,
                                    selectedJobTitle.id,
                                    selectedRole,
                                    primaryDept,
                                    assignedDepts,
                                    selectedPermissions.toList()
                                )
                            },
                            enabled = !isSubmitting && fullName.isNotBlank() && email.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            modifier = Modifier.weight(1.5f).testTag("btn_confirm_send_invitation")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = GoldPrimary, strokeWidth = 2.dp)
                            } else {
                                Text("إصدار الدعوة وحفظ السجل")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EditStaffDetailsDialog(
    staff: StaffRole,
    jobTitles: List<JobTitleItem>,
    onDismiss: () -> Unit,
    onConfirm: (StaffRole) -> Unit
) {
    var fullName by remember { mutableStateOf(staff.holderName) }
    var selectedJobTitleName by remember { mutableStateOf(staff.title) }
    var selectedRole by remember { mutableStateOf(staff.role) }
    var primaryDept by remember { mutableStateOf(staff.department) }
    var assignedDepts by remember { mutableStateOf(staff.assignedDepartments) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.2.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            LazyColumn(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text("تعديل بيانات ورتبة الموظف", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                    Text("البريد: ${staff.email}", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                }

                item {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("الاسم الكامل") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                item {
                    Text("المسمى الوظيفي:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(jobTitles) { titleItem ->
                            FilterChip(
                                selected = selectedJobTitleName == titleItem.name,
                                onClick = {
                                    selectedJobTitleName = titleItem.name
                                    selectedRole = titleItem.defaultRole
                                },
                                label = { Text(titleItem.name, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                item {
                    Text("القسم الرئيسي:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(OfficialDepartments.list) { dept ->
                            FilterChip(
                                selected = primaryDept == dept,
                                onClick = { primaryDept = dept },
                                label = { Text(dept, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                val updated = staff.copy(
                                    holderName = fullName.trim(),
                                    title = selectedJobTitleName,
                                    role = selectedRole,
                                    department = primaryDept,
                                    assignedDepartments = assignedDepts
                                )
                                onConfirm(updated)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Text("حفظ التعديلات")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LinkUidDialog(
    staff: StaffRole,
    onDismiss: () -> Unit,
    onConfirm: (realUid: String) -> Unit
) {
    var realUid by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ربط يدوي بـ Firebase UID", color = NavyDeep, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "أدخل الـ UID الخاص بحساب الموظف (${staff.holderName} - ${staff.email}) المسجل في Firebase Auth لربطه وتفعيله فورياً:",
                    style = MaterialTheme.typography.bodySmall
                )
                OutlinedTextField(
                    value = realUid,
                    onValueChange = { realUid = it },
                    label = { Text("Firebase User UID *") },
                    placeholder = { Text("مثال: CNafwbZtPpNLNpIbHe...") },
                    modifier = Modifier.fillMaxWidth().testTag("input_link_real_uid"),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (realUid.isNotBlank()) onConfirm(realUid.trim()) },
                enabled = realUid.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = GoldDark)
            ) {
                Text("تأكيد الربط والتفعيل")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("إلغاء") }
        }
    )
}

@Composable
fun JobTitleEditDialog(
    initialItem: JobTitleItem?,
    onDismiss: () -> Unit,
    onSave: (JobTitleItem) -> Unit
) {
    var name by remember { mutableStateOf(initialItem?.name ?: "") }
    var description by remember { mutableStateOf(initialItem?.description ?: "") }
    var defaultRole by remember { mutableStateOf(initialItem?.defaultRole ?: "EDITOR") }
    var selectedDepts by remember { mutableStateOf(initialItem?.allowedDepartments?.toSet() ?: setOf(OfficialDepartments.EXECUTIVE_OFFICE)) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.2.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp)
        ) {
            LazyColumn(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item {
                    Text(
                        text = if (initialItem == null) "إضافة مسمى وظيفي جديد" else "تعديل المسمى الوظيفي",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                }

                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("اسم المسمى الوظيفي *") },
                        placeholder = { Text("مثال: مدير تحرير، مستشار إداري، سكرتير عام") },
                        modifier = Modifier.fillMaxWidth().testTag("input_job_title_name"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text("وصف المهام والاختصاص") },
                        placeholder = { Text("نبذة عن مهام صاحب هذا المسمى") },
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 3
                    )
                }

                item {
                    Text("الدور الإداري المخصص للمسمى:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    val roles = listOf("SECRETARY", "DEPARTMENT_MANAGER", "EDITORIAL_MANAGER", "EDITOR")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(roles) { r ->
                            FilterChip(
                                selected = defaultRole == r,
                                onClick = { defaultRole = r },
                                label = { Text(r, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                item {
                    Text("الأقسام المصرح له بالعمل فيها:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        OfficialDepartments.list.forEach { dept ->
                            val isChecked = selectedDepts.contains(dept)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedDepts = if (checked) selectedDepts + dept else selectedDepts - dept
                                    }
                                )
                                Text(dept, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }

                item {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                val item = JobTitleItem(
                                    id = initialItem?.id ?: "title_${System.currentTimeMillis()}",
                                    name = name.trim(),
                                    description = description.trim(),
                                    defaultRole = defaultRole,
                                    allowedDepartments = selectedDepts.toList(),
                                    isActive = initialItem?.isActive ?: true
                                )
                                onSave(item)
                            },
                            enabled = name.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            modifier = Modifier.weight(1.2f).testTag("btn_save_job_title")
                        ) {
                            Text("حفظ المسمى")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StaffSummaryPill(label: String, value: String) {
    Surface(
        color = NavySurface.copy(alpha = 0.85f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, style = MaterialTheme.typography.titleMedium, color = GoldLight, fontWeight = FontWeight.Bold)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = WhiteSurface.copy(alpha = 0.85f))
        }
    }
}

