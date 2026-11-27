package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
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
import com.example.model.InitiativeItem
import com.example.model.OfficialEntity
import com.example.model.OfficialEntityCatalog
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.localizedLabel
import com.example.ui.util.localizedName
import com.example.ui.util.localizedShortName
import com.example.ui.util.localizedStatus
import com.example.ui.util.localizedSummary
import com.example.ui.util.localizedTagline
import com.example.ui.util.tr

@Composable
fun InitiativesScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val isEnglish = uiState.isEnglish
    var selectedCategory by remember { mutableStateOf<EntityCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedInitiativeForRegistration by remember { mutableStateOf<InitiativeItem?>(null) }

    val visibleEntities = remember(uiState.officialEntities, selectedCategory, searchQuery, isEnglish) {
        val base = uiState.officialEntities
            .filter { it.isVisible }
            .sortedBy { it.displayOrder }
        val byCat = if (selectedCategory == null) base else base.filter { it.category == selectedCategory }
        val q = searchQuery.trim()
        if (q.isBlank()) byCat else byCat.filter {
            it.name.contains(q, ignoreCase = true) ||
                it.shortName.contains(q, ignoreCase = true) ||
                it.summary.contains(q, ignoreCase = true) ||
                it.category.labelArabic.contains(q, ignoreCase = true) ||
                it.localizedName(true).contains(q, ignoreCase = true) ||
                it.localizedSummary(true).contains(q, ignoreCase = true) ||
                it.category.localizedLabel(true).contains(q, ignoreCase = true)
        }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("official_entities_directory_screen"),
        topBar = {
            OfficialTopBar(
                title = tr(isEnglish, "منظومة الكيانات والمبادرات الرسمية", "Official Entities & Initiatives"),
                subtitle = tr(isEnglish, "12 كياناً ومبادرة ومنصة وطنية وإعلامية ومجتمعية", "Unified Directory of All 12 Official Entities"),
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    if (uiState.isCurrentStaffOwner) {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER) },
                            modifier = Modifier.testTag("btn_directory_owner_admin")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = tr(isEnglish, "مركز إدارة الكيانات للمالك", "Owner Entity Management"),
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
                .background(WhiteBackground),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Unified Hero Intro Card (All 12 entities organized cleanly in one directory — zero duplicate standalone shortcut buttons)
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.4.dp, GoldPrimary),
                    shadowElevation = 4.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = GoldPrimary,
                                modifier = Modifier.size(40.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.AccountBalance,
                                        contentDescription = null,
                                        tint = NavyDeep,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(isEnglish, "منظومة الكيانات الرسمية الاثني عشر (12)", "The 12 Official Entities Directory"),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = tr(isEnglish, "إشراف وتأسيس: المستشار الدكتور محمد صالح حنفي", "Founded & Supervised by Counselor Dr. Mohamed Saleh Hanafy"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight
                                )
                            }
                        }

                        Text(
                            text = tr(
                                isEnglish,
                                "تضم المنظومة الرسمية اثني عشر كياناً ومبادرة ومنصة إعلامية وتنموية وسياسية وحقوقية تعمل في تكامل مؤسسي لخدمة المواطن المصري، وبناء الوعي، وتعزيز القيم والتكافل والعمل العام المسؤول.",
                                "One unified official directory bringing together all 12 community initiatives, national campaigns, media & broadcast platforms, professional union, and political/coalition projects serving citizens."
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = WhiteSurface.copy(alpha = 0.92f),
                            lineHeight = 22.sp
                        )

                        if (uiState.isCurrentStaffOwner) {
                            OutlinedButton(
                                onClick = { viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER) },
                                border = BorderStroke(1.2.dp, GoldLight),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = WhiteSurface),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 44.dp)
                                    .testTag("btn_hero_entity_admin_center")
                            ) {
                                Icon(Icons.Default.AdminPanelSettings, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = tr(isEnglish, "مركز إدارة الكيانات الـ 12 (صلاحية المالك)", "12-Entity Admin Center (Owner Only)"),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Search & Category Filters
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = {
                            Text(
                                tr(
                                    isEnglish,
                                    "ابحث باسم الكيان أو المبادرة أو التخصص...",
                                    "Search by entity name, initiative, or category..."
                                )
                            )
                        },
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NavyDeep) },
                        trailingIcon = {
                            if (searchQuery.isNotBlank()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = tr(isEnglish, "مسح البحث", "Clear search"), tint = TextMuted)
                                }
                            }
                        },
                        singleLine = true,
                        colors = officialLightTextFieldColors(),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_entity_search")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedCategory == null,
                            onClick = { selectedCategory = null },
                            label = {
                                Text(
                                    text = "${tr(isEnglish, "الكل", "All")} (${uiState.officialEntities.count { it.isVisible }})",
                                    fontWeight = FontWeight.Bold
                                )
                            },
                            modifier = Modifier.testTag("chip_entity_cat_all")
                        )
                        EntityCategory.entries.forEach { cat ->
                            val count = uiState.officialEntities.count { it.isVisible && it.category == cat }
                            FilterChip(
                                selected = selectedCategory == cat,
                                onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
                                label = { Text("${cat.localizedLabel(isEnglish)} ($count)") },
                                modifier = Modifier.testTag("chip_entity_cat_${cat.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                SectionHeader(
                    title = tr(
                        isEnglish,
                        "دليل الكيانات الرسمية المعتمدة (${visibleEntities.size})",
                        "Approved Official Entities (${visibleEntities.size})"
                    ),
                    subtitle = tr(
                        isEnglish,
                        "اضغط على أي كيان لعرض صفحته الكاملة أو البوابة المخصصة",
                        "Tap any entity to open its dedicated page or portal"
                    )
                )
            }

            if (visibleEntities.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.SearchOff, contentDescription = null, tint = TextMuted, modifier = Modifier.size(34.dp))
                            Text(
                                text = tr(isEnglish, "لا توجد كيانات مطابقة لمعايير البحث الحالية", "No entities match your current search"),
                                style = MaterialTheme.typography.titleSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                items(items = visibleEntities, key = { it.id }) { entity ->
                    OfficialEntityDirectoryCard(
                        entity = entity,
                        isEnglish = isEnglish,
                        onOpenEntity = { viewModel.openOfficialEntity(entity) },
                        onRegisterClick = { selectedInitiativeForRegistration = entity.toInitiativeItem() }
                    )
                }
            }

            // Quick Call to Action Card
            item {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr(
                                isEnglish,
                                "هل ترغب في الشراكة المؤسسية أو الانضمام التطوعي؟",
                                "Interested in Institutional Partnership or Volunteering?"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = tr(
                                isEnglish,
                                "يمكنك التواصل المباشر مع المكتب التنفيذي للمركز أو استعراض قنوات الاتصال والحسابات الرسمية.",
                                "Connect directly with the Executive Office through the verified in-app contact channels."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = { viewModel.navigateTo(AppDestination.PUBLIC_CONTACT) },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 46.dp)
                                .testTag("btn_initiatives_to_contact")
                        ) {
                            Icon(imageVector = Icons.Default.ConnectWithoutContact, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = tr(isEnglish, "التواصل مع منسق الكيانات بالمكتب", "Contact Entity Coordinator"),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    selectedInitiativeForRegistration?.let { initiative ->
        InitiativeRegistrationDialog(
            initiative = initiative,
            isEnglish = isEnglish,
            onDismiss = { selectedInitiativeForRegistration = null },
            onSubmit = { name, phone, city, contributionType, notes ->
                viewModel.submitInitiativeRegistration(
                    initiativeId = initiative.id,
                    initiativeName = initiative.name,
                    applicantName = name,
                    phone = phone,
                    city = city,
                    contributionType = contributionType,
                    notes = notes,
                    onSuccess = {
                        selectedInitiativeForRegistration = null
                    }
                )
            }
        )
    }
}

@Composable
fun OfficialEntityDirectoryCard(
    entity: OfficialEntity,
    isEnglish: Boolean = false,
    onOpenEntity: () -> Unit,
    onRegisterClick: () -> Unit
) {
    val logoRes = remember(entity.logoKey, entity.id, entity.name) {
        OfficialEntityCatalog.resolveLogoForEntityOrInitiative(entity.logoKey.ifBlank { entity.id }, entity.name)
    }
    val openLabel = when (entity.specialRoute) {
        EntitySpecialRoute.MEDIA_UNION_PORTAL -> tr(isEnglish, "فتح بوابة العضوية والانضمام", "Open Membership Portal")
        EntitySpecialRoute.RADIO_EGYPT_NOW -> tr(isEnglish, "فتح صفحة إذاعة راديو مصر الآن", "Open Radio Egypt Now")
        EntitySpecialRoute.ENN_NEWS_CENTER -> tr(isEnglish, "عرض صفحة الشبكة الرسمية", "Explore ENN Network")
        EntitySpecialRoute.STANDARD -> tr(isEnglish, "عرض صفحة الكيان", "View Entity Page")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onOpenEntity() }
            .testTag("entity_card_${entity.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Original unmodified logo with ContentScale.Fit on clean PureWhite background (never cropped)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.4.dp, MshChampagneGold.copy(alpha = 0.85f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .size(78.dp)
                        .testTag("entity_logo_${entity.id}")
                ) {
                    Image(
                        painter = painterResource(id = logoRes),
                        contentDescription = tr(isEnglish, "الشعار الرسمي لـ ${entity.name}", "Official emblem of ${entity.localizedName(true)}"),
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(5.dp)
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        StatusTag(
                            text = entity.localizedStatus(isEnglish),
                            color = SuccessGreenText,
                            backgroundColor = SuccessGreenContainer
                        )
                        Surface(
                            color = MshIvory,
                            shape = RoundedCornerShape(6.dp),
                            border = BorderStroke(0.8.dp, MshChampagneGold.copy(alpha = 0.5f))
                        ) {
                            Text(
                                text = entity.category.localizedLabel(isEnglish),
                                style = MaterialTheme.typography.labelSmall,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = entity.localizedName(isEnglish),
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.ExtraBold,
                        lineHeight = 22.sp
                    )

                    if (entity.tagline.isNotBlank()) {
                        Text(
                            text = "«${entity.localizedTagline(isEnglish)}»",
                            style = MaterialTheme.typography.labelSmall,
                            color = GoldDark,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = entity.localizedSummary(isEnglish),
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                lineHeight = 22.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenEntity,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = WhiteSurface
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 46.dp)
                        .testTag("btn_open_entity_${entity.id}")
                ) {
                    Icon(
                        imageVector = when (entity.specialRoute) {
                            EntitySpecialRoute.MEDIA_UNION_PORTAL -> Icons.Default.HowToReg
                            EntitySpecialRoute.RADIO_EGYPT_NOW -> Icons.Default.Radio
                            EntitySpecialRoute.ENN_NEWS_CENTER -> Icons.Default.Public
                            EntitySpecialRoute.STANDARD -> Icons.Default.OpenInNew
                        },
                        contentDescription = null,
                        tint = GoldPrimary,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = openLabel,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (entity.specialRoute == EntitySpecialRoute.STANDARD || entity.specialRoute == EntitySpecialRoute.ENN_NEWS_CENTER) {
                    OutlinedButton(
                        onClick = onRegisterClick,
                        border = BorderStroke(1.2.dp, GoldDark),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(0.85f)
                            .heightIn(min = 46.dp)
                            .testTag("btn_register_initiative_${entity.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assignment,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = tr(isEnglish, "انضمام", "Join"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            if (entity.facebookUrl.startsWith("https://")) {
                Spacer(modifier = Modifier.height(8.dp))
                val cardContext = androidx.compose.ui.platform.LocalContext.current
                OutlinedButton(
                    onClick = {
                        com.example.ui.components.launchOfficialExternalUrl(
                            context = cardContext,
                            url = entity.facebookUrl,
                            isEnglish = isEnglish
                        )
                    },
                    border = BorderStroke(1.dp, NavyDeep.copy(alpha = 0.35f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NavyDeep),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 44.dp)
                        .testTag("btn_entity_facebook_card_${entity.id}")
                ) {
                    com.example.ui.components.PlatformBrandBadge(
                        channelType = "SOCIAL_FACEBOOK",
                        sizeDp = 22
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = tr(isEnglish, "الصفحة الرسمية على فيسبوك", "Official Facebook Page"),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
fun InitiativeRegistrationDialog(
    initiative: InitiativeItem,
    isEnglish: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, city: String, contributionType: String, notes: String) -> Unit
) {
    val contributionOptions = remember(isEnglish) {
        if (isEnglish) {
            listOf(
                "Field Volunteering",
                "Community Support Request",
                "Sponsorship & Support",
                "Institutional Partnership"
            )
        } else {
            listOf(
                "مشاركة تطوعية ميدانية",
                "طلب مساندة / استحقاق مجتمعي",
                "رعاية ودعم للمبادرة",
                "تنسيق مؤسسي وشراكة"
            )
        }
    }

    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var contributionType by remember(isEnglish) { mutableStateOf(contributionOptions.first()) }
    var notes by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.2.dp, GoldPrimary),
            shadowElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Assignment,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tr(isEnglish, "التسجيل والانضمام للكيان الرسمي", "Entity Participation Registration"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyDeep
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Close, contentDescription = tr(isEnglish, "إغلاق", "Close"), tint = TextMuted)
                    }
                }

                Surface(
                    color = GoldContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "${tr(isEnglish, "الكيان / المبادرة:", "Entity:")} ${initiative.name}",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = OnGoldContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(tr(isEnglish, "الاسم الكامل للمشارك / مقدم الطلب *", "Full Name *")) },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reg_name"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(tr(isEnglish, "رقم الهاتف المحمول المعتمد للتواصل *", "Mobile Phone Number *")) },
                    colors = officialLightTextFieldColors(),
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Phone
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reg_phone"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = city,
                    onValueChange = { city = it },
                    label = { Text(tr(isEnglish, "المحافظة / المدينة / العنوان *", "Governorate / City *")) },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("input_reg_city"),
                    singleLine = true
                )

                Text(
                    text = tr(isEnglish, "طبيعة ونوع المشاركة المستهدفة:", "Participation Type:"),
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    contributionOptions.take(2).forEach { opt ->
                        FilterChip(
                            selected = contributionType == opt,
                            onClick = { contributionType = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    contributionOptions.drop(2).forEach { opt ->
                        FilterChip(
                            selected = contributionType == opt,
                            onClick = { contributionType = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text(tr(isEnglish, "ملاحظات إضافية أو مهارات أو تفاصيل الحالة", "Additional notes or skills (optional)")) },
                    colors = officialLightTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp),
                    maxLines = 3
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage ?: "",
                        color = UrgentRedText,
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(tr(isEnglish, "إلغاء", "Cancel"))
                    }

                    Button(
                        onClick = {
                            val cleanName = name.trim()
                            val cleanPhone = phone.trim()
                            val cleanCity = city.trim()
                            if (cleanName.length < 3) {
                                errorMessage = tr(isEnglish, "يرجى إدخال الاسم الكامل بحد أدنى 3 أحرف", "Please enter your full name (at least 3 characters)")
                            } else if (cleanPhone.length < 8) {
                                errorMessage = tr(isEnglish, "يرجى إدخال رقم هاتف صحيح بحد أدنى 8 أرقام", "Please enter a valid phone number (at least 8 digits)")
                            } else if (cleanCity.isBlank()) {
                                errorMessage = tr(isEnglish, "يرجى تحديد المحافظة أو المدينة", "Please specify your governorate or city")
                            } else {
                                errorMessage = null
                                onSubmit(cleanName, cleanPhone, cleanCity, contributionType, notes.trim())
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDark),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.5f)
                            .testTag("btn_submit_initiative_registration")
                    ) {
                        Text(tr(isEnglish, "تأكيد التسجيل", "Submit Registration"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
