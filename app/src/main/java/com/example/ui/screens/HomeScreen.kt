package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.data.SampleDataProvider
import com.example.model.CounselorBiography
import com.example.model.NewsArticle
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.ui.util.localizedShortName
import com.example.ui.util.tr

@Composable
fun HomeScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEnglish = uiState.isEnglish
    var showBioDialog by remember { mutableStateOf(false) }
    var showEditBioDialog by remember { mutableStateOf(false) }
    var showEditWelcomeDialog by remember { mutableStateOf(false) }

    val listState = key(uiState.homeScrollResetToken) {
        rememberLazyListState(
            initialFirstVisibleItemIndex = uiState.homeScrollIndex,
            initialFirstVisibleItemScrollOffset = uiState.homeScrollOffset
        )
    }

    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .collect { scrolling ->
                if (!scrolling) {
                    viewModel.updateHomeScrollPosition(
                        listState.firstVisibleItemIndex,
                        listState.firstVisibleItemScrollOffset
                    )
                }
            }
    }

    DisposableEffect(listState) {
        onDispose {
            viewModel.updateHomeScrollPosition(
                listState.firstVisibleItemIndex,
                listState.firstVisibleItemScrollOffset
            )
        }
    }

    val publishedHomeNews = remember(uiState.newsList) {
        uiState.newsList.filter { !it.isDraft && it.isVisible }.let {
            if (it.isEmpty()) SampleDataProvider.sampleNews.filter { s -> !s.isDraft && s.isVisible } else it
        }
    }

    val visibleOfficialEntities = remember(uiState.officialEntities) {
        uiState.officialEntities.filter { it.isVisible }.sortedBy { it.displayOrder }
    }

    val featuredSlides = remember(publishedHomeNews, uiState.initiativesList) {
        buildList {
            publishedHomeNews.take(4).forEach { article ->
                add(HomeFeaturedSlide.NewsSlide(article))
            }
            uiState.initiativesList.take(2).forEach { initiative ->
                add(HomeFeaturedSlide.InitiativeSlide(initiative))
            }
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(RoyalNavyBg)
            .testTag("home_lazy_column"),
        contentPadding = PaddingValues(bottom = 84.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // 1. Official Identity & Unobstructed Portrait Hero Card
        item(key = "home_hero_card") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyDeep,
                border = BorderStroke(1.6.dp, RoyalGold),
                shadowElevation = 8.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Independent Top Identity Header ABOVE Portrait (zero overlay on image)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(RoyalNavyDeep, RoyalNavyCard)
                                )
                            )
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(62.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .border(2.dp, RoyalGold, RoundedCornerShape(14.dp))
                                        .background(RoyalNavyDeep),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.msh_official_logo),
                                        contentDescription = "الشعار الرسمي MSH لمركز القيادة والتواصل",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }

                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isEnglish) "Counselor Dr. Mohamed Saleh Hanafy" else uiState.officialBiography.fullTitle.ifBlank { "المستشار الدكتور محمد صالح حنفي" },
                                        style = MaterialTheme.typography.titleLarge,
                                        color = PureWhite,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = tr(isEnglish, "مركز القيادة والتواصل لخدمة المواطنين", "Command, Communication & Citizen Service Center"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RoyalGoldLight,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.width(8.dp))

                            Surface(
                                color = RoyalGold,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "home_logo_live_pulse")
                                    val alpha by infiniteTransition.animateFloat(
                                        initialValue = 0.35f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(650, easing = LinearEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "home_live_dot_alpha"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(RoyalNavyDeep.copy(alpha = alpha))
                                    )
                                    Text(
                                        text = tr(isEnglish, "البوابة الرسمية", "Official Portal"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalNavyDeep,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(thickness = 1.2.dp, color = RoyalGold.copy(alpha = 0.55f))

                    // Unobstructed Official Portrait (preserves original 1:1 aspect ratio, zero overlaid text or banner)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalNavyDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_hanafy_bio_portrait),
                            contentDescription = "الصورة الرسمية المعتمدة للمستشار الدكتور محمد صالح حنفي",
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .testTag("img_home_official_desk"),
                            contentScale = ContentScale.Fit,
                            alignment = Alignment.Center
                        )
                    }

                    HorizontalDivider(thickness = 1.2.dp, color = RoyalGold.copy(alpha = 0.55f))

                    // Role, Brief Intro, Motto & Clear Classic Gold CTA inside Hero Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalNavyDeep)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (isEnglish) {
                                "Media & Management Consultant • Crisis & Strategic Communication Expert • Chair of Egypt Now News (ENN) & Radio Egypt Now (RNN)"
                            } else {
                                uiState.officialBiography.officialRole
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = OffWhiteText,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            lineHeight = 22.sp
                        )

                        val heroIntroParagraph = remember(uiState.officialBiography.briefBio, isEnglish) {
                            if (isEnglish) {
                                "Egyptian media and public-service leader bridging journalism, institutional management, strategic communication, and 12 active national initiatives and media platforms."
                            } else {
                                uiState.officialBiography.briefBio
                                    .split("\n\n")
                                    .firstOrNull()
                                    ?.trim()
                                    .orEmpty()
                                    .ifBlank { uiState.officialBiography.briefBio.trim() }
                            }
                        }
                        if (heroIntroParagraph.isNotBlank()) {
                            Text(
                                text = heroIntroParagraph,
                                style = MaterialTheme.typography.bodySmall,
                                color = OffWhiteText.copy(alpha = 0.90f),
                                textAlign = TextAlign.Center,
                                lineHeight = 22.sp,
                                modifier = Modifier.testTag("home_hero_brief_bio")
                            )
                        }

                        Surface(
                            color = RoyalNavyCard,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, RoyalGold),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (isEnglish) {
                                    "“Responsible Media... Conscious Leadership... Institutional Impact.”"
                                } else {
                                    "«${uiState.officialBiography.officialMotto.ifBlank { "إعلام مسؤول.. قيادة واعية.. وعمل مؤسسي يصنع أثراً." }}»"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalGoldLight,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            )
                        }

                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.ABOUT_US) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoyalGold,
                                contentColor = RoyalNavyDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_hero_biography_cta")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Badge,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = tr(isEnglish, "استعراض السيرة المهنية والمسيرة القيادية", "Explore Biography & Leadership Profile"),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }

                        if (uiState.isCurrentStaffOwner) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { showEditBioDialog = true },
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("btn_home_edit_bio")
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr(isEnglish, "تعديل السيرة", "Edit Bio"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                                OutlinedButton(
                                    onClick = { showEditWelcomeDialog = true },
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp)
                                        .testTag("btn_home_edit_welcome_message")
                                ) {
                                    Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(tr(isEnglish, "تعديل الترحيب", "Edit Welcome"), style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 1.5 Verified Institutional Impact Strip (strictly 3 verified facts)
        item(key = "home_verified_impact_strip") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp, vertical = 4.dp)
            ) {
                com.example.ui.components.VerifiedInstitutionalImpactStrip(
                    entitiesCount = visibleOfficialEntities.size.coerceAtLeast(12),
                    isEnglish = isEnglish
                )
            }
        }

        // 2. Inline Daily Wisdom Card («حكمة اليوم» — مباشر بعد بطاقة الصورة الرسمية داخل التمرير الطبيعي)
        uiState.todayWisdom?.let { todayWisdom ->
            item(key = "home_daily_wisdom_inline") {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("card_home_daily_wisdom_entry")
                ) {
                    DailyWisdomInlineCard(
                        wisdom = todayWisdom,
                        isExpanded = uiState.isWisdomBannerExpanded,
                        isHidden = uiState.isWisdomBannerHidden,
                        onToggleExpand = { viewModel.toggleWisdomBannerExpanded() },
                        onHide = { viewModel.hideWisdomBanner() },
                        onReopen = { viewModel.reopenWisdomBanner() },
                        onOpenWisdomScreen = { viewModel.navigateTo(AppDestination.DAILY_WISDOM) },
                        isChallengeCompleted = uiState.isTodayChallengeCompleted,
                        isEnglish = isEnglish
                    )
                }
            }
        }

        // 3. Single Unified Auto-Advancing Featured News Showcase (4.5s interval, swipeable, pauses on touch)
        if (publishedHomeNews.isNotEmpty()) {
            item(key = "home_auto_news_showcase") {
                Spacer(modifier = Modifier.height(10.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    AutoAdvancingNewsShowcase(
                        articles = publishedHomeNews,
                        onArticleClick = { article -> viewModel.selectNewsArticle(article) },
                        onViewAllClick = { viewModel.navigateToNewsCategory("ALL") },
                        autoAdvanceIntervalMs = 4500L,
                        isEnglish = isEnglish
                    )
                }
            }
        }

        // 4. Elevated Auto-Advancing 12 Official Entities Showcase (distinct Navy/Petroleum/Gold cards, zero extra top whitespace)
        if (visibleOfficialEntities.isNotEmpty()) {
            item(key = "home_auto_initiatives_showcase") {
                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 720.dp)
                        .padding(horizontal = 16.dp)
                ) {
                    AutoAdvancingOfficialEntitiesShowcase(
                        entities = visibleOfficialEntities,
                        onEntityClick = { selected -> viewModel.openOfficialEntity(selected) },
                        onViewAllClick = { viewModel.navigateTo(AppDestination.NATIONAL_INITIATIVES) },
                        autoAdvanceIntervalMs = 4500L,
                        isEnglish = isEnglish
                    )
                }
            }
        }

        // 5. Organized Editorial Portal Sections (All 8 Official Portal Areas + Citizen Tracking Bar)
        item(key = "home_sections_header") {
            SectionHeader(
                title = tr(isEnglish, "بوابة الأقسام والخدمات المتكاملة", "Integrated Portal Sections & Services"),
                subtitle = tr(isEnglish, "وصول مباشر للمحاور الثمانية والخدمات الإعلامية والمجتمعية", "Direct access to official services, media & citizen tools"),
                titleColor = PureWhite,
                subtitleColor = RoyalGoldLight,
                actionColor = RoyalGold,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        item(key = "home_bento_grid") {
            BentoGridHomeHub(
                onOpenBiography = { viewModel.navigateTo(AppDestination.ABOUT_US) },
                onOpenMediaCenter = { viewModel.navigateToNewsCategory("ALL") },
                onOpenStatements = { viewModel.navigateToNewsCategory("التصريحات والمواقف") },
                onOpenInitiatives = { viewModel.navigateTo(AppDestination.NATIONAL_INITIATIVES) },
                onNavigateToService = { serviceIndex -> viewModel.navigateToServiceSubView(serviceIndex) },
                onOpenOpinionArticles = { viewModel.navigateToNewsCategory("OPINION") },
                onNavigateToTools = { viewModel.navigateTo(AppDestination.CITIZEN_TOOLS) },
                onNavigateToContact = { viewModel.navigateTo(AppDestination.PUBLIC_CONTACT) },
                isEnglish = isEnglish,
                modifier = Modifier.widthIn(max = 720.dp)
            )
        }

        // 6. Official Personal Social Accounts Strip (6 Verified Platforms — Separated from ENN & Entities)
        item(key = "home_personal_socials_strip") {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp)
            ) {
                PersonalOfficialSocialAccountsCard(
                    channels = uiState.personalSocialChannels,
                    darkSurface = true,
                    isEnglish = isEnglish,
                    sectionTag = "home_personal_social_accounts"
                )
            }
        }

        // 7. Sleek Institutional Footer with Unified 12-Entity Quick Gateway (Zero Personal Phones/Emails)
        item(key = "home_contact_footer") {
            val visibleChannels = uiState.contactChannels
                .filter { it.isVisible && it.isApprovedPublicChannel() }
                .sortedBy { it.displayOrder }
            val ennWebUrl = visibleChannels.find {
                it.id == "enn_website" || (it.channelType == "WEBSITE" && it.value.contains("egyptnow"))
            }?.value ?: "https://egyptnownews.com/"

            Spacer(modifier = Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RoyalNavyDeep,
                border = BorderStroke(1.3.dp, RoyalGold),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp)
                    .padding(horizontal = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = tr(isEnglish, "القنوات الرسمية والتواصل المؤسسي", "Official Channels & Institutional Footer"),
                            style = MaterialTheme.typography.titleMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            color = RoyalGold,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.clickable { viewModel.navigateTo(AppDestination.PUBLIC_CONTACT) }
                        ) {
                            Text(
                                text = tr(isEnglish, "كافة القنوات", "All Channels"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MshCharcoalText,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Text(
                        text = tr(
                            isEnglish,
                            "يتم التواصل الرسمي عبر نماذج الطلبات والشكاوى المعتمدة داخل التطبيق ومنصات شبكة أخبار مصر الآن (ENN) الرسمية.",
                            "Official communication is processed through the app's verified forms and Egypt Now News (ENN) institutional platforms."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText,
                        lineHeight = 20.sp
                    )

                    // Unified 12 Official Entities Quick-Access Gateway (replaces isolated 2-entity buttons)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = tr(isEnglish, "دليل الكيانات الرسمية الاثني عشر (12)", "Quick Access • 12 Official Entities"),
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(isEnglish, "عرض الكل ←", "View All →"),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier
                                    .clickable { viewModel.navigateTo(AppDestination.NATIONAL_INITIATIVES) }
                                    .testTag("home_footer_all_entities")
                            )
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .testTag("home_footer_entities_strip"),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            visibleOfficialEntities.forEach { entity ->
                                Surface(
                                    onClick = { viewModel.openOfficialEntity(entity) },
                                    color = MshPetroleumBlue,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.6f)),
                                    modifier = Modifier.testTag("home_footer_entity_${entity.id}")
                                ) {
                                    Text(
                                        text = entity.localizedShortName(isEnglish),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ennWebUrl)))
                                } catch (e: Exception) {
                                    Toast.makeText(context, tr(isEnglish, "تعذر فتح الموقع", "Unable to open website"), Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = RoyalNavyDeep),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp)
                        ) {
                            Icon(Icons.Default.Public, contentDescription = null, modifier = Modifier.size(17.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(isEnglish, "موقع ENN الرسمي", "ENN Portal"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { viewModel.navigateTo(AppDestination.PRIVACY_POLICY) },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                            border = BorderStroke(1.2.dp, RoyalGold),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .testTag("home_footer_privacy_link")
                        ) {
                            Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(17.dp), tint = RoyalGold)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(isEnglish, "سياسة الخصوصية", "Privacy Policy"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }
        }
    }

    if (showBioDialog) {
        CounselorBiographyDialog(
            biography = uiState.officialBiography,
            canEdit = uiState.isCurrentStaffOwner,
            onEdit = { showEditBioDialog = true },
            onNavigateToServices = {
                showBioDialog = false
                viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
            },
            onNavigateToInitiatives = {
                showBioDialog = false
                viewModel.navigateTo(AppDestination.NATIONAL_INITIATIVES)
            },
            onDismiss = { showBioDialog = false }
        )
    }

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

    if (showEditWelcomeDialog) {
        EditWelcomeMessageDialog(
            welcomeMessage = uiState.welcomeMessage,
            onDismiss = { showEditWelcomeDialog = false },
            onSave = { updatedWelcome ->
                viewModel.saveWelcomeMessage(updatedWelcome)
                showEditWelcomeDialog = false
            }
        )
    }
}

