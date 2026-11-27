package com.example.ui.screens

import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.MainViewModel
import com.example.UiState
import com.example.model.MediaCalendarEvent
import com.example.model.SocialPost
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.util.OfficialDeepLinks
import com.example.util.PressAspectRatio
import com.example.util.PressDesignRenderer
import com.example.util.PressDesignSpec
import com.example.util.PressMediaShareHelper
import com.example.util.PressTemplateType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ComposerPublishMode(
    val label: String,
    val templateType: PressTemplateType?
) {
    OFFICIAL_STATEMENT("بيان رسمي بالتوقيع (PNG)", PressTemplateType.OFFICIAL_STATEMENT),
    QUOTE_CARD("بطاقة تصريح (PNG)", PressTemplateType.QUOTE_CARD),
    INITIATIVE_POSTER("ملصق مبادرة / إعلان (PNG)", PressTemplateType.INITIATIVE_POSTER),
    TEXT_ONLY("مشاركة نصية فقط", null)
}

@Composable
fun SocialPublishingScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    initialTab: Int = 0, // 0 = مركز النشر, 1 = استوديو القوالب (5), 2 = التقويم الإعلامي
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var activeTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }

    // Publishing Hub State
    var postTitle by remember { mutableStateOf("بيان رسمي صادر عن مركز القيادة والتواصل") }
    var postContent by remember { mutableStateOf("") }
    var postSourceUrl by remember { mutableStateOf(OfficialDeepLinks.OFFICIAL_WEB_URL) }
    var selectedPlatforms by remember { mutableStateOf(setOf("Facebook", "X", "Telegram")) }
    var selectedMode by remember { mutableStateOf(ComposerPublishMode.OFFICIAL_STATEMENT) }
    var includeQrInPost by remember { mutableStateOf(true) }
    var showAddCalendarDialog by remember { mutableStateOf(false) }
    var isPublishing by remember { mutableStateOf(false) }

    val allPlatforms = listOf("Facebook", "X", "Telegram", "Instagram", "LinkedIn", "YouTube")

    // Live Single-Source-of-Truth Preview for Tab 0
    val hubDesignSpec = remember(postTitle, postContent, postSourceUrl, selectedMode, includeQrInPost) {
        val activeTemplate = selectedMode.templateType ?: PressTemplateType.OFFICIAL_STATEMENT
        PressDesignSpec(
            templateType = activeTemplate,
            aspectRatio = PressAspectRatio.SQUARE,
            headline = postTitle.ifBlank { activeTemplate.defaultHeadline },
            body = postContent.ifBlank { activeTemplate.defaultBody },
            badge = activeTemplate.defaultBadge,
            sourceUrl = postSourceUrl,
            deepLinkUrl = OfficialDeepLinks.statementDeepLink("hub"),
            includeQrCode = includeQrInPost,
            officialDateLabel = PressMediaShareHelper.currentOfficialDateString()
        )
    }

    var hubPreviewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(hubDesignSpec, selectedMode) {
        if (selectedMode.templateType != null) {
            hubPreviewBitmap = withContext(Dispatchers.Default) {
                PressDesignRenderer.renderPressDesignBitmap(
                    context = context,
                    spec = hubDesignSpec,
                    scaleFactor = 0.56f
                )
            }
        }
    }

    Scaffold(
        topBar = {
            Surface(
                color = NavyDeep,
                shadowElevation = 4.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = { viewModel.navigateBack() },
                                modifier = Modifier.testTag("btn_publishing_back")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = GoldLight)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when (activeTab) {
                                        0 -> "مركز النشر والتواصل الموحد"
                                        1 -> "استوديو القوالب الصحفية"
                                        else -> "التقويم وجدول النشر الإعلامي"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when (activeTab) {
                                        0 -> "صياغة البيانات وتصدير PNG رسمي ومشاركة الروابط المعتمدة"
                                        1 -> "5 قوالب صحفية متمايزة بهوية MSH وENN ورمز QR"
                                        else -> "جدولة اللقاءات التلفزيونية والبيانات والمقالات"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        if (activeTab == 2) {
                            Button(
                                onClick = { showAddCalendarDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_add_calendar_event")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("حدث جديد", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
                            modifier = Modifier.testTag("tab_publishing_compose"),
                            text = {
                                Text(
                                    "صياغة البيانات",
                                    fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            modifier = Modifier.testTag("tab_publishing_studio"),
                            text = {
                                Text(
                                    "استوديو القوالب (5)",
                                    fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        Tab(
                            selected = activeTab == 2,
                            onClick = { activeTab = 2 },
                            modifier = Modifier.testTag("tab_publishing_calendar"),
                            text = {
                                Text(
                                    "التقويم (${uiState.mediaCalendarEvents.size})",
                                    fontWeight = if (activeTab == 2) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (activeTab == 0) {
            // TAB 0: UNIFIED PUBLISHING HUB
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.2.dp, GoldPrimary),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Campaign, contentDescription = null, tint = GoldDark)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "صياغة بيان أو منشور رسمي موحد",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            OutlinedTextField(
                                value = postTitle,
                                onValueChange = { postTitle = it },
                                label = { Text("عنوان البيان أو المنشور الرسمي") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_hub_post_title")
                            )

                            OutlinedTextField(
                                value = postContent,
                                onValueChange = { postContent = it },
                                label = { Text("نص البيان الصحفي أو المنشور") },
                                placeholder = { Text("اكتب نص البيان الرسمي هنا...") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(128.dp)
                                    .testTag("input_hub_post_content"),
                                maxLines = 6
                            )

                            OutlinedTextField(
                                value = postSourceUrl,
                                onValueChange = { postSourceUrl = it },
                                label = { Text("رابط الخبر / الموقع الرسمي المرافق") },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_hub_post_url")
                            )

                            // Target Platforms
                            Text("المنصات والقنوات المستهدفة للنشر:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allPlatforms.take(3).forEach { plat ->
                                    val isSelected = selectedPlatforms.contains(plat)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedPlatforms = if (isSelected) selectedPlatforms - plat else selectedPlatforms + plat
                                        },
                                        label = { Text(plat, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = {
                                            if (isSelected) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                allPlatforms.drop(3).forEach { plat ->
                                    val isSelected = selectedPlatforms.contains(plat)
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = {
                                            selectedPlatforms = if (isSelected) selectedPlatforms - plat else selectedPlatforms + plat
                                        },
                                        label = { Text(plat, style = MaterialTheme.typography.labelSmall) },
                                        leadingIcon = {
                                            if (isSelected) Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                                        }
                                    )
                                }
                            }

                            // Mode & Visual Template Selector
                            Text("صيغة الإخراج والنموذج البصري المصاحب:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(ComposerPublishMode.entries) { mode ->
                                    val isSelected = selectedMode == mode
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) NavyDeep else WhiteBackground,
                                        border = BorderStroke(1.2.dp, if (isSelected) GoldPrimary else CardBorder),
                                        modifier = Modifier
                                            .heightIn(min = 44.dp)
                                            .clickable { selectedMode = mode }
                                            .testTag("mode_chip_${mode.name}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = mode.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (isSelected) GoldLight else NavyDeep
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedMode.templateType != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("تضمين رمز QR للرابط الرسمي في الصورة", style = MaterialTheme.typography.bodySmall, color = NavyDeep)
                                    Switch(
                                        checked = includeQrInPost,
                                        onCheckedChange = { includeQrInPost = it }
                                    )
                                }
                            }

                            // Live Preview: Real PNG Bitmap when visual template selected, or formatted text preview in TEXT_ONLY mode
                            val composedCaption = remember(postTitle, postContent, postSourceUrl) {
                                OfficialDeepLinks.buildShareCaption(
                                    title = postTitle.ifBlank { "بيان رسمي معتمد" },
                                    body = postContent.ifBlank { PressTemplateType.OFFICIAL_STATEMENT.defaultBody },
                                    originalSourceUrl = postSourceUrl,
                                    inAppDeepLink = null
                                )
                            }

                            if (selectedMode.templateType != null) {
                                Text(
                                    text = "معاينة صورة PNG التي سيتم مشاركتها:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = NavyDark,
                                    border = BorderStroke(1.6.dp, GoldPrimary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(1f)
                                        .testTag("hub_visual_preview")
                                ) {
                                    val bmp = hubPreviewBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = "معاينة التصميم الرسمي للبيان",
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Fit
                                        )
                                    } else {
                                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                            CircularProgressIndicator(color = GoldPrimary)
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = NavyDeep,
                                    border = BorderStroke(1.dp, GoldPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            "معاينة النص والروابط (مشاركة نصية فقط):",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldLight,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = composedCaption,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = WhiteSurface
                                        )
                                    }
                                }
                            }

                            // Primary Publish & Share Action
                            Button(
                                onClick = {
                                    if (isPublishing) return@Button
                                    isPublishing = true
                                    val statementId = "post_${System.currentTimeMillis()}"
                                    val cleanTitle = postTitle.ifBlank { "بيان رسمي معتمد" }
                                    val cleanBody = postContent.ifBlank { PressTemplateType.OFFICIAL_STATEMENT.defaultBody }
                                    val timestampNow = PressMediaShareHelper.currentOfficialDateTimeString()
                                    val deepLink = OfficialDeepLinks.statementDeepLink(statementId)
                                    val finalCaption = OfficialDeepLinks.buildShareCaption(
                                        title = cleanTitle,
                                        body = cleanBody,
                                        originalSourceUrl = postSourceUrl,
                                        inAppDeepLink = null
                                    )

                                    val newPost = SocialPost(
                                        id = statementId,
                                        title = cleanTitle,
                                        content = cleanBody,
                                        linkUrl = OfficialDeepLinks.resolveQrUrl(postSourceUrl, deepLink),
                                        targetPlatforms = selectedPlatforms.toList(),
                                        publishedAt = timestampNow,
                                        status = "تم النشر",
                                        demoType = selectedMode.label
                                    )
                                    viewModel.saveSocialPost(newPost)
                                    viewModel.publishSocialPost(newPost.id, context, launchTextChooser = false)

                                    coroutineScope.launch {
                                        try {
                                            if (selectedMode.templateType != null) {
                                                val exportSpec = hubDesignSpec.copy(
                                                    headline = cleanTitle,
                                                    body = cleanBody,
                                                    deepLinkUrl = deepLink
                                                )
                                                val pngFile = withContext(Dispatchers.Default) {
                                                    val fullBmp = PressDesignRenderer.renderPressDesignBitmap(
                                                        context = context,
                                                        spec = exportSpec,
                                                        scaleFactor = 1.0f
                                                    )
                                                    PressMediaShareHelper.saveBitmapToShareCache(
                                                        context = context,
                                                        bitmap = fullBmp,
                                                        filePrefix = "msh_statement"
                                                    )
                                                }
                                                PressMediaShareHelper.sharePngWithCaption(
                                                    context = context,
                                                    pngFile = pngFile,
                                                    subject = cleanTitle,
                                                    caption = finalCaption
                                                )
                                            } else {
                                                PressMediaShareHelper.shareTextOnly(
                                                    context = context,
                                                    subject = cleanTitle,
                                                    text = finalCaption,
                                                    chooserTitle = "مشاركة نص البيان والروابط الرسمية"
                                                )
                                            }
                                            postContent = ""
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "تعذر تنفيذ المشاركة: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isPublishing = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                enabled = !isPublishing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("btn_publish_and_share_post")
                            ) {
                                if (isPublishing) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldPrimary, strokeWidth = 2.dp)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("جاري تجهيز البيان للمشاركة...", fontWeight = FontWeight.Bold, color = WhiteSurface)
                                } else {
                                    Icon(
                                        imageVector = if (selectedMode.templateType != null) Icons.Default.Image else Icons.Default.Send,
                                        contentDescription = null,
                                        tint = GoldPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (selectedMode.templateType != null)
                                            "اعتماد ومشاركة البيان كصورة PNG مع النص والروابط"
                                        else
                                            "اعتماد ومشاركة البيان نصياً فقط",
                                        fontWeight = FontWeight.Bold,
                                        color = WhiteSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Secondary Actions: Save PNG to Gallery + Copy Link + Explicit Plain-Text Share
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        if (isPublishing) return@OutlinedButton
                                        isPublishing = true
                                        coroutineScope.launch {
                                            try {
                                                val result = withContext(Dispatchers.IO) {
                                                    val fullBmp = PressDesignRenderer.renderPressDesignBitmap(
                                                        context = context,
                                                        spec = hubDesignSpec,
                                                        scaleFactor = 1.0f
                                                    )
                                                    PressMediaShareHelper.saveBitmapToGalleryMediaStore(
                                                        context = context,
                                                        bitmap = fullBmp,
                                                        filePrefix = "MSH_Statement"
                                                    )
                                                }
                                                Toast.makeText(
                                                    context,
                                                    if (result.success) "تم حفظ البيان PNG بالمعرض" else "تعذر الحفظ",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } finally {
                                                isPublishing = false
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_hub_save_png"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, NavyDeep)
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyDeep)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("حفظ PNG", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        PressMediaShareHelper.copyLinkToClipboard(
                                            context = context,
                                            link = OfficialDeepLinks.resolveQrUrl(postSourceUrl, OfficialDeepLinks.statementDeepLink("hub"))
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_hub_copy_link"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, GoldDark)
                                ) {
                                    Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyDeep)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("نسخ الرابط", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                                }

                                OutlinedButton(
                                    onClick = {
                                        PressMediaShareHelper.shareTextOnly(
                                            context = context,
                                            subject = postTitle.ifBlank { "بيان رسمي معتمد" },
                                            text = composedCaption
                                        )
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("btn_hub_share_text_only"),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CardBorder)
                                ) {
                                    Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(16.dp), tint = NavyMedium)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("نص فقط", style = MaterialTheme.typography.labelSmall, color = NavyMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // Published Posts History
                item {
                    SectionHeader(
                        title = "سجل المنشورات والبيانات الصادرة",
                        subtitle = "تاريخ النشر والمنصات المستهدفة (${uiState.socialPosts.size})"
                    )
                }

                items(uiState.socialPosts, key = { it.id }) { post ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "المنصات: ${post.targetPlatforms.joinToString(" • ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldDark,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                StatusTag(post.status, color = SuccessGreenText, backgroundColor = SuccessGreenContainer)
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(post.content, style = MaterialTheme.typography.bodyMedium, color = NavyDeep)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "تاريخ النشر: ${post.publishedAt} • الصيغة: ${post.demoType}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { viewModel.deleteSocialPost(post.id) }, modifier = Modifier.size(36.dp)) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        } else if (activeTab == 1) {
            // TAB 1: 5 DISTINCT INSTITUTIONAL PRESS TEMPLATES STUDIO
            VisualTemplatesStudioContent(
                modifier = modifier.padding(paddingValues)
            )
        } else {
            // TAB 2: MEDIA CALENDAR
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.2.dp, GoldPrimary),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("التقويم الإعلامي للمكتب التنفيذي", style = MaterialTheme.typography.titleMedium, color = WhiteSurface, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "جدولة ومتابعة اللقاءات التلفزيونية، البيانات الصحفية، المؤتمرات، والدورات القادمة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "الأحداث والارتباطات الإعلامية المجدولة (${uiState.mediaCalendarEvents.size})",
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "تحديث فوري للمكتب",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted
                        )
                    }
                }

                if (uiState.mediaCalendarEvents.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 20.dp)
                        ) {
                            Box(modifier = Modifier.padding(24.dp), contentAlignment = Alignment.Center) {
                                Text("لا توجد أحداث إعلامية مسجلة في التقويم حالياً.", color = TextMuted)
                            }
                        }
                    }
                } else {
                    items(uiState.mediaCalendarEvents, key = { it.id }) { event ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.dp, if (event.isCompleted) CardBorder else GoldPrimary.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = event.isCompleted,
                                    onCheckedChange = { viewModel.toggleMediaCalendarEvent(event.id) },
                                    colors = CheckboxDefaults.colors(checkedColor = SuccessGreenText)
                                )

                                Spacer(modifier = Modifier.width(8.dp))

                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            event.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (event.isCompleted) TextMuted else NavyDeep,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f)
                                        )
                                        StatusTag(
                                            text = event.platformOrVenue,
                                            color = if (event.isCompleted) TextMuted else NavyDeep,
                                            backgroundColor = if (event.isCompleted) WhiteBackground else GoldContainer
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(2.dp))

                                    Text(
                                        "الموعد: ${event.eventDate} الساعة ${event.eventTime} • النوع: ${event.eventType}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )

                                    if (event.notes.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("ملاحظات: ${event.notes}", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }

                                IconButton(onClick = { viewModel.deleteMediaCalendarEvent(event.id) }) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = UrgentRedText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddCalendarDialog) {
        AddMediaCalendarDialog(
            onDismiss = { showAddCalendarDialog = false },
            onSave = { event ->
                viewModel.addMediaCalendarEvent(event)
                showAddCalendarDialog = false
            }
        )
    }
}

@Composable
fun AddMediaCalendarDialog(
    onDismiss: () -> Unit,
    onSave: (MediaCalendarEvent) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var eventType by remember { mutableStateOf("لقاء تلفزيوني") }
    var platform by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(PressMediaShareHelper.currentOfficialDateString()) }
    var time by remember { mutableStateOf(PressMediaShareHelper.currentOfficialTimeString()) }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val eventTypes = listOf("لقاء تلفزيوني", "بيان صحفي", "مؤتمر صحفي", "دورة تدريبية", "مقال صحفي")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("إضافة حدث أو ارتباط إعلامي جديد", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("عنوان الحدث أو اللقاء *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("نوع الحدث:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    eventTypes.take(3).forEach { t ->
                        FilterChip(
                            selected = eventType == t,
                            onClick = { eventType = t },
                            label = { Text(t, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    eventTypes.drop(3).forEach { t ->
                        FilterChip(
                            selected = eventType == t,
                            onClick = { eventType = t },
                            label = { Text(t, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                OutlinedTextField(
                    value = platform,
                    onValueChange = { platform = it },
                    label = { Text("القناة / المنصة / الجريدة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = date,
                        onValueChange = { date = it },
                        label = { Text("التاريخ") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = time,
                        onValueChange = { time = it },
                        label = { Text("الوقت") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("محاور الحديث أو الملاحظات") },
                    maxLines = 3,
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
                            if (title.isBlank() || platform.isBlank()) {
                                errorMessage = "يرجى تعبئة عنوان الحدث والقناة/المنصة."
                            } else {
                                onSave(
                                    MediaCalendarEvent(
                                        id = "evt_${System.currentTimeMillis()}",
                                        title = title.trim(),
                                        eventType = eventType,
                                        platformOrVenue = platform.trim(),
                                        eventDate = date.trim(),
                                        eventTime = time.trim(),
                                        notes = notes.trim(),
                                        isCompleted = false
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                    ) {
                        Text("جدولة الحدث", color = WhiteSurface)
                    }
                }
            }
        }
    }
}
