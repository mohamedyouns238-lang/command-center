package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.DailyNote
import com.example.model.OfficialDepartments
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

@Composable
fun DailyNotesScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }
    var noteToEdit by remember { mutableStateOf<DailyNote?>(null) }
    var selectedFilter by remember { mutableStateOf("ALL") } // ALL, PINNED, REMINDERS, OWNER_ONLY, DEPT, COMPLETED
    var searchQuery by remember { mutableStateOf("") }

    val isOwner = uiState.isCurrentStaffOwner

    // Strict OWNER-only privacy gate: guests and non-owner staff have zero access to daily_notes
    if (!isOwner) {
        Scaffold(
            modifier = modifier.fillMaxSize().testTag("daily_notes_access_denied"),
            topBar = {
                OfficialTopBar(
                    title = "المفكرة الخاصة بالمالك",
                    subtitle = "وصول مقيد بصلاحية المالك فقط",
                    showBackButton = true,
                    onBackClick = { viewModel.navigateBack() }
                )
            }
        ) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.5.dp, UrgentRed.copy(alpha = 0.5f)),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = "وصول محظور",
                            tint = UrgentRed,
                            modifier = Modifier.size(48.dp)
                        )
                        Text(
                            text = "هذا القسم مخصص لحساب المالك فقط",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MshDeepBurgundy
                        )
                        Text(
                            text = "حمايةً لخصوصية بيانات وملاحظات المالك، لا يُسمح للزوار أو الموظفين بالاطلاع على المفكرة الخاصة أو تعديلها.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextPrimary
                        )
                        Button(
                            onClick = { viewModel.navigateBack() },
                            colors = ButtonDefaults.buttonColors(containerColor = MshRoyalBurgundy, contentColor = PureWhite),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("btn_daily_notes_denied_back")
                        ) {
                            Text("العودة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    // Owner sees all owned daily notes
    val accessibleNotes = remember(uiState.dailyNotesList) {
        uiState.dailyNotesList
    }

    // Apply search and filter with pinned notes prioritized at top
    val filteredNotes = remember(accessibleNotes, selectedFilter, searchQuery) {
        val filtered = accessibleNotes.filter { note ->
            val matchesFilter = when (selectedFilter) {
                "PINNED" -> note.isPinned
                "REMINDERS" -> note.hasReminder || note.reminderDate.isNotBlank()
                "OWNER_ONLY" -> note.privacyLevel == "OWNER_ONLY"
                "DEPT" -> note.privacyLevel == "DEPARTMENT"
                "COMPLETED" -> note.isCompleted
                "ACTIVE" -> !note.isCompleted
                else -> true
            }
            val matchesSearch = if (searchQuery.isBlank()) true else {
                note.title.contains(searchQuery, ignoreCase = true) ||
                        note.content.contains(searchQuery, ignoreCase = true) ||
                        note.category.contains(searchQuery, ignoreCase = true) ||
                        note.department.contains(searchQuery, ignoreCase = true) ||
                        note.assignedToName.contains(searchQuery, ignoreCase = true)
            }
            matchesFilter && matchesSearch
        }
        filtered.sortedWith(compareByDescending<DailyNote> { it.isPinned }.thenByDescending { it.createdAt })
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            OfficialTopBar(
                title = "ملاحظاتي اليومية الشخصية",
                subtitle = "سجل التدوين السري ومتابعة الأفكار والتكليفات بخصوصية تامة",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = GoldPrimary,
                contentColor = NavyDeep,
                modifier = Modifier.testTag("fab_add_daily_note")
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة ملاحظة جديدة")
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
            // Header Stats Banner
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.NoteAlt,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "منظومة التدوين والملاحظات السرية",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            StatusTag(
                                text = if (isOwner) "صلاحية مالك (سري وخاص)" else "صلاحية كادر إداري",
                                color = GoldPrimary,
                                backgroundColor = NavyMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            NoteStatItem("إجمالي الملاحظات", "${accessibleNotes.size}")
                            NoteStatItem("خاصة بي", "${accessibleNotes.count { it.privacyLevel == "OWNER_ONLY" }}")
                            NoteStatItem("المثبتة", "${accessibleNotes.count { it.isPinned }}")
                            NoteStatItem("بتذكير", "${accessibleNotes.count { it.hasReminder || it.reminderDate.isNotBlank() }}")
                        }
                    }
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_search_daily_notes"),
                    placeholder = { Text("بحث في الملاحظات أو التصنيفات أو التكليفات...", style = MaterialTheme.typography.bodyMedium) },
                    leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null, tint = NavyDeep) },
                    trailingIcon = {
                        if (searchQuery.isNotBlank()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = NavyDeep,
                        unfocusedBorderColor = CardBorder,
                        focusedContainerColor = WhiteSurface,
                        unfocusedContainerColor = WhiteSurface
                    ),
                    singleLine = true
                )
            }

            // Filter Chips Row
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    item {
                        FilterChip(
                            selected = selectedFilter == "ALL",
                            onClick = { selectedFilter = "ALL" },
                            label = { Text("الكل (${accessibleNotes.size})") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedFilter == "PINNED",
                            onClick = { selectedFilter = "PINNED" },
                            label = { Text("المثبتة (${accessibleNotes.count { it.isPinned }})") },
                            leadingIcon = { Icon(imageVector = Icons.Default.PushPin, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedFilter == "REMINDERS",
                            onClick = { selectedFilter = "REMINDERS" },
                            label = { Text("تذكيرات (${accessibleNotes.count { it.hasReminder || it.reminderDate.isNotBlank() }})") },
                            leadingIcon = { Icon(imageVector = Icons.Default.Alarm, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        )
                    }
                    if (isOwner) {
                        item {
                            FilterChip(
                                selected = selectedFilter == "OWNER_ONLY",
                                onClick = { selectedFilter = "OWNER_ONLY" },
                                label = { Text("خاص بالمالك (${accessibleNotes.count { it.privacyLevel == "OWNER_ONLY" }})") }
                            )
                        }
                    }
                    item {
                        FilterChip(
                            selected = selectedFilter == "DEPT",
                            onClick = { selectedFilter = "DEPT" },
                            label = { Text("ملاحظات الأقسام") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedFilter == "COMPLETED",
                            onClick = { selectedFilter = "COMPLETED" },
                            label = { Text("المكتملة (${accessibleNotes.count { it.isCompleted }})") }
                        )
                    }
                }
            }

            // Notes List
            if (filteredNotes.isEmpty()) {
                item {
                    EmptyStateCard(
                        message = "لا توجد ملاحظات يومية مطابقة ضمن الفلتر أو كلمة البحث المحددة. يمكنك الضغط على (+) لإضافة ملاحظة جديدة."
                    )
                }
            } else {
                items(filteredNotes, key = { it.id }) { note ->
                    DailyNoteCard(
                        note = note,
                        isOwner = isOwner,
                        onTogglePin = { viewModel.toggleDailyNotePin(note.id, !note.isPinned) },
                        onToggleCompleted = { viewModel.toggleDailyNoteCompleted(note.id) },
                        onEdit = { noteToEdit = note },
                        onDelete = { viewModel.deleteDailyNote(note.id) }
                    )
                }
            }
        }
    }

    if (showAddDialog) {
        AddDailyNoteDialog(
            isSubmitting = uiState.isSavingDailyNote,
            errorMessage = uiState.dailyNoteError,
            isOwner = isOwner,
            onDismiss = { showAddDialog = false },
            onConfirm = { title, content, privacy, dept, assignedTo, priority, category, remDate, remTime ->
                viewModel.createDailyNote(
                    title = title,
                    content = content,
                    privacyLevel = privacy,
                    department = dept,
                    assignedToName = assignedTo,
                    priority = priority,
                    category = category,
                    reminderDate = remDate,
                    reminderTime = remTime,
                    onSuccess = { showAddDialog = false }
                )
            }
        )
    }

    if (noteToEdit != null) {
        EditDailyNoteDialog(
            note = noteToEdit!!,
            isSubmitting = uiState.isSavingDailyNote,
            errorMessage = uiState.dailyNoteError,
            isOwner = isOwner,
            onDismiss = { noteToEdit = null },
            onConfirm = { updated ->
                viewModel.updateDailyNote(updated) {
                    noteToEdit = null
                }
            }
        )
    }
}

@Composable
fun NoteStatItem(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, style = MaterialTheme.typography.titleMedium, color = GoldPrimary, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall, color = TextOnDarkSecondary)
    }
}