@Composable
fun HomeNewsCard(
    article: NewsArticle,
    customFallbackImageUrl: String = "",
    onClick: () -> Unit
) {
    val effectiveImg = article.effectiveImageUrl
    val displayFallbackUrl = customFallbackImageUrl.ifBlank { "" }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PetroleumSurface,
        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.45f)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 5.dp)
            .clickable { onClick() }
            .testTag("news_card_${article.id}")
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
                    .background(PetroleumDeep),
                contentAlignment = Alignment.Center
            ) {
                com.example.ui.components.NewsEditorialImage(
                    imageUrl = effectiveImg,
                    customFallbackImageUrl = displayFallbackUrl,
                    contentDescription = "صورة الخبر",
                    modifier = Modifier.fillMaxSize()
                )
            }

            Column(
                modifier = Modifier.padding(14.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (article.isUrgent) {
                        UrgentBadge()
                    } else {
                        Surface(
                            color = RoyalGold,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = article.category.ifBlank { "أخبار ENN" },
                                color = PetroleumDeep,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    Surface(
                        color = PetroleumDeep,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.5f))
                    ) {
                        Text(
                            text = article.publishedDate,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGoldLight,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = OffWhiteText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "تفاصيل الخبر الصحفي ←",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = article.source,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGoldLight
                    )
                }
            }
        }
    }
}

