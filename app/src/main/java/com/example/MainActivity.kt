package com.example

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.components.*
import com.example.ui.screens.*
import com.example.ui.theme.*
import com.example.ui.util.LocalIsEnglish
import com.example.ui.util.tr
import com.example.util.BackgroundMusicManager
import com.example.util.DailyWisdomNotificationHelper
import com.example.util.OfficialDeepLinks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        BackgroundMusicManager.init(this)
        val launchedFromExternalRoute = handleIncomingIntent(intent)
        if (savedInstanceState == null) {
            viewModel.handleColdStart(launchedFromExternalRoute)
        }
        enableEdgeToEdge()
        setContent {
            OfficialCommandCenterTheme {
                CommandCenterApp(
                    viewModel = viewModel,
                    skipSplashOnLaunch = launchedFromExternalRoute
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?): Boolean {
        val targetDest = intent?.getStringExtra(DailyWisdomNotificationHelper.EXTRA_OPEN_DESTINATION)
        if (targetDest == DailyWisdomNotificationHelper.DEST_DAILY_WISDOM) {
            viewModel.navigateTo(AppDestination.DAILY_WISDOM)
            return true
        }
        val deepLinkTarget = OfficialDeepLinks.parseDeepLink(intent?.data)
        if (deepLinkTarget != null) {
            viewModel.handleDeepLinkTarget(deepLinkTarget)
            return true
        }
        return false
    }

    override fun onStart() {
        super.onStart()
        BackgroundMusicManager.onAppForeground(this)
    }

    override fun onResume() {
        super.onResume()
    }

    override fun onStop() {
        super.onStop()
        BackgroundMusicManager.onAppBackground()
    }

    override fun onDestroy() {
        super.onDestroy()
        BackgroundMusicManager.release()
    }
}

data class BottomNavItem(
    val destination: AppDestination,
    val label: String,
    val icon: ImageVector,
    val selectedIcon: ImageVector,
    val testTag: String
)

@Composable
fun CommandCenterApp(
    viewModel: MainViewModel,
    skipSplashOnLaunch: Boolean = false
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showSplashScreen by remember { mutableStateOf(!skipSplashOnLaunch) }
    var hasPromptedNotifPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(context)
        }
    }

    LaunchedEffect(Unit) {
        if (showSplashScreen) {
            delay(2200)
            showSplashScreen = false
        }
    }

    // Prompt once on Android 13+ after splash dismisses if daily wisdom notifications are enabled
    LaunchedEffect(showSplashScreen) {
        if (!showSplashScreen && !hasPromptedNotifPermission) {
            hasPromptedNotifPermission = true
            if (
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                uiState.isUserWisdomNotificationsEnabled &&
                !DailyWisdomNotificationHelper.hasNotificationPermission(context)
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val isEnglish = uiState.isEnglish
    val layoutDirection = if (isEnglish) LayoutDirection.Ltr else LayoutDirection.Rtl

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalIsEnglish provides isEnglish
    ) {
        if (showSplashScreen) {
            OfficialSplashScreen(
                isEnglish = isEnglish,
                onDismiss = { showSplashScreen = false }
            )
            return@CompositionLocalProvider
        }

        CommandCenterMainShell(
            viewModel = viewModel,
            uiState = uiState
        )
    }
}

@Composable
private fun CommandCenterMainShell(
    viewModel: MainViewModel,
    uiState: UiState
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    // Freshly created ONLY when ModalNavigationDrawer is mounted in composition — prevents RTL offset=0f auto-open bug
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val coroutineScope = rememberCoroutineScope()

    // Auto-close drawer whenever navigation destination changes
    LaunchedEffect(uiState.currentDestination) {
        if (drawerState.isOpen || drawerState.targetValue == DrawerValue.Open) {
            drawerState.close()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.recordInitialHomeVisit()
    }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissSnackbar()
        }
    }

    val isDrawerOpen by remember {
        derivedStateOf { drawerState.isOpen || drawerState.targetValue == DrawerValue.Open }
    }

    // App BackHandler: navigates back in the hierarchy only when the drawer is fully closed
    BackHandler(enabled = !isDrawerOpen && uiState.currentDestination != AppDestination.PUBLIC_HOME) {
        viewModel.navigateBack()
    }

    val isInsideAdminArea = uiState.currentDestination in listOf(
        AppDestination.ADMIN_DASHBOARD,
        AppDestination.OFFICE_MANAGEMENT,
        AppDestination.SETTINGS,
        AppDestination.CONTACT_MANAGEMENT,
        AppDestination.NEWS_MANAGEMENT,
        AppDestination.STAFF_MANAGEMENT,
        AppDestination.SYSTEM_DIAGNOSTICS,
        AppDestination.BACKUP_MANAGEMENT,
        AppDestination.DAILY_NOTES,
        AppDestination.UNIFIED_INBOX,
        AppDestination.CRM_DIRECTORY,
        AppDestination.DOCUMENTS_MANAGEMENT,
        AppDestination.GLOBAL_SEARCH,
        AppDestination.REPORTS_EXPORT,
        AppDestination.SOCIAL_PUBLISHER,
        AppDestination.MEDIA_CALENDAR,
        AppDestination.STAFF_ACTIVITY_TRACKER,
        AppDestination.SMART_ASSISTANT,
        AppDestination.ENTITY_ADMIN_CENTER,
        AppDestination.OWNER_ANALYTICS
    )

    val isEnglish = uiState.isEnglish

    // Bottom Navigation Bar items (Classic Elite Hub)
    val publicBottomNavItems = listOf(
        BottomNavItem(AppDestination.PUBLIC_HOME, tr(isEnglish, "الرئيسية", "Home"), Icons.Default.Home, Icons.Default.Home, "nav_bottom_home"),
        BottomNavItem(AppDestination.ABOUT_US, tr(isEnglish, "السيرة المهنية", "Biography"), Icons.Default.Badge, Icons.Default.Badge, "nav_bottom_bio"),
        BottomNavItem(AppDestination.PUBLIC_SERVICES, tr(isEnglish, "الخدمات", "Services"), Icons.Default.DesignServices, Icons.Default.DesignServices, "nav_bottom_services"),
        BottomNavItem(AppDestination.PUBLIC_NEWS, tr(isEnglish, "المركز الإعلامي", "Media Hub"), Icons.Default.Feed, Icons.Default.Feed, "nav_bottom_news")
    )

    val adminBottomNavItems = buildList {
        add(BottomNavItem(AppDestination.ADMIN_DASHBOARD, tr(isEnglish, "مركز القيادة", "Command"), Icons.Default.Dashboard, Icons.Default.Dashboard, "nav_admin_dashboard"))
        if (uiState.isCurrentStaffOwner) {
            add(BottomNavItem(AppDestination.DAILY_NOTES, tr(isEnglish, "مفكرتي", "Notes"), Icons.Default.EditNote, Icons.Default.EditNote, "nav_admin_notes"))
        }
        add(BottomNavItem(AppDestination.OFFICE_MANAGEMENT, tr(isEnglish, "إدارة العمليات", "Operations"), Icons.Default.Workspaces, Icons.Default.Workspaces, "nav_admin_office"))
        add(BottomNavItem(AppDestination.SETTINGS, tr(isEnglish, "الإعدادات", "Settings"), Icons.Default.Settings, Icons.Default.Settings, "nav_admin_settings"))
        add(BottomNavItem(AppDestination.PUBLIC_HOME, tr(isEnglish, "البوابة العامة", "Public"), Icons.Default.Public, Icons.Default.Public, "nav_admin_to_public"))
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        // Enable drag gestures only while open (to swipe shut) so RTL/LTR carousels/swipes never pull the drawer open unintentionally
        gesturesEnabled = isDrawerOpen,
        drawerContent = {
            OfficialNavigationDrawerContent(
                uiState = uiState,
                viewModel = viewModel,
                onCloseDrawer = {
                    coroutineScope.launch { drawerState.close() }
                }
            )
        }
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                when (uiState.currentDestination) {
                    AppDestination.PUBLIC_HOME -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "مركز القيادة والتواصل", "Command & Citizen Hub"),
                            subtitle = tr(isEnglish, "لخدمة المواطنين", "Dr. Mohamed Saleh Hanafy"),
                            showBackButton = false,
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } },
                            actions = {
                                Surface(
                                    onClick = { viewModel.toggleAppLanguage() },
                                    color = MshPetroleumBlue,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.75f)),
                                    modifier = Modifier
                                        .heightIn(min = 32.dp)
                                        .testTag("btn_topbar_language_toggle")
                                ) {
                                    Text(
                                        text = if (isEnglish) "عربي" else "EN",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = GoldLight,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(2.dp))
                                IconButton(
                                    onClick = { viewModel.toggleBackgroundMusic(context) },
                                    modifier = Modifier
                                        .size(34.dp)
                                        .testTag("btn_topbar_music_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (!uiState.isBackgroundMusicMuted) Icons.AutoMirrored.Filled.VolumeUp else Icons.AutoMirrored.Filled.VolumeOff,
                                        contentDescription = tr(isEnglish, "الموسيقى المصاحبة", "Background music"),
                                        tint = GoldPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                if (!uiState.isAdminLoggedIn) {
                                    TextButton(
                                        onClick = { viewModel.navigateTo(AppDestination.ADMIN_LOGIN) },
                                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 4.dp),
                                        modifier = Modifier.testTag("topbar_btn_admin_portal")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Lock,
                                            contentDescription = null,
                                            tint = GoldPrimary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(2.dp))
                                        Text(
                                            text = tr(isEnglish, "الإدارة", "Admin"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldLight,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1
                                        )
                                    }
                                } else {
                                    Surface(
                                        color = GoldContainer,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = tr(isEnglish, "مشرف معتمد", "Admin"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OnGoldContainer,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        )
                    }
                    AppDestination.ABOUT_US -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "السيرة المهنية ومن نحن", "Biography & About Us"),
                            subtitle = tr(isEnglish, "المحاور القيادية السبع والرؤية والرسالة", "7 Leadership Pillars, Vision & Mission"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.PUBLIC_NEWS -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "الأخبار والبيانات الرسمية", "Official News & Statements"),
                            subtitle = tr(isEnglish, "المكتب الإعلامي للمستشار د. محمد صالح حنفي", "Media Office • Dr. Mohamed Saleh Hanafy"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.PUBLIC_SERVICES -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "الخدمات والاستشارات", "Services & Consultations"),
                            subtitle = tr(isEnglish, "الاستشارات، الإعلانات، المقالات، الدورات، والشكاوى", "Consultations, Ads, Publishing, Courses & Complaints"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.PUBLIC_CONTACT -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "قنوات الاتصال المعتمدة", "Official Contact Channels"),
                            subtitle = tr(isEnglish, "المقر الرسمي والمراسلات التنفيذية", "Official Channels & Executive Correspondence"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.CITIZEN_TOOLS -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "أدوات المواطن والمتابعة", "Citizen Tracking & Tools"),
                            subtitle = tr(isEnglish, "تتبع المعاملات وحاسبة الباقات والرسوم الرسمية", "Track Requests & Official Program Calculator"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.ADMIN_LOGIN -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "مركز القيادة والتواصل", "Command Center Portal"),
                            subtitle = tr(isEnglish, "لخدمة المواطنين", "Authorized Administration Access"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.ADMIN_DASHBOARD -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "مركز القيادة والتحكم الإداري", "Executive Command Dashboard"),
                            subtitle = tr(isEnglish, "لوحة المتابعة والمؤشرات الحية", "Live Operations & Indicators"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } },
                            actions = {
                                TextButton(
                                    onClick = { viewModel.navigateTo(AppDestination.SETTINGS) },
                                    modifier = Modifier.testTag("topbar_btn_settings")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Settings,
                                        contentDescription = tr(isEnglish, "الإعدادات", "Settings"),
                                        tint = GoldPrimary
                                    )
                                }
                            }
                        )
                    }
                    AppDestination.OFFICE_MANAGEMENT -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "إدارة المكتب والعمليات", "Office & Operations"),
                            subtitle = tr(isEnglish, "المهام، القرارات، المواعيد، وسجلات المتعاملين", "Tasks, Decisions, Appointments & Clients"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.SETTINGS -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "الإعدادات والهوية الإدارية", "Settings & Identity"),
                            subtitle = tr(isEnglish, "اللغة، تخصيص الصورة، الصلاحيات، والتشخيص", "Language, Portrait, Permissions & Diagnostics"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.CONTACT_MANAGEMENT -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "إدارة بيانات التواصل والروابط", "Contact Channels Management"),
                            subtitle = tr(isEnglish, "تعديل أرقام الهاتف والبريد والمواقع الرسمية للمركز", "Manage Official Center Links & Platforms"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.PRIVACY_POLICY -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "سياسة الخصوصية وسرية البيانات", "Privacy Policy & Data Protection"),
                            subtitle = tr(isEnglish, "المعايير المعتمدة لحماية البيانات وسرية المراسلات", "Standards for Protecting Citizen Data & Privacy"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.DAILY_WISDOM -> {
                        OfficialTopBar(
                            title = tr(isEnglish, "حكمة اليوم", "Daily Wisdom"),
                            subtitle = tr(isEnglish, "إلهام يومي متجدد • توقيت القاهرة", "Daily Inspiration • Cairo Time"),
                            showBackButton = true,
                            onBackClick = { viewModel.navigateBack() },
                            showMenuButton = true,
                            onMenuClick = { coroutineScope.launch { drawerState.open() } }
                        )
                    }
                    AppDestination.NEWS_MANAGEMENT,
                    AppDestination.NATIONAL_INITIATIVES,
                    AppDestination.STAFF_MANAGEMENT,
                    AppDestination.SYSTEM_DIAGNOSTICS,
                    AppDestination.BACKUP_MANAGEMENT,
                    AppDestination.DAILY_NOTES,
                    AppDestination.UNIFIED_INBOX,
                    AppDestination.CRM_DIRECTORY,
                    AppDestination.DOCUMENTS_MANAGEMENT,
                    AppDestination.GLOBAL_SEARCH,
                    AppDestination.REPORTS_EXPORT,
                    AppDestination.SOCIAL_PUBLISHER,
                    AppDestination.MEDIA_CALENDAR,
                    AppDestination.STAFF_ACTIVITY_TRACKER,
                    AppDestination.SMART_ASSISTANT,
                    AppDestination.ENTITY_DETAIL,
                    AppDestination.MEDIA_UNION_PORTAL,
                    AppDestination.RADIO_EGYPT_NOW,
                    AppDestination.ENTITY_ADMIN_CENTER,
                    AppDestination.OWNER_ANALYTICS -> {
                        // هذه الشاشات توفر شريطها العلوي المخصص داخل Scaffold الخاص بكل شاشة
                    }
                }
            },
        bottomBar = {
            val activeNavList = if (isInsideAdminArea) adminBottomNavItems else publicBottomNavItems
            Surface(
                color = RoyalNavyDeep,
                shadowElevation = 10.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("bottom_navigation_bar")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(thickness = 2.dp, color = RoyalGold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        activeNavList.forEach { item ->
                            val isSelected = uiState.currentDestination == item.destination
                            Surface(
                                onClick = { viewModel.navigateTo(item.destination) },
                                color = if (isSelected) MshPetroleumElevated else MshPetroleumBlue,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 1.6.dp else 1.dp,
                                    color = if (isSelected) RoyalGoldLight else RoyalGold.copy(alpha = 0.6f)
                                ),
                                shadowElevation = if (isSelected) 4.dp else 1.dp,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 56.dp)
                                    .testTag(item.testTag)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) item.selectedIcon else item.icon,
                                        contentDescription = item.label,
                                        tint = if (isSelected) RoyalGoldLight else RoyalGold,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Text(
                                        text = item.label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Bold,
                                        color = if (isSelected) RoyalGoldLight else RoyalGold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState.currentDestination) {
                AppDestination.PUBLIC_HOME -> HomeScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.ABOUT_US -> AboutUsScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.PUBLIC_NEWS -> NewsScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.PUBLIC_SERVICES -> ServicesScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.PUBLIC_CONTACT -> ContactScreen(viewModel = viewModel)
                AppDestination.CITIZEN_TOOLS -> CitizenToolsScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.DAILY_WISDOM -> DailyWisdomScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.ADMIN_LOGIN -> {
                    if (uiState.isAdminLoggedIn) {
                        AdminDashboardScreen(uiState = uiState, viewModel = viewModel)
                    } else {
                        AdminLoginScreen(viewModel = viewModel)
                    }
                }
                AppDestination.ADMIN_DASHBOARD -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        AdminDashboardScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.OFFICE_MANAGEMENT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        OfficeManagementScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.SETTINGS -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        SettingsScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.CONTACT_MANAGEMENT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        ContactManagementScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.NEWS_MANAGEMENT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        NewsManagementScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.NATIONAL_INITIATIVES -> InitiativesScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.STAFF_MANAGEMENT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        StaffManagementScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.SYSTEM_DIAGNOSTICS -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        SystemDiagnosticsScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.BACKUP_MANAGEMENT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        BackupManagementScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.DAILY_NOTES -> {
                    when {
                        !uiState.isAdminLoggedIn -> AdminLoginScreen(viewModel = viewModel)
                        !uiState.isCurrentStaffOwner -> AdminDashboardScreen(uiState = uiState, viewModel = viewModel)
                        else -> DailyNotesScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.UNIFIED_INBOX -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        UnifiedInboxScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.CRM_DIRECTORY -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        CrmDirectoryScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.DOCUMENTS_MANAGEMENT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        DocumentsAndSearchScreen(uiState = uiState, viewModel = viewModel, initialTab = 0)
                    }
                }
                AppDestination.GLOBAL_SEARCH -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        DocumentsAndSearchScreen(uiState = uiState, viewModel = viewModel, initialTab = 1)
                    }
                }
                AppDestination.REPORTS_EXPORT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        ReportsAndAssistantScreen(uiState = uiState, viewModel = viewModel, initialTab = 0)
                    }
                }
                AppDestination.SMART_ASSISTANT -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        ReportsAndAssistantScreen(uiState = uiState, viewModel = viewModel, initialTab = 1)
                    }
                }
                AppDestination.SOCIAL_PUBLISHER -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        SocialPublishingScreen(uiState = uiState, viewModel = viewModel, initialTab = 0)
                    }
                }
                AppDestination.MEDIA_CALENDAR -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        SocialPublishingScreen(uiState = uiState, viewModel = viewModel, initialTab = 2)
                    }
                }
                AppDestination.STAFF_ACTIVITY_TRACKER -> {
                    if (!uiState.isAdminLoggedIn) {
                        AdminLoginScreen(viewModel = viewModel)
                    } else {
                        StaffActivityTrackerScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.PRIVACY_POLICY -> PrivacyPolicyScreen(viewModel = viewModel)
                AppDestination.ENTITY_DETAIL -> EntityDetailScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.MEDIA_UNION_PORTAL -> MediaUnionMembershipScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.RADIO_EGYPT_NOW -> RadioEgyptNowScreen(uiState = uiState, viewModel = viewModel)
                AppDestination.ENTITY_ADMIN_CENTER -> {
                    when {
                        !uiState.isAdminLoggedIn -> AdminLoginScreen(viewModel = viewModel)
                        !uiState.isCurrentStaffOwner -> AdminDashboardScreen(uiState = uiState, viewModel = viewModel)
                        else -> EntityAdminCenterScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
                AppDestination.OWNER_ANALYTICS -> {
                    when {
                        !uiState.isAdminLoggedIn -> AdminLoginScreen(viewModel = viewModel)
                        !uiState.isCurrentStaffOwner -> AdminDashboardScreen(uiState = uiState, viewModel = viewModel)
                        else -> OwnerAnalyticsScreen(uiState = uiState, viewModel = viewModel)
                    }
                }
            }
        }

        // Article Detail Modal
        uiState.selectedNewsArticle?.let { article ->
            ArticleDetailDialog(
                article = article,
                onDismiss = { viewModel.selectNewsArticle(null) },
                customFallbackImageUrl = uiState.customFallbackImageUrl
            )
        }

        // Prototype Form Submission Feedback Modal
        uiState.confirmationModal?.let { modalData ->
            PrototypeSubmissionModal(
                data = modalData,
                onDismiss = { viewModel.dismissConfirmationModal() }
            )
        }

        // Hard Delete Confirmation Dialog
        uiState.pendingDeleteData?.let { pending ->
            HardDeleteConfirmDialog(
                data = pending,
                onDismiss = { viewModel.setPendingDelete(null) },
                onConfirm = { reason -> viewModel.confirmHardDelete(reason) }
            )
        }
    }

    // Highest-priority LIFO BackHandler: always intercepts Back first when Navigation Drawer is open
    BackHandler(enabled = isDrawerOpen) {
        coroutineScope.launch { drawerState.close() }
    }
    }
}

