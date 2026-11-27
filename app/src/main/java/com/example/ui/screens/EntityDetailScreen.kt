package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.example.model.EntityCategory
import com.example.model.EntitySpecialRoute
import com.example.model.OfficialEntity
import com.example.model.OfficialEntityCatalog
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.localizedLabel
import com.example.ui.util.localizedName
import com.example.ui.util.localizedObjectives
import com.example.ui.util.localizedScope
import com.example.ui.util.localizedShortName
import com.example.ui.util.localizedStatus
import com.example.ui.util.localizedSummary
import com.example.ui.util.localizedTagline
import com.example.ui.util.localizedVision
import com.example.ui.util.tr

@Composable
fun EntityDetailScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEnglish = uiState.isEnglish
    val entity: OfficialEntity = uiState.selectedOfficialEntity ?: uiState.officialEntities.firstOrNull()
        ?: OfficialEntityCatalog.entities.first()
    val logoRes = remember(entity.logoKey, entity.id, entity.name) {
        OfficialEntityCatalog.resolveLogoForEntityOrInitiative(entity.logoKey.ifBlank { entity.id }, entity.name)
    }
    var showRegistrationDialog by remember { mutableStateOf(false) }

    val templateTag = when (entity.category) {
        EntityCategory.COMMUNITY_INITIATIVE -> "entity_template_initiative"
        EntityCategory.NATIONAL_CAMPAIGN -> "entity_template_campaign"
        EntityCategory.MEDIA_NETWORK -> "entity_template_media_enn"
        EntityCategory.POLITICAL_COALITION -> "entity_template_political"
        EntityCategory.SYNDICATE_UNION -> "entity_template_union"
    }

    val heroGradient = when (entity.category) {
        EntityCategory.COMMUNITY_INITIATIVE -> listOf(MshLeadershipBlue, MshPetroleumBlue)
        EntityCategory.NATIONAL_CAMPAIGN -> listOf(MshLeadershipAnchor, MshLeadershipBlue, MshPetroleumBlue)
        EntityCategory.MEDIA_NETWORK -> listOf(MshPetroleumElevated, MshLeadershipBlue, MshLeadershipAnchor)
        EntityCategory.POLITICAL_COALITION -> listOf(MshLeadershipAnchor, MshPetroleumBlue)
        EntityCategory.SYNDICATE_UNION -> listOf(MshLeadershipBlue, MshPetroleumElevated)
    }

    val categoryIcon: ImageVector = when (entity.category) {
        EntityCategory.COMMUNITY_INITIATIVE -> Icons.Default.VolunteerActivism
        EntityCategory.NATIONAL_CAMPAIGN -> Icons.Default.Shield
        EntityCategory.MEDIA_NETWORK -> Icons.Default.Newspaper
        EntityCategory.POLITICAL_COALITION -> Icons.Default.Gavel
        EntityCategory.SYNDICATE_UNION -> Icons.Default.Groups
    }

    val overviewTitle = when (entity.category) {
        EntityCategory.COMMUNITY_INITIATIVE -> tr(isEnglish, "رسالة المبادرة والعمل المجتمعي", "Initiative Mission & Community Purpose")
        EntityCategory.NATIONAL_CAMPAIGN -> tr(isEnglish, "القضية الوطنية وموقف الحملة", "National Cause & Campaign Stance")
        EntityCategory.MEDIA_NETWORK -> tr(isEnglish, "الهوية الإعلامية والرسالة التحريرية", "Media Identity & Editorial Mission")
        EntityCategory.POLITICAL_COALITION -> tr(isEnglish, "التعريف المؤسسي والرؤية الوطنية", "Institutional Overview & National Vision")
        EntityCategory.SYNDICATE_UNION -> tr(isEnglish, "التعريف النقابي والرسالة المهنية", "Syndicate Overview & Professional Mission")
    }

    val objectivesTitle = when (entity.category) {
        EntityCategory.COMMUNITY_INITIATIVE -> tr(isEnglish, "أهداف المبادرة ومسارات الأثر", "Initiative Objectives & Impact Areas")
        EntityCategory.NATIONAL_CAMPAIGN -> tr(isEnglish, "محاور التوعية وأهداف الحملة الوطنية", "Awareness Pillars & Campaign Objectives")
        EntityCategory.MEDIA_NETWORK -> tr(isEnglish, "الميثاق التحريري وأهداف الشبكة", "Editorial Charter & Media Objectives")
        EntityCategory.POLITICAL_COALITION -> tr(isEnglish, "مسارات العمل العام والأهداف الاستراتيجية", "Core Program Tracks & Strategic Goals")
        EntityCategory.SYNDICATE_UNION -> tr(isEnglish, "أهداف الاتحاد ومجالات التأهيل", "Union Objectives & Membership Tracks")
    }

    val localizedObjectives = remember(entity.id, entity.objectives, isEnglish) {
        entity.localizedObjectives(isEnglish)
    }
    val localizedScope = remember(entity.id, entity.beneficiariesOrScope, isEnglish) {
        entity.localizedScope(isEnglish)
    }
    val publishedEnnNews = remember(uiState.newsList) {
        uiState.newsList.filter { !it.isDraft && it.isVisible }.take(3)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("entity_detail_screen"),
        topBar = {
            OfficialTopBar(
                title = entity.localizedShortName(isEnglish),
                subtitle = entity.category.localizedLabel(isEnglish),
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    if (uiState.isCurrentStaffOwner) {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER) },
                            modifier = Modifier.testTag("btn_entity_detail_owner_manage")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = tr(isEnglish, "إدارة الكيان", "Manage Entity"),
                                tint = MshChampagneGold
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MshIvory)
                .testTag(templateTag),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Official Uncropped Logo & Category-Tailored Institutional Hero Card
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MshLeadershipBlue,
                    border = BorderStroke(1.5.dp, MshChampagneGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Brush.verticalGradient(colors = heroGradient))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(MshChampagneGoldDark, MshChampagneGoldLight, MshChampagneGold)
                                    )
                                )
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // High-resolution uncropped original logo container (ContentScale.Fit)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite,
                                border = BorderStroke(1.5.dp, MshChampagneGold),
                                shadowElevation = 4.dp,
                                modifier = Modifier
                                    .fillMaxWidth(0.72f)
                                    .heightIn(min = 170.dp, max = 210.dp)
                                    .testTag("entity_detail_logo_${entity.id}")
                            ) {
                                Image(
                                    painter = painterResource(id = logoRes),
                                    contentDescription = tr(
                                        isEnglish,
                                        "الشعار الرسمي لـ ${entity.name}",
                                        "Official emblem of ${entity.localizedName(true)}"
                                    ),
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(12.dp)
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MshChampagneGold,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = categoryIcon,
                                            contentDescription = null,
                                            tint = MshLeadershipAnchor,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = entity.category.localizedLabel(isEnglish),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MshLeadershipAnchor,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Surface(
                                    color = MshPetroleumBlue,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = entity.localizedStatus(isEnglish),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MshChampagneGoldLight,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Text(
                                text = entity.localizedName(isEnglish),
                                style = MaterialTheme.typography.titleLarge,
                                color = PureWhite,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )

                            if (entity.tagline.isNotBlank()) {
                                Text(
                                    text = "«${entity.localizedTagline(isEnglish)}»",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MshChampagneGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center
                                )
                            }

                            Text(
                                text = tr(
                                    isEnglish,
                                    "تحت إشراف المستشار الدكتور محمد صالح حنفي",
                                    "Under the leadership of Counselor Dr. Mohamed Saleh Hanafy"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = OffWhiteText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // 2. Category-Tailored Overview & Vision Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = categoryIcon,
                                contentDescription = null,
                                tint = MshLeadershipBlue,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = overviewTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MshLeadershipBlue,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = entity.localizedSummary(isEnglish),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MshCharcoalText,
                            lineHeight = 24.sp
                        )
                        if (entity.vision.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MshIvory,
                                border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.55f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = tr(isEnglish, "الرؤية المعتمدة:", "Approved Vision:"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = GoldDark,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = entity.localizedVision(isEnglish),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MshCharcoalText,
                                        lineHeight = 21.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Category-Specific Specialized Section (only backed by verified real data)
            when (entity.category) {
                EntityCategory.COMMUNITY_INITIATIVE -> {
                    if (localizedScope.isNotBlank()) {
                        item {
                            EntityScopeHighlightCard(
                                icon = Icons.Default.Public,
                                badgeLabel = tr(isEnglish, "نطاق الأثر المجتمعي", "Community Impact Scope"),
                                scopeValue = localizedScope,
                                description = tr(
                                    isEnglish,
                                    "تعمل المبادرة وفق آليات تطوعية وتنسيقية منظمة لخدمة الأسر والشباب والمجتمع المحلي.",
                                    "Operates through structured volunteer and coordination channels serving families, youth, and local communities."
                                )
                            )
                        }
                    }
                }
                EntityCategory.NATIONAL_CAMPAIGN -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MshLeadershipBlue,
                            border = BorderStroke(1.2.dp, MshChampagneGold),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_campaign_awareness_guidance")
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Campaign,
                                        contentDescription = null,
                                        tint = MshChampagneGold,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Text(
                                        text = tr(isEnglish, "التوعية وإرشادات الإبلاغ والمشاركة", "Awareness & Official Reporting Guidance"),
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "لتقديم بلاغ توعوي أو طلب إرشاد ومشاركة ميدانية ضمن هذه الحملة الوطنية، يُرجى استخدام بوابة شكاوى ونداءات المواطنين أو قنوات التواصل المعتمدة داخل التطبيق لضمان السرية والمتابعة الموثّقة.",
                                        "To submit a civic concern, request preventive guidance, or participate in this national campaign, please use the confidential Citizen Complaints portal or Official Contact channels inside the app."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffWhiteText,
                                    lineHeight = 21.sp
                                )
                                if (localizedScope.isNotBlank()) {
                                    Surface(
                                        color = MshPetroleumBlue,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(0.8.dp, MshChampagneGold.copy(alpha = 0.55f))
                                    ) {
                                        Text(
                                            text = "${tr(isEnglish, "نطاق الحملة:", "Campaign Focus:")} $localizedScope",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MshChampagneGoldLight,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        )
                                    }
                                }
                                OutlinedButton(
                                    onClick = { viewModel.navigateToServiceSubView(5) },
                                    border = BorderStroke(1.2.dp, MshChampagneGold),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MshChampagneGoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(46.dp)
                                        .testTag("btn_campaign_to_complaints")
                                ) {
                                    Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MshChampagneGold, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = tr(isEnglish, "تقديم بلاغ أو نداء مواطن بسرية", "Submit Confidential Citizen Report"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                EntityCategory.MEDIA_NETWORK -> {
                    if (entity.specialRoute == EntitySpecialRoute.ENN_NEWS_CENTER && publishedEnnNews.isNotEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = PureWhite,
                                border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.7f)),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_enn_latest_preview")
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Feed,
                                                contentDescription = null,
                                                tint = MshLeadershipBlue,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Text(
                                                text = tr(isEnglish, "أحدث تغطيات شبكة ENN", "Latest ENN Press Coverage"),
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MshLeadershipBlue,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = tr(isEnglish, "الأرشيف ←", "All →"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldDark,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable { viewModel.navigateToNewsCategory("ALL") }
                                        )
                                    }

                                    publishedEnnNews.forEach { article ->
                                        Surface(
                                            onClick = { viewModel.selectNewsArticle(article) },
                                            shape = RoundedCornerShape(12.dp),
                                            color = MshIvory,
                                            border = BorderStroke(0.9.dp, CardBorder),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("enn_detail_article_${article.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(
                                                    modifier = Modifier.weight(1f),
                                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                                ) {
                                                    Text(
                                                        text = article.title,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        color = MshLeadershipBlue,
                                                        fontWeight = FontWeight.Bold,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = "${article.category} • ${article.publishedDate}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary
                                                    )
                                                }
                                                Spacer(modifier = Modifier.width(8.dp))
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                                    contentDescription = null,
                                                    tint = GoldDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                EntityCategory.POLITICAL_COALITION -> {
                    if (localizedScope.isNotBlank()) {
                        item {
                            EntityScopeHighlightCard(
                                icon = Icons.Default.AccountBalance,
                                badgeLabel = tr(isEnglish, "الإطار التنظيمي ومسار التأسيس", "Institutional & Organizational Track"),
                                scopeValue = localizedScope,
                                description = tr(
                                    isEnglish,
                                    "يرتكز العمل على البناء المؤسسي المنضبط وتأهيل الكفاءات الوطنية وفق الأطر القانونية والتنظيمية المعتمدة.",
                                    "Built on structured institutional frameworks and preparing national competencies in accordance with approved legal and organizational pathways."
                                )
                            )
                        }
                    }
                }
                EntityCategory.SYNDICATE_UNION -> {
                    if (localizedScope.isNotBlank()) {
                        item {
                            EntityScopeHighlightCard(
                                icon = Icons.Default.Groups,
                                badgeLabel = tr(isEnglish, "نطاق العمل النقابي والتأهيلي", "Syndicate & Training Scope"),
                                scopeValue = localizedScope,
                                description = tr(
                                    isEnglish,
                                    "تُراجع طلبات العضوية عبر بوابة الاتحاد المخصصة دون رسوم مستحدثة أو التزامات غير معتمدة.",
                                    "Membership applications are reviewed through the dedicated Union Portal with full transparency and zero unapproved fees."
                                )
                            )
                        }
                    }
                }
            }

            // 4. Strategic Objectives
            if (localizedObjectives.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, CardBorder),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = objectivesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                color = MshLeadershipBlue,
                                fontWeight = FontWeight.Bold
                            )
                            localizedObjectives.forEachIndexed { idx, obj ->
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(MshLeadershipBlue),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MshChampagneGoldLight,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        text = obj,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MshCharcoalText,
                                        lineHeight = 22.sp,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 5. Official Updates & Announcements for this Entity (rendered ONLY when real announcements exist)
            if (entity.announcements.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = tr(isEnglish, "مستجدات وبيانات الكيان", "Official Updates & Announcements"),
                        subtitle = tr(isEnglish, "آخر التحديثات المعتمدة من المكتب التنفيذي", "Latest verified updates from the Executive Office")
                    )
                }
                items(entity.announcements, key = { it.id }) { ann ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = PureWhite,
                        border = BorderStroke(1.dp, if (ann.isPinned) MshChampagneGold else CardBorder),
                        modifier = Modifier.fillMaxWidth()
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
                                Text(
                                    text = ann.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MshLeadershipBlue,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                if (ann.date.isNotBlank()) {
                                    StatusTag(
                                        text = ann.date,
                                        color = GoldDark,
                                        backgroundColor = MshChampagneGold.copy(alpha = 0.2f)
                                    )
                                }
                            }
                            Text(
                                text = ann.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }
            }

            // 6. Contextual Primary Actions
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (entity.specialRoute) {
                        EntitySpecialRoute.MEDIA_UNION_PORTAL -> {
                            Button(
                                onClick = { viewModel.navigateTo(AppDestination.MEDIA_UNION_PORTAL) },
                                colors = ButtonDefaults.buttonColors(containerColor = MshChampagneGold, contentColor = MshLeadershipAnchor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("btn_entity_open_media_union_portal")
                            ) {
                                Icon(Icons.Default.HowToReg, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(isEnglish, "الدخول إلى بوابة عضوية اتحاد إعلاميين مصر", "Enter Egyptian Media Union Membership Portal"),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        EntitySpecialRoute.RADIO_EGYPT_NOW -> {
                            Button(
                                onClick = { viewModel.navigateTo(AppDestination.RADIO_EGYPT_NOW) },
                                colors = ButtonDefaults.buttonColors(containerColor = MshChampagneGold, contentColor = MshLeadershipAnchor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("btn_entity_open_radio_rnn")
                            ) {
                                Icon(Icons.Default.Radio, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(isEnglish, "فتح صفحة إذاعة راديو مصر الآن (RNN)", "Open Radio Egypt Now (RNN)"),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        EntitySpecialRoute.ENN_NEWS_CENTER -> {
                            Button(
                                onClick = { viewModel.navigateToNewsCategory("ALL") },
                                colors = ButtonDefaults.buttonColors(containerColor = MshChampagneGold, contentColor = MshLeadershipAnchor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("btn_entity_open_enn_news")
                            ) {
                                Icon(Icons.Default.Newspaper, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(isEnglish, "استعراض أخبار وبيانات شبكة ENN", "Browse ENN News & Official Statements"),
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            if (entity.externalUrl.startsWith("https://")) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(entity.externalUrl)))
                                        }.onFailure {
                                            Toast.makeText(
                                                context,
                                                tr(isEnglish, "تعذر فتح الموقع الرسمي", "Unable to open official website"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        }
                                    },
                                    border = BorderStroke(1.4.dp, MshLeadershipBlue),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("btn_entity_open_enn_web")
                                ) {
                                    Icon(Icons.Default.Public, contentDescription = null, tint = MshLeadershipBlue, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = tr(isEnglish, "زيارة الموقع الرسمي للشبكة", "Visit Official ENN Website"),
                                        color = MshLeadershipBlue,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        EntitySpecialRoute.STANDARD -> {
                            val joinButtonLabel = when (entity.category) {
                                EntityCategory.NATIONAL_CAMPAIGN -> tr(isEnglish, "سجل للمشاركة والتطوع في الحملة الوطنية", "Join or Volunteer for This National Campaign")
                                EntityCategory.POLITICAL_COALITION -> tr(isEnglish, "طلب الانضمام والتنسيق المؤسسي", "Request Institutional Participation & Coordination")
                                else -> tr(isEnglish, "سجل للمشاركة أو التطوع في هذا الكيان", "Register to Participate or Volunteer")
                            }
                            Button(
                                onClick = { showRegistrationDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = MshChampagneGold, contentColor = MshLeadershipAnchor),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("btn_entity_join_register")
                            ) {
                                Icon(Icons.Default.AssignmentInd, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(joinButtonLabel, fontWeight = FontWeight.ExtraBold)
                            }
                        }
                    }

                    if (entity.facebookUrl.startsWith("https://")) {
                        com.example.ui.components.EntityOfficialFacebookButton(
                            entityId = entity.id,
                            facebookUrl = entity.facebookUrl,
                            isEnglish = isEnglish
                        )
                    }

                    OutlinedButton(
                        onClick = { viewModel.navigateTo(AppDestination.PUBLIC_CONTACT) },
                        border = BorderStroke(1.2.dp, MshPetroleumBlue),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_entity_contact_office")
                    ) {
                        Icon(Icons.Default.ConnectWithoutContact, contentDescription = null, tint = MshPetroleumBlue, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(isEnglish, "التنسيق المباشر عبر قنوات التواصل المعتمدة", "Coordinate via Official Contact Channels"),
                            color = MshPetroleumBlue,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    if (showRegistrationDialog) {
        InitiativeRegistrationDialog(
            initiative = entity.toInitiativeItem(),
            isEnglish = isEnglish,
            onDismiss = { showRegistrationDialog = false },
            onSubmit = { name, phone, city, contributionType, notes ->
                viewModel.submitInitiativeRegistration(
                    initiativeId = entity.id,
                    initiativeName = entity.name,
                    applicantName = name,
                    phone = phone,
                    city = city,
                    contributionType = contributionType,
                    notes = notes,
                    onSuccess = { showRegistrationDialog = false }
                )
            }
        )
    }
}

@Composable
private fun EntityScopeHighlightCard(
    icon: ImageVector,
    badgeLabel: String,
    scopeValue: String,
    description: String
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MshPetroleumBlue,
        border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.85f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(MshChampagneGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MshLeadershipAnchor,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MshChampagneGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = scopeValue,
                        style = MaterialTheme.typography.titleSmall,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = OffWhiteText,
                lineHeight = 20.sp
            )
        }
    }
}