@Composable
fun DailyNoteCard(
    note: DailyNote,
    isOwner: Boolean,
    onTogglePin: () -> Unit,
    onToggleCompleted: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val priorityColor = when (note.priority) {
        "عاجل" -> UrgentRedText
        "متوسط" -> AmberPendingText
        else -> BlueInfoText
    }

    val privacyColor = when (note.privacyLevel) {
        "OWNER_ONLY" -> UrgentRedText
        "EMPLOYEE" -> GoldDark
        else -> NavyDeep
    }

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (note.isCompleted) WhiteSurfaceVariant.copy(alpha = 0.6f) else WhiteSurface,
        border = BorderStroke(
            if (note.isPinned) 1.6.dp else 1.2.dp,
            if (note.isPinned) GoldPrimary else if (note.priority == "عاجل" && !note.isCompleted) UrgentRedText.copy(alpha = 0.6f) else CardBorder
        ),
        shadowElevation = if (note.isPinned) 3.dp else if (note.isCompleted) 0.dp else 1.dp,
        modifier = Modifier.fillMaxWidth().testTag("card_daily_note_${note.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Header Row: Badges and Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (note.isPinned) {
                        Surface(
                            color = GoldPrimary.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Icon(imageVector = Icons.Default.PushPin, contentDescription = null, tint = GoldDark, modifier = Modifier.size(12.dp))
                                Text("مثبتة", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    StatusTag(
                        text = note.priority,
                        color = priorityColor,
                        backgroundColor = priorityColor.copy(alpha = 0.12f)
                    )

                    Surface(
                        color = privacyColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = note.privacyLevelArabic,
                            style = MaterialTheme.typography.labelSmall,
                            color = privacyColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    if (note.category.isNotBlank() && note.category != "عام") {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = note.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onTogglePin,
                        modifier = Modifier.size(30.dp).testTag("btn_pin_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = if (note.isPinned) Icons.Default.PushPin else Icons.Outlined.PushPin,
                            contentDescription = if (note.isPinned) "إلغاء التثبيت" else "تثبيت الملاحظة",
                            tint = if (note.isPinned) GoldDark else TextMuted,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(30.dp).testTag("btn_edit_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "تعديل الملاحظة",
                            tint = NavyMedium,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Checkbox(
                        checked = note.isCompleted,
                        onCheckedChange = { onToggleCompleted() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = SuccessGreenText,
                            uncheckedColor = CardBorder
                        ),
                        modifier = Modifier.testTag("chk_note_${note.id}")
                    )

                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(30.dp).testTag("btn_delete_note_${note.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = "حذف الملاحظة",
                            tint = UrgentRedText.copy(alpha = 0.8f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Title
            Text(
                text = note.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (note.isCompleted) TextMuted else NavyDeep,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(6.dp))

            // Content
            Text(
                text = note.content,
                style = MaterialTheme.typography.bodyMedium,
                color = if (note.isCompleted) TextMuted else TextPrimary,
                lineHeight = 22.sp
            )

            // Reminder Banner if set
            if (note.hasReminder || note.reminderDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = GoldContainer.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Alarm, contentDescription = null, tint = GoldDark, modifier = Modifier.size(15.dp))
                        Text(
                            text = "موعد التذكير: ${note.reminderDate} ${note.reminderTime}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyDeep,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))

            Spacer(modifier = Modifier.height(8.dp))

            // Footer metadata
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Schedule, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Text(text = note.createdAt, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    if (note.updatedAt.isNotBlank() && note.updatedAt != note.createdAt) {
                        Text(text = "• معدلة", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                    }
                }

                if (note.assignedToName.isNotBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Person, contentDescription = null, tint = GoldDark, modifier = Modifier.size(14.dp))
                        Text(text = note.assignedToName, style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
fun AddDailyNoteDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (title: String, content: String, privacy: String, dept: String, assignedTo: String, priority: String, category: String, remDate: String, remTime: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var privacy by remember { mutableStateOf("OWNER_ONLY") } // Default: OWNER_ONLY as strictly requested
    var department by remember { mutableStateOf(OfficialDepartments.EXECUTIVE_OFFICE) }
    var assignedTo by remember { mutableStateOf("") }
    var priority by remember { mutableStateOf("متوسط") }
    var category by remember { mutableStateOf("عام") }
    var reminderDate by remember { mutableStateOf("") }
    var reminderTime by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, tint = GoldDark)
                Text("تدوين ملاحظة يومية جديدة", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = UrgentRedContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = UrgentRedText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الملاحظة") },
                    placeholder = { Text("مثال: توجيه بخصوص جلسات التحكيم") },
                    modifier = Modifier.fillMaxWidth().testTag("input_note_title"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("تفاصيل الملاحظة (نص مفتوح)") },
                    modifier = Modifier.fillMaxWidth().height(110.dp).testTag("input_note_content"),
                    maxLines = 6
                )

                // Privacy level options - Default OWNER_ONLY
                Text("مستوى الخصوصية والمشاركة:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOwner) {
                        FilterChip(
                            selected = privacy == "OWNER_ONLY",
                            onClick = { privacy = "OWNER_ONLY" },
                            label = { Text("خاصة بي فقط (سري)", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    FilterChip(
                        selected = privacy == "DEPARTMENT",
                        onClick = { privacy = "DEPARTMENT" },
                        label = { Text("مشاركة مع قسم", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = privacy == "EMPLOYEE",
                        onClick = { privacy = "EMPLOYEE" },
                        label = { Text("مشاركة مع موظف", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                // Department selection when not OWNER_ONLY
                if (privacy != "OWNER_ONLY") {
                    Text("القسم الموجه إليه التكليف:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(OfficialDepartments.list) { dept ->
                            FilterChip(
                                selected = department == dept,
                                onClick = { department = dept },
                                label = { Text(dept, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                if (privacy == "EMPLOYEE") {
                    OutlinedTextField(
                        value = assignedTo,
                        onValueChange = { assignedTo = it },
                        label = { Text("اسم الموظف أو بريده المعتمد") },
                        modifier = Modifier.fillMaxWidth().testTag("input_note_assignee"),
                        singleLine = true
                    )
                }

                // Category selection
                Text("التصنيف:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(listOf("عام", "توجيهات", "إعلام", "إداري", "اجتماعات", "شخصي")) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Priority
                Text("درجة الأهمية:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("عاجل", "متوسط", "عادي").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Reminder Date & Time
                Text("إضافة تذكير (اختياري):", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = reminderDate,
                        onValueChange = { reminderDate = it },
                        label = { Text("تاريخ التذكير") },
                        placeholder = { Text("مثال: 15 نوفمبر") },
                        modifier = Modifier.weight(1f).testTag("input_note_rem_date"),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("وقت التذكير") },
                        placeholder = { Text("11:00 ص") },
                        modifier = Modifier.weight(1f).testTag("input_note_rem_time"),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, content, privacy, department, assignedTo, priority, category, reminderDate, reminderTime) },
                enabled = !isSubmitting && title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("btn_confirm_add_note")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = GoldPrimary)
                } else {
                    Text("حفظ الملاحظة")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun EditDailyNoteDialog(
    note: DailyNote,
    isSubmitting: Boolean,
    errorMessage: String?,
    isOwner: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (DailyNote) -> Unit
) {
    var title by remember { mutableStateOf(note.title) }
    var content by remember { mutableStateOf(note.content) }
    var privacy by remember { mutableStateOf(note.privacyLevel) }
    var department by remember { mutableStateOf(note.department) }
    var assignedTo by remember { mutableStateOf(note.assignedToName) }
    var priority by remember { mutableStateOf(note.priority) }
    var category by remember { mutableStateOf(note.category) }
    var reminderDate by remember { mutableStateOf(note.reminderDate) }
    var reminderTime by remember { mutableStateOf(note.reminderTime) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = null, tint = GoldDark)
                Text("تعديل الملاحظة اليومية", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (errorMessage != null) {
                    Surface(
                        color = UrgentRedContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errorMessage,
                            color = UrgentRedText,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الملاحظة") },
                    modifier = Modifier.fillMaxWidth().testTag("edit_input_note_title"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text("تفاصيل الملاحظة") },
                    modifier = Modifier.fillMaxWidth().height(110.dp).testTag("edit_input_note_content"),
                    maxLines = 6
                )

                Text("مستوى الخصوصية والمشاركة:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isOwner) {
                        FilterChip(
                            selected = privacy == "OWNER_ONLY",
                            onClick = { privacy = "OWNER_ONLY" },
                            label = { Text("خاصة بي فقط", style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    FilterChip(
                        selected = privacy == "DEPARTMENT",
                        onClick = { privacy = "DEPARTMENT" },
                        label = { Text("مشاركة مع قسم", style = MaterialTheme.typography.labelSmall) }
                    )
                    FilterChip(
                        selected = privacy == "EMPLOYEE",
                        onClick = { privacy = "EMPLOYEE" },
                        label = { Text("مشاركة مع موظف", style = MaterialTheme.typography.labelSmall) }
                    )
                }

                if (privacy != "OWNER_ONLY") {
                    Text("القسم الموجه إليه التكليف:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        items(OfficialDepartments.list) { dept ->
                            FilterChip(
                                selected = department == dept,
                                onClick = { department = dept },
                                label = { Text(dept, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                if (privacy == "EMPLOYEE") {
                    OutlinedTextField(
                        value = assignedTo,
                        onValueChange = { assignedTo = it },
                        label = { Text("اسم الموظف المكلف") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }

                // Category
                Text("التصنيف:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(listOf("عام", "توجيهات", "إعلام", "إداري", "اجتماعات", "شخصي")) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Priority
                Text("درجة الأهمية:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("عاجل", "متوسط", "عادي").forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                // Reminders
                Text("موعد التذكير:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = reminderDate,
                        onValueChange = { reminderDate = it },
                        label = { Text("تاريخ التذكير") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = reminderTime,
                        onValueChange = { reminderTime = it },
                        label = { Text("الوقت") },
                        modifier = Modifier.weight(1f),
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        note.copy(
                            title = title.trim(),
                            content = content.trim(),
                            privacyLevel = privacy,
                            department = department,
                            assignedToName = assignedTo.trim(),
                            priority = priority,
                            category = category,
                            reminderDate = reminderDate.trim(),
                            reminderTime = reminderTime.trim(),
                            hasReminder = reminderDate.isNotBlank() || reminderTime.isNotBlank()
                        )
                    )
                },
                enabled = !isSubmitting && title.isNotBlank() && content.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("btn_confirm_edit_note")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = GoldPrimary)
                } else {
                    Text("حفظ التعديلات")
                }
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("إلغاء")
            }
        }
    )
}
