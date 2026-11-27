package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ConfirmationModalData
import com.example.R
import com.example.model.NewsArticle
import com.example.ui.theme.*
import coil.compose.AsyncImage
import coil.request.ImageRequest
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.platform.LocalContext
import com.example.ui.util.isLogoStyleNewsImage
import com.example.ui.util.resolveLocalNewsDrawableRes
import com.example.util.OfficialDeepLinks
import com.example.util.PressMediaShareHelper

/**
 * Displays the official ENN emblem (512x268, ~1.91:1 natural aspect ratio) inside an intentional
 * Warm Ivory rounded pill with a subtle Champagne Gold border so it is never distorted into a 1:1 square
 * and remains crisp against Deep Leadership Blue / Petroleum Blue surfaces.
 */
@Composable
fun EnnLogoIvoryBadge(
    modifier: Modifier = Modifier,
    height: Dp = 36.dp
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MshIvory,
        border = BorderStroke(1.dp, GoldPrimary),
        modifier = modifier
            .height(height)
            .wrapContentWidth()
            .testTag("badge_enn_ivory")
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_enn_logo),
                contentDescription = "شعار شبكة أخبار مصر الآن ENN",
                modifier = Modifier
                    .fillMaxHeight()
                    .aspectRatio(512f / 268f),
                contentScale = ContentScale.Fit
            )
        }
    }
}

@Composable
fun OfficialTopBar(
    title: String,
    subtitle: String? = null,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {},
    showMenuButton: Boolean = true,
    onMenuClick: (() -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {}
) {
    Surface(
        color = NavyDeep,
        tonalElevation = 6.dp,
        shadowElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (showMenuButton && onMenuClick != null) {
                        IconButton(
                            onClick = onMenuClick,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("btn_topbar_menu")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "القائمة الجانبية الموحدة",
                                tint = GoldPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(2.dp))
                    }

                    if (showBackButton) {
                        IconButton(
                            onClick = onBackClick,
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("btn_back_navigation")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "الرجوع للرئيسية",
                                tint = GoldPrimary
                            )
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .border(1.4.dp, GoldPrimary, RoundedCornerShape(8.dp))
                                .background(NavyDark),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.msh_official_logo),
                                contentDescription = "الشعار الرسمي MSH لمركز القيادة والتواصل لخدمة المواطنين",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }

                        val infiniteTransition = rememberInfiniteTransition(label = "logo_live_pulse")
                        val alpha by infiniteTransition.animateFloat(
                            initialValue = 0.2f,
                            targetValue = 1f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(600, easing = LinearEasing),
                                repeatMode = RepeatMode.Reverse
                            ),
                            label = "live_dot_alpha"
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = alpha))
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontSize = 15.sp,
                                lineHeight = 19.sp
                            ),
                            color = WhiteSurface,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            softWrap = true,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (subtitle != null) {
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    lineHeight = 15.sp
                                ),
                                color = GoldLight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.width(4.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    content = actions
                )
            }

            // Subtle gold divider trim line
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(NavyDeep, GoldPrimary, NavyDeep)
                        )
                    )
            )
        }
    }
}

