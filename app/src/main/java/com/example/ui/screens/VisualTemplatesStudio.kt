package com.example.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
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
import java.io.File

enum class TemplateAspectRatio(
    val label: String,
    val ratioLabel: String,
    val heightDp: Int,
    val pixelWidth: Int,
    val pixelHeight: Int
) {
    SQUARE("مربع 1:1", "إنستغرام / واتساب", 320, 1080, 1080),
    LANDSCAPE("أفقي 16:9", "فيسبوك / إكس", 220, 1200, 675),
    PORTRAIT("طولي 4:5", "لينكد إن / بوست", 380, 1080, 1350),
    STORY("ستوري 9:16", "قصص / ريلز", 460, 1080, 1920);

    fun toPressAspectRatio(): PressAspectRatio = when (this) {
        SQUARE -> PressAspectRatio.SQUARE
        LANDSCAPE -> PressAspectRatio.LANDSCAPE
        PORTRAIT -> PressAspectRatio.PORTRAIT
        STORY -> PressAspectRatio.STORY
    }
}

private data class EntityPosterPreset(
    val id: String,
    val name: String,
    @DrawableRes val emblemRes: Int,
    val accentHex: String
)

private data class AccentSwatch(
    val label: String,
    val hex: String,
    val color: Color
)

@Composable
fun VisualTemplatesStudioContent(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val entityPresets = remember {
        listOf(
            EntityPosterPreset("anfaakum", "مبادرة أنفعكم للناس", R.drawable.ic_initiative_anfaakum, "#1D4561"),
            EntityPosterPreset("child", "مبادرة حماية الطفل والأسرة", R.drawable.ic_initiative_child_protection, "#1B5E3C"),
            EntityPosterPreset("donia", "مبادرة الدنيا بخير", R.drawable.ic_initiative_donia_bkhair, "#7A5424"),
            EntityPosterPreset("cancer_free", "مبادرة مصر بلا سرطان", R.drawable.ic_initiative_egypt_cancer_free, "#8E2430"),
            EntityPosterPreset("qawem", "مبادرة قاوم للتوعية", R.drawable.ic_initiative_qawem, "#263A66"),
            EntityPosterPreset("tawazon", "مبادرة توازن للتثقيف", R.drawable.ic_initiative_tawazon, "#1D4561"),
            EntityPosterPreset("together", "مبادرة معاً نبني الوطن", R.drawable.ic_initiative_together, "#1B5E3C")
        )
    }

    val accentSwatches = remember {
        listOf(
            AccentSwatch("أزرق بترولي", "#1D4561", MshPetroleumBlue),
            AccentSwatch("أخضر مبادرات", "#1B5E3C", Color(0xFF1B5E3C)),
            AccentSwatch("برونزي تراثي", "#7A5424", Color(0xFF7A5424)),
            AccentSwatch("نيلي مؤسسي", "#263A66", Color(0xFF263A66)),
            AccentSwatch("توعوي داكن", "#8E2430", Color(0xFF8E2430))
        )
    }

    var selectedTemplate by remember { mutableStateOf(PressTemplateType.OFFICIAL_STATEMENT) }
    var selectedAspectRatio by remember { mutableStateOf(PressAspectRatio.SQUARE) }

    var customHeadline by remember(selectedTemplate) { mutableStateOf(selectedTemplate.defaultHeadline) }
    var customBody by remember(selectedTemplate) { mutableStateOf(selectedTemplate.defaultBody) }
    var customBadge by remember(selectedTemplate) { mutableStateOf(selectedTemplate.defaultBadge) }
    var sourceUrl by remember { mutableStateOf(OfficialDeepLinks.OFFICIAL_WEB_URL) }
    var includeQrCode by remember { mutableStateOf(true) }

    // Template-specific controls
    var isUrgentNews by remember { mutableStateOf(true) }
    var newsPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var showPortraitInQuote by remember { mutableStateOf(true) }
    var selectedEntityPreset by remember { mutableStateOf(entityPresets.first()) }
    var customEntityName by remember { mutableStateOf(entityPresets.first().name) }
    var customEntityAccentHex by remember { mutableStateOf(entityPresets.first().accentHex) }
    var customEventMeta by remember { mutableStateOf("دعوة عامة للمشاركة والتفاعل المجتمعي عبر المنصة الرسمية") }
    var expertiseInput by remember {
        mutableStateOf(
            "استشارات الاتصال الاستراتيجي وإدارة الأزمات\n" +
                "رئاسة وإطلاق المنصات الإعلامية والمبادرات الوطنية\n" +
                "التدريب القيادي وصياغة المحتوى المؤسسي"
        )
    }
    var servicesInput by remember {
        mutableStateOf("الاستشارات الإعلامية • التدريب القيادي • المبادرات المجتمعية • خدمة المواطنين")
    }

    // Zero-permission Android Photo Picker for Template 2 (Breaking News & Press Coverage)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            newsPhotoUri = uri
        }
    }

    val currentDeepLink = remember(selectedTemplate, selectedEntityPreset) {
        when (selectedTemplate) {
            PressTemplateType.OFFICIAL_STATEMENT -> OfficialDeepLinks.statementDeepLink("official")
            PressTemplateType.BREAKING_NEWS -> OfficialDeepLinks.articleDeepLink("breaking")
            PressTemplateType.QUOTE_CARD -> OfficialDeepLinks.statementDeepLink("quote")
            PressTemplateType.INITIATIVE_POSTER -> OfficialDeepLinks.initiativeDeepLink(selectedEntityPreset.id)
            PressTemplateType.PROFESSIONAL_CARD -> OfficialDeepLinks.profileDeepLink()
        }
    }

    val designSpec = remember(
        selectedTemplate,
        selectedAspectRatio,
        customHeadline,
        customBody,
        customBadge,
        isUrgentNews,
        sourceUrl,
        currentDeepLink,
        includeQrCode,
        showPortraitInQuote,
        selectedEntityPreset,
        customEntityName,
        customEntityAccentHex,
        customEventMeta,
        expertiseInput,
        servicesInput,
        newsPhotoUri
    ) {
        PressDesignSpec(
            templateType = selectedTemplate,
            aspectRatio = selectedAspectRatio,
            headline = customHeadline,
            body = customBody,
            badge = customBadge,
            isUrgent = isUrgentNews,
            sourceUrl = sourceUrl,
            deepLinkUrl = currentDeepLink,
            includeQrCode = includeQrCode,
            showPortraitInQuote = showPortraitInQuote,
            entityName = customEntityName,
            entityEmblemRes = selectedEntityPreset.emblemRes,
            entityAccentHex = customEntityAccentHex,
            eventMetaLabel = customEventMeta,
            expertiseHighlights = expertiseInput
                .lines()
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .take(4),
            servicesHighlights = servicesInput,
            newsPhotoUri = newsPhotoUri,
            officialDateLabel = PressMediaShareHelper.currentOfficialDateString()
        )
    }

    // Single-Source-of-Truth Live Preview rendered directly by PressDesignRenderer (100% Preview == Export)
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isRenderingPreview by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    LaunchedEffect(designSpec) {
        isRenderingPreview = true
        val rendered = withContext(Dispatchers.Default) {
            PressDesignRenderer.renderPressDesignBitmap(
                context = context,
                spec = designSpec,
                scaleFactor = 0.62f
            )
        }
        previewBitmap = rendered
        isRenderingPreview = false
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Studio Header
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.2.dp, GoldPrimary),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_visual_studio_header")
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = "استوديو القوالب الصحفية",
                            tint = GoldPrimary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "استوديو القوالب الصحفية المعتمد",
                            style = MaterialTheme.typography.titleMedium,
                            color = WhiteSurface,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "5 قوالب مؤسسية متمايزة بهوية MSH وENN • تطابق تام بين المعاينة والتصدير PNG",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldLight
                        )
                    }
                }
            }
        }

        // 2. 5 Distinct Templates Selector Carousel
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "اختر القالب الصحفي (5 قوالب معتمدة ومختلفة البناء):",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.testTag("row_template_selector")
                ) {
                    items(PressTemplateType.entries, key = { it.id }) { item ->
                        val isSelected = selectedTemplate == item
                        val templateIcon = when (item) {
                            PressTemplateType.OFFICIAL_STATEMENT -> Icons.Default.Description
                            PressTemplateType.BREAKING_NEWS -> Icons.Default.Newspaper
                            PressTemplateType.QUOTE_CARD -> Icons.Default.FormatQuote
                            PressTemplateType.INITIATIVE_POSTER -> Icons.Default.Campaign
                            PressTemplateType.PROFESSIONAL_CARD -> Icons.Default.Badge
                        }
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) NavyDeep else WhiteSurface,
                            border = BorderStroke(1.5.dp, if (isSelected) GoldPrimary else CardBorder),
                            shadowElevation = if (isSelected) 4.dp else 1.dp,
                            modifier = Modifier
                                .width(204.dp)
                                .heightIn(min = 96.dp)
                                .clickable { selectedTemplate = item }
                                .testTag("template_chip_${item.id}")
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = templateIcon,
                                        contentDescription = null,
                                        tint = if (isSelected) GoldPrimary else NavyMedium,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = "${item.id + 1}. ${item.titleArabic}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isSelected) GoldLight else NavyDeep,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = item.subtitleArabic,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) TextOnDarkSecondary else TextMuted,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    lineHeight = 16.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. Aspect Ratio Switcher (1:1, 16:9, 4:5, 9:16)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "مقاس التصميم ومنصة النشر:",
                    style = MaterialTheme.typography.labelMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    PressAspectRatio.entries.forEach { ratio ->
                        val isSelected = selectedAspectRatio == ratio
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) GoldContainer else WhiteSurface,
                            border = BorderStroke(1.2.dp, if (isSelected) GoldDark else CardBorder),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .clickable { selectedAspectRatio = ratio }
                                .testTag("ratio_btn_${ratio.name}")
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = ratio.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) OnGoldContainer else NavyDeep,
                                    maxLines = 1
                                )
                                Text(
                                    text = ratio.ratioLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // 4. Live Rendered Preview Box (100% identical to exported PNG!)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "المعاينة الحية المطابقة لملف PNG النهائي:",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${selectedAspectRatio.pixelWidth}×${selectedAspectRatio.pixelHeight}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreenText,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyDark,
                    border = BorderStroke(2.dp, GoldPrimary),
                    shadowElevation = 6.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("canvas_template_preview")
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(selectedAspectRatio.aspectFloat)
                            .heightIn(max = 520.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        val bmp = previewBitmap
                        if (bmp != null) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "معاينة التصميم الصحفي: ${selectedTemplate.titleArabic}",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }
                        if (isRenderingPreview) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = NavyDark.copy(alpha = 0.78f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = GoldPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = "جاري تحديث المعاينة...",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Customization Inputs (Dynamic per Template)
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "تخصيص محتوى القالب: ${selectedTemplate.titleArabic}",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )

                    OutlinedTextField(
                        value = customHeadline,
                        onValueChange = { customHeadline = it },
                        label = {
                            Text(
                                when (selectedTemplate) {
                                    PressTemplateType.QUOTE_CARD -> "نص التصريح أو الاقتباس *"
                                    PressTemplateType.PROFESSIONAL_CARD -> "الاسم والصفة الرسمية"
                                    else -> "العنوان الرئيسي للتصميم *"
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_headline"),
                        maxLines = 3
                    )

                    OutlinedTextField(
                        value = customBody,
                        onValueChange = { customBody = it },
                        label = {
                            Text(
                                when (selectedTemplate) {
                                    PressTemplateType.QUOTE_CARD -> "مناسبة التصريح أو السياق"
                                    PressTemplateType.PROFESSIONAL_CARD -> "المسمى والتخصص التنفيذي"
                                    else -> "النص أو الملخص التفصيلي"
                                }
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_body"),
                        maxLines = 4
                    )

                    OutlinedTextField(
                        value = customBadge,
                        onValueChange = { customBadge = it },
                        label = { Text("شارة التصنيف (Badge)") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_custom_badge"),
                        singleLine = true
                    )

                    // Template 2 Specific: Photo Picker & Urgent Toggle
                    if (selectedTemplate == PressTemplateType.BREAKING_NEWS) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("btn_pick_breaking_news_photo"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.2.dp, NavyDeep)
                            ) {
                                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (newsPhotoUri != null) "تغيير صورة الخبر" else "اختيار صورة للخبر",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            if (newsPhotoUri != null) {
                                IconButton(
                                    onClick = { newsPhotoUri = null },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("btn_clear_breaking_news_photo")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "إزالة الصورة", tint = UrgentRedText)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("تفعيل شارة «عاجل» الحمراء", style = MaterialTheme.typography.bodyMedium, color = NavyDeep)
                            Switch(
                                checked = isUrgentNews,
                                onCheckedChange = { isUrgentNews = it },
                                modifier = Modifier.testTag("switch_urgent_badge")
                            )
                        }
                    }

                    // Template 3 Specific: Portrait Medallion Toggle
                    if (selectedTemplate == PressTemplateType.QUOTE_CARD) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("إظهار صورة المستشار الرسمية بالتصميم", style = MaterialTheme.typography.bodyMedium, color = NavyDeep)
                            Switch(
                                checked = showPortraitInQuote,
                                onCheckedChange = { showPortraitInQuote = it },
                                modifier = Modifier.testTag("switch_quote_portrait")
                            )
                        }
                    }

                    // Template 4 Specific: Entity Emblem, Name, Event Label & Secondary Accent Swatch
                    if (selectedTemplate == PressTemplateType.INITIATIVE_POSTER) {
                        Text("هوية المبادرة أو الكيان المعلن:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(entityPresets, key = { it.id }) { preset ->
                                val selected = selectedEntityPreset.id == preset.id
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        selectedEntityPreset = preset
                                        customEntityName = preset.name
                                        customEntityAccentHex = preset.accentHex
                                    },
                                    label = { Text(preset.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        OutlinedTextField(
                            value = customEntityName,
                            onValueChange = { customEntityName = it },
                            label = { Text("اسم المبادرة أو الجهة / الفعالية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = customEventMeta,
                            onValueChange = { customEventMeta = it },
                            label = { Text("شريط الدعوة أو موعد وتفاصيل الفعالية") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("اللون الثانوي للهوية المرافقة:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            accentSwatches.forEach { swatch ->
                                val active = customEntityAccentHex.equals(swatch.hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(swatch.color)
                                        .border(
                                            width = if (active) 3.dp else 1.dp,
                                            color = if (active) GoldPrimary else CardBorder,
                                            shape = CircleShape
                                        )
                                        .clickable { customEntityAccentHex = swatch.hex },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (active) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = swatch.label,
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Template 5 Specific: Expertise Bullets & Core Services
                    if (selectedTemplate == PressTemplateType.PROFESSIONAL_CARD) {
                        OutlinedTextField(
                            value = expertiseInput,
                            onValueChange = { expertiseInput = it },
                            label = { Text("أبرز الخبرات والمؤهلات (سطر لكل بند)") },
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = servicesInput,
                            onValueChange = { servicesInput = it },
                            label = { Text("شريط الخدمات والمسارات المؤسسية") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    HorizontalDivider(color = CardBorder)

                    // Source URL & QR Toggle
                    OutlinedTextField(
                        value = sourceUrl,
                        onValueChange = { sourceUrl = it },
                        label = { Text("رابط الخبر أو الموقع الرسمي (للمشاركة ورمز QR)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_studio_source_url")
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("تضمين رمز QR قابل للمسح داخل التصميم", style = MaterialTheme.typography.bodyMedium, color = NavyDeep, fontWeight = FontWeight.SemiBold)
                            Text("يوجه مباشرة إلى الرابط الأصلي أو الموقع الرسمي ENN", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        }
                        Switch(
                            checked = includeQrCode,
                            onCheckedChange = { includeQrCode = it },
                            modifier = Modifier.testTag("switch_include_qr")
                        )
                    }
                }
            }
        }

        // 6. Export, MediaStore Save, Copy Link & Explicit Text Share Actions
        item {
            val shareCaption = remember(customHeadline, customBody, sourceUrl, currentDeepLink) {
                OfficialDeepLinks.buildShareCaption(
                    title = customHeadline,
                    body = customBody,
                    originalSourceUrl = sourceUrl,
                    inAppDeepLink = currentDeepLink
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = {
                        if (isExporting) return@Button
                        isExporting = true
                        coroutineScope.launch {
                            try {
                                val file = withContext(Dispatchers.Default) {
                                    val fullBitmap = PressDesignRenderer.renderPressDesignBitmap(
                                        context = context,
                                        spec = designSpec,
                                        scaleFactor = 1.0f
                                    )
                                    PressMediaShareHelper.saveBitmapToShareCache(
                                        context = context,
                                        bitmap = fullBitmap,
                                        filePrefix = "msh_${selectedTemplate.name.lowercase()}"
                                    )
                                }
                                PressMediaShareHelper.sharePngWithCaption(
                                    context = context,
                                    pngFile = file,
                                    subject = customHeadline.ifBlank { selectedTemplate.titleArabic },
                                    caption = shareCaption
                                )
                            } catch (e: Exception) {
                                Toast.makeText(context, "تعذر تجهيز ملف الصورة للمشاركة: ${e.message}", Toast.LENGTH_SHORT).show()
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .testTag("btn_share_institutional_template"),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = NavyDark
                    ),
                    shape = RoundedCornerShape(12.dp),
                    elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp),
                    enabled = !isExporting
                ) {
                    if (isExporting) {
                        CircularProgressIndicator(modifier = Modifier.size(20.dp), color = NavyDark, strokeWidth = 2.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري توليد ملف PNG بدقة عالية...", fontWeight = FontWeight.Bold)
                    } else {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "مشاركة التصميم الرسمي (PNG + الروابط)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            if (isExporting) return@OutlinedButton
                            isExporting = true
                            coroutineScope.launch {
                                try {
                                    val result = withContext(Dispatchers.IO) {
                                        val fullBitmap = PressDesignRenderer.renderPressDesignBitmap(
                                            context = context,
                                            spec = designSpec,
                                            scaleFactor = 1.0f
                                        )
                                        PressMediaShareHelper.saveBitmapToGalleryMediaStore(
                                            context = context,
                                            bitmap = fullBitmap,
                                            filePrefix = "MSH_${selectedTemplate.name}"
                                        )
                                    }
                                    if (result.success) {
                                        Toast.makeText(
                                            context,
                                            "تم حفظ التصميم PNG بالمعرض: ${result.displayPath}",
                                            Toast.LENGTH_LONG
                                        ).show()
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "تعذر حفظ التصميم: ${result.errorMessage ?: "خطأ غير متوقع"}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_save_institutional_template"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, NavyDeep),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep),
                        enabled = !isExporting
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ PNG بالجهاز", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = {
                            val linkToCopy = OfficialDeepLinks.resolveQrUrl(sourceUrl, currentDeepLink)
                            PressMediaShareHelper.copyLinkToClipboard(context, linkToCopy)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("btn_studio_copy_link"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, GoldDark),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep)
                    ) {
                        Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("نسخ الرابط", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(
                    onClick = {
                        PressMediaShareHelper.shareTextOnly(
                            context = context,
                            subject = customHeadline.ifBlank { selectedTemplate.titleArabic },
                            text = shareCaption
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("btn_studio_share_text_only")
                ) {
                    Icon(Icons.Default.TextFields, contentDescription = null, modifier = Modifier.size(18.dp), tint = NavyMedium)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "مشاركة نصية فقط (بدون صورة PNG)",
                        style = MaterialTheme.typography.labelMedium,
                        color = NavyMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

// Backward-compatible wrappers delegating directly to PressDesignRenderer & PressMediaShareHelper
fun renderTemplateToBitmap(
    context: Context,
    templateIndex: Int,
    headline: String,
    body: String,
    badge: String,
    aspectRatio: TemplateAspectRatio
): Bitmap {
    val templateType = PressTemplateType.fromId(templateIndex.coerceIn(0, PressTemplateType.entries.lastIndex))
    val spec = PressDesignSpec(
        templateType = templateType,
        aspectRatio = aspectRatio.toPressAspectRatio(),
        headline = headline,
        body = body,
        badge = badge
    )
    return PressDesignRenderer.renderPressDesignBitmap(context, spec, scaleFactor = 1.0f)
}

fun saveBitmapToCache(context: Context, bitmap: Bitmap): File =
    PressMediaShareHelper.saveBitmapToShareCache(context, bitmap)

fun shareTemplateImage(context: Context, file: File, title: String) {
    PressMediaShareHelper.sharePngWithCaption(
        context = context,
        pngFile = file,
        subject = title,
        caption = OfficialDeepLinks.buildShareCaption(
            title = title,
            inAppDeepLink = OfficialDeepLinks.statementDeepLink("official")
        )
    )
}

fun saveBitmapToDevice(context: Context, bitmap: Bitmap): Boolean =
    PressMediaShareHelper.saveBitmapToGalleryMediaStore(context, bitmap).success
