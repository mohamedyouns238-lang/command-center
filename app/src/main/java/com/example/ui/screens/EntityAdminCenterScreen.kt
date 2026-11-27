package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.ContactChannel
import com.example.model.MediaUnionApplication
import com.example.model.MediaUnionConstants
import com.example.model.OfficialEntity
import com.example.model.OfficialEntityCatalog
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

@Composable
fun EntityAdminCenterScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val isOwner = uiState.isAdminLoggedIn && uiState.isCurrentStaffOwner
    if (!isOwner) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .testTag("entity_admin_access_denied"),
            color = MshIvory
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(UrgentRedContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = UrgentRedText,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "إدارة الكيانات حصرية للمالك OWNER فقط",
                    style = MaterialTheme.typography.titleLarge,
                    color = MshLeadershipBlue,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "مركز إدارة الكيانات الاثني عشر وبوابة اتحاد إعلاميين مصر والحسابات الرسمية مقتصر حالياً على المالك المعتمد فقط، وبنية التفويض المستقبلي غير مفعّلة في هذه المرحلة.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { viewModel.navigateBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text("العودة", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingEntity by remember { mutableStateOf<OfficialEntity?>(null) }
    var announcementEntity by remember { mutableStateOf<OfficialEntity?>(null) }
    var reviewingApp by remember { mutableStateOf<MediaUnionApplication?>(null) }
    var editingSocial by remember { mutableStateOf<ContactChannel?>(null) }
    var showRadioConfigDialog by remember { mutableStateOf(false) }

    val tabs = listOf(
        "الكيانات الـ 12",
        "طلبات الاتحاد (${uiState.mediaUnionApplications.size})",
        "الحسابات الـ 6",
        "التفويض المستقبلي"
    )

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("entity_admin_center_screen"),
        topBar = {
            OfficialTopBar(
                title = "مركز إدارة الكيانات الرسمية",
                subtitle = "إدارة حصرية للمالك OWNER • 12 كياناً معتمداً",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MshIvory)
        ) {
            // Segmented Tabs Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MshLeadershipBlue)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                tabs.forEachIndexed { idx, label ->
                    val selected = selectedTab == idx
                    Surface(
                        onClick = { selectedTab = idx },
                        shape = RoundedCornerShape(10.dp),
                        color = if (selected) MshChampagneGold else MshPetroleumBlue,
                        border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .heightIn(min = 42.dp)
                            .testTag("tab_entity_admin_$idx")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) MshLeadershipAnchor else PureWhite,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (selectedTab) {
                    // TAB 0: 12 Official Entities Management
                    0 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { showRadioConfigDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = MshPetroleumBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_admin_radio_settings")
                                ) {
                                    Icon(Icons.Default.Radio, contentDescription = null, tint = MshChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إعدادات راديو RNN", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.resetOfficialEntitiesToDefault() },
                                    border = BorderStroke(1.dp, MshLeadershipBlue),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_admin_reset_entities")
                                ) {
                                    Icon(Icons.Default.Restore, contentDescription = null, tint = MshLeadershipBlue, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("استعادة الـ 12 كياناً", style = MaterialTheme.typography.labelSmall, color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        items(uiState.officialEntities.sortedBy { it.displayOrder }, key = { it.id }) { entity ->
                            val logoRes = OfficialEntityCatalog.resolveLogoRes(entity.logoKey)
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, if (entity.isVisible) CardBorder else UrgentRedText.copy(alpha = 0.4f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("admin_entity_card_${entity.id}")
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = PureWhite,
                                            border = BorderStroke(1.dp, MshChampagneGold),
                                            modifier = Modifier.size(56.dp)
                                        ) {
                                            Image(
                                                painter = painterResource(id = logoRes),
                                                contentDescription = entity.name,
                                                contentScale = ContentScale.Fit,
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(4.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = entity.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MshLeadershipBlue,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${entity.category.labelArabic} • ${entity.status}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextSecondary
                                            )
                                        }
                                        Switch(
                                            checked = entity.isVisible,
                                            onCheckedChange = { viewModel.toggleOfficialEntityVisibility(entity.id) },
                                            modifier = Modifier.testTag("switch_entity_visible_${entity.id}")
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { editingEntity = entity },
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MshLeadershipBlue),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("btn_edit_entity_${entity.id}")
                                        ) {
                                            Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = MshLeadershipBlue)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("تعديل البيانات", style = MaterialTheme.typography.labelSmall, color = MshLeadershipBlue)
                                        }
                                        Button(
                                            onClick = { announcementEntity = entity },
                                            colors = ButtonDefaults.buttonColors(containerColor = MshChampagneGold, contentColor = MshLeadershipAnchor),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(42.dp)
                                                .testTag("btn_announce_entity_${entity.id}")
                                        ) {
                                            Icon(Icons.Default.Campaign, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("نشر تحديث", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 1: Media Union Applications Review
                    1 -> {
                        item {
                            SectionHeader(
                                title = "طلبات عضوية اتحاد إعلاميين مصر",
                                subtitle = "مراجعة واعتماد طلبات القيد الواردة عبر البوابة"
                            )
                        }
                        if (uiState.mediaUnionApplications.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Inbox, contentDescription = null, tint = GoldDark, modifier = Modifier.size(36.dp))
                                        Text("لا توجد طلبات عضوية مسجلة حتى الآن", style = MaterialTheme.typography.titleSmall, color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                                        Text("أي طلب جديد يُسجل عبر بوابة اتحاد إعلاميين مصر سيظهر هنا للمراجعة الفورية.", style = MaterialTheme.typography.bodySmall, color = TextSecondary, textAlign = TextAlign.Center)
                                    }
                                }
                            }
                        } else {
                            items(uiState.mediaUnionApplications, key = { it.id }) { app ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = PureWhite,
                                    border = BorderStroke(1.dp, CardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_union_app_${app.id}")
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
                                            Text(app.fullName, style = MaterialTheme.typography.titleSmall, color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                                            StatusTag(text = app.status, color = MshLeadershipBlue, backgroundColor = MshChampagneGold.copy(alpha = 0.25f))
                                        }
                                        Text("${app.referenceCode} • ${app.membershipType} • ${app.mediaSpecialty}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text("الهاتف: ${app.phone} • المحافظة: ${app.governorate}", style = MaterialTheme.typography.bodySmall, color = MshCharcoalText)
                                        if (app.organizationOrPlatform.isNotBlank()) {
                                            Text("جهة العمل: ${app.organizationOrPlatform}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        Button(
                                            onClick = { reviewingApp = app },
                                            colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp)
                                        ) {
                                            Text("تحديث حالة الطلب والملاحظات", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // TAB 2: 6 Personal Official Social Media Links
                    2 -> {
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeader(
                                    title = "الحسابات الرسمية الشخصية الستة",
                                    subtitle = "منفصلة عن الكيانات • بدون رقم هاتف أو بريد شخصي"
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { viewModel.resetPersonalSocialChannelsToDefault() },
                                border = BorderStroke(1.dp, MshLeadershipBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .testTag("btn_reset_personal_social")
                            ) {
                                Icon(Icons.Default.Restore, contentDescription = null, tint = MshLeadershipBlue, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("استعادة الروابط الستة المعتمدة", color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                            }
                        }

                        items(uiState.personalSocialChannels.sortedBy { it.displayOrder }, key = { it.id }) { ch ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ch.title, style = MaterialTheme.typography.titleSmall, color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                                            Text(ch.value, style = MaterialTheme.typography.labelSmall, color = MshPetroleumBlue, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                        Switch(
                                            checked = ch.isVisible,
                                            onCheckedChange = { viewModel.togglePersonalSocialVisibility(ch.id) }
                                        )
                                    }
                                    OutlinedButton(
                                        onClick = { editingSocial = ch },
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(40.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("تحديث الرابط أو العنوان", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    // TAB 3: Future Delegation Blueprint (Strictly Disabled in Phase 3)
                    3 -> {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MshLeadershipBlue,
                                border = BorderStroke(1.5.dp, MshChampagneGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_future_delegation_blueprint")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Default.Shield, contentDescription = null, tint = MshChampagneGold, modifier = Modifier.size(22.dp))
                                        Text(
                                            text = "بنية التفويض المستقبلي (مجهّزة غير مفعّلة)",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = PureWhite,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                    Text(
                                        text = "تم تجهيز نموذج البيانات (EntityDelegationSlot) لكل كيان من الكيانات الـ 12 لتفويض مسؤول محدد مستقبلاً بقرار المالك. بناءً على توجيهكم، التفويض مغلق تماماً في المرحلة الثالثة وتظل الإدارة حصرية لحساب المالك OWNER.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText,
                                        lineHeight = 20.sp
                                    )
                                }
                            }
                        }

                        items(uiState.officialEntities.sortedBy { it.displayOrder }, key = { "deleg_${it.id}" }) { entity ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = PureWhite,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entity.shortName.ifBlank { entity.name }, style = MaterialTheme.typography.titleSmall, color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                                        Text(
                                            text = "المسؤول الحالي: المالك OWNER • ${entity.futureDelegationSlot.architectureNote}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Switch(
                                        checked = false,
                                        onCheckedChange = null,
                                        enabled = false
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Edit Entity Dialog
    editingEntity?.let { target ->
        var summary by remember(target.id) { mutableStateOf(target.summary) }
        var vision by remember(target.id) { mutableStateOf(target.vision) }
        var status by remember(target.id) { mutableStateOf(target.status) }
        var externalUrl by remember(target.id) { mutableStateOf(target.externalUrl) }

        AlertDialog(
            onDismissRequest = { editingEntity = null },
            title = { Text("تعديل: ${target.shortName}", fontWeight = FontWeight.Bold, color = MshLeadershipBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = status, onValueChange = { status = it }, label = { Text("الحالة") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = summary, onValueChange = { summary = it }, label = { Text("الوصف المختصر") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = vision, onValueChange = { vision = it }, label = { Text("الرؤية") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = externalUrl, onValueChange = { externalUrl = it }, label = { Text("الرابط الخارجي (اختياري)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOfficialEntity(
                            target.copy(summary = summary, vision = vision, status = status, externalUrl = externalUrl)
                        ) { editingEntity = null }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue)
                ) { Text("حفظ التعديلات") }
            },
            dismissButton = {
                TextButton(onClick = { editingEntity = null }) { Text("إلغاء") }
            }
        )
    }

    // Add Entity Announcement Dialog
    announcementEntity?.let { target ->
        var annTitle by remember { mutableStateOf("") }
        var annSummary by remember { mutableStateOf("") }
        var isPinned by remember { mutableStateOf(true) }

        AlertDialog(
            onDismissRequest = { announcementEntity = null },
            title = { Text("نشر تحديث لـ ${target.shortName}", fontWeight = FontWeight.Bold, color = MshLeadershipBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = annTitle, onValueChange = { annTitle = it }, label = { Text("عنوان التحديث أو البيان *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = annSummary, onValueChange = { annSummary = it }, label = { Text("تفاصيل التحديث *") }, maxLines = 4, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isPinned, onCheckedChange = { isPinned = it })
                        Text("تثبيت التحديث أعلى صفحة الكيان", style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.addEntityAnnouncement(target.id, annTitle, annSummary, isPinned) {
                            announcementEntity = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MshChampagneGold, contentColor = MshLeadershipAnchor)
                ) { Text("نشر التحديث", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { announcementEntity = null }) { Text("إلغاء") }
            }
        )
    }

    // Review Media Union Application Dialog
    reviewingApp?.let { app ->
        var chosenStatus by remember(app.id) { mutableStateOf(app.status) }
        var notes by remember(app.id) { mutableStateOf(app.reviewerNotes) }

        AlertDialog(
            onDismissRequest = { reviewingApp = null },
            title = { Text("مراجعة طلب: ${app.fullName}", fontWeight = FontWeight.Bold, color = MshLeadershipBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("المرجع: ${app.referenceCode}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    MediaUnionConstants.reviewStatuses.forEach { st ->
                        FilterChip(
                            selected = chosenStatus == st,
                            onClick = { chosenStatus = st },
                            label = { Text(st, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("ملاحظات لجنة القيد") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateMediaUnionApplicationStatus(app.id, chosenStatus, notes)
                        reviewingApp = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue)
                ) { Text("اعتماد الحالة") }
            },
            dismissButton = {
                TextButton(onClick = { reviewingApp = null }) { Text("إلغاء") }
            }
        )
    }

    // Edit Personal Social Channel Dialog
    editingSocial?.let { ch ->
        var title by remember(ch.id) { mutableStateOf(ch.title) }
        var url by remember(ch.id) { mutableStateOf(ch.value) }

        AlertDialog(
            onDismissRequest = { editingSocial = null },
            title = { Text("تحديث الحساب الرسمي", fontWeight = FontWeight.Bold, color = MshLeadershipBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("اسم الحساب") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = url, onValueChange = { url = it }, label = { Text("الرابط الرسمي (HTTPS فقط)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.savePersonalSocialChannel(ch.copy(title = title, value = url)) {
                            editingSocial = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue)
                ) { Text("حفظ الرابط") }
            },
            dismissButton = {
                TextButton(onClick = { editingSocial = null }) { Text("إلغاء") }
            }
        )
    }

    // Radio RNN Configuration Dialog
    if (showRadioConfigDialog) {
        val currentRadio = uiState.radioStationConfig
        var statusText by remember { mutableStateOf(currentRadio.broadcastStatus) }
        var noticeText by remember { mutableStateOf(currentRadio.officialNotice) }
        var streamUrl by remember { mutableStateOf(currentRadio.liveStreamUrl) }
        var enableStream by remember { mutableStateOf(currentRadio.isLiveStreamConfigured) }

        AlertDialog(
            onDismissRequest = { showRadioConfigDialog = false },
            title = { Text("إعدادات إذاعة راديو مصر الآن (RNN)", fontWeight = FontWeight.Bold, color = MshLeadershipBlue) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = statusText, onValueChange = { statusText = it }, label = { Text("حالة البث") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = noticeText, onValueChange = { noticeText = it }, label = { Text("التنويه الرسمي للمستمعين") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = enableStream, onCheckedChange = { enableStream = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("تفعيل رابط بث مباشر معتمد", style = MaterialTheme.typography.bodySmall)
                    }
                    if (enableStream) {
                        OutlinedTextField(value = streamUrl, onValueChange = { streamUrl = it }, label = { Text("رابط البث الرسمي (https://...)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateRadioStationConfig(statusText, noticeText, streamUrl, enableStream) {
                            showRadioConfigDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue)
                ) { Text("حفظ الإعدادات") }
            },
            dismissButton = {
                TextButton(onClick = { showRadioConfigDialog = false }) { Text("إلغاء") }
            }
        )
    }
}