@Composable
fun PrototypeBadge(
    modifier: Modifier = Modifier,
    text: String = "منصة رسمية معتمدة"
) {
    if (!com.example.BuildConfig.DEBUG) return

    Surface(
        color = GoldContainer,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldDark.copy(alpha = 0.5f)),
        modifier = modifier.wrapContentWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = null,
                tint = OnGoldContainer,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall,
                color = OnGoldContainer,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun StatusTag(
    text: String,
    color: Color,
    backgroundColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = backgroundColor,
        shape = RoundedCornerShape(6.dp),
        modifier = modifier.wrapContentWidth()
    ) {
        Text(
            text = text,
            color = color,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
fun StatusTag(
    text: String,
    isPositive: Boolean = true,
    modifier: Modifier = Modifier
) {
    val textColor = if (isPositive) SuccessGreenText else AmberPendingText
    val bgColor = if (isPositive) SuccessGreenContainer else AmberPendingContainer
    StatusTag(text = text, color = textColor, backgroundColor = bgColor, modifier = modifier)
}

@Composable
fun UrgentBadge(
    modifier: Modifier = Modifier,
    label: String = "عاجل"
) {
    StatusTag(
        text = label,
        color = UrgentRedText,
        backgroundColor = UrgentRedContainer,
        modifier = modifier
    )
}

@Composable
fun MetricCard(
    title: String,
    value: String,
    icon: ImageVector,
    accentColor: Color = GoldPrimary,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = modifier
            .clickable { onClick() }
            .testTag("metric_${title.take(8)}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    actionText: String? = null,
    onActionClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    titleColor: Color = NavyDeep,
    subtitleColor: Color = TextMuted,
    actionColor: Color = GoldDark
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(24.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(RoyalGold)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = titleColor,
                    fontWeight = FontWeight.Bold,
                    softWrap = true,
                    lineHeight = 26.sp
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = subtitleColor,
                        softWrap = true,
                        lineHeight = 20.sp
                    )
                }
            }
        }

        if (actionText != null && onActionClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            TextButton(
                onClick = onActionClick,
                modifier = Modifier
                    .wrapContentWidth()
                    .testTag("btn_action_$title")
            ) {
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    color = actionColor,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

/**
 * Renders editorial press imagery consistently across Home, News list, Showcase, and Article Detail:
 * - Resolves approved local original archive photos (`local://...`) without repeating the ENN fallback banner.
 * - Frames entity emblems (`local://logo_*`) with `ContentScale.Fit` on a Warm Ivory editorial stage so no emblem text is cropped.
 * - Aligns original portraits to `Alignment.TopCenter` with `ContentScale.Crop` to preserve facial framing.
 * - Loads verified remote `https://` URLs via Coil with the approved ENN banner fallback.
 */
@Composable
fun NewsEditorialImage(
    imageUrl: String,
    customFallbackImageUrl: String = "",
    contentDescription: String,
    modifier: Modifier = Modifier,
    testTagName: String = ""
) {
    val context = LocalContext.current
    val resolvedUrl = imageUrl.trim().ifBlank { customFallbackImageUrl.trim() }
    val localDrawableRes = remember(resolvedUrl) { resolveLocalNewsDrawableRes(resolvedUrl) }
    val imageCategory = remember(resolvedUrl) { com.example.ui.util.classifyLocalNewsImage(resolvedUrl) }
    val taggedModifier = if (testTagName.isNotBlank()) modifier.testTag(testTagName) else modifier

    when {
        localDrawableRes != null && imageCategory == com.example.ui.util.NewsImageCategory.INITIATIVE_LOGO -> {
            Box(
                modifier = taggedModifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(MshIvory, MshSandBeige.copy(alpha = 0.72f))
                        )
                    )
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = localDrawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        localDrawableRes != null && imageCategory == com.example.ui.util.NewsImageCategory.DESIGN_POSTER -> {
            Box(
                modifier = taggedModifier
                    .background(MshLeadershipAnchor),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = localDrawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        localDrawableRes != null -> {
            // Preserve exact original aspect ratio without CenterCrop so portraits/event photos never clip heads or faces
            Box(
                modifier = taggedModifier
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(MshLeadershipAnchor, MshPetroleumBlue, MshLeadershipAnchor)
                        )
                    )
                    .padding(vertical = 6.dp, horizontal = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = localDrawableRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(10.dp))
                )
            }
        }
        com.example.ui.util.isNeutralEditorialNewsKey(resolvedUrl) -> {
            val isOpinion = resolvedUrl.contains("opinion", ignoreCase = true)
            val isForum = resolvedUrl.contains("forum", ignoreCase = true)
            val iconVector = when {
                isOpinion -> Icons.Default.AutoStories
                isForum -> Icons.Default.Groups
                else -> Icons.Default.Campaign
            }
            val editorialLabel = when {
                isOpinion -> "مقالات وآراء • الأرشيف الصحفي المعتمد"
                isForum -> "فعاليات ومشاركات • المركز الإعلامي الرسمي"
                else -> "الأرشيف الصحفي المعتمد • شبكة أخبار مصر الآن ENN"
            }
            Box(
                modifier = taggedModifier
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MshLeadershipAnchor, MshPetroleumBlue, RoyalNavyDeep)
                        )
                    )
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MshPetroleumElevated,
                        border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.8f)),
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = iconVector,
                                contentDescription = contentDescription,
                                tint = MshChampagneGold,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MshLeadershipAnchor.copy(alpha = 0.75f),
                        border = BorderStroke(0.9.dp, MshChampagneGold.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = editorialLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = MshIvory,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
        resolvedUrl.startsWith("http://", ignoreCase = true) || resolvedUrl.startsWith("https://", ignoreCase = true) -> {
            Box(
                modifier = taggedModifier.background(MshLeadershipAnchor),
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(resolvedUrl)
                        .crossfade(true)
                        .build(),
                    placeholder = painterResource(id = R.drawable.enn_fallback_news_banner),
                    error = painterResource(id = R.drawable.enn_fallback_news_banner),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    alignment = Alignment.Center,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        else -> {
            // Neutral brand editorial backdrop when no suitable photo is available
            Box(
                modifier = taggedModifier
                    .background(
                        Brush.linearGradient(
                            colors = listOf(MshLeadershipAnchor, MshPetroleumBlue, RoyalNavyDeep)
                        )
                    )
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = contentDescription,
                        tint = MshChampagneGold,
                        modifier = Modifier.size(28.dp)
                    )
                    Text(
                        text = "الأرشيف الصحفي المعتمد • ENN",
                        style = MaterialTheme.typography.labelSmall,
                        color = MshIvory,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Verified Institutional Impact Strip placed below the personal hero card on Home and About Us.
 * Displays strictly verified structural facts without any fabricated audience or visitor counts.
 */
@Composable
fun VerifiedInstitutionalImpactStrip(
    entitiesCount: Int = 12,
    isEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalNavyDeep,
        border = BorderStroke(1.2.dp, RoyalGold.copy(alpha = 0.72f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("strip_institutional_impact")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalNavyCard,
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isEnglish) "$entitiesCount Official Entities" else "$entitiesCount كياناً ومبادرة",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RoyalNavyCard,
                    border = BorderStroke(0.9.dp, RoyalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoStories,
                            contentDescription = null,
                            tint = RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (isEnglish) "7 Biography Pillars" else "7 محاور مهنية في السيرة",
                            style = MaterialTheme.typography.labelMedium,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center,
                            maxLines = 2
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MshPetroleumBlue,
                border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isEnglish) "Integrated Media & Civic Platform" else "منظومة إعلامية ومجتمعية متكاملة",
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
fun ArticleDetailDialog(
    article: NewsArticle,
    onDismiss: () -> Unit,
    customFallbackImageUrl: String = ""
) {
    val context = LocalContext.current
    val effectiveImg = article.effectiveImageUrl
    val displayFallbackUrl = customFallbackImageUrl.ifBlank { "" }

    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(WhiteBackground)
                .statusBarsPadding()
                .navigationBarsPadding(),
            color = WhiteBackground
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                // Top App Bar with ENN Brand Identity
                Surface(
                    color = NavyDeep,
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
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            IconButton(
                                onClick = onDismiss,
                                modifier = Modifier.testTag("btn_news_detail_back")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "العودة لقائمة الأخبار",
                                    tint = GoldPrimary
                                )
                            }
                            EnnLogoIvoryBadge(height = 36.dp)
                            Column {
                                Text(
                                    text = "شبكة أخبار مصر الآن ENN",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "التغطية الإخبارية والبيانات الصحفية",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight
                                )
                            }
                        }

                        if (article.isUrgent) {
                            UrgentBadge()
                        } else {
                            StatusTag(
                                text = article.category.ifBlank { "أخبار" },
                                color = BlueInfoText,
                                backgroundColor = BlueInfoContainer
                            )
                        }
                    }
                }

                // Featured Image using approved original archive or verified remote source
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(NavySurface),
                    contentAlignment = Alignment.Center
                ) {
                    NewsEditorialImage(
                        imageUrl = effectiveImg,
                        customFallbackImageUrl = displayFallbackUrl,
                        contentDescription = "الصورة البارزة للخبر",
                        modifier = Modifier.fillMaxSize(),
                        testTagName = if (effectiveImg.isNotBlank() || displayFallbackUrl.isNotBlank()) "img_news_detail_featured" else "img_news_detail_fallback"
                    )
                }

                // Article Content Body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                ) {
                    // Full Article Title
                    Text(
                        text = article.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 32.sp
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Meta Information Row
                    Surface(
                        color = WhiteSurfaceVariant,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Newspaper,
                                    contentDescription = null,
                                    tint = GoldDark,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = article.source,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = TextMuted,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${article.publishedDate} • ${article.readingTimeMinutes} د قراءة",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // News Summary Box
                    if (article.summary.isNotBlank()) {
                        Surface(
                            color = GoldLight.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "ملخص الخبر الصحفي:",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldDark,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = article.summary,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    // Content Body: Display Full Content without arbitrary truncation
                    if (article.hasFullContent) {
                        Text(
                            text = article.fullContent,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary,
                            lineHeight = 28.sp
                        )
                    } else {
                        Surface(
                            color = AmberPendingContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = AmberPendingText,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = if (article.hasValidOriginalUrl) {
                                        "يتوفر هذا الخبر كملخص صحفي معتمد من شبكة أخبار مصر الآن ENN. لمطالعة التفاصيل الكاملة من المصدر، يمكنك فتح الرابط المباشر أدناه."
                                    } else {
                                        "يتوفر هذا الخبر كملخص صحفي معتمد داخل الأرشيف الإعلامي."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = AmberPendingText,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    // Official Author Byline Card (بطاقة الكاتب والتعريف التحريري المعتمد)
                    Surface(
                        color = NavyDark,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(58.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.5.dp, GoldPrimary, RoundedCornerShape(12.dp))
                                    .background(NavySurface),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.msh_official_logo),
                                    contentDescription = "الشعار الرسمي MSH",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.Fit
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "بقلم: المستشار الدكتور محمد صالح حنفي",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = GoldPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "رئيس شبكة أخبار مصر الآن ENN.. ومستشار إعلامي وإداري وخبير في إدارة الأزمات والاتصال الاستراتيجي.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = WhiteSurface,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }

                    // Direct Link to Egypt Now News Website (shown ONLY when a real verified article URL exists)
                    if (article.hasValidOriginalUrl) {
                        Button(
                            onClick = {
                                try {
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(article.originalUrl))
                                    context.startActivity(intent)
                                } catch (e: Exception) {
                                    Toast.makeText(context, "تعذر فتح الرابط في المتصفح", Toast.LENGTH_SHORT).show()
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyDeep,
                                contentColor = WhiteSurface
                            ),
                            border = BorderStroke(1.2.dp, GoldPrimary),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("btn_read_full_on_enn")
                        ) {
                            Icon(
                                imageVector = Icons.Default.OpenInNew,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                                tint = GoldPrimary
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "اقرأ الخبر كاملًا على شبكة أخبار مصر الآن",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = WhiteSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                    }

                    // Secondary Actions: Public WhatsApp & General Share (NEVER inject internal msh:// scheme)
                    val articleShareText = remember(article.id, article.title, article.summary, article.originalUrl) {
                        OfficialDeepLinks.buildShareCaption(
                            title = "📰 ${article.title}",
                            body = article.summary,
                            originalSourceUrl = if (article.hasValidOriginalUrl) article.originalUrl else null,
                            inAppDeepLink = null,
                            includeOfficialPortalUrl = article.hasValidOriginalUrl
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                try {
                                    val waIntent = Intent(Intent.ACTION_VIEW).apply {
                                        data = Uri.parse("https://api.whatsapp.com/send?text=" + Uri.encode(articleShareText))
                                    }
                                    context.startActivity(waIntent)
                                } catch (_: Exception) {
                                    PressMediaShareHelper.shareTextOnly(
                                        context = context,
                                        subject = article.title,
                                        text = articleShareText,
                                        chooserTitle = "مشاركة عبر واتساب"
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF25D366),
                                contentColor = WhiteSurface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_whatsapp_share_article")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Chat,
                                contentDescription = null,
                                tint = WhiteSurface,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة واتساب", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = WhiteSurface)
                        }

                        OutlinedButton(
                            onClick = {
                                try {
                                    PressMediaShareHelper.shareTextOnly(
                                        context = context,
                                        subject = article.title,
                                        text = articleShareText,
                                        chooserTitle = "مشاركة الخبر الصحفي"
                                    )
                                } catch (_: Exception) {
                                    Toast.makeText(context, "تعذر مشاركة الخبر", Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_share_article"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, GoldPrimary)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = null,
                                tint = NavyDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("مشاركة عامة", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Copy Official Article Web Link — ONLY shown when a real verified https:// article URL exists
                    if (article.hasValidOriginalUrl) {
                        OutlinedButton(
                            onClick = {
                                PressMediaShareHelper.copyLinkToClipboard(
                                    context = context,
                                    link = article.originalUrl.trim(),
                                    label = "رابط الخبر الرسمي"
                                )
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("btn_copy_article_link"),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.2.dp, NavyDeep)
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = null,
                                tint = NavyDeep,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("نسخ رابط الخبر الرسمي", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    } else {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("notice_archive_only_article")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = NavyDeep,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "مادة محفوظة ضمن الأرشيف الصحفي المعتمد داخل التطبيق؛ تُشارك كنص صحفي موثق بدون روابط غير متاحة.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth()
                    ) {

                        Button(
                            onClick = onDismiss,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyDeep,
                                contentColor = GoldPrimary
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("btn_close_article_dialog"),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("العودة للأخبار", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(36.dp))
                }
            }
        }
    }
}

@Composable
fun PrototypeSubmissionModal(
    data: ConfirmationModalData,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth()
                .wrapContentHeight()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(60.dp)
                        .clip(CircleShape)
                        .background(SuccessGreenContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = SuccessGreen,
                        modifier = Modifier.size(36.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "تم استلام طلبكم بنجاح لدى مركز القيادة والتواصل لخدمة المواطنين",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 24.sp
                )

                if (data.category.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "القسم: ${data.category}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDark,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = WhiteSurfaceVariant,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.8f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "رقم الطلب المرجعي للمتابعة",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextMuted
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = data.referenceCode,
                            style = MaterialTheme.typography.headlineMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Surface(
                            color = BlueInfoContainer,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = "الحالة الحالية: ${data.status}",
                                style = MaterialTheme.typography.labelSmall,
                                color = BlueInfoText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Unified Confirmation Message Box
                Surface(
                    color = GoldContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "سيتم مراجعة الطلب والتواصل معكم وفق إجراءات الخدمة.\nشكرًا لثقتكم بنا.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OnGoldContainer,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 22.sp
                        )
                    }
                }

                if (data.nextStep.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = WhiteSurface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Info, contentDescription = null, tint = GoldDark, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "الخطوة التالية المعتمدة:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = NavyDeep,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = data.nextStep,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                lineHeight = 18.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = WhiteSurface
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("btn_confirm_submission_modal"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("تم وحفظ الرقم المرجعي", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun HardDeleteConfirmDialog(
    data: com.example.PendingDeleteData,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = UrgentRed)
                Text(
                    text = "تأكيد الحذف النهائي للسجل",
                    style = MaterialTheme.typography.titleLarge,
                    color = UrgentRedText,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "أنت على وشك حذف سجل نهائيًا من السحابة:\n• الفئة: ${data.recordCategory}\n• العنوان: ${data.title}\n• المرجع: ${data.referenceCode.ifBlank { data.documentId }}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )

                Surface(
                    color = UrgentRedContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "تحذير: هذا الإجراء نهائي ولا يمكن التراجع عنه أو استعادة البيانات بعد تأكيد الحذف. سيتم توثيق العملية في سجل التدقيق الإداري.",
                        style = MaterialTheme.typography.labelSmall,
                        color = UrgentRedText,
                        modifier = Modifier.padding(8.dp),
                        lineHeight = 16.sp
                    )
                }

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب الحذف الإداري الصريح *") },
                    placeholder = { Text("مثال: طلب رسمي من صاحب الشأن / ازدواجية في الإدخال") },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("input_hard_delete_reason"),
                    singleLine = false,
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (reason.isNotBlank()) onConfirm(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = UrgentRed),
                modifier = Modifier.testTag("btn_confirm_hard_delete")
            ) {
                Text("حذف نهائي لا رجعة فيه", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun EmptyStateCard(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(imageVector = Icons.Default.Inbox, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary
            )
        }
    }
}

