package com.example.ui.screens

import android.content.Intent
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.OfficialDocument
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

data class GlobalSearchResult(
    val section: String,
    val title: String,
    val subtitle: String,
    val snippet: String,
    val date: String,
    val icon: ImageVector,
    val color: Color,
    val targetDestination: AppDestination? = null
)

@Composable
fun DocumentsAndSearchScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    initialTab: Int = 0, // 0 = مركز الوثائق والمراسلات, 1 = محرك البحث الشامل
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialTab) }

    // Documents State
    var docCategoryFilter by remember { mutableStateOf("الكل") }
    var docSearchQuery by remember { mutableStateOf("") }
    var showAddDocDialog by remember { mutableStateOf(false) }
    var selectedDocToView by remember { mutableStateOf<OfficialDocument?>(null) }

    // Search Engine State
    var globalQuery by remember { mutableStateOf(uiState.globalSearchQuery) }

    val docCategories = listOf("الكل", "خطاب رسمي", "قرار إداري", "محضر اجتماع", "عقد رسمي", "تقرير فني", "مذكرة داخلية")

    val filteredDocs = remember(uiState.officialDocuments, docCategoryFilter, docSearchQuery) {
        uiState.officialDocuments.filter { doc ->
            val matchesCategory = if (docCategoryFilter == "الكل") true else doc.category == docCategoryFilter
            val matchesQuery = if (docSearchQuery.isBlank()) true else {
                doc.title.contains(docSearchQuery, ignoreCase = true) ||
                    doc.referenceCode.contains(docSearchQuery, ignoreCase = true) ||
                    doc.department.contains(docSearchQuery, ignoreCase = true) ||
                    doc.notes.contains(docSearchQuery, ignoreCase = true)
            }
            matchesCategory && matchesQuery
        }
    }

    // Global Search Aggregation across 9 collections
    val searchResults = remember(globalQuery, uiState) {
        if (globalQuery.isBlank() || globalQuery.length < 2) emptyList<GlobalSearchResult>() else {
            val q = globalQuery.trim()
            val list = mutableListOf<GlobalSearchResult>()

            // 1. Tasks
            uiState.tasksList.filter { it.title.contains(q, true) || it.assignee.contains(q, true) || it.notes.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("المهام الإدارية", it.title, "المكلف: ${it.assignee} • الأولوية: ${it.priority}", it.notes, it.deadline, Icons.Default.CheckCircle, NavyDeep, AppDestination.OFFICE_MANAGEMENT))
            }

            // 2. Decisions
            uiState.decisionsList.filter { it.title.contains(q, true) || it.summary.contains(q, true) || it.decisionNumber.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("القرارات الرسمية", it.title, "رقم القرار: ${it.decisionNumber} • الحالة: ${it.status}", it.summary, it.date, Icons.Default.Gavel, GoldDark, AppDestination.OFFICE_MANAGEMENT))
            }

            // 3. Official Documents
            uiState.officialDocuments.filter { it.title.contains(q, true) || it.department.contains(q, true) || it.notes.contains(q, true) || it.referenceCode.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("الوثائق والمراسلات", it.title, "القيد: ${it.referenceCode} • الإدارة: ${it.department}", it.notes, it.dateIssued, Icons.Default.Description, NavyMedium, AppDestination.DOCUMENTS_MANAGEMENT))
            }

            // 4. CRM Directory
            uiState.crmContacts.filter { it.fullName.contains(q, true) || it.organization.contains(q, true) || it.phone.contains(q, true) || it.notes.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("دليل العلاقات CRM", it.fullName, "الجهة: ${it.organization} • الهاتف: ${it.phone}", it.notes, it.lastContactDate, Icons.Default.ContactPhone, GoldDark, AppDestination.CRM_DIRECTORY))
            }

            // 5. News & Statements
            uiState.newsList.filter { it.title.contains(q, true) || it.fullContent.contains(q, true) || it.category.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("الأرشيف الصحفي", it.title, "التصنيف: ${it.category}", it.summary.take(120), it.publishedDate, Icons.Default.Newspaper, BlueInfoText, AppDestination.NEWS_MANAGEMENT))
            }

            // 6. Projects & Initiatives
            uiState.projectsList.filter { it.name.contains(q, true) || it.description.contains(q, true) || it.manager.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("المشروعات والمبادرات", it.name, "الإشراف: ${it.manager} • الإنجاز: ${it.completionPercentage}%", it.description, it.startDate, Icons.Default.MilitaryTech, SuccessGreenText, AppDestination.OFFICE_MANAGEMENT))
            }

            // 7. Consultations
            uiState.submittedConsultations.filter { it.clientName.contains(q, true) || it.details.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("الاستشارات الإعلامية", it.clientName, "النوع: ${it.type.titleArabic} • الحالة: ${it.status}", it.details, it.createdAt, Icons.Default.RecordVoiceOver, GoldDark, AppDestination.UNIFIED_INBOX))
            }

            // 8. Complaints
            uiState.submittedComplaints.filter { it.citizenName.contains(q, true) || it.subject.contains(q, true) || it.details.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("شكاوى المواطنين", it.subject, "المواطن: ${it.citizenName} • المحافظة: ${it.governorate}", it.details, it.createdAt, Icons.Default.ContactSupport, UrgentRedText, AppDestination.UNIFIED_INBOX))
            }

            // 9. Notes
            uiState.dailyNotesList.filter { it.title.contains(q, true) || it.content.contains(q, true) }.forEach {
                list.add(GlobalSearchResult("الملاحظات اليومية", it.title, "الخصوصية: ${it.privacyLevel}", it.content.take(120), it.createdAt, Icons.Default.NoteAlt, AmberPendingText, AppDestination.DAILY_NOTES))
            }

            list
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
                                    text = if (activeTab == 0) "مركز الوثائق والمراسلات الرسمية" else "محرك البحث الشامل للمنظومة",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = if (activeTab == 0) "أرشفة الخطابات، الاتفاقيات، والتفويضات الإدارية" else "بحث لحظي عبر 9 قواعد بيانات وسجلات",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (activeTab == 0) {
                            Button(
                                onClick = { showAddDocDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_add_document")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("وثيقة جديدة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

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
                                Text("أرشيف الوثائق (${uiState.officialDocuments.size})", fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false)
                            }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = {
                                Text("محرك البحث الشامل", fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false)
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (activeTab == 0) {
            // DOCUMENTS REPOSITORY TAB
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Search and Category Chips
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = docSearchQuery,
                                onValueChange = { docSearchQuery = it },
                                placeholder = { Text("بحث برقم القيد أو الموضوع أو الجهة...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NavyDeep) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                docCategories.take(3).forEach { cat ->
                                    val isSelected = docCategoryFilter == cat
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { docCategoryFilter = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = NavyDeep,
                                            selectedLabelColor = WhiteSurface
                                        )
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                docCategories.drop(3).forEach { cat ->
                                    val isSelected = docCategoryFilter == cat
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { docCategoryFilter = cat },
                                        label = { Text(cat, style = MaterialTheme.typography.labelSmall) },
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

                // Documents Count
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "سجل الوثائق والمراسلات الصادرة والواردة (${filteredDocs.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "الدرجات: سري / معتمد / عام",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                if (filteredDocs.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                        ) {
                            Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Description, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("لا توجد وثائق مطابقة للبحث", style = MaterialTheme.typography.titleSmall, color = TextMuted)
                            }
                        }
                    }
                } else {
                    items(filteredDocs, key = { it.id }) { doc ->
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
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = GoldDark, modifier = Modifier.size(20.dp))
                                        Text(doc.category, style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                                    }
                                    StatusTag(
                                        text = doc.privacyScope,
                                        color = if (doc.privacyScope.contains("OWNER")) UrgentRedText else NavyDeep,
                                        backgroundColor = if (doc.privacyScope.contains("OWNER")) UrgentRedContainer else GoldContainer
                                    )
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(doc.title, style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)

                                Spacer(modifier = Modifier.height(4.dp))

                                Text("رقم القيد: ${doc.referenceCode} • التاريخ: ${doc.dateIssued}", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.SemiBold)

                                Text("الإدارة / الجهة: ${doc.department}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(doc.notes, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 3)

                                Spacer(modifier = Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        FilledTonalButton(
                                            onClick = { selectedDocToView = doc },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = NavyMedium, contentColor = GoldLight)
                                        ) {
                                            Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("استعراض الوثيقة", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }

                                        FilledTonalButton(
                                            onClick = {
                                                val shareText = "وثيقة رسمية صادرة من مركز القيادة والتواصل\nالعنوان: ${doc.title}\nرقم القيد: ${doc.referenceCode}\nالتاريخ: ${doc.dateIssued}\nالجهة: ${doc.department}\nملخص: ${doc.notes}"
                                                val intent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                }
                                                context.startActivity(Intent.createChooser(intent, "مشاركة الوثيقة الرسمية"))
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = GoldContainer, contentColor = OnGoldContainer)
                                        ) {
                                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("مشاركة", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                    }

                                    IconButton(
                                        onClick = { viewModel.deleteOfficialDocument(doc.id) },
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
        } else {
            // GLOBAL SEARCH ENGINE TAB
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Search Input Box
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.2.dp, GoldPrimary),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("محرك البحث الشامل للمكتب والمنظومة", style = MaterialTheme.typography.titleMedium, color = WhiteSurface, fontWeight = FontWeight.Bold)
                            Text("ابحث عن أي اسم أو قرار أو مهمة أو جهة أو رقم هاتف أو مقال عبر جميع الأقسام.", style = MaterialTheme.typography.bodySmall, color = GoldLight)

                            Spacer(modifier = Modifier.height(4.dp))

                            OutlinedTextField(
                                value = globalQuery,
                                onValueChange = {
                                    globalQuery = it
                                    viewModel.setGlobalSearchQuery(it)
                                },
                                placeholder = { Text("أدخل كلمة البحث (على الأقل حرفين)...") },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = GoldDark) },
                                trailingIcon = {
                                    if (globalQuery.isNotEmpty()) {
                                        IconButton(onClick = {
                                            globalQuery = ""
                                            viewModel.setGlobalSearchQuery("")
                                        }) {
                                            Icon(Icons.Default.Close, contentDescription = "مسح", tint = TextMuted)
                                        }
                                    }
                                },
                                colors = officialLightTextFieldColors(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }

                item {
                    if (globalQuery.isBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                        ) {
                            Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = NavyMedium, modifier = Modifier.size(54.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("محرك البحث جاهز للعمل", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("يقوم المحرك بالبحث في 9 مصادر: المهام، القرارات، الوثائق، دليل CRM، الأخبار، المبادرات، الاستشارات، الشكاوى، والملاحظات.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "نتائج البحث عن \"$globalQuery\" (${searchResults.size})",
                                style = MaterialTheme.typography.titleSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "بحث لحظي شامل",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldDark
                            )
                        }
                    }
                }

                if (globalQuery.isNotBlank() && searchResults.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
                        ) {
                            Column(modifier = Modifier.padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.SearchOff, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(48.dp))
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("لم يتم العثور على أي نتائج مطابقة", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("جرب استخدام كلمات بحث أخرى أو التأكد من صحة الحروف.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                            }
                        }
                    }
                } else if (globalQuery.isNotBlank()) {
                    items(searchResults) { result ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    result.targetDestination?.let { dest -> viewModel.navigateTo(dest) }
                                }
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(result.color.copy(alpha = 0.15f), RoundedCornerShape(10.dp)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(result.icon, contentDescription = null, tint = result.color, modifier = Modifier.size(22.dp))
                                }

                                Spacer(modifier = Modifier.width(12.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(result.section, style = MaterialTheme.typography.labelSmall, color = result.color, fontWeight = FontWeight.Bold)
                                        Text(result.date, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(result.title, style = MaterialTheme.typography.titleSmall, color = NavyDeep, fontWeight = FontWeight.Bold)

                                    if (result.subtitle.isNotBlank()) {
                                        Text(result.subtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }

                                    if (result.snippet.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(result.snippet, style = MaterialTheme.typography.bodySmall, color = TextPrimary, maxLines = 2)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Detail Dialog for Document
    selectedDocToView?.let { doc ->
        Dialog(onDismissRequest = { selectedDocToView = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth().padding(12.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("وثيقة رسمية معتمدة", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                        StatusTag(doc.privacyScope, color = UrgentRedText, backgroundColor = UrgentRedContainer)
                    }

                    HorizontalDivider(color = GoldPrimary.copy(alpha = 0.3f))

                    Text(doc.title, style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                    Text("رقم القيد: ${doc.referenceCode} • التاريخ: ${doc.dateIssued}", style = MaterialTheme.typography.labelSmall, color = GoldDark)
                    Text("الجهة الصادرة / الموجهة: ${doc.department}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                    Spacer(modifier = Modifier.height(4.dp))
                    Text("نص وموضوع الوثيقة:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = WhiteBackground,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(doc.notes, modifier = Modifier.padding(10.dp), style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(
                            onClick = { selectedDocToView = null },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                        ) {
                            Text("إغلاق", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }

    // Add Document Dialog
    if (showAddDocDialog) {
        AddOfficialDocumentDialog(
            onDismiss = { showAddDocDialog = false },
            onSave = { doc ->
                viewModel.addOfficialDocument(doc)
                showAddDocDialog = false
            }
        )
    }
}

@Composable
fun AddOfficialDocumentDialog(
    onDismiss: () -> Unit,
    onSave: (OfficialDocument) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("خطاب رسمي") }
    var recipient by remember { mutableStateOf("") }
    var referenceCode by remember { mutableStateOf("DOC-${System.currentTimeMillis() % 100000}/2026") }
    var summary by remember { mutableStateOf("") }
    var classification by remember { mutableStateOf("ALL") }
    var date by remember { mutableStateOf("2026-11-07") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val categories = listOf("خطاب رسمي", "قرار إداري", "محضر اجتماع", "عقد رسمي", "تقرير فني", "مذكرة داخلية")
    val classifications = listOf("ALL", "OWNER_ONLY", "EXECUTIVE_OFFICE", "DEPARTMENT")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إصدار وأرشفة وثيقة رسمية جديدة", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان وموضوع الوثيقة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = referenceCode,
                        onValueChange = { referenceCode = it },
                        label = { Text("رقم القيد / المرجع *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = recipient,
                        onValueChange = { recipient = it },
                        label = { Text("الجهة / الإدارة *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Classification selection
                Text("نطاق الخصوصية:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    classifications.forEach { c ->
                        FilterChip(
                            selected = classification == c,
                            onClick = { classification = c },
                            label = { Text(c, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = summary,
                    onValueChange = { summary = it },
                    label = { Text("ملخص ومحتوى الوثيقة *") },
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                if (errorMessage != null) {
                    Text(errorMessage!!, color = UrgentRedText, style = MaterialTheme.typography.bodySmall)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("إلغاء", color = TextMuted) }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (title.isBlank() || recipient.isBlank() || summary.isBlank()) {
                                errorMessage = "يرجى تعبئة العنوان والجهة ومحتوى الوثيقة."
                            } else {
                                onSave(
                                    OfficialDocument(
                                        id = "doc_${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        category = category,
                                        department = recipient.trim(),
                                        referenceCode = referenceCode.trim(),
                                        notes = summary.trim(),
                                        dateIssued = date,
                                        privacyScope = classification
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                    ) {
                        Text("حفظ وتوثيق", color = WhiteSurface)
                    }
                }
            }
        }
    }
}