@Composable
fun ContactPlaceholderRow(
    icon: ImageVector,
    title: String,
    value: String,
    badgeText: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClick)
                        .padding(vertical = 4.dp)
                } else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(RoyalGold),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = PetroleumDeep,
                modifier = Modifier.size(19.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                color = NavyDeep,
                fontWeight = FontWeight.SemiBold
            )
        }

        if (badgeText != null) {
            Surface(
                color = RoyalGold,
                shape = RoundedCornerShape(6.dp),
                modifier = Modifier.wrapContentWidth()
            ) {
                Text(
                    text = badgeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = PetroleumDeep,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun CounselorBiographyDialog(
    biography: CounselorBiography,
    canEdit: Boolean = false,
    onEdit: () -> Unit = {},
    onNavigateToServices: () -> Unit = {},
    onNavigateToInitiatives: () -> Unit = {},
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(PetroleumDark),
            color = PetroleumDark
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Surface(
                    color = PetroleumDeep,
                    modifier = Modifier.fillMaxWidth(),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("btn_close_biography_dialog")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إغلاق السيرة الذاتية",
                                    tint = RoyalGold
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "السيرة والمسيرة المهنية الرسمية",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                                Text(
                                    text = biography.fullTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (canEdit) {
                                Button(
                                    onClick = onEdit,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = RoyalGold,
                                        contentColor = PetroleumDeep
                                    ),
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                    modifier = Modifier.testTag("btn_bio_dialog_edit")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "تعديل",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            Image(
                                painter = painterResource(id = R.drawable.msh_official_logo),
                                contentDescription = "الشعار الرسمي MSH",
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(RoundedCornerShape(10.dp)),
                                contentScale = ContentScale.Fit
                            )
                        }
                    }
                }

                if (biography.isPhotoVisible) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(PetroleumDeep)
                            .padding(horizontal = 16.dp, vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(210.dp)
                                .clip(CircleShape)
                                .border(3.dp, RoyalGold, CircleShape)
                                .background(RoyalNavyCard)
                                .padding(5.dp)
                                .clip(CircleShape)
                                .border(1.5.dp, RoyalGoldLight, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            if (biography.photoUrl.isNotBlank()) {
                                AsyncImage(
                                    model = biography.photoUrl,
                                    contentDescription = "الصورة الرسمية للمستشار الدكتور محمد صالح حنفي",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .testTag("img_biography_presidential_chair"),
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter
                                )
                            } else {
                                Image(
                                    painter = painterResource(id = R.drawable.img_hanafy_bio_portrait),
                                    contentDescription = "الصورة الشخصية للمستشار الدكتور محمد صالح حنفي",
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .testTag("img_biography_presidential_chair"),
                                    contentScale = ContentScale.Crop,
                                    alignment = Alignment.TopCenter
                                )
                            }
                        }

                        Text(
                            text = biography.fullTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = biography.officialRole,
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalGoldLight,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    BiographyAccordionSections(
                        biography = biography,
                        onNavigateToServices = {
                            onDismiss()
                            onNavigateToServices()
                        },
                        onNavigateToInitiatives = {
                            onDismiss()
                            onNavigateToInitiatives()
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoyalGold,
                            contentColor = PetroleumDeep
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .height(48.dp)
                            .testTag("btn_close_biography_bottom")
                    ) {
                        Text(
                            text = "العودة إلى الصفحة الرئيسية",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}
