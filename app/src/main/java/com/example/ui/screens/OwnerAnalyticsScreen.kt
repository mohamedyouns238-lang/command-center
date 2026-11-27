package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.MainViewModel
import com.example.UiState
import com.example.data.VisitAnalyticsRepository
import com.example.model.*
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import java.io.File

@Composable
fun OwnerAnalyticsScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val isOwner = uiState.isAdminLoggedIn && uiState.isCurrentStaffOwner
    if (!isOwner) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .testTag("owner_analytics_access_denied"),
            color = MshIvory
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(68.dp)
                        .clip(CircleShape)
                        .background(UrgentRedContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "وصول مقيد للمالك فقط",
                        tint = UrgentRedText,
                        modifier = Modifier.size(34.dp)
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "إحصائيات الزيارات سرية ومقصورة على المالك OWNER فقط",
                    style = MaterialTheme.typography.titleLarge,
                    color = MshLeadershipBlue,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "لا تُعرض أي أرقام أو عدادات زيارات للزوار أو للموظفين. هذه اللوحة محمية بقواعد أمان صارمة لحساب المالك المعتمد فقط.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = { viewModel.navigateBack() },
                    colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("btn_analytics_denied_back")
                ) {
                    Text("العودة", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    val context = LocalContext.current
    val analytics = uiState.ownerAnalyticsState
    var showWorkerConfigDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.refreshOwnerAnalytics()
    }

    val filteredContentStats = remember(
        analytics.contentStats,
        analytics.dailyStats,
        analytics.selectedPeriod,
        analytics.selectedContentFilter,
        uiState.officialEntities,
        uiState.newsList
    ) {
        VisitAnalyticsRepository.computeFilteredContentStats(
            state = analytics,
            entities = uiState.officialEntities,
            newsList = uiState.newsList
        )
    }

    val sectionStats = remember(filteredContentStats) {
        val byId = filteredContentStats
            .filter { it.parsedTargetType == VisitTargetType.APP_SCREEN || it.parsedTargetType == VisitTargetType.BIO_PROFILE }
            .associateBy { it.targetId }
        OfficialAnalyticsCatalog.approvedScreenLabels.map { (screenId, label) ->
            byId[screenId] ?: ContentVisitStats(
                targetKey = "${VisitTargetType.APP_SCREEN.wireValue}__$screenId",
                targetType = VisitTargetType.APP_SCREEN.wireValue,
                targetId = screenId,
                displayName = label
            )
        }.sortedByDescending { it.totalViews }
    }

    val entity12Stats = remember(filteredContentStats, uiState.officialEntities) {
        val byId = filteredContentStats
            .filter { it.parsedTargetType == VisitTargetType.OFFICIAL_ENTITY }
            .associateBy { it.targetId }
        uiState.officialEntities.map { entity ->
            byId[entity.id] ?: ContentVisitStats(
                targetKey = "${VisitTargetType.OFFICIAL_ENTITY.wireValue}__${entity.id}",
                targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                targetId = entity.id,
                displayName = entity.shortName.ifBlank { entity.name }
            )
        }.sortedByDescending { it.totalViews }
    }

    val newsStats = remember(filteredContentStats) {
        filteredContentStats
            .filter { it.parsedTargetType == VisitTargetType.NEWS_POST }
            .sortedByDescending { it.totalViews }
    }

    val topViewed = remember(filteredContentStats) {
        filteredContentStats.filter { it.totalViews > 0L }.take(8)
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("owner_analytics_screen"),
        containerColor = MshIvory,
        topBar = {
            OfficialTopBar(
                title = "إحصائيات الزيارات والمشاهدات",
                subtitle = "لوحة سرية حصرية للمالك OWNER • Zero-Trust",
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    IconButton(
                        onClick = { showWorkerConfigDialog = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_analytics_worker_settings")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SettingsEthernet,
                            contentDescription = "إعداد عنوان بوابة Cloudflare Worker",
                            tint = GoldPrimary
                        )
                    }
                    IconButton(
                        onClick = { viewModel.refreshOwnerAnalytics() },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("btn_analytics_refresh")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "تحديث البيانات",
                            tint = GoldPrimary
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Gateway & Security Readiness Card
            item {
                GatewaySecurityStatusCard(
                    analytics = analytics,
                    onConfigureWorker = { showWorkerConfigDialog = true },
                    onAggregateNow = { viewModel.runOwnerAnalyticsAggregation() },
                    onExportCsv = {
                        val csv = viewModel.buildOwnerAnalyticsCsvReport()
                        if (csv != null) {
                            exportAnalyticsCsv(context, csv)
                        }
                    }
                )
            }

            // Optional Honest Notice Banner (e.g. before proposed rules are deployed)
            analytics.statusNotice?.let { notice ->
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = AmberPendingContainer,
                        border = BorderStroke(1.dp, GoldDark),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("owner_analytics_status_notice")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Info,
                                contentDescription = null,
                                tint = GoldDark,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = notice,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary
                            )
                        }
                    }
                }
            }

            // 2. Summary Metrics Grid (Total, Today, Week, Month)
            item {
                SectionHeader(title = "ملخص الزيارات والفترات الزمنية (توقيت القاهرة)")
                Spacer(modifier = Modifier.height(8.dp))
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiCard(
                            title = "إجمالي الزيارات",
                            value = analytics.globalSummary.totalViews.toString(),
                            subtitle = "Android: ${analytics.globalSummary.androidViews} • Web: ${analytics.globalSummary.webViews}",
                            icon = Icons.Default.Visibility,
                            accent = NavyDeep,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_total_views")
                        )
                        AnalyticsKpiCard(
                            title = "زيارات اليوم",
                            value = analytics.todayViews.toString(),
                            subtitle = OfficialAnalyticsCatalog.formatCairoDate(),
                            icon = Icons.Default.Today,
                            accent = GoldDark,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_today_views")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AnalyticsKpiCard(
                            title = "زيارات الأسبوع (7 أيام)",
                            value = analytics.weekViews.toString(),
                            subtitle = "زيارات فريدة يومياً",
                            icon = Icons.Default.DateRange,
                            accent = BlueInfoText,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_week_views")
                        )
                        AnalyticsKpiCard(
                            title = "زيارات الشهر (30 يوماً)",
                            value = analytics.monthViews.toString(),
                            subtitle = "أحداث معلقة: ${analytics.pendingEventsCount}",
                            icon = Icons.Default.CalendarMonth,
                            accent = SuccessGreenText,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("kpi_month_views")
                        )
                    }
                }
            }

            // 3. Period & Content Filters
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "التصفية حسب الفترة الزمنية:",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsPeriodFilter.entries.forEach { period ->
                                FilterChip(
                                    selected = analytics.selectedPeriod == period,
                                    onClick = { viewModel.setAnalyticsPeriodFilter(period) },
                                    label = { Text(period.labelArabic, fontSize = 12.sp) },
                                    modifier = Modifier.testTag("filter_period_${period.name}")
                                )
                            }
                        }

                        HorizontalDivider(color = CardBorder)

                        Text(
                            text = "التصفية حسب نوع المحتوى:",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AnalyticsContentFilter.entries.forEach { filter ->
                                FilterChip(
                                    selected = analytics.selectedContentFilter == filter,
                                    onClick = { viewModel.setAnalyticsContentFilter(filter) },
                                    label = { Text(filter.labelArabic, fontSize = 12.sp) },
                                    modifier = Modifier.testTag("filter_content_${filter.name}")
                                )
                            }
                        }
                    }
                }
            }

            // 4. Chronological Trend Chart
            item {
                SectionHeader(title = "تطور الزيارات زمنياً")
                Spacer(modifier = Modifier.height(6.dp))
                DailyTrendBarChartCard(
                    points = analytics.dailyTrend,
                    modifier = Modifier.testTag("section_daily_trend_chart")
                )
            }

            // 5. Top Viewed Content
            item {
                SectionHeader(title = "الأكثر مشاهدة (حسب التصفية الحالية)")
                Spacer(modifier = Modifier.height(6.dp))
                if (topViewed.isEmpty()) {
                    EmptyAnalyticsBox(
                        message = "لا توجد مشاهدات مسجلة في الفترة المختارة بعد.",
                        modifier = Modifier.testTag("section_top_viewed_empty")
                    )
                } else {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.testTag("section_top_viewed_list")
                    ) {
                        val maxCount = topViewed.maxOf { it.totalViews }.coerceAtLeast(1L)
                        topViewed.forEachIndexed { idx, item ->
                            RankedStatsRowCard(
                                rank = idx + 1,
                                item = item,
                                maxCount = maxCount
                            )
                        }
                    }
                }
            }

            // 6. Sections Breakdown (shown when ALL or SECTIONS or BIO_PROFILE)
            if (analytics.selectedContentFilter in listOf(
                    AnalyticsContentFilter.ALL,
                    AnalyticsContentFilter.SECTIONS,
                    AnalyticsContentFilter.BIO_PROFILE
                )
            ) {
                item {
                    SectionHeader(title = "إحصائيات الأقسام الرئيسية (${sectionStats.size})")
                }
                items(sectionStats, key = { "sec_${it.targetKey}" }) { item ->
                    val maxViews = sectionStats.maxOfOrNull { it.totalViews }?.coerceAtLeast(1L) ?: 1L
                    RankedStatsRowCard(rank = null, item = item, maxCount = maxViews)
                }
            }

            // 7. All 12 Official Entities Breakdown
            if (analytics.selectedContentFilter in listOf(
                    AnalyticsContentFilter.ALL,
                    AnalyticsContentFilter.ENTITIES_12
                )
            ) {
                item {
                    SectionHeader(title = "إحصائيات الكيانات الرسمية الاثني عشر (${entity12Stats.size})")
                }
                items(entity12Stats, key = { "ent_${it.targetKey}" }) { item ->
                    val maxViews = entity12Stats.maxOfOrNull { it.totalViews }?.coerceAtLeast(1L) ?: 1L
                    RankedStatsRowCard(rank = null, item = item, maxCount = maxViews)
                }
            }

            // 8. News & Posts Breakdown
            if (analytics.selectedContentFilter in listOf(
                    AnalyticsContentFilter.ALL,
                    AnalyticsContentFilter.NEWS_POSTS
                )
            ) {
                item {
                    SectionHeader(title = "مشاهدات الأخبار والمنشورات (${newsStats.size})")
                }
                if (newsStats.isEmpty()) {
                    item {
                        EmptyAnalyticsBox(message = "لم تُسجّل مشاهدات للأخبار والمنشورات في الفترة المختارة بعد.")
                    }
                } else {
                    items(newsStats, key = { "news_${it.targetKey}" }) { item ->
                        val maxViews = newsStats.maxOfOrNull { it.totalViews }?.coerceAtLeast(1L) ?: 1L
                        RankedStatsRowCard(rank = null, item = item, maxCount = maxViews)
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showWorkerConfigDialog) {
        WorkerGatewayConfigDialog(
            currentUrl = analytics.configuredWorkerUrl,
            onDismiss = { showWorkerConfigDialog = false },
            onSave = { newUrl ->
                viewModel.saveAnalyticsWorkerBaseUrl(newUrl)
                showWorkerConfigDialog = false
            }
        )
    }
}

@Composable
private fun GatewaySecurityStatusCard(
    analytics: OwnerAnalyticsDashboardState,
    onConfigureWorker: () -> Unit,
    onAggregateNow: () -> Unit,
    onExportCsv: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = NavyDeep,
        border = BorderStroke(1.2.dp, GoldPrimary),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_analytics_gateway_status")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = GoldPrimary,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مركز إحصائيات المالك (OWNER ONLY)",
                        style = MaterialTheme.typography.titleMedium,
                        color = WhiteSurface,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = analytics.gatewayStatus.labelArabic,
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldLight
                    )
                }
            }

            val urlLabel = if (analytics.configuredWorkerUrl.isNotBlank()) {
                "عنوان Worker: ${analytics.configuredWorkerUrl}"
            } else {
                "عنوان Cloudflare Worker: غير مضبوط بعد (في وضع الاستعداد الآمن)"
            }
            Text(
                text = urlLabel,
                style = MaterialTheme.typography.labelSmall,
                color = TextOnDarkSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            analytics.lastAggregationReport?.let { report ->
                val summaryLine = if (report.succeeded) {
                    "آخر تجميع ذري: ${report.eventsCommitted} حدث مثبّت • ${report.batchesCommitted} دفعة • ${report.purgedEventsCount} حدث قديم مُطهر بأمان"
                } else {
                    "تنبيه التجميع: ${report.errorMessage}"
                }
                Text(
                    text = summaryLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (report.succeeded) GoldLight else UrgentRedContainer
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAggregateNow,
                    enabled = !analytics.isAggregating && !analytics.isLoading,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldPrimary,
                        contentColor = NavyDeep
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_owner_analytics_aggregate")
                ) {
                    if (analytics.isAggregating) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = NavyDeep
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.Sync,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تجميع الأحداث", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }

                OutlinedButton(
                    onClick = onExportCsv,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                    border = BorderStroke(1.dp, GoldPrimary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("btn_owner_analytics_export_csv")
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصدير CSV", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            TextButton(
                onClick = onConfigureWorker,
                modifier = Modifier
                    .align(Alignment.End)
                    .testTag("btn_open_worker_url_dialog")
            ) {
                Icon(
                    imageVector = Icons.Default.CloudQueue,
                    contentDescription = null,
                    tint = GoldLight,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "إعداد عنوان بوابة Cloudflare Worker",
                    color = GoldLight,
                    style = MaterialTheme.typography.labelMedium
                )
            }
        }
    }
}

@Composable
private fun AnalyticsKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall,
                color = NavyDeep,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DailyTrendBarChartCard(
    points: List<DailyTrendPoint>,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        if (points.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "لا توجد بيانات زمنية يومية مسجلة للفترة المختارة حتى الآن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            val recent = points.takeLast(14)
            val maxVal = recent.maxOf { it.totalViews }.coerceAtLeast(1L)
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(140.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    recent.forEach { point ->
                        val ratio = (point.totalViews.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom,
                            modifier = Modifier
                                .width(36.dp)
                                .fillMaxHeight()
                        ) {
                            Text(
                                text = point.totalViews.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(20.dp)
                                    .weight(1f, fill = false)
                                    .height((90f * ratio).dp)
                                    .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                                    .background(GoldPrimary)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = point.cairoDate.takeLast(5),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary,
                                fontSize = 10.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RankedStatsRowCard(
    rank: Int?,
    item: ContentVisitStats,
    maxCount: Long
) {
    val progress = (item.totalViews.toFloat() / maxCount.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (rank != null) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(GoldContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$rank",
                                style = MaterialTheme.typography.labelSmall,
                                color = OnGoldContainer,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.displayName.ifBlank { item.targetId },
                            style = MaterialTheme.typography.bodyMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.parsedTargetType.labelArabic} • Android: ${item.androidViews} | Web: ${item.webViews}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                }
                Text(
                    text = "${item.totalViews}",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldDark,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = GoldPrimary,
                trackColor = MshIvory
            )
        }
    }
}

@Composable
private fun EmptyAnalyticsBox(
    message: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = TextSecondary,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        )
    }
}

@Composable
private fun WorkerGatewayConfigDialog(
    currentUrl: String,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var urlInput by remember(currentUrl) { mutableStateOf(currentUrl) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "إعداد عنوان بوابة Cloudflare Worker",
                fontWeight = FontWeight.Bold,
                color = NavyDeep
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "أدخل عنوان HTTPS الخاص ببوابة Cloudflare Workers Free بعد نشرها وضبط أسرارها وربط App Check. اترك الحقل فارغاً لإبقاء البوابة في وضع الاستعداد الآمن.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("رابط Cloudflare Worker (https://...)") },
                    placeholder = { Text("https://msh-analytics-gateway.example.workers.dev") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_analytics_worker_url")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(urlInput) },
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                modifier = Modifier.testTag("btn_save_analytics_worker_url")
            ) {
                Text("حفظ العنوان")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

private fun exportAnalyticsCsv(context: Context, csvContent: String) {
    try {
        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()
        val outputFile = File(reportsDir, "owner_visit_analytics_${System.currentTimeMillis()}.csv")
        outputFile.writeText(csvContent, Charsets.UTF_8)

        val fileUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, "تقرير إحصائيات الزيارات السري — المالك OWNER")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "تصدير تقرير إحصائيات الزيارات (CSV)"))
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر تصدير التقرير: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
