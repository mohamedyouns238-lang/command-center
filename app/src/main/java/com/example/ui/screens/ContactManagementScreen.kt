package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.ContactChannel
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun ContactManagementScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    var editingChannel by remember { mutableStateOf<ContactChannel?>(null) }
    var isNewChannelDialog by remember { mutableStateOf(false) }
    var deleteCandidateId by remember { mutableStateOf<String?>(null) }
    var showPreviewModal by remember { mutableStateOf(false) }

    val isOwner = uiState.isCurrentStaffOwner

    // Security Gate check
    if (!isOwner) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .padding(24.dp),
            color = WhiteBackground
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(UrgentRedContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        tint = UrgentRedText,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "صلاحية مقتصرة على المالك",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "قسم «إدارة بيانات التواصل والروابط» متاح حصرياً للمالك صاحب الصلاحية الكاملة للمركز. يرجى تسجيل الدخول بحساب المالك المعتمد.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD) },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("العودة إلى لوحة القيادة")
                }
            }
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Institutional Header
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.8f)),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContactPhone,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "إدارة بيانات التواصل والروابط المعتمدة",
                        style = MaterialTheme.typography.titleLarge,
                        color = WhiteSurface,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "تحكم مركزي مباشر في أرقام الهاتف، البريد، المواقع، وصفحات التواصل المنشورة للمواطنين بدون الحاجة لتحديث التطبيق.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextOnDarkSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrototypeBadge(text = "صلاحية المالك المعتمد")
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "مزامنة سحابية حية",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnGoldContainer,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        // Operation feedback messages
        item {
            uiState.contactSaveSuccess?.let { successMsg ->
                Surface(
                    color = SuccessGreenContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SuccessGreenText.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreenText)
                            Text(text = successMsg, style = MaterialTheme.typography.bodySmall, color = SuccessGreenText)
                        }
                        IconButton(onClick = { viewModel.dismissContactMessage() }, modifier = Modifier.size(24.dp)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = SuccessGreenText)
                        }
                    }
                }
            }

            uiState.contactSaveError?.let { errorMsg ->
                Surface(
                    color = UrgentRedContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, UrgentRedText.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Default.Error, contentDescription = null, tint = UrgentRedText)
                            Text(text = errorMsg, style = MaterialTheme.typography.bodySmall, color = UrgentRedText)
                        }
                        IconButton(onClick = { viewModel.dismissContactMessage() }, modifier = Modifier.size(24.dp)) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = UrgentRedText)
                        }
                    }
                }
            }
        }

        // Action Toolbar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        val maxOrder = uiState.contactChannels.maxOfOrNull { it.displayOrder } ?: 0
                        editingChannel = ContactChannel(
                            id = "custom_${System.currentTimeMillis()}",
                            channelType = "WEBSITE",
                            sectionCategory = "PERSONAL",
                            title = "",
                            value = "https://",
                            badgeText = "حساب معتمد",
                            displayOrder = maxOrder + 1,
                            isVisible = true
                        )
                        isNewChannelDialog = true
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.weight(1.3f).testTag("btn_add_new_channel")
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp), tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة وسيلة تواصل", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = { showPreviewModal = true },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, GoldDark),
                    modifier = Modifier.weight(1f).testTag("btn_preview_contact_channels")
                ) {
                    Icon(imageVector = Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldDark)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("معاينة حية", color = GoldDark, style = MaterialTheme.typography.labelSmall)
                }

                OutlinedButton(
                    onClick = { viewModel.resetContactChannelsToDefault() },
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.weight(1f).testTag("btn_reset_default_channels")
                ) {
                    Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextSecondary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("استعادة", color = TextSecondary, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Channels List Header
        item {
            SectionHeader(
                title = "قنوات التواصل الحالية (${uiState.contactChannels.size})",
                subtitle = "مرتبة حسب أولوية الظهور في واجهات المواطنين"
            )
        }

        // List of all channels
        items(uiState.contactChannels.sortedBy { it.displayOrder }, key = { it.id }) { channel ->
            ChannelManagementCard(
                channel = channel,
                onEdit = {
                    editingChannel = channel
                    isNewChannelDialog = false
                },
                onToggleVisibility = {
                    viewModel.toggleContactChannelVisibility(channel)
                },
                onDelete = {
                    deleteCandidateId = channel.id
                }
            )
        }
    }

    // Edit / Create Dialog
    editingChannel?.let { channel ->
        EditChannelDialog(
            initialChannel = channel,
            isNew = isNewChannelDialog,
            isSaving = uiState.isSavingContact,
            onDismiss = { editingChannel = null },
            onSave = { updated ->
                viewModel.saveContactChannel(updated) {
                    editingChannel = null
                }
            }
        )
    }

    // Delete confirmation dialog
    deleteCandidateId?.let { chId ->
        val ch = uiState.contactChannels.find { it.id == chId }
        AlertDialog(
            onDismissRequest = { deleteCandidateId = null },
            title = { Text("تأكيد حذف وسيلة التواصل", fontWeight = FontWeight.Bold, color = UrgentRedText) },
            text = {
                Text("هل أنت متأكد من رغبتك في إزالة «${ch?.title ?: chId}» من قنوات التواصل؟ سيتم إخفاؤها فوراً من شاشات المواطنين.")
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteContactChannel(chId) {
                            deleteCandidateId = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UrgentRedText)
                ) {
                    Text("نعم، حذف نهائي")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidateId = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Live preview dialog
    if (showPreviewModal) {
        LivePreviewModal(
            channels = uiState.contactChannels.filter { it.isVisible }.sortedBy { it.displayOrder },
            onDismiss = { showPreviewModal = false }
        )
    }
}

@Composable
fun ChannelManagementCard(
    channel: ContactChannel,
    onEdit: () -> Unit,
    onToggleVisibility: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (channel.isVisible) WhiteSurface else WhiteSurfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(
            1.2.dp,
            if (channel.isVisible) GoldPrimary.copy(alpha = 0.4f) else CardBorder
        ),
        shadowElevation = if (channel.isVisible) 2.dp else 0.dp,
        modifier = Modifier.fillMaxWidth().testTag("channel_item_${channel.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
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
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(
                                if (channel.isVisible) GoldPrimary.copy(alpha = 0.15f) else TextMuted.copy(alpha = 0.15f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = getChannelIcon(channel.channelType),
                            contentDescription = null,
                            tint = if (channel.isVisible) GoldDark else TextMuted,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = channel.title,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (channel.isVisible) NavyDeep else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Surface(
                                color = if (channel.isVisible) GoldPrimary.copy(alpha = 0.15f) else CardBorder,
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = channel.typeDisplayNameArabic,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (channel.isVisible) GoldDark else TextMuted,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Surface(
                                color = when (channel.sectionCategory) {
                                    "PERSONAL" -> GoldContainer
                                    "ENN" -> NavyDark.copy(alpha = 0.12f)
                                    else -> CardBorder
                                },
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = when (channel.sectionCategory) {
                                        "PERSONAL" -> "حساب شخصي"
                                        "ENN" -> "شبكة ENN"
                                        else -> "اتصال رسمي"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (channel.sectionCategory) {
                                        "PERSONAL" -> OnGoldContainer
                                        "ENN" -> NavyDeep
                                        else -> TextSecondary
                                    },
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = channel.value,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (channel.isVisible) TextPrimary else TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Order badge and visibility toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = NavyDark.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "#${channel.displayOrder}",
                            style = MaterialTheme.typography.labelSmall,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    Switch(
                        checked = channel.isVisible,
                        onCheckedChange = { onToggleVisibility() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = GoldLight,
                            checkedTrackColor = NavyDeep,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = CardBorder
                        ),
                        modifier = Modifier.scale(0.85f).testTag("switch_visible_${channel.id}")
                    )
                }
            }

            if (channel.notes.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "ملاحظات: ${channel.notes}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            if (channel.whatsappUrl.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(imageVector = Icons.Default.Chat, contentDescription = null, tint = SuccessGreenText, modifier = Modifier.size(14.dp))
                    Text(
                        text = "واتساب: ${channel.whatsappUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreenText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = CardBorder.copy(alpha = 0.6f))
            Spacer(modifier = Modifier.height(6.dp))

            // Card Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onEdit,
                    modifier = Modifier.testTag("btn_edit_channel_${channel.id}")
                ) {
                    Icon(imageVector = Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyDeep)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("تعديل البيانات", style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                }

                Spacer(modifier = Modifier.width(8.dp))

                TextButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("btn_delete_channel_${channel.id}")
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp), tint = UrgentRedText)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("حذف", style = MaterialTheme.typography.labelSmall, color = UrgentRedText)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditChannelDialog(
    initialChannel: ContactChannel,
    isNew: Boolean,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ContactChannel) -> Unit
) {
    var title by remember { mutableStateOf(initialChannel.title) }
    var value by remember { mutableStateOf(initialChannel.value) }
    var channelType by remember { mutableStateOf(initialChannel.channelType) }
    var sectionCategory by remember { mutableStateOf(initialChannel.sectionCategory.ifBlank { "PERSONAL" }) }
    var whatsappUrl by remember { mutableStateOf(initialChannel.whatsappUrl) }
    var badgeText by remember { mutableStateOf(initialChannel.badgeText) }
    var displayOrderText by remember { mutableStateOf(initialChannel.displayOrder.toString()) }
    var isVisible by remember { mutableStateOf(initialChannel.isVisible) }
    var notes by remember { mutableStateOf(initialChannel.notes) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val availableTypes = listOf(
        "PHONE" to "رقم هاتف / واتساب",
        "EMAIL" to "بريد إلكتروني",
        "WEBSITE" to "موقع إلكتروني",
        "SOCIAL_FACEBOOK" to "صفحة فيسبوك (Facebook)",
        "SOCIAL_TWITTER" to "حساب إكس - تويتر (X)",
        "SOCIAL_INSTAGRAM" to "حساب إنستغرام (Instagram)",
        "SOCIAL_LINKEDIN" to "لينكد إن (LinkedIn)",
        "SOCIAL_YOUTUBE" to "قناة يوتيوب (YouTube)",
        "SOCIAL_TIKTOK" to "حساب تيك توك (TikTok)",
        "OTHER" to "وسيلة أخرى"
    )

    val availableCategories = listOf(
        "PERSONAL" to "الحسابات الشخصية للمستشار د. محمد صالح حنفي",
        "ENN" to "صفحات ومواقع شبكة أخبار مصر الآن ENN",
        "OFFICIAL" to "بيانات التواصل المباشر الرسمية"
    )

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = {
            Text(
                text = if (isNew) "إضافة وسيلة تواصل جديدة" else "تعديل وسيلة التواصل",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = NavyDeep
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item {
                    Text(text = "القسم التنظيمي المعتمد:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    var catExpanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = catExpanded,
                        onExpandedChange = { catExpanded = !catExpanded }
                    ) {
                        OutlinedTextField(
                            value = availableCategories.find { it.first == sectionCategory }?.second ?: sectionCategory,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = catExpanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = catExpanded,
                            onDismissRequest = { catExpanded = false }
                        ) {
                            availableCategories.forEach { (catKey, catLabel) ->
                                DropdownMenuItem(
                                    text = { Text(catLabel) },
                                    onClick = {
                                        sectionCategory = catKey
                                        catExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    Text(text = "نوع الوسيلة المعتمدة:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = !expanded }
                    ) {
                        OutlinedTextField(
                            value = availableTypes.find { it.first == channelType }?.second ?: channelType,
                            onValueChange = {},
                            readOnly = true,
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier.fillMaxWidth().menuAnchor(),
                            shape = RoundedCornerShape(8.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            availableTypes.forEach { (typeKey, typeLabel) ->
                                DropdownMenuItem(
                                    text = { Text(typeLabel) },
                                    onClick = {
                                        channelType = typeKey
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                item {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("المسمى أو العنوان المعروض للمواطن *") },
                        modifier = Modifier.fillMaxWidth().testTag("input_channel_title"),
                        singleLine = true
                    )
                }

                item {
                    OutlinedTextField(
                        value = value,
                        onValueChange = { value = it },
                        label = {
                            Text(
                                when (channelType) {
                                    "PHONE" -> "رقم الهاتف المؤسسي مع مفتاح الدولة *"
                                    "EMAIL" -> "عنوان البريد الإلكتروني المؤسسي *"
                                    else -> "الرابط الكامل (يبدأ بـ https://) *"
                                }
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("input_channel_value"),
                        singleLine = true
                    )
                }

                if (channelType == "PHONE") {
                    item {
                        OutlinedTextField(
                            value = whatsappUrl,
                            onValueChange = { whatsappUrl = it },
                            label = { Text("رابط واتساب المؤسسي المعتمد (اختياري)") },
                            placeholder = { Text("https://wa.me/...") },
                            modifier = Modifier.fillMaxWidth().testTag("input_channel_whatsapp"),
                            singleLine = true
                        )
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = badgeText,
                            onValueChange = { badgeText = it },
                            label = { Text("شارة التصنيف (e.g. مصر +20)") },
                            modifier = Modifier.weight(1f).testTag("input_channel_badge"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = displayOrderText,
                            onValueChange = { displayOrderText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الترتيب") },
                            modifier = Modifier.weight(0.6f).testTag("input_channel_order"),
                            singleLine = true
                        )
                    }
                }

                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("ملاحظات إرشادية إضافية") },
                        modifier = Modifier.fillMaxWidth().testTag("input_channel_notes"),
                        singleLine = true
                    )
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = "إظهار الوسيلة للمواطنين في التطبيق:", style = MaterialTheme.typography.bodySmall)
                        Switch(
                            checked = isVisible,
                            onCheckedChange = { isVisible = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = GoldLight,
                                checkedTrackColor = NavyDeep
                            )
                        )
                    }
                }

                errorMessage?.let { err ->
                    item {
                        Text(text = err, style = MaterialTheme.typography.bodySmall, color = UrgentRedText)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.isBlank()) {
                        errorMessage = "يرجى تحديد مسمى الوسيلة"
                        return@Button
                    }
                    if (value.isBlank()) {
                        errorMessage = "يرجى إدخال القيمة أو الرابط"
                        return@Button
                    }
                    val order = displayOrderText.toIntOrNull() ?: 1
                    val updated = initialChannel.copy(
                        title = title.trim(),
                        value = value.trim(),
                        channelType = channelType,
                        sectionCategory = sectionCategory,
                        badgeText = badgeText.trim(),
                        displayOrder = order,
                        isVisible = isVisible,
                        notes = notes.trim(),
                        whatsappUrl = whatsappUrl.trim()
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                enabled = !isSaving,
                modifier = Modifier.testTag("btn_save_channel_dialog")
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = WhiteSurface, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Text("حفظ واعتماد التعديل", fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSaving) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun LivePreviewModal(
    channels: List<ContactChannel>,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.Visibility, contentDescription = null, tint = GoldDark)
                Text("معاينة مظهر قنوات التواصل للمواطنين", fontWeight = FontWeight.Bold, color = NavyDeep)
            }
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 420.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        text = "هكذا ستظهر بيانات التواصل للمواطن في صفحة «اتصل بنا» والصفحة الرئيسية بعد الحفظ:",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }

                items(channels) { ch ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary.copy(alpha = 0.15f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = getChannelIcon(ch.channelType),
                                    contentDescription = null,
                                    tint = GoldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(text = ch.title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                                Text(text = ch.value, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }

                            Surface(color = WhiteSurfaceVariant, shape = RoundedCornerShape(4.dp)) {
                                Text(text = "#${ch.displayOrder}", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)) {
                Text("إغلاق المعاينة")
            }
        }
    )
}

fun getChannelIcon(type: String): ImageVector {
    return when (type) {
        "PHONE" -> Icons.Default.Phone
        "EMAIL" -> Icons.Default.Email
        "WEBSITE" -> Icons.Default.Language
        "SOCIAL_FACEBOOK" -> Icons.Default.ThumbUp
        "SOCIAL_TWITTER" -> Icons.Default.Share
        "SOCIAL_INSTAGRAM" -> Icons.Default.PhotoCamera
        "SOCIAL_LINKEDIN" -> Icons.Default.Work
        "SOCIAL_YOUTUBE" -> Icons.Default.PlayCircle
        "SOCIAL_TIKTOK" -> Icons.Default.MusicNote
        else -> Icons.Default.Link
    }
}
