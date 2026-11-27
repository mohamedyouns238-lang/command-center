package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.InitiativeItem
import com.example.model.NewsArticle
import com.example.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * شريط الأخبار المتحرك (بيانات حقيقية من أرشيف الأخبار الفعلي فقط)
 */
@Composable
fun OfficialNewsTickerBar(
    articles: List<NewsArticle>,
    onArticleClick: (NewsArticle) -> Unit,
    modifier: Modifier = Modifier
) {
    if (articles.isEmpty()) return

    var currentIndex by remember(articles.size) { mutableIntStateOf(0) }
    var isPaused by remember { mutableStateOf(false) }
    val safeIndex = currentIndex.coerceIn(0, articles.lastIndex)
    val activeArticle = articles[safeIndex]

    LaunchedEffect(articles.size, isPaused) {
        if (articles.size > 1 && !isPaused) {
            while (true) {
                delay(4200L)
                currentIndex = (currentIndex + 1) % articles.size
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalNavyDeep,
        border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.85f)),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .testTag("home_news_ticker")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(RoyalNavyDeep, RoyalNavyCard)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Status Pill
                Surface(
                    color = if (activeArticle.isUrgent) UrgentRed else RoyalGold,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = if (activeArticle.isUrgent) Icons.Default.Campaign else Icons.Default.Newspaper,
                            contentDescription = null,
                            tint = if (activeArticle.isUrgent) PureWhite else RoyalNavyDeep,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = if (activeArticle.isUrgent) "بيان هام" else "شريط الأخبار",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (activeArticle.isUrgent) PureWhite else RoyalNavyDeep,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Animated Headline Slot (clickable to open full article details)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onArticleClick(activeArticle) }
                        .testTag("btn_news_ticker_open_article")
                ) {
                    AnimatedContent(
                        targetState = activeArticle,
                        transitionSpec = {
                            (fadeIn(animationSpec = tween(320)) +
                                slideInVertically(animationSpec = tween(320)) { it / 2 })
                                .togetherWith(
                                    fadeOut(animationSpec = tween(220)) +
                                        slideOutVertically(animationSpec = tween(220)) { -it / 2 }
                                )
                        },
                        label = "news_ticker_headline"
                    ) { article ->
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = article.title,
                                style = MaterialTheme.typography.bodySmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 18.sp
                            )
                            Text(
                                text = "${article.category.ifBlank { "أخبار ENN" }} • ${article.publishedDate}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldLight.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Manual Navigation & Pause Toggle
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (articles.size > 1) {
                        IconButton(
                            onClick = { isPaused = !isPaused },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_ticker_pause_toggle")
                        ) {
                            Icon(
                                imageVector = if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause,
                                contentDescription = if (isPaused) "استئناف حركة الشريط" else "إيقاف حركة الشريط مؤقتاً",
                                tint = RoyalGoldLight,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = { currentIndex = (safeIndex + 1) % articles.size },
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("btn_ticker_next")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = "الخبر التالي",
                                tint = RoyalGold,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

sealed interface HomeFeaturedSlide {
    val id: String
    val badgeText: String
    val dateOrStatusText: String
    val title: String
    val summary: String
    val imageUrl: String
    val isUrgent: Boolean

    data class NewsSlide(val article: NewsArticle) : HomeFeaturedSlide {
        override val id: String = "slide_news_${article.id}"
        override val badgeText: String = article.category.ifBlank { "أخبار ENN" }
        override val dateOrStatusText: String = article.publishedDate
        override val title: String = article.title
        override val summary: String = article.summary
        override val imageUrl: String = article.effectiveImageUrl
        override val isUrgent: Boolean = article.isUrgent
    }

    data class InitiativeSlide(val initiative: InitiativeItem) : HomeFeaturedSlide {
        override val id: String = "slide_init_${initiative.id}"
        override val badgeText: String = "مبادرة وطنية"
        override val dateOrStatusText: String = initiative.beneficiariesCount.ifBlank { initiative.status }
        override val title: String = "مبادرة «${initiative.name}»"
        override val summary: String = initiative.description
        override val imageUrl: String = initiative.imageUrl
        override val isUrgent: Boolean = false
    }
}

/**
 * معرض الصور والأخبار والمبادرات الرئيسية (Carousel بحركة هادئة ونسب أبعاد محفوظة وبيانات حقيقية)
 */
@Composable
fun FeaturedMediaGalleryCarousel(
    slides: List<HomeFeaturedSlide>,
    customFallbackImageUrl: String = "",
    onSlideClick: (HomeFeaturedSlide) -> Unit,
    modifier: Modifier = Modifier
) {
    if (slides.isEmpty()) return

    val pagerState = rememberPagerState(initialPage = 0) { slides.size }
    val scope = rememberCoroutineScope()
    var isAutoAdvanceEnabled by remember { mutableStateOf(true) }

    LaunchedEffect(slides.size, isAutoAdvanceEnabled, pagerState.isScrollInProgress) {
        if (slides.size > 1 && isAutoAdvanceEnabled && !pagerState.isScrollInProgress) {
            while (true) {
                delay(5200L)
                if (!pagerState.isScrollInProgress) {
                    val nextPage = (pagerState.currentPage + 1) % slides.size
                    pagerState.animateScrollToPage(nextPage)
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp)
            .testTag("home_media_carousel"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Section Header with Auto-Play & Step Controls
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "معرض الأخبار والمبادرات الرئيسية",
                    style = MaterialTheme.typography.titleMedium,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = "أبرز التصريحات والتغطيات والمشروعات الميدانية",
                    style = MaterialTheme.typography.labelSmall,
                    color = RoyalGoldLight
                )
            }

            if (slides.size > 1) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        onClick = { isAutoAdvanceEnabled = !isAutoAdvanceEnabled },
                        color = RoyalNavyCard,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 36.dp)
                            .testTag("btn_carousel_autoplay_toggle")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (isAutoAdvanceEnabled) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (isAutoAdvanceEnabled) "إيقاف العرض التلقائي" else "تشغيل العرض التلقائي",
                                tint = RoyalGold,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = if (isAutoAdvanceEnabled) "إيقاف" else "تلقائي",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            scope.launch {
                                val next = (pagerState.currentPage + 1) % slides.size
                                pagerState.animateScrollToPage(next)
                            }
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .testTag("btn_carousel_next")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "الشريحة التالية",
                            tint = RoyalGold
                        )
                    }
                }
            }
        }

        // Swipeable HorizontalPager maintaining clean 16:9 media proportions
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val slide = slides[page]
            val targetImgUrl = when {
                slide.imageUrl.isNotBlank() -> slide.imageUrl
                customFallbackImageUrl.isNotBlank() -> customFallbackImageUrl
                else -> null
            }

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RoyalNavyDeep,
                border = BorderStroke(1.5.dp, RoyalGold),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSlideClick(slide) }
                    .testTag("carousel_slide_${slide.id}")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .background(RoyalNavyDeep)
                    ) {
                        if (!targetImgUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = targetImgUrl,
                                placeholder = painterResource(id = R.drawable.enn_fallback_news_banner),
                                error = painterResource(id = R.drawable.enn_fallback_news_banner),
                                contentDescription = slide.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.enn_fallback_news_banner),
                                contentDescription = slide.title,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }

                        // Subtle bottom scrim solely for badge/contrast harmony
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        0.0f to RoyalNavyDeep.copy(alpha = 0.25f),
                                        0.5f to Color.Transparent,
                                        1.0f to RoyalNavyDeep.copy(alpha = 0.90f)
                                    )
                                )
                        )

                        // Top badges row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.TopCenter)
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                color = if (slide.isUrgent) UrgentRed else RoyalGold,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (slide.isUrgent) "عاجل • ${slide.badgeText}" else slide.badgeText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (slide.isUrgent) PureWhite else RoyalNavyDeep,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }

                            if (slide.dateOrStatusText.isNotBlank()) {
                                Surface(
                                    color = RoyalNavyDeep.copy(alpha = 0.88f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f))
                                ) {
                                    Text(
                                        text = slide.dateOrStatusText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalGoldLight,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }

                        // Slide index indicator pill on bottom edge of image
                        Surface(
                            color = RoyalNavyDeep.copy(alpha = 0.84f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "${page + 1} / ${slides.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }

                    // Clean High-Contrast Editorial Caption Below Image
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoyalNavyCard)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = slide.title,
                            style = MaterialTheme.typography.titleSmall,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 21.sp
                        )
                        Text(
                            text = slide.summary,
                            style = MaterialTheme.typography.bodySmall,
                            color = OffWhiteText.copy(alpha = 0.9f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 18.sp
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = when (slide) {
                                    is HomeFeaturedSlide.NewsSlide -> "اقرأ التفاصيل الكاملة ←"
                                    is HomeFeaturedSlide.InitiativeSlide -> "استعراض المبادرة والمشاركة ←"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }
        }

        // Smooth Dot Indicators
        if (slides.size > 1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                repeat(slides.size) { index ->
                    val isSelected = pagerState.currentPage == index
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .height(7.dp)
                            .width(if (isSelected) 22.dp else 7.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) RoyalGold else RoyalNavyMedium)
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(index) }
                            }
                    )
                }
            }
        }
    }
}
