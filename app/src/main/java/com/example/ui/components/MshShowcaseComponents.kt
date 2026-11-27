package com.example.ui.components

import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Newspaper
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.SubcomposeAsyncImage
import com.example.R
import com.example.model.EntityCategory
import com.example.model.EntitySpecialRoute
import com.example.model.InitiativeItem
import com.example.model.NewsArticle
import com.example.model.OfficialEntity
import com.example.model.OfficialEntityCatalog
import com.example.ui.theme.MshChampagneGold
import com.example.ui.theme.MshChampagneGoldDark
import com.example.ui.theme.MshChampagneGoldLight
import com.example.ui.theme.MshCharcoalText
import com.example.ui.theme.MshIvory
import com.example.ui.theme.MshLeadershipAnchor
import com.example.ui.theme.MshLeadershipBlue
import com.example.ui.theme.MshPetroleumBlue
import com.example.ui.theme.MshPetroleumElevated
import com.example.ui.theme.MshSandBeige
import com.example.ui.theme.OffWhiteText
import com.example.ui.theme.PureWhite
import com.example.ui.theme.UrgentRed
import com.example.ui.util.localizedLabel
import com.example.ui.util.localizedName
import com.example.ui.util.localizedStatus
import com.example.ui.util.localizedSummary
import com.example.ui.util.localizedTagline
import com.example.ui.util.tr
import kotlinx.coroutines.delay

/**
 * Maps each of the 12 official entities to its exact original logo drawable
 * without cropping, redrawing, or including retired legacy initiatives.
 */
@DrawableRes
fun resolveInitiativeEmblemRes(initiative: InitiativeItem): Int {
    return OfficialEntityCatalog.resolveLogoForEntityOrInitiative(
        idOrKey = initiative.imageUrl.ifBlank { initiative.id },
        name = initiative.name
    )
}

/**
 * Unified official logo container preserving full aspect ratio and Arabic typography
 * (RoundedCornerShape + ContentScale.Fit on clean PureWhite with Champagne Gold frame).
 */
@Composable
fun InitiativeEmblemBadge(
    initiative: InitiativeItem,
    size: Dp = 68.dp,
    modifier: Modifier = Modifier
) {
    val emblemRes = remember(initiative.id, initiative.name, initiative.imageUrl) {
        resolveInitiativeEmblemRes(initiative)
    }
    EntityLogoFramedBadge(
        logoRes = emblemRes,
        contentDescription = "الشعار الرسمي لـ ${initiative.name}",
        size = size,
        modifier = modifier
    )
}

@Composable
fun EntityLogoFramedBadge(
    @DrawableRes logoRes: Int,
    contentDescription: String,
    size: Dp = 80.dp,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = PureWhite,
        border = BorderStroke(1.6.dp, MshChampagneGold),
        shadowElevation = 4.dp,
        modifier = modifier.size(size)
    ) {
        Image(
            painter = painterResource(id = logoRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp)
        )
    }
}

/**
 * Checks whether Android's system Reduced Motion / Animator Duration Scale is disabled (0f).
 */
@Composable
fun rememberIsReducedMotionEnabled(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        runCatching {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        }.getOrDefault(false)
    }
}

/**
 * Auto-advancing featured News carousel with manual swipe, pause on interaction,
 * automatic resume after idle, and full Reduced Motion accessibility support.
 */
