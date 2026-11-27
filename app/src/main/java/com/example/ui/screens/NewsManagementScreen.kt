package com.example.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.StatusTag
import com.example.ui.components.UrgentBadge
import com.example.ui.theme.*

@Composable
fun NewsManagementScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val currentRole = uiState.currentStaffRole
    val isOwner = uiState.isCurrentStaffOwner
    val isAuthorized = isOwner || currentRole?.isEditorialManager == true || currentRole?.isEditor == true

    var selectedSectionTab by remember { mutableStateOf(0) } // 0: الأخبار والصور, 1: الفئات الصحفية

    // Articles management states
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilterTab by remember { mutableStateOf(0) } // 0: الكل, 1: منشورة, 2: مسودات, 3: عاجلة, 4: بدون صورة
    var editingArticle by remember { mutableStateOf<NewsArticle?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }
    var articleToDelete by remember { mutableStateOf<NewsArticle?>(null) }

    // Categories management states
    var showAddCategoryDialog by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<NewsCategory?>(null) }

    // Owner Fallback Image State
    var newFallbackUrlInput by remember(uiState.customFallbackImageUrl) {
        mutableStateOf(uiState.customFallbackImageUrl)
    }

    var articleToApprove by remember { mutableStateOf<NewsArticle?>(null) }
    var approvedCategoryChoice by remember { mutableStateOf("السيرة والمسيرة المهنية") }
    var showImportNewsDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            OfficialTopBar(
                title = "إدارة الأرشيف الصحفي والإعلامي",
                subtitle = "المستشار الدكتور محمد صالح حنفي • شبكة أخبار مصر الآن ENN",
                showBackButton = true,
                onBackClick = { viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD) },
                actions = {
                    IconButton(
                        onClick = { showImportNewsDialog = true },
                        modifier = Modifier.testTag("btn_news_mgmt_import")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudDownload,
                            contentDescription = "استيراد خبر من ENN أو رابط خارجي",
                            tint = GoldPrimary
                        )
                    }
                    IconButton(
                        onClick = { viewModel.refreshEnnNews() },
                        modifier = Modifier.testTag("btn_news_mgmt_refresh")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = "مزامنة الأخبار من ENN",
                            tint = GoldPrimary
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            if (isAuthorized) {
                if (selectedSectionTab == 0) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ExtendedFloatingActionButton(
                            onClick = { showImportNewsDialog = true },
                            containerColor = NavyMedium,
                            contentColor = GoldPrimary,
                            icon = { Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            text = { Text("استيراد خبر", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.testTag("btn_fab_import_news")
                        )
                        FloatingActionButton(
                            onClick = {
                                editingArticle = NewsArticle(
                                    id = "custom-${System.currentTimeMillis()}",
                                    source = "شبكة أخبار مصر الآن ENN",
                                    publishedDate = "اليوم",
                                    author = "المستشار د. محمد صالح حنفي",
                                    isVisible = true,
                                    isVerifiedPersonal = true,
                                    reviewStatus = "معتمد",
                                    publicationStatus = "منشور"
                                )
                                isCreatingNew = true
                            },
                            containerColor = NavyDeep,
                            contentColor = GoldPrimary,
                            modifier = Modifier.testTag("btn_add_news_article")
                        ) {
                            Icon(imageVector = Icons.Default.Add, contentDescription = "إنشاء خبر جديد")
                        }
                    }
                } else if (selectedSectionTab == 2) {
                    FloatingActionButton(
                        onClick = { showAddCategoryDialog = true },
                        containerColor = NavyDeep,
                        contentColor = GoldPrimary,
                        modifier = Modifier.testTag("btn_fab_add_category")
                    ) {
                        Icon(imageVector = Icons.Default.Add, contentDescription = "إضافة فئة جديدة")
                    }
                }
            }
        }
    ) { paddingValues ->
        if (!isAuthorized) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, UrgentRed.copy(alpha = 0.5f)),
                    modifier = Modifier.padding(24.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(imageVector = Icons.Default.Lock, contentDescription = null, tint = UrgentRed, modifier = Modifier.size(48.dp))
                        Text("عفواً، الدخول مقيد", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Text(
                            "هذا القسم مخصص لهيئة التحرير وإدارة المحتوى والمالك المعتمد فقط.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                        ) {
                            Text("العودة إلى مركز القيادة")
                        }
                    }
                }
            }
            return@Scaffold
        }

        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(WhiteBackground)
        ) {
            // Main Section Tabs (الأرشيف المعتمد vs مراجعة المواد المكتشفة vs الفئات)
            ScrollableTabRow(
                selectedTabIndex = selectedSectionTab,
                containerColor = NavySurface,
                contentColor = GoldPrimary,
                edgePadding = 8.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Tab(
                    selected = selectedSectionTab == 0,
                    onClick = { selectedSectionTab = 0 },
                    text = {
                        Text(
                            text = "الأرشيف المعتمد (${uiState.newsList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedSectionTab == 0) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedSectionTab == 0) GoldLight else TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.testTag("tab_section_news_articles")
                )
                Tab(
                    selected = selectedSectionTab == 1,
                    onClick = { selectedSectionTab = 1 },
                    text = {
                        Text(
                            text = "مراجعة واكتشاف (${uiState.discoveredNewsList.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedSectionTab == 1) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedSectionTab == 1) GoldLight else TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.testTag("tab_section_discovery")
                )
                Tab(
                    selected = selectedSectionTab == 2,
                    onClick = { selectedSectionTab = 2 },
                    text = {
                        Text(
                            text = "أقسام الأرشيف (${uiState.newsCategories.size})",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (selectedSectionTab == 2) FontWeight.Bold else FontWeight.Normal,
                            color = if (selectedSectionTab == 2) GoldLight else TextMuted,
                            maxLines = 1,
                            softWrap = false
                        )
                    },
                    modifier = Modifier.testTag("tab_section_news_categories")
                )
            }

            if (selectedSectionTab == 0) {
                // ==========================================
                // SECTION 1: NEWS ARTICLES & FEATURED IMAGES
                // ==========================================
                val filteredArticles = remember(uiState.newsList, searchQuery, selectedFilterTab) {
                    uiState.newsList.filter { article ->
                        val matchesQuery = searchQuery.isBlank() ||
                                article.title.contains(searchQuery, ignoreCase = true) ||
                                article.category.contains(searchQuery, ignoreCase = true) ||
                                article.id.contains(searchQuery, ignoreCase = true)

                        val matchesTab = when (selectedFilterTab) {
                            1 -> !article.isDraft && article.isVisible
                            2 -> article.isDraft
                            3 -> article.isUrgent
                            4 -> article.effectiveImageUrl.isBlank()
                            else -> true
                        }

                        matchesQuery && matchesTab
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Prominent Article / Press Statement Creation Button
                    item {
                        Button(
                            onClick = {
                                editingArticle = NewsArticle(
                                    id = "custom-${System.currentTimeMillis()}",
                                    source = "الأرشيف الصحفي الرسمي",
                                    publishedDate = "اليوم",
                                    isVisible = true,
                                    isVerifiedPersonal = true,
                                    reviewStatus = "معتمد"
                                )
                                isCreatingNew = true
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_create_new_article_header"),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = GoldPrimary,
                                contentColor = NavyDeep
                            ),
                            shape = RoundedCornerShape(12.dp),
                            elevation = ButtonDefaults.buttonElevation(defaultElevation = 3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Article,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "كتابة مقال / خبر صحفي جديد",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    // OWNER-ONLY UNIFIED FALLBACK IMAGE MANAGEMENT
                    if (isOwner) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.5.dp, GoldPrimary),
                                shadowElevation = 3.dp,
                                modifier = Modifier.fillMaxWidth().testTag("card_owner_fallback_image_mgmt")
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(38.dp)
                                                .clip(CircleShape)
                                                .background(GoldPrimary.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.VerifiedUser,
                                                contentDescription = null,
                                                tint = GoldDark,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "إدارة الصورة الاحتياطية الموحدة لأخبار ENN",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = NavyDeep,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = "صلاحية حصرية للمالك: تخصيص وتعميم التصميم الاحتياطي عند غياب الصورة الأصلية",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = GoldDark
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Fallback Preview
                                    Text("معاينة التصميم الاحتياطي النشط حالياً:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(130.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .border(1.dp, CardBorder, RoundedCornerShape(10.dp))
                                            .background(NavySurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (uiState.customFallbackImageUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = uiState.customFallbackImageUrl,
                                                placeholder = painterResource(id = R.drawable.enn_fallback_news_banner),
                                                error = painterResource(id = R.drawable.enn_fallback_news_banner),
                                                contentDescription = "معاينة الصورة الاحتياطية المخصصة",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        } else {
                                            Image(
                                                painter = painterResource(id = R.drawable.enn_fallback_news_banner),
                                                contentDescription = "التصميم الاحتياطي الافتراضي المعتمد",
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(10.dp))

                                    OutlinedTextField(
                                        value = newFallbackUrlInput,
                                        onValueChange = { newFallbackUrlInput = it },
                                        label = { Text("رابط الصورة الاحتياطية السحابية الموحدة (URL)") },
                                        placeholder = { Text("https://example.com/fallback-banner.png") },
                                        modifier = Modifier.fillMaxWidth().testTag("input_owner_fallback_url"),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp)
                                    )

                                    Spacer(modifier = Modifier.height(10.dp))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = {
                                                viewModel.updateCustomFallbackImageUrl(
                                                    url = newFallbackUrlInput,
                                                    onSuccess = { Toast.makeText(context, "تم حفظ الصورة الاحتياطية بنجاح", Toast.LENGTH_SHORT).show() },
                                                    onFailure = { err -> Toast.makeText(context, err, Toast.LENGTH_LONG).show() }
                                                )
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldPrimary),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.weight(1f).testTag("btn_save_owner_fallback")
                                        ) {
                                            Icon(imageVector = Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("حفظ وتعميم", fontWeight = FontWeight.Bold)
                                        }

                                        if (uiState.customFallbackImageUrl.isNotBlank()) {
                                            OutlinedButton(
                                                onClick = {
                                                    viewModel.resetCustomFallbackImageUrl {
                                                        newFallbackUrlInput = ""
                                                        Toast.makeText(context, "تمت استعادة التصميم الافتراضي المعتمد", Toast.LENGTH_SHORT).show()
                                                    }
                                                },
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.testTag("btn_reset_owner_fallback")
                                            ) {
                                                Text("استعادة الافتراضي")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // SEARCH & FILTER TABS
                    item {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("ابحث بالعنوان، الفئة، أو رقم الخبر...") },
                            leadingIcon = { Icon(imageVector = Icons.Default.Search, contentDescription = null) },
                            trailingIcon = {
                                if (searchQuery.isNotBlank()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(imageVector = Icons.Default.Clear, contentDescription = "مسح")
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth().testTag("input_mgmt_search"),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                    }

                    item {
                        val filterTabs = listOf("الكل (${uiState.newsList.size})", "منشورة", "مسودات", "عاجلة", "بدون صورة")
                        ScrollableTabRow(
                            selectedTabIndex = selectedFilterTab,
                            containerColor = WhiteSurfaceVariant,
                            contentColor = NavyDeep,
                            edgePadding = 0.dp,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                        ) {
                            filterTabs.forEachIndexed { index, title ->
                                Tab(
                                    selected = selectedFilterTab == index,
                                    onClick = { selectedFilterTab = index },
                                    text = {
                                        Text(
                                            text = title,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = if (selectedFilterTab == index) FontWeight.Bold else FontWeight.Normal
                                        )
                                    },
                                    modifier = Modifier.testTag("tab_mgmt_filter_$index")
                                )
                            }
                        }
                    }

                    // ARTICLES LIST
                    if (filteredArticles.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("لا توجد أخبار مطابقة للتصفية الحالية", style = MaterialTheme.typography.bodyMedium, color = TextMuted)
                            }
                        }
                    } else {
                        items(filteredArticles) { article ->
                            AdminArticleRow(
                                article = article,
                                canDelete = isAuthorized,
                                onEdit = {
                                    editingArticle = article
                                    isCreatingNew = false
                                },
                                onDelete = {
                                    articleToDelete = article
                                }
                            )
                        }
                    }
                }
            } else if (selectedSectionTab == 1) {
                // ==========================================
                // SECTION 2: DISCOVERY & EDITORIAL REVIEW QUEUE
                // ==========================================
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.6f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.FilterList, contentDescription = null, tint = GoldDark)
                                    Column {
                                        Text(
                                            text = "اكتشاف وتدقيق المواد الصحفية الجديدة (ENN)",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyDeep
                                        )
                                        Text(
                                            text = "المواد المستوردة تخضع لفرز مسبق، ولا تُدرج بالأرشيف الشخصي إلا بعد اعتمادها وتحديد تصنيفها الرسمي.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (uiState.discoveredNewsList.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(imageVector = Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreenText, modifier = Modifier.size(40.dp))
                                    Text(
                                        text = "كافة المواد مفروزة ومعتمدة",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    Text(
                                        text = "لا توجد مواد واردة بانتظار المراجعة حالياً. انقر على زر المزامنة بالأعلى لفحص مواد جديدة من شبكة أخبار مصر الآن ENN.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextMuted,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                }
                            }
                        }
                    } else {
                        items(uiState.discoveredNewsList) { discovered ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.2.dp, CardBorder),
                                shadowElevation = 1.dp,
                                modifier = Modifier.fillMaxWidth().testTag("discovered_item_${discovered.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = AmberPendingContainer,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = "مكتشف من ENN • بانتظار التدقيق",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = AmberPendingText,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                        Text(
                                            text = discovered.publishedDate,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }

                                    Text(
                                        text = discovered.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )

                                    if (discovered.summary.isNotBlank()) {
                                        Text(
                                            text = discovered.summary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                articleToApprove = discovered
                                                approvedCategoryChoice = "السيرة والمسيرة المهنية"
                                            },
                                            modifier = Modifier.weight(1f).testTag("btn_approve_discovered_${discovered.id}"),
                                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(imageVector = Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp), tint = GoldPrimary)
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("اعتماد وإدراج بالأرشيف", style = MaterialTheme.typography.labelSmall)
                                        }

                                        OutlinedButton(
                                            onClick = { viewModel.rejectDiscoveredArticle(discovered.id) },
                                            modifier = Modifier.testTag("btn_reject_discovered_${discovered.id}"),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, UrgentRed.copy(alpha = 0.6f)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = UrgentRed)
                                        ) {
                                            Text("استبعاد", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // ==========================================
                // SECTION 3: JOURNALISTIC CATEGORIES MANAGEMENT
                // ==========================================
                val sortedCategories = remember(uiState.newsCategories) {
                    uiState.newsCategories.sortedBy { it.sortOrder }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Header Card
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.6f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(NavySurface),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Category,
                                            contentDescription = null,
                                            tint = GoldPrimary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "الفئات الصحفية لشبكة أخبار مصر الآن ENN",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NavyDeep,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "إدارة وتبويب الأقسام الصحفية، الترتيب، وإظهار أو إخفاء الفئات على واجهة المواطنين",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { showAddCategoryDialog = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = NavyDeep,
                                            contentColor = GoldPrimary
                                        ),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.weight(1f).testTag("btn_mgmt_add_new_category")
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("إضافة فئة جديدة", fontWeight = FontWeight.Bold)
                                    }

                                    if (isOwner) {
                                        OutlinedButton(
                                            onClick = {
                                                viewModel.resetDefaultCategories {
                                                    Toast.makeText(context, "تمت استعادة الفئات الـ 13 المعتمدة", Toast.LENGTH_SHORT).show()
                                                }
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.testTag("btn_reset_categories_default")
                                        ) {
                                            Text("استعادة الـ 13 فئة", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Categories List
                    items(sortedCategories) { cat ->
                        val articleCount = remember(uiState.newsList, cat.name) {
                            uiState.newsList.count { it.category.trim().equals(cat.name.trim(), ignoreCase = true) }
                        }
                        CategoryManagementRow(
                            category = cat,
                            articleCount = articleCount,
                            onEdit = { editingCategory = cat },
                            onToggleVisibility = { viewModel.toggleNewsCategoryVisibility(cat.id) },
                            onMoveUp = { viewModel.reorderNewsCategory(cat.id, moveUp = true) },
                            onMoveDown = { viewModel.reorderNewsCategory(cat.id, moveUp = false) }
                        )
                    }
                }
            }
        }
    }

    // Edit News Article Dialog
    editingArticle?.let { article ->
        EditNewsArticleDialog(
            initialArticle = article,
            availableCategories = uiState.newsCategories.filter { it.isVisible },
            isNew = isCreatingNew,
            onDismiss = {
                editingArticle = null
                isCreatingNew = false
            },
            onSave = { updatedArticle ->
                viewModel.saveNewsArticle(
                    article = updatedArticle,
                    onSuccess = {
                        Toast.makeText(context, "تم حفظ بيانات الخبر بنجاح", Toast.LENGTH_SHORT).show()
                        editingArticle = null
                        isCreatingNew = false
                    },
                    onFailure = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    if (showImportNewsDialog) {
        ImportNewsArticleDialog(
            availableCategories = uiState.newsCategories.filter { it.isVisible },
            onDismiss = { showImportNewsDialog = false },
            onImport = { importedArticle ->
                viewModel.saveNewsArticle(
                    article = importedArticle,
                    onSuccess = {
                        Toast.makeText(context, "تم استيراد الخبر وإحالته لقائمة المراجعة بنجاح", Toast.LENGTH_SHORT).show()
                        showImportNewsDialog = false
                    },
                    onFailure = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    // Confirm Delete News Article Dialog
    articleToDelete?.let { targetArticle ->
        AlertDialog(
            onDismissRequest = { articleToDelete = null },
            icon = {
                Icon(imageVector = Icons.Default.Warning, contentDescription = null, tint = UrgentRed)
            },
            title = {
                Text(
                    text = "تأكيد حذف الخبر من الأرشيف",
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "هل أنت متأكد من رغبتك في حذف هذا الخبر نهائياً من الأرشيف الصحفي والإعلامي السحابي؟",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "«${targetArticle.title}»",
                        style = MaterialTheme.typography.bodySmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "سيتم تسجيل هذه العملية في سجل التدقيق الأمني الرسمي.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteNewsArticle(
                            articleId = targetArticle.id,
                            onSuccess = {
                                Toast.makeText(context, "تم حذف الخبر بنجاح", Toast.LENGTH_SHORT).show()
                                articleToDelete = null
                            },
                            onFailure = { err ->
                                Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                            }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = UrgentRed),
                    modifier = Modifier.testTag("btn_confirm_delete_news")
                ) {
                    Text("نعم، احذف الخبر", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { articleToDelete = null }) {
                    Text("إلغاء")
                }
            }
        )
    }

    // Approve Discovered Article Dialog
    if (articleToApprove != null) {
        val target = articleToApprove!!
        Dialog(onDismissRequest = { articleToApprove = null }) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary),
                modifier = Modifier.fillMaxWidth().padding(8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "اعتماد مادة بالأرشيف الشخصي",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextPrimary
                    )
                    Text(
                        text = "اختر القسم المناسب من الأقسام المعتمدة للمستشار د. محمد صالح حنفي:",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )

                    val approvedCats = uiState.newsCategories.map { it.name }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        approvedCats.take(6).forEach { catName ->
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (approvedCategoryChoice == catName) NavyDeep else WhiteSurfaceVariant,
                                border = BorderStroke(1.dp, if (approvedCategoryChoice == catName) GoldPrimary else CardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { approvedCategoryChoice = catName }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = catName,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = if (approvedCategoryChoice == catName) FontWeight.Bold else FontWeight.Normal,
                                        color = if (approvedCategoryChoice == catName) GoldLight else TextPrimary
                                    )
                                    if (approvedCategoryChoice == catName) {
                                        Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = { articleToApprove = null }) {
                            Text("إلغاء", color = TextMuted)
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                viewModel.approveDiscoveredArticle(target.id, approvedCategoryChoice)
                                articleToApprove = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.testTag("btn_confirm_approve_discovered")
                        ) {
                            Text("تأكيد الاعتماد", color = WhiteSurface)
                        }
                    }
                }
            }
        }
    }

    // Add Category Dialog
    if (showAddCategoryDialog) {
        AddCategoryDialog(
            onDismiss = { showAddCategoryDialog = false },
            onAdd = { newName ->
                viewModel.addNewsCategory(
                    name = newName,
                    onSuccess = {
                        Toast.makeText(context, "تمت إضافة الفئة بنجاح", Toast.LENGTH_SHORT).show()
                        showAddCategoryDialog = false
                    },
                    onFailure = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }

    // Edit Category Dialog
    editingCategory?.let { cat ->
        EditCategoryDialog(
            category = cat,
            onDismiss = { editingCategory = null },
            onSave = { newName ->
                viewModel.updateNewsCategory(
                    id = cat.id,
                    newName = newName,
                    onSuccess = {
                        Toast.makeText(context, "تم تعديل اسم الفئة بنجاح", Toast.LENGTH_SHORT).show()
                        editingCategory = null
                    },
                    onFailure = { err ->
                        Toast.makeText(context, err, Toast.LENGTH_LONG).show()
                    }
                )
            }
        )
    }
}

@Composable
fun CategoryManagementRow(
    category: NewsCategory,
    articleCount: Int,
    onEdit: () -> Unit,
    onToggleVisibility: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("row_cat_mgmt_${category.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Sort Order Badge
            Surface(
                color = NavySurface,
                shape = CircleShape,
                modifier = Modifier.size(32.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "#${category.sortOrder}",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = if (category.isVisible) NavyDeep else TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    if (!category.isVisible) {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                text = "مخفية",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "$articleCount خبر مرتبط • المعرّف: ${category.slug}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            // Reorder Buttons (Up / Down)
            IconButton(
                onClick = onMoveUp,
                modifier = Modifier.size(32.dp).testTag("btn_cat_up_${category.id}")
            ) {
                Icon(imageVector = Icons.Default.ArrowUpward, contentDescription = "تحريك لأعلى", tint = NavyDeep, modifier = Modifier.size(16.dp))
            }

            IconButton(
                onClick = onMoveDown,
                modifier = Modifier.size(32.dp).testTag("btn_cat_down_${category.id}")
            ) {
                Icon(imageVector = Icons.Default.ArrowDownward, contentDescription = "تحريك لأسفل", tint = NavyDeep, modifier = Modifier.size(16.dp))
            }

            // Edit Name Button
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(32.dp).testTag("btn_cat_edit_${category.id}")
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = "تعديل اسم الفئة", tint = GoldDark, modifier = Modifier.size(16.dp))
            }

            // Visibility Toggle Switch
            Switch(
                checked = category.isVisible,
                onCheckedChange = { onToggleVisibility() },
                modifier = Modifier.testTag("switch_cat_vis_${category.id}")
            )
        }
    }
}

@Composable
fun AddCategoryDialog(
    onDismiss: () -> Unit,
    onAdd: (String) -> Unit
) {
    var categoryName by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("إضافة فئة صحفية جديدة", color = NavyDeep, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("أدخل اسم الفئة الصحفية التي ترغب في إضافتها لتبويب الأخبار:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                OutlinedTextField(
                    value = categoryName,
                    onValueChange = { categoryName = it },
                    label = { Text("اسم الفئة الصحفية") },
                    placeholder = { Text("e.g. الثقافة والفنون") },
                    modifier = Modifier.fillMaxWidth().testTag("input_add_category_name"),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onAdd(categoryName) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldPrimary),
                modifier = Modifier.testTag("btn_confirm_add_category")
            ) {
                Text("إضافة الفئة", fontWeight = FontWeight.Bold)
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
fun EditCategoryDialog(
    category: NewsCategory,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var newName by remember { mutableStateOf(category.name) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تعديل اسم الفئة الصحفية", color = NavyDeep, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("تعديل اسم الفئة سيقوم تلقائياً بتحديث تصنيف جميع الأخبار المرتبطة بها:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    label = { Text("اسم الفئة الصحفية الجديد") },
                    modifier = Modifier.fillMaxWidth().testTag("input_edit_category_name"),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(newName) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldPrimary),
                modifier = Modifier.testTag("btn_confirm_edit_category")
            ) {
                Text("حفظ التعديل", fontWeight = FontWeight.Bold)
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
fun AdminArticleRow(
    article: NewsArticle,
    canDelete: Boolean = false,
    onEdit: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val effectiveImg = article.effectiveImageUrl
    val hasEditorImg = article.editorAssignedImageUrl.isNotBlank()
    val hasOriginalImg = article.imageUrl.isNotBlank()

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_article_row_${article.id}")
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Thumbnail
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(NavySurface),
                contentAlignment = Alignment.Center
            ) {
                if (effectiveImg.isNotBlank()) {
                    AsyncImage(
                        model = effectiveImg,
                        placeholder = painterResource(id = R.drawable.enn_fallback_news_banner),
                        error = painterResource(id = R.drawable.enn_fallback_news_banner),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Image(
                        painter = painterResource(id = R.drawable.enn_fallback_news_banner),
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            // Info
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (article.isUrgent) {
                        StatusTag(text = "عاجل", color = UrgentRedText, backgroundColor = UrgentRedContainer)
                    }
                    if (!article.isVisible) {
                        StatusTag(text = "مخفي", color = TextMuted, backgroundColor = WhiteSurfaceVariant)
                    } else if (article.isDraft) {
                        StatusTag(text = "مسودة", color = AmberPendingText, backgroundColor = AmberPendingContainer)
                    } else {
                        StatusTag(text = "منشور", color = SuccessGreenText, backgroundColor = SuccessGreenContainer)
                    }
                    StatusTag(
                        text = when {
                            hasEditorImg -> "صورة محررة"
                            hasOriginalImg -> "صورة أصلية"
                            else -> "احتياطية ENN"
                        },
                        color = if (hasEditorImg || hasOriginalImg) SuccessGreenText else TextMuted,
                        backgroundColor = if (hasEditorImg || hasOriginalImg) SuccessGreenContainer else WhiteSurfaceVariant
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = article.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = "${article.category} • ${article.publishedDate}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (article.hasValidOriginalUrl) {
                    Text(
                        text = "رابط المصدر: ${article.originalUrl}",
                        style = MaterialTheme.typography.labelSmall,
                        color = BlueInfoText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onEdit,
                modifier = Modifier.testTag("btn_edit_news_${article.id}")
            ) {
                Icon(imageVector = Icons.Default.Edit, contentDescription = "تعديل الخبر", tint = NavyDeep)
            }

            if (canDelete) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("btn_delete_news_${article.id}")
                ) {
                    Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف الخبر", tint = UrgentRedText)
                }
            }
        }
    }
}

@Composable
fun EditNewsArticleDialog(
    initialArticle: NewsArticle,
    availableCategories: List<NewsCategory>,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (NewsArticle) -> Unit
) {
    var title by remember { mutableStateOf(initialArticle.title) }
    var subtitle by remember { mutableStateOf(initialArticle.subtitle) }
    var category by remember { mutableStateOf(initialArticle.category) }
    var author by remember { mutableStateOf(initialArticle.author.ifBlank { "المستشار د. محمد صالح حنفي" }) }
    var keywords by remember { mutableStateOf(initialArticle.keywords) }
    var editorImageUrl by remember { mutableStateOf(initialArticle.editorAssignedImageUrl.ifBlank { initialArticle.imageUrl }) }
    var originalUrl by remember { mutableStateOf(initialArticle.originalUrl) }
    var summary by remember { mutableStateOf(initialArticle.summary) }
    var fullContent by remember { mutableStateOf(initialArticle.fullContent) }
    var isUrgent by remember { mutableStateOf(initialArticle.isUrgent) }
    var publicationStatus by remember {
        mutableStateOf(
            initialArticle.publicationStatus.ifBlank {
                when {
                    !initialArticle.isVisible -> "مخفي"
                    initialArticle.isDraft -> "مسودة"
                    else -> "منشور"
                }
            }
        )
    }
    var sortOrder by remember { mutableStateOf(initialArticle.sortOrder.toString()) }
    var showPreview by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            editorImageUrl = uri.toString()
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.94f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(color = NavyDeep, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (isNew) "إضافة مادة صحفية جديدة (محرر متكامل)" else "تعديل الخبر والصورة البارزة",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = WhiteSurface
                        )
                        IconButton(onClick = onDismiss) {
                            Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = WhiteSurface)
                        }
                    }
                }

                // Form Body
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الخبر الصحفي *") },
                        modifier = Modifier.fillMaxWidth().testTag("input_article_title"),
                        singleLine = false,
                        maxLines = 3
                    )

                    OutlinedTextField(
                        value = subtitle,
                        onValueChange = { subtitle = it },
                        label = { Text("العنوان الفرعي (Subtitle)") },
                        modifier = Modifier.fillMaxWidth().testTag("input_article_subtitle"),
                        singleLine = true
                    )

                    // Category Selection Chips
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("اختر التصنيف الصحفي المعتمد:", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(availableCategories) { cat ->
                                FilterChip(
                                    selected = category.trim().equals(cat.name.trim(), ignoreCase = true),
                                    onClick = { category = cat.name },
                                    label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = category,
                            onValueChange = { category = it },
                            label = { Text("اسم التصنيف الصحفي") },
                            placeholder = { Text("e.g. أخبار مصر") },
                            modifier = Modifier.weight(1f).testTag("input_article_category"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = sortOrder,
                            onValueChange = { sortOrder = it.filter { ch -> ch.isDigit() } },
                            label = { Text("الترتيب") },
                            placeholder = { Text("0") },
                            modifier = Modifier.weight(0.5f).testTag("input_article_sort_order"),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = author,
                            onValueChange = { author = it },
                            label = { Text("اسم الكاتب / المحرر") },
                            modifier = Modifier.weight(1f).testTag("input_article_author"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = keywords,
                            onValueChange = { keywords = it },
                            label = { Text("الكلمات المفتاحية") },
                            placeholder = { Text("إعلام, أزمات, مصر") },
                            modifier = Modifier.weight(1f).testTag("input_article_keywords"),
                            singleLine = true
                        )
                    }

                    // Featured Image URL & Photo Picker
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = editorImageUrl,
                            onValueChange = { editorImageUrl = it },
                            label = { Text("رابط أو مسار الصورة البارزة") },
                            placeholder = { Text("https://egyptnownews.com/wp-content/uploads/...") },
                            modifier = Modifier.fillMaxWidth().testTag("input_article_image_url"),
                            singleLine = true
                        )

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().testTag("btn_pick_news_image"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.AddPhotoAlternate, contentDescription = null, tint = GoldDark)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("اختيار صورة الخبر من المعرض", style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    // Image Live Preview
                    if (editorImageUrl.isNotBlank()) {
                        Text("معاينة الصورة البارزة المحددة:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(NavySurface)
                                .border(1.dp, CardBorder, RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = editorImageUrl.trim(),
                                placeholder = painterResource(id = R.drawable.enn_fallback_news_banner),
                                error = painterResource(id = R.drawable.enn_fallback_news_banner),
                                contentDescription = "معاينة الصورة",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }

                    // Direct Link to Egypt Now News
                    OutlinedTextField(
                        value = originalUrl,
                        onValueChange = { originalUrl = it },
                        label = { Text("رابط الخبر الأصلي على موقع شبكة أخبار مصر الآن") },
                        placeholder = { Text("https://egyptnownews.com/article-slug/") },
                        modifier = Modifier.fillMaxWidth().testTag("input_article_original_url"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("ملخص الخبر (Excerpt) *") },
                        modifier = Modifier.fillMaxWidth().testTag("input_article_summary"),
                        minLines = 2,
                        maxLines = 4
                    )

                    OutlinedTextField(
                        value = fullContent,
                        onValueChange = { fullContent = it },
                        label = { Text("المحتوى الكامل للخبر (Full Content)") },
                        modifier = Modifier.fillMaxWidth().testTag("input_article_content"),
                        minLines = 5,
                        maxLines = 10
                    )

                    // Publication State Selection Chips (6 approved statuses)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("دورة النشر وحالة المحتوى في التطبيق:", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("مسودة", "قيد المراجعة", "معتمد للنشر", "منشور", "مؤرشف", "مخفي")) { statusOpt ->
                                FilterChip(
                                    selected = publicationStatus == statusOpt,
                                    onClick = { publicationStatus = statusOpt },
                                    label = { Text(statusOpt, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    // Urgent Flag Toggle
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(checked = isUrgent, onCheckedChange = { isUrgent = it })
                        Text("تصنيف كبيان صحفي عاجل (Urgent)", style = MaterialTheme.typography.bodySmall, fontWeight = if (isUrgent) FontWeight.Bold else FontWeight.Normal)
                    }

                    // Toggle Preview Card
                    OutlinedButton(
                        onClick = { showPreview = !showPreview },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(imageVector = if (showPreview) Icons.Default.VisibilityOff else Icons.Default.Visibility, contentDescription = null, tint = NavyDeep)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(if (showPreview) "إخفاء المعاينة المباشرة" else "معاينة شكل الخبر قبل النشر")
                    }

                    if (showPreview) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.5.dp, GoldPrimary),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("معاينة شكل الخبر في واجهة القارئ:", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.Bold)
                                Text(text = title.ifBlank { "عنوان الخبر التجريبي" }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                                if (subtitle.isNotBlank()) {
                                    Text(text = subtitle, style = MaterialTheme.typography.titleSmall, color = GoldDark, fontWeight = FontWeight.SemiBold)
                                }
                                Text(text = "$category • الكاتب: $author • ${initialArticle.publishedDate.ifBlank { "اليوم" }}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                Text(text = summary.ifBlank { "ملخص الخبر سيظهر هنا للمواطنين..." }, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }

                // Footer Buttons
                Surface(
                    color = WhiteSurfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f).testTag("btn_cancel_article_edit"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("إلغاء")
                        }

                        Button(
                            onClick = {
                                val isDraftVal = (publicationStatus == "مسودة" || publicationStatus == "قيد المراجعة")
                                val isVisibleVal = (publicationStatus != "مخفي")
                                val updated = initialArticle.copy(
                                    title = title.trim(),
                                    subtitle = subtitle.trim(),
                                    category = category.trim().ifBlank { "أخبار مصر" },
                                    author = author.trim(),
                                    keywords = keywords.trim(),
                                    editorAssignedImageUrl = editorImageUrl.trim(),
                                    imageUrl = if (initialArticle.imageUrl.isBlank()) editorImageUrl.trim() else initialArticle.imageUrl,
                                    originalUrl = originalUrl.trim(),
                                    summary = summary.trim(),
                                    fullContent = fullContent.trim(),
                                    isUrgent = isUrgent,
                                    publicationStatus = publicationStatus,
                                    reviewStatus = if (publicationStatus == "منشور" || publicationStatus == "معتمد للنشر") "معتمد" else if (publicationStatus == "مسودة") "مسودة" else "قيد المراجعة",
                                    isDraft = isDraftVal,
                                    isVisible = isVisibleVal,
                                    sortOrder = sortOrder.toIntOrNull() ?: 0
                                )
                                onSave(updated)
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = NavyDeep,
                                contentColor = GoldPrimary
                            ),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.weight(1.3f).testTag("btn_save_article_confirm")
                        ) {
                            Text("حفظ التعديلات سحابياً", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ImportNewsArticleDialog(
    availableCategories: List<NewsCategory>,
    onDismiss: () -> Unit,
    onImport: (NewsArticle) -> Unit
) {
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var summary by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var source by remember { mutableStateOf("شبكة أخبار مصر الآن ENN") }
    var imageUrl by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(availableCategories.firstOrNull()?.name ?: "الأخبار العامة") }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Surface(color = NavyDeep, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Default.CloudDownload, contentDescription = null, tint = GoldPrimary)
                            Text("استيراد خبر من ENN أو رابط خارجي", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = WhiteSurface)
                        }
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "إغلاق", tint = WhiteSurface)
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "يتيح هذا النموذج جلب وإدخال تفاصيل المادة الصحفية من شبكة أخبار مصر الآن أو المصادر الخارجية وإحالتها للمراجعة التحريرية.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextMuted
                    )

                    OutlinedTextField(
                        value = url,
                        onValueChange = {
                            url = it
                            if (it.contains("egyptnownews.com")) {
                                source = "شبكة أخبار مصر الآن ENN"
                            }
                        },
                        label = { Text("رابط الخبر الأصلي *") },
                        placeholder = { Text("https://egyptnownews.com/article-slug") },
                        modifier = Modifier.fillMaxWidth().testTag("input_import_url"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("عنوان الخبر المستورد *") },
                        modifier = Modifier.fillMaxWidth().testTag("input_import_title")
                    )

                    OutlinedTextField(
                        value = source,
                        onValueChange = { source = it },
                        label = { Text("المصدر الصحفي") },
                        modifier = Modifier.fillMaxWidth().testTag("input_import_source"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("رابط الصورة البارزة إن وجد") },
                        placeholder = { Text("https://...") },
                        modifier = Modifier.fillMaxWidth().testTag("input_import_image_url"),
                        singleLine = true
                    )

                    // Category Selection Chips
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("التصنيف الصحفي:", style = MaterialTheme.typography.labelSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(availableCategories) { cat ->
                                FilterChip(
                                    selected = category == cat.name,
                                    onClick = { category = cat.name },
                                    label = { Text(cat.name, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = summary,
                        onValueChange = { summary = it },
                        label = { Text("ملخص الخبر (Excerpt)") },
                        modifier = Modifier.fillMaxWidth().testTag("input_import_summary"),
                        minLines = 2
                    )

                    OutlinedTextField(
                        value = content,
                        onValueChange = { content = it },
                        label = { Text("النص الكامل المتاح للنشر") },
                        modifier = Modifier.fillMaxWidth().testTag("input_import_content"),
                        minLines = 4
                    )
                }

                Surface(color = WhiteSurfaceVariant, modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                            Text("إلغاء")
                        }
                        Button(
                            onClick = {
                                if (title.isBlank()) return@Button
                                val article = NewsArticle(
                                    id = "imported-${System.currentTimeMillis()}",
                                    title = title.trim(),
                                    originalUrl = url.trim(),
                                    source = source.trim().ifBlank { "شبكة أخبار مصر الآن ENN" },
                                    imageUrl = imageUrl.trim(),
                                    summary = summary.trim().ifBlank { title.trim() },
                                    fullContent = content.trim(),
                                    category = category,
                                    publishedDate = "اليوم",
                                    reviewStatus = "قيد المراجعة",
                                    publicationStatus = "قيد المراجعة",
                                    isDraft = true,
                                    isVisible = true
                                )
                                onImport(article)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = GoldPrimary),
                            modifier = Modifier.weight(1.5f).testTag("btn_confirm_import_news"),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("استيراد وإحالة للمراجعة", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
