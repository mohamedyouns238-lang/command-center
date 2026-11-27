package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.ui.components.EnnLogoIvoryBadge
import com.example.ui.components.NewsEditorialImage
import com.example.ui.components.StatusTag
import com.example.ui.components.UrgentBadge
import com.example.ui.theme.*
import com.example.ui.util.tr

@Composable
fun NewsScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEnglish = uiState.isEnglish
    val visibleArticles = remember(uiState.newsList) {
        val list = uiState.newsList.filter { it.isVisible && !it.isDraft && (it.isVerifiedPersonal || it.reviewStatus == "معتمد") }
        if (list.isNotEmpty()) list else com.example.data.SampleDataProvider.sampleNews.filter { it.isVisible && !it.isDraft }
    }

    val urgentCount = remember(visibleArticles) {
        visibleArticles.count { it.isUrgent }
    }

    val selectedCategory = uiState.selectedNewsCategory
    val searchQuery = uiState.newsSearchQuery

    // Filter news according to selected special filter or category, and search query
    val filteredNews = remember(selectedCategory, searchQuery, visibleArticles) {
        var list = when (selectedCategory) {
            "ALL" -> visibleArticles
            "URGENT" -> visibleArticles.filter { it.isUrgent }
            "LATEST" -> visibleArticles.sortedByDescending { it.id.toLongOrNull() ?: 0L }
            "OPINION" -> visibleArticles.filter {
                it.category.contains("مقال") || it.category.contains("رأي") ||
                it.title.contains("مقال") || it.category.contains("دراسات")
            }
            else -> visibleArticles.filter { it.category.trim().equals(selectedCategory.trim(), ignoreCase = true) }
        }

        if (searchQuery.isNotBlank()) {
            val q = searchQuery.trim()
            list = list.filter {
                it.title.contains(q, ignoreCase = true) ||
                it.summary.contains(q, ignoreCase = true) ||
                it.fullContent.contains(q, ignoreCase = true) ||
                it.category.contains(q, ignoreCase = true)
            }
        }
        list
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(PetroleumDark),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Official Personal & Media Archive Header
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = PetroleumDeep,
                border = BorderStroke(1.4.dp, RoyalGold),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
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
                            EnnLogoIvoryBadge(height = 42.dp)
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "المركز الإعلامي والأرشيف الصحفي",
                                        "Media Center & Press Archive"
                                    ),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PureWhite,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "المستشار الدكتور محمد صالح حنفي • توثيق المسيرة والمبادرات بالتعاون مع ENN",
                                        "Counselor Dr. Mohamed Saleh Hanafy • Official Press Archive with ENN"
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        IconButton(
                            onClick = { viewModel.refreshEnnNews() },
                            modifier = Modifier
                                .size(40.dp)
                                .testTag("btn_refresh_news")
                        ) {
                            if (uiState.isLoadingNews) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = RoyalGold,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.Refresh,
                                    contentDescription = "تحديث الأخبار",
                                    tint = RoyalGold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Honest Live Sync vs Local Press Archive Status Banner
                    val isVerifiedLiveSync = !uiState.isNewsFromCache && uiState.hasLiveNewsSynced
                    if (isVerifiedLiveSync) {
                        Surface(
                            color = PetroleumSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("banner_news_live_sync")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF4ADE80))
                                )
                                Text(
                                    text = if (uiState.lastNewsSyncTime.isNotBlank())
                                        tr(
                                            isEnglish,
                                            "تمت المزامنة مع موقع مصر الآن • ${uiState.lastNewsSyncTime}",
                                            "Synced with Egypt Now News • ${uiState.lastNewsSyncTime}"
                                        )
                                    else
                                        tr(
                                            isEnglish,
                                            "تم التحديث بنجاح من موقع مصر الآن",
                                            "Synced from Egypt Now News"
                                        ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PureWhite,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = PetroleumSurface,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("banner_news_local_archive")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (uiState.isNewsFromCache) Icons.Default.CloudOff else Icons.Default.Inventory2,
                                    contentDescription = null,
                                    tint = RoyalGoldLight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = if (uiState.isNewsFromCache) {
                                        tr(
                                            isEnglish,
                                            "الأرشيف الصحفي المعتمد (نسخة محفوظة محلياً) • انقر على التحديث للمحاولة مجدداً",
                                            "Approved Press Archive (Local Snapshot) • Tap refresh to retry sync"
                                        )
                                    } else {
                                        tr(
                                            isEnglish,
                                            "الأرشيف الصحفي المعتمد • انقر على زر التحديث للمزامنة عند توفر الاتصال",
                                            "Approved Press Archive • Tap refresh to sync when online"
                                        )
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = RoyalGoldLight,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Search Bar for News
        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { viewModel.setNewsSearchQuery(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("input_news_search"),
                placeholder = {
                    Text(
                        text = tr(
                            isEnglish,
                            "ابحث في عناوين الأخبار والكلمات المفتاحية...",
                            "Search headlines and keywords..."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = PlaceholderGrey
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = "بحث",
                        tint = RoyalGold
                    )
                },
                trailingIcon = {
                    if (searchQuery.isNotBlank()) {
                        IconButton(
                            onClick = { viewModel.setNewsSearchQuery("") },
                            modifier = Modifier.testTag("btn_clear_news_search")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Clear,
                                contentDescription = "مسح البحث",
                                tint = PlaceholderGrey
                            )
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = officialDarkTextFieldColors()
            )
        }

        // 3. Featured Quick Navigation (جميع الأخبار • الأخبار العاجلة • أحدث الأخبار)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // All News
                FilterChip(
                    selected = selectedCategory == "ALL",
                    onClick = { viewModel.setNewsCategoryFilter("ALL") },
                    label = {
                        Text(
                            text = tr(isEnglish, "جميع الأخبار (${visibleArticles.size})", "All (${visibleArticles.size})"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedCategory == "ALL") FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Public,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_cat_all"),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = PetroleumSurface,
                        labelColor = PureWhite,
                        iconColor = RoyalGoldLight,
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = PetroleumDeep,
                        selectedLeadingIconColor = PetroleumDeep
                    )
                )

                // Latest News
                FilterChip(
                    selected = selectedCategory == "LATEST",
                    onClick = { viewModel.setNewsCategoryFilter("LATEST") },
                    label = {
                        Text(
                            text = tr(isEnglish, "أحدث الأخبار", "Latest"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedCategory == "LATEST") FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_cat_latest"),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = PetroleumSurface,
                        labelColor = PureWhite,
                        iconColor = RoyalGoldLight,
                        selectedContainerColor = RoyalGold,
                        selectedLabelColor = PetroleumDeep,
                        selectedLeadingIconColor = PetroleumDeep
                    )
                )

                // Urgent News
                FilterChip(
                    selected = selectedCategory == "URGENT",
                    onClick = { viewModel.setNewsCategoryFilter("URGENT") },
                    label = {
                        Text(
                            text = tr(isEnglish, "العاجلة ($urgentCount)", "Urgent ($urgentCount)"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedCategory == "URGENT") FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chip_cat_urgent"),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = PetroleumSurface,
                        labelColor = PureWhite,
                        iconColor = RoyalGoldLight,
                        selectedContainerColor = UrgentRed,
                        selectedLabelColor = WhiteSurface,
                        selectedLeadingIconColor = WhiteSurface
                    )
                )
            }
        }

        // 4. Journalistic Categories Horizontal Scrollable Bar (13 Approved Categories)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = tr(
                            isEnglish,
                            "أقسام الأرشيف الصحفي والإعلامي (8 فئات معتمدة):",
                            "Press Archive Categories:"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    if (selectedCategory != "ALL") {
                        TextButton(
                            onClick = { viewModel.clearNewsFilter() },
                            contentPadding = PaddingValues(0.dp),
                            modifier = Modifier.testTag("btn_reset_categories")
                        ) {
                            Text(
                                text = tr(isEnglish, "عرض الكل", "Show All"),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                val activeCategories = uiState.newsCategories
                    .filter { it.isVisible }
                    .sortedBy { it.sortOrder }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("row_news_categories")
                ) {
                    item {
                        val isOpinionSelected = selectedCategory == "OPINION"
                        val opinionCount = visibleArticles.count {
                            it.category.contains("مقال") || it.category.contains("رأي") ||
                            it.title.contains("مقال") || it.category.contains("دراسات")
                        }
                        FilterChip(
                            selected = isOpinionSelected,
                            onClick = {
                                if (isOpinionSelected) {
                                    viewModel.setNewsCategoryFilter("ALL")
                                } else {
                                    viewModel.setNewsCategoryFilter("OPINION")
                                }
                            },
                            label = {
                                Text(
                                    text = "مقالات الرأي والأعمدة ($opinionCount)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isOpinionSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Article,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            modifier = Modifier.testTag("chip_cat_opinion"),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PetroleumSurface,
                                labelColor = PureWhite,
                                iconColor = RoyalGoldLight,
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = PetroleumDeep,
                                selectedLeadingIconColor = PetroleumDeep
                            ),
                            border = BorderStroke(
                                width = if (isOpinionSelected) 1.5.dp else 1.dp,
                                color = if (isOpinionSelected) RoyalGold else RoyalGold.copy(alpha = 0.35f)
                            )
                        )
                    }

                    items(activeCategories) { category ->
                        val isSelected = selectedCategory == category.name
                        val countForCat = visibleArticles.count {
                            it.category.trim().equals(category.name.trim(), ignoreCase = true)
                        }

                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) {
                                    viewModel.setNewsCategoryFilter("ALL")
                                } else {
                                    viewModel.setNewsCategoryFilter(category.name)
                                }
                            },
                            label = {
                                Text(
                                    text = if (countForCat > 0) "${category.name} ($countForCat)" else category.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                )
                            },
                            modifier = Modifier.testTag("chip_category_${category.id}"),
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = PetroleumSurface,
                                labelColor = PureWhite,
                                selectedContainerColor = RoyalGold,
                                selectedLabelColor = PetroleumDeep
                            ),
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) RoyalGold else RoyalGold.copy(alpha = 0.35f)
                            )
                        )
                    }
                }
            }
        }

        // 5. Active Filter Status Bar
        if (selectedCategory != "ALL" || searchQuery.isNotBlank()) {
            item {
                Surface(
                    color = PetroleumDeep,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Default.FilterList,
                                contentDescription = null,
                                tint = RoyalGold,
                                modifier = Modifier.size(16.dp)
                            )
                            val filterDescription = buildString {
                                if (selectedCategory == "URGENT") append("الأخبار العاجلة")
                                else if (selectedCategory == "LATEST") append("أحدث الأخبار")
                                else if (selectedCategory != "ALL") append("فئة «$selectedCategory»")

                                if (searchQuery.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append("البحث عن: «$searchQuery»")
                                }
                                append(" (${filteredNews.size} خبر)")
                            }
                            Text(
                                text = filterDescription,
                                style = MaterialTheme.typography.labelSmall,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        TextButton(
                            onClick = { viewModel.clearNewsFilter() },
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "العودة للكل",
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // 6. Articles List or Empty / Error State
        if (filteredNews.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.2.dp, CardBorder),
                    shadowElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (uiState.newsLoadError != null) {
                            Icon(
                                imageVector = Icons.Default.CloudOff,
                                contentDescription = null,
                                tint = AmberPendingText,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = "تعذر تحميل التحديثات الحية",
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = uiState.newsLoadError ?: "حدث تعذر أثناء الاتصال بخادم الأخبار",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = { viewModel.refreshEnnNews() },
                                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("btn_retry_news_load")
                                ) {
                                    Icon(imageVector = Icons.Default.Refresh, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("إعادة المحاولة", style = MaterialTheme.typography.labelMedium)
                                }
                                OutlinedButton(
                                    onClick = { viewModel.clearNewsFilter() },
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("عرض الأرشيف المعتمد", style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                                }
                            }
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Article,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(48.dp)
                            )
                            Text(
                                text = if (searchQuery.isNotBlank())
                                    "لم يتم العثور على أخبار تطابق «$searchQuery»"
                                else
                                    "لا توجد أخبار مدرجة في فئة «$selectedCategory» حالياً",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                            Button(
                                onClick = { viewModel.clearNewsFilter() },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("العودة إلى جميع الأخبار", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredNews) { article ->
                DetailedNewsCard(
                    article = article,
                    customFallbackImageUrl = uiState.customFallbackImageUrl,
                    isEnglish = isEnglish,
                    onClick = { viewModel.selectNewsArticle(article) }
                )
            }
        }

        // 7. Citizen Article Submission Call-to-Action Card (placed at the very end after all news items)
        item(key = "citizen_submit_article_cta_footer") {
            Spacer(modifier = Modifier.height(6.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = NavyDeep,
                border = BorderStroke(1.3.dp, GoldPrimary),
                shadowElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
                    }
                    .testTag("btn_citizen_submit_article_cta")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(GoldPrimary.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Article,
                                contentDescription = null,
                                tint = GoldPrimary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = tr(
                                    isEnglish,
                                    "هل ترغب في نشر مقالك أو رأيك الصحفي؟",
                                    "Would you like to publish an opinion article?"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                color = GoldLight,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    isEnglish,
                                    "انقر لتقديم مقالك للمراجعة والاعتماد على شبكة أخبار مصر الآن ENN",
                                    "Tap to submit your article for editorial review on ENN"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextOnDarkSecondary
                            )
                        }
                    }
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = tr(isEnglish, "تقديم مقال", "Submit Article"),
                        tint = GoldPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DetailedNewsCard(
    article: NewsArticle,
    customFallbackImageUrl: String = "",
    isEnglish: Boolean = false,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val effectiveImg = article.effectiveImageUrl
    val displayFallbackUrl = customFallbackImageUrl.ifBlank { "" }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, if (article.isUrgent) UrgentRed.copy(alpha = 0.5f) else CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag("detailed_news_${article.id}")
    ) {
        Column {
            // Featured News Image (clean, unobstructed, aspect-preserving with zero scrim/badge overlay)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .background(NavySurface),
                contentAlignment = Alignment.Center
            ) {
                NewsEditorialImage(
                    imageUrl = effectiveImg,
                    customFallbackImageUrl = displayFallbackUrl,
                    contentDescription = "الصورة البارزة للخبر",
                    modifier = Modifier.fillMaxSize(),
                    testTagName = if (effectiveImg.isNotBlank() || displayFallbackUrl.isNotBlank()) "img_card_featured_${article.id}" else "img_card_fallback_${article.id}"
                )
            }

            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                // Category & Reading Time Badges (placed cleanly outside the image)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (article.isUrgent) {
                        UrgentBadge()
                    } else if (article.isDraft) {
                        StatusTag(
                            text = "مسودة إدارية",
                            color = AmberPendingText,
                            backgroundColor = AmberPendingContainer
                        )
                    } else {
                        StatusTag(
                            text = article.category.ifBlank { "أخبار مصر" },
                            color = BlueInfoText,
                            backgroundColor = BlueInfoContainer
                        )
                    }

                    Surface(
                        color = NavyDeep,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = GoldLight,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${article.readingTimeMinutes} د قراءة",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight
                            )
                        }
                    }
                }
                // Source & Date
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFC00000))
                        )
                        Text(
                            text = article.source,
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Text(
                        text = article.publishedDate,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Title
                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 22.sp
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Summary
                Text(
                    text = article.summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 19.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Read details button
                Button(
                    onClick = onClick,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = PetroleumDeep
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(44.dp)
                        .testTag("btn_read_news_${article.id}")
                ) {
                    Text(
                        text = tr(isEnglish, "تفاصيل الخبر الصحفي", "Read Full Coverage"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Article,
                        contentDescription = null,
                        tint = PetroleumDeep,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