@Composable
fun AutoAdvancingNewsShowcase(
    articles: List<NewsArticle>,
    onArticleClick: (NewsArticle) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    autoAdvanceIntervalMs: Long = 4500L,
    isEnglish: Boolean = false
) {
    if (articles.isEmpty()) return
    val showcaseItems = remember(articles) { articles.take(6) }
    val pagerState = rememberPagerState(pageCount = { showcaseItems.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val reducedMotion = rememberIsReducedMotionEnabled()
    var isPausedManually by remember { mutableStateOf(false) }
    var lastInteractionAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            lastInteractionAt = System.currentTimeMillis()
        }
    }

    LaunchedEffect(showcaseItems.size, isDragged, isPausedManually, reducedMotion, lastInteractionAt) {
        if (showcaseItems.size <= 1 || isDragged || isPausedManually || reducedMotion) return@LaunchedEffect
        val sinceInteraction = System.currentTimeMillis() - lastInteractionAt
        if (lastInteractionAt > 0L && sinceInteraction < 6000L) {
            delay(6000L - sinceInteraction)
        }
        while (true) {
            delay(autoAdvanceIntervalMs)
            val nextPage = (pagerState.currentPage + 1) % showcaseItems.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("showcase_auto_news"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Campaign,
                    contentDescription = null,
                    tint = MshChampagneGold,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = tr(isEnglish, "أبرز الأخبار والبيانات", "Featured News & Statements"),
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (showcaseItems.size > 1 && !reducedMotion) {
                    IconButton(
                        onClick = { isPausedManually = !isPausedManually },
                        modifier = Modifier
                            .size(40.dp)
                            .testTag("btn_toggle_news_autoplay")
                    ) {
                        Icon(
                            imageVector = if (isPausedManually) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isPausedManually) {
                                tr(isEnglish, "تشغيل العرض التلقائي للأخبار", "Resume news autoplay")
                            } else {
                                tr(isEnglish, "إيقاف العرض التلقائي للأخبار", "Pause news autoplay")
                            },
                            tint = MshChampagneGoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MshPetroleumBlue,
                    border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.6f)),
                    modifier = Modifier
                        .clickable { onViewAllClick() }
                        .testTag("btn_showcase_all_news")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tr(isEnglish, "كل الأخبار", "All News"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MshChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MshChampagneGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 2.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pager_featured_news")
        ) { page ->
            val article = showcaseItems[page]
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MshLeadershipAnchor,
                border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.7f)),
                shadowElevation = 4.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        lastInteractionAt = System.currentTimeMillis()
                        onArticleClick(article)
                    }
                    .testTag("card_showcase_news_${article.id}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Top media zone: 100% unobstructed image/logo/poster with zero overlaid text or scrim
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(176.dp)
                            .background(MshLeadershipAnchor),
                        contentAlignment = Alignment.Center
                    ) {
                        NewsEditorialImage(
                            imageUrl = article.effectiveImageUrl,
                            contentDescription = article.title,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    // Bottom dedicated editorial text zone: crisp contrast, zero overlap with faces/logos
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MshLeadershipAnchor)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (article.isUrgent) UrgentRed else MshChampagneGold
                            ) {
                                Text(
                                    text = if (article.isUrgent) tr(isEnglish, "بيان عاجل", "Urgent") else article.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (article.isUrgent) PureWhite else MshCharcoalText,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (article.publishedDate.isNotBlank()) {
                                Text(
                                    text = article.publishedDate,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MshSandBeige
                                )
                            }
                        }

                        Text(
                            text = article.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            lineHeight = 22.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )

                        if (article.summary.isNotBlank()) {
                            Text(
                                text = article.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = MshIvory,
                                lineHeight = 18.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        if (showcaseItems.size > 1) {
            PagerDotIndicators(
                count = showcaseItems.size,
                currentPage = pagerState.currentPage
            )
        }
    }
}

private data class EntityCardVisualStyle(
    val gradientColors: List<Color>,
    val borderAccent: Color,
    val badgeBg: Color,
    val badgeText: Color,
    val categoryIcon: ImageVector
)

private fun resolveEntityCardStyle(entity: OfficialEntity): EntityCardVisualStyle {
    return when {
        entity.specialRoute == EntitySpecialRoute.RADIO_EGYPT_NOW -> EntityCardVisualStyle(
            gradientColors = listOf(MshPetroleumBlue, MshLeadershipAnchor),
            borderAccent = MshChampagneGold,
            badgeBg = MshChampagneGold,
            badgeText = MshLeadershipAnchor,
            categoryIcon = Icons.Default.Radio
        )
        entity.specialRoute == EntitySpecialRoute.ENN_NEWS_CENTER || entity.category == EntityCategory.MEDIA_NETWORK -> EntityCardVisualStyle(
            gradientColors = listOf(MshPetroleumElevated, MshLeadershipBlue, MshLeadershipAnchor),
            borderAccent = MshChampagneGoldLight,
            badgeBg = MshChampagneGold,
            badgeText = MshLeadershipAnchor,
            categoryIcon = Icons.Default.Newspaper
        )
        entity.category == EntityCategory.SYNDICATE_UNION -> EntityCardVisualStyle(
            gradientColors = listOf(MshLeadershipBlue, MshPetroleumElevated),
            borderAccent = MshChampagneGold,
            badgeBg = MshChampagneGoldLight,
            badgeText = MshLeadershipAnchor,
            categoryIcon = Icons.Default.Groups
        )
        entity.category == EntityCategory.NATIONAL_CAMPAIGN -> EntityCardVisualStyle(
            gradientColors = listOf(MshLeadershipAnchor, MshLeadershipBlue, MshPetroleumBlue),
            borderAccent = MshChampagneGold,
            badgeBg = MshChampagneGold,
            badgeText = MshLeadershipAnchor,
            categoryIcon = Icons.Default.Shield
        )
        entity.category == EntityCategory.POLITICAL_COALITION -> EntityCardVisualStyle(
            gradientColors = listOf(MshLeadershipAnchor, MshPetroleumBlue),
            borderAccent = MshChampagneGoldLight,
            badgeBg = MshChampagneGoldLight,
            badgeText = MshLeadershipAnchor,
            categoryIcon = Icons.Default.Gavel
        )
        else -> EntityCardVisualStyle(
            gradientColors = listOf(MshLeadershipBlue, MshPetroleumBlue),
            borderAccent = MshChampagneGold.copy(alpha = 0.9f),
            badgeBg = MshChampagneGold,
            badgeText = MshLeadershipAnchor,
            categoryIcon = Icons.Default.VolunteerActivism
        )
    }
}

/**
 * Elevated Pro-grade Home showcase for the 12 Official Entities:
 * - Distinct Navy/Petroleum/Champagne-Gold visual framing tailored per entity category (zero monotonous plain white cards).
 * - Preserves each original unmodified logo with ContentScale.Fit.
 * - Full unclipped entity title, engaging short description, and direct CTA button to the entity page.
 * - Smooth 4.5s auto-advance, manual swipe, pause on interaction, auto-resume after idle, Reduced Motion support.
 */
@Composable
fun AutoAdvancingOfficialEntitiesShowcase(
    entities: List<OfficialEntity>,
    onEntityClick: (OfficialEntity) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    autoAdvanceIntervalMs: Long = 4500L,
    isEnglish: Boolean = false
) {
    if (entities.isEmpty()) return
    val pagerState = rememberPagerState(pageCount = { entities.size })
    val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
    val reducedMotion = rememberIsReducedMotionEnabled()
    var isPausedManually by remember { mutableStateOf(false) }
    var lastInteractionAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(isDragged) {
        if (isDragged) {
            lastInteractionAt = System.currentTimeMillis()
        }
    }

    LaunchedEffect(entities.size, isDragged, isPausedManually, reducedMotion, lastInteractionAt) {
        if (entities.size <= 1 || isDragged || isPausedManually || reducedMotion) return@LaunchedEffect
        val sinceInteraction = System.currentTimeMillis() - lastInteractionAt
        if (lastInteractionAt > 0L && sinceInteraction < 6000L) {
            delay(6000L - sinceInteraction)
        }
        while (true) {
            delay(autoAdvanceIntervalMs)
            val nextPage = (pagerState.currentPage + 1) % entities.size
            pagerState.animateScrollToPage(nextPage)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("showcase_auto_initiatives"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.AccountBalance,
                    contentDescription = null,
                    tint = MshChampagneGold,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr(isEnglish, "الكيانات والمبادرات الرسمية (${entities.size})", "Official Entities & Initiatives (${entities.size})"),
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        lineHeight = 22.sp,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = tr(
                            isEnglish,
                            "${pagerState.currentPage + 1} من ${entities.size} • اسحب أو اضغط لاستعراض الكيان",
                            "${pagerState.currentPage + 1} of ${entities.size} • Swipe or tap to explore"
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        color = MshChampagneGoldLight
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (entities.size > 1 && !reducedMotion) {
                    IconButton(
                        onClick = { isPausedManually = !isPausedManually },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("btn_toggle_initiatives_autoplay")
                    ) {
                        Icon(
                            imageVector = if (isPausedManually) Icons.Default.PlayArrow else Icons.Default.Pause,
                            contentDescription = if (isPausedManually) {
                                tr(isEnglish, "تشغيل العرض التلقائي للكيانات", "Resume entities autoplay")
                            } else {
                                tr(isEnglish, "إيقاف العرض التلقائي للكيانات", "Pause entities autoplay")
                            },
                            tint = MshChampagneGoldLight,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MshPetroleumBlue,
                    border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier
                        .clickable { onViewAllClick() }
                        .testTag("btn_showcase_all_initiatives")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = tr(isEnglish, "الدليل الكامل", "Directory"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MshChampagneGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MshChampagneGold,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }

        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 2.dp),
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pager_featured_initiatives")
        ) { page ->
            val entity = entities[page]
            val style = remember(entity.id, entity.category, entity.specialRoute) {
                resolveEntityCardStyle(entity)
            }
            val logoRes = remember(entity.logoKey, entity.id, entity.name) {
                OfficialEntityCatalog.resolveLogoForEntityOrInitiative(
                    entity.logoKey.ifBlank { entity.id },
                    entity.name
                )
            }
            val ctaLabel = when (entity.specialRoute) {
                EntitySpecialRoute.MEDIA_UNION_PORTAL -> tr(isEnglish, "بوابة العضوية والانضمام", "Open Membership Portal")
                EntitySpecialRoute.RADIO_EGYPT_NOW -> tr(isEnglish, "استعراض إذاعة راديو مصر الآن", "Open Radio Egypt Now")
                EntitySpecialRoute.ENN_NEWS_CENTER -> tr(isEnglish, "استعراض شبكة أخبار ENN", "Explore ENN Network")
                EntitySpecialRoute.STANDARD -> tr(isEnglish, "استعراض صفحة الكيان", "Explore Entity Page")
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MshLeadershipBlue,
                border = BorderStroke(1.5.dp, style.borderAccent),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        lastInteractionAt = System.currentTimeMillis()
                        onEntityClick(entity)
                    }
                    .testTag("card_showcase_initiative_${entity.id}")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(colors = style.gradientColors))
                ) {
                    // Subtle Champagne Gold institutional top trim bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        MshChampagneGoldDark,
                                        MshChampagneGoldLight,
                                        MshChampagneGold
                                    )
                                )
                            )
                    )

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Top Row: Original Uncropped Logo + Category/Status Chips + Full Unclipped Entity Name
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            EntityLogoFramedBadge(
                                logoRes = logoRes,
                                contentDescription = tr(
                                    isEnglish,
                                    "الشعار الرسمي لـ ${entity.name}",
                                    "Official emblem of ${entity.localizedName(true)}"
                                ),
                                size = 82.dp
                            )

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = style.badgeBg
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(
                                                imageVector = style.categoryIcon,
                                                contentDescription = null,
                                                tint = style.badgeText,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Text(
                                                text = entity.category.localizedLabel(isEnglish),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = style.badgeText,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                // Full Entity Name — NEVER clipped
                                Text(
                                    text = entity.localizedName(isEnglish),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold,
                                    lineHeight = 22.sp,
                                    softWrap = true
                                )

                                if (entity.tagline.isNotBlank()) {
                                    Text(
                                        text = "«${entity.localizedTagline(isEnglish)}»",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MshChampagneGoldLight,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // Concise Institutional Description Box
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MshLeadershipAnchor.copy(alpha = 0.55f),
                            border = BorderStroke(0.9.dp, MshChampagneGold.copy(alpha = 0.35f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = entity.localizedSummary(isEnglish),
                                style = MaterialTheme.typography.bodySmall,
                                color = OffWhiteText,
                                lineHeight = 20.sp,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                            )
                        }

                        // Status Pill + Direct CTA Button
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MshPetroleumBlue.copy(alpha = 0.85f),
                                border = BorderStroke(0.8.dp, MshChampagneGold.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Text(
                                    text = entity.localizedStatus(isEnglish),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MshChampagneGoldLight,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }

                            Spacer(modifier = Modifier.width(10.dp))

                            Button(
                                onClick = {
                                    lastInteractionAt = System.currentTimeMillis()
                                    onEntityClick(entity)
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MshChampagneGold,
                                    contentColor = MshLeadershipAnchor
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .heightIn(min = 42.dp)
                                    .testTag("btn_showcase_open_entity_${entity.id}")
                            ) {
                                Text(
                                    text = ctaLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        if (entities.size > 1) {
            PagerDotIndicators(
                count = entities.size,
                currentPage = pagerState.currentPage
            )
        }
    }
}

/**
 * Compatibility wrapper preserving existing InitiativeItem signature for tests and callers,
 * mapping items to their matching OfficialEntity definitions for consistent visual polish.
 */
@Composable
fun AutoAdvancingInitiativesShowcase(
    initiatives: List<InitiativeItem>,
    onInitiativeClick: (InitiativeItem) -> Unit,
    onViewAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    autoAdvanceIntervalMs: Long = 4500L,
    isEnglish: Boolean = false
) {
    if (initiatives.isEmpty()) return
    val mappedEntities = remember(initiatives) {
        initiatives.map { init ->
            OfficialEntityCatalog.entities.find { it.id == init.id || it.name == init.name }
                ?: OfficialEntity(
                    id = init.id,
                    name = init.name,
                    shortName = init.name,
                    status = init.status.ifBlank { "نشطة ومستمرة" },
                    summary = init.description,
                    logoKey = init.imageUrl
                )
        }
    }
    AutoAdvancingOfficialEntitiesShowcase(
        entities = mappedEntities,
        onEntityClick = { entity ->
            val match = initiatives.find { it.id == entity.id } ?: entity.toInitiativeItem()
            onInitiativeClick(match)
        },
        onViewAllClick = onViewAllClick,
        modifier = modifier,
        autoAdvanceIntervalMs = autoAdvanceIntervalMs,
        isEnglish = isEnglish
    )
}

@Composable
private fun PagerDotIndicators(
    count: Int,
    currentPage: Int
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(count) { idx ->
            val selected = idx == currentPage
            Box(
                modifier = Modifier
                    .padding(horizontal = 3.dp)
                    .height(7.dp)
                    .width(if (selected) 22.dp else 7.dp)
                    .clip(CircleShape)
                    .background(
                        if (selected) MshChampagneGold else MshSandBeige.copy(alpha = 0.45f)
                    )
            )
        }
    }
}