@Composable
fun OfficialSplashScreen(
    isEnglish: Boolean = false,
    onDismiss: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .testTag("official_splash_screen"),
        color = NavyDark
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top Emblem Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MshLeadershipAnchor,
                    border = BorderStroke(1.8.dp, MshChampagneGold),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(104.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.msh_official_logo),
                        contentDescription = tr(isEnglish, "الشعار الرسمي MSH لمركز القيادة والتواصل", "Official MSH Command Center Emblem"),
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                }
            }

            // Center: Main Official Desk Portrait & Titles
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = NavyDeep,
                    border = BorderStroke(2.dp, GoldPrimary),
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .size(270.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hanafy_bio_portrait),
                        contentDescription = tr(isEnglish, "الصورة الرسمية المعتمدة للمستشار الدكتور محمد صالح حنفي", "Official Portrait of Counselor Dr. Mohamed Saleh Hanafy"),
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("img_splash_official_desk"),
                        contentScale = ContentScale.Fit,
                        alignment = Alignment.Center
                    )
                }

                Text(
                    text = tr(isEnglish, "المستشار الدكتور محمد صالح حنفي", "Counselor Dr. Mohamed Saleh Hanafy"),
                    style = MaterialTheme.typography.headlineSmall,
                    color = WhiteSurface,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = tr(isEnglish, "مركز القيادة والتواصل لخدمة المواطنين", "Command, Communication & Citizen Service Center"),
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldLight,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = tr(
                        isEnglish,
                        "المنظومة الرقمية الموحدة للاستشارات الاستراتيجية والمبادرات الوطنية",
                        "Unified Digital Platform for Strategic Consultations & National Initiatives"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextOnDarkSecondary,
                    textAlign = TextAlign.Center
                )
            }

            // Bottom: Enter Button & Loading Progress
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth(0.85f)
                        .height(48.dp)
                        .testTag("btn_splash_enter")
                ) {
                    Text(
                        text = tr(isEnglish, "دخول المنظومة الرسمية", "Enter Official Platform"),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
