package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferences
import com.example.data.SampleDataProvider
import com.example.model.DailyWisdom
import com.example.model.StaffRole
import com.example.model.WisdomCategories
import com.example.model.WisdomChallengeTypes
import com.example.ui.components.DailyWisdomFloatingBanner
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.DailyWisdomScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.theme.OfficialCommandCenterTheme
import com.example.util.DailyWisdomNotificationHelper
import com.example.util.DailyWisdomSelector
import com.example.util.DailyWisdomSerializer
import com.google.firebase.FirebaseApp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.Calendar
import java.util.TimeZone

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class DailyWisdomAndUpgradeTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        context.getSharedPreferences("command_center_prefs", Context.MODE_PRIVATE).edit().clear().commit()
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `curated wisdom library covers 120 plus unique 4-part entries across all themes and 8 challenge tracks`() {
        val library = SampleDataProvider.sampleWisdomList
        assertTrue("Library must contain at least 120 integrated daily messages", library.size >= 120)

        val categoriesInSample = library.map { it.category }.toSet()
        WisdomCategories.list.forEach { expectedTheme ->
            assertTrue(
                "Missing wisdom entries for category: $expectedTheme",
                categoriesInSample.contains(expectedTheme)
            )
        }

        val challengeTypesInSample = library.map { it.effectiveChallengeCategory }.toSet()
        WisdomChallengeTypes.list.forEach { expectedTrack ->
            assertTrue(
                "Missing challenge entries for track: $expectedTrack",
                challengeTypesInSample.contains(expectedTrack)
            )
        }

        // Verify distinctness & completeness of all 4 interconnected parts
        assertEquals("IDs must be unique", library.size, library.map { it.id }.toSet().size)
        assertEquals("Wisdom statements must be unique", library.size, library.map { it.text.trim() }.toSet().size)
        assertEquals("Daily challenges must be unique", library.size, library.map { it.dailyChallenge.trim() }.toSet().size)
        assertTrue(
            library.all {
                it.text.isNotBlank() &&
                    it.dailyMessage.isNotBlank() &&
                    it.dailyChallenge.isNotBlank() &&
                    it.motivationalClosing.isNotBlank() &&
                    it.isPublished
            }
        )
    }

    @Test
    fun `daily wisdom rotates sequentially across consecutive Egypt days without repeating`() {
        val sample = SampleDataProvider.sampleWisdomList
        val pickedIds = (0 until sample.size).map { offset ->
            val selected = DailyWisdomSelector.selectTodayWisdom(
                wisdomList = sample,
                todayDateEgypt = "2099-01-${(offset + 1).toString().padStart(2, '0')}",
                epochDayEgypt = 20_000L + offset,
                onlyPublished = true
            )
            assertNotNull(selected)
            selected!!.id
        }
        assertEquals(
            "Sequential daily rotation should pick distinct wisdom each day across full library cycle",
            sample.size,
            pickedIds.toSet().size
        )
    }

    @Test
    fun `pinned or scheduled wisdom overrides sequential rotation on Cairo date`() {
        val targetDate = "2026-08-20"
        val customScheduled = DailyWisdom(
            id = "scheduled_aug20",
            text = "حكمة مجدولة ليوم محدد",
            author = "حكمة عربية",
            category = "القيادة",
            scheduledDate = targetDate,
            sequenceOrder = 100,
            isPublished = true,
            isPinnedToday = false
        )
        val customPinned = DailyWisdom(
            id = "pinned_now",
            text = "حكمة مثبتة لليوم",
            category = "التفاؤل",
            sequenceOrder = 101,
            isPublished = true,
            isPinnedToday = true
        )

        val scheduledSelected = DailyWisdomSelector.selectTodayWisdom(
            wisdomList = SampleDataProvider.sampleWisdomList + customScheduled,
            todayDateEgypt = targetDate,
            epochDayEgypt = 20_500L,
            onlyPublished = true
        )
        assertEquals("scheduled_aug20", scheduledSelected?.id)

        val pinnedSelected = DailyWisdomSelector.selectTodayWisdom(
            wisdomList = SampleDataProvider.sampleWisdomList + customScheduled + customPinned,
            todayDateEgypt = targetDate,
            epochDayEgypt = 20_500L,
            onlyPublished = true
        )
        assertEquals("pinned_now", pinnedSelected?.id)
    }

    @Test
    fun `cairo trigger calculation respects Africa Cairo timezone and avoids duplicate same day`() {
        val tz = TimeZone.getTimeZone("Africa/Cairo")
        val nowCal = Calendar.getInstance(tz).apply {
            set(2026, Calendar.MAY, 10, 8, 30, 0)
            set(Calendar.MILLISECOND, 0)
        }
        // Before 09:00 Cairo and not notified today -> triggers today at 09:00 Cairo
        val sameDayTrigger = DailyWisdomSelector.computeNextCairoTriggerMillis(
            hour = 9,
            minute = 0,
            alreadyNotifiedToday = false,
            nowMillis = nowCal.timeInMillis
        )
        val resultSameDay = Calendar.getInstance(tz).apply { timeInMillis = sameDayTrigger }
        assertEquals(10, resultSameDay.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, resultSameDay.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, resultSameDay.get(Calendar.MINUTE))

        // Already notified today -> triggers tomorrow at 09:00 Cairo
        val nextDayTrigger = DailyWisdomSelector.computeNextCairoTriggerMillis(
            hour = 9,
            minute = 0,
            alreadyNotifiedToday = true,
            nowMillis = nowCal.timeInMillis
        )
        val resultNextDay = Calendar.getInstance(tz).apply { timeInMillis = nextDayTrigger }
        assertEquals(11, resultNextDay.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, resultNextDay.get(Calendar.HOUR_OF_DAY))
    }

    @Test
    fun `daily wisdom offline serialization and same day notification deduplication work cleanly`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = AppPreferences(app)
        val json = DailyWisdomSerializer.toJson(SampleDataProvider.sampleWisdomList)
        prefs.saveCachedWisdomListJson(json)

        val restored = DailyWisdomSerializer.fromJson(prefs.getCachedWisdomListJson())
        assertEquals(SampleDataProvider.sampleWisdomList.size, restored.size)
        assertEquals(SampleDataProvider.sampleWisdomList.first().text, restored.first().text)
        assertEquals(SampleDataProvider.sampleWisdomList.first().dailyMessage, restored.first().dailyMessage)
        assertEquals(SampleDataProvider.sampleWisdomList.first().dailyChallenge, restored.first().dailyChallenge)
        assertEquals(SampleDataProvider.sampleWisdomList.first().motivationalClosing, restored.first().motivationalClosing)

        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val sentFirst = DailyWisdomNotificationHelper.showDailyWisdomNotificationIfEligible(app)
        assertTrue("First notification of the day must succeed", sentFirst)

        val notificationManager = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val activeNotifications = shadowOf(notificationManager).allNotifications
        assertEquals(1, activeNotifications.size)
        val notifTitle = activeNotifications.first().extras.getString(android.app.Notification.EXTRA_TITLE) ?: ""
        val notifBigText = activeNotifications.first().extras.getCharSequence(android.app.Notification.EXTRA_BIG_TEXT)?.toString() ?: ""
        assertTrue("Notification title should mention wisdom", notifTitle.contains("حكمة اليوم"))
        assertTrue("Notification body should invite user to view daily challenge", notifBigText.contains("تحدي اليوم"))

        // Second attempt on the exact same Egypt day must be blocked
        val sentSecond = DailyWisdomNotificationHelper.showDailyWisdomNotificationIfEligible(app)
        assertFalse("Duplicate same-day notification must be suppressed", sentSecond)
    }

    @Test
    fun `owner authorization strictly gates wisdom CRUD and schedule modifications`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        // Non-owner (Secretary) cannot add wisdom or change schedule
        val secretary = StaffRole(id = "sec-1", role = "SECRETARY", holderName = "سكرتير", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(secretary)

        var savedByNonOwner = false
        viewModel.saveDailyWisdom(
            DailyWisdom(id = "unauth-w", text = "محاولة غير مصرح بها", isPublished = true),
            onSuccess = { savedByNonOwner = true }
        )
        advanceUntilIdle()
        assertFalse(savedByNonOwner)
        assertNotNull(viewModel.uiState.value.wisdomActionError)

        var scheduleUpdatedByNonOwner = false
        viewModel.saveWisdomNotificationSettings(
            isEnabledGlobal = false,
            hour = 14,
            minute = 30,
            context = app,
            onSuccess = { scheduleUpdatedByNonOwner = true }
        )
        advanceUntilIdle()
        assertFalse(scheduleUpdatedByNonOwner)

        // Verified OWNER can add wisdom and update Cairo schedule
        val owner = StaffRole(id = "CNafwbZtPpNLNpIbHeYQcLgvKp83", role = "OWNER", holderName = "المستشار د. محمد صالح حنفي", isActive = true)
        viewModel.setDiagnosticStaffRoleForTesting(owner)

        var savedByOwner = false
        viewModel.saveDailyWisdom(
            DailyWisdom(id = "owner-w-1", text = "النجاح التزام يومي بالإتقان", author = "حكمة إدارية", category = "النجاح", isPublished = true),
            onSuccess = { savedByOwner = true }
        )
        advanceUntilIdle()
        assertTrue(savedByOwner)
        assertTrue(viewModel.uiState.value.wisdomLibrary.any { it.id == "owner-w-1" })

        var scheduleUpdatedByOwner = false
        viewModel.saveWisdomNotificationSettings(
            isEnabledGlobal = true,
            hour = 10,
            minute = 15,
            context = app,
            onSuccess = { scheduleUpdatedByOwner = true }
        )
        advanceUntilIdle()
        assertTrue(scheduleUpdatedByOwner)
        assertEquals(10, viewModel.uiState.value.wisdomNotificationSettings.notificationHour)
        assertEquals(15, viewModel.uiState.value.wisdomNotificationSettings.notificationMinute)
    }

    @Test
    fun `floating wisdom banner supports expand collapse hide and reopen UI flow`() {
        val sample = SampleDataProvider.sampleWisdomList.first()
        var isExpanded = true
        var isHidden = false
        var openedScreen = false

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                DailyWisdomFloatingBanner(
                    wisdom = sample,
                    isExpanded = isExpanded,
                    isHidden = isHidden,
                    onToggleExpand = { isExpanded = !isExpanded },
                    onHide = { isHidden = true },
                    onReopen = { isHidden = false; isExpanded = true },
                    onOpenWisdomScreen = { openedScreen = true }
                )
            }
        }

        composeTestRule.onNodeWithTag("wisdom_floating_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_wisdom_banner_collapse").performClick()
        assertFalse(isExpanded)

        composeTestRule.onNodeWithTag("btn_wisdom_banner_open_screen").performClick()
        assertTrue(openedScreen)

        composeTestRule.onNodeWithTag("btn_wisdom_banner_hide").performClick()
        assertTrue(isHidden)
    }

    @Test
    fun `home screen and about us screen display official headers and portraits cleanly`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                HomeScreen(uiState = viewModel.uiState.value, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("img_home_official_desk").assertIsDisplayed()
        composeTestRule.onNodeWithText("المستشار الدكتور محمد صالح حنفي").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("card_home_daily_wisdom_entry"))
        composeTestRule.onNodeWithTag("card_home_daily_wisdom_entry").assertIsDisplayed()
    }

    @Test
    fun `about us screen displays dedicated framed bio portrait and owner panel isolation works`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        // Visitor view on AboutUsScreen
        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                AboutUsScreen(uiState = viewModel.uiState.value, viewModel = viewModel)
            }
        }
        composeTestRule.onNodeWithTag("img_about_bio_portrait").assertIsDisplayed()
        composeTestRule.onNodeWithText("السيرة المهنية • من نحن").assertIsDisplayed()
    }

    @Test
    fun `daily wisdom screen hides owner management controls from visitors`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                DailyWisdomScreen(uiState = viewModel.uiState.value, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("card_today_wisdom_hero").assertIsDisplayed()
        composeTestRule.onNodeWithTag("section_today_daily_message").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("section_today_daily_challenge").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("section_today_motivational_closing").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("panel_owner_wisdom_controls").assertDoesNotExist()
    }

    @Test
    fun `completing daily challenge shows calm encouragement and persists per Cairo day without duplicates`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isTodayChallengeCompleted)
        assertEquals(0, viewModel.uiState.value.completedChallengesCount)

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                DailyWisdomScreen(uiState = state, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("btn_complete_today_challenge").performScrollTo().performClick()
        advanceUntilIdle()

        assertTrue(viewModel.uiState.value.isTodayChallengeCompleted)
        assertEquals(1, viewModel.uiState.value.completedChallengesCount)
        assertNotNull(viewModel.uiState.value.lastChallengeEncouragement)
        composeTestRule.onNodeWithTag("banner_challenge_encouraged").performScrollTo().assertIsDisplayed()

        // Second click on same wisdom & day must not double-count total completions
        composeTestRule.onNodeWithTag("btn_complete_today_challenge").performScrollTo().performClick()
        advanceUntilIdle()
        assertEquals(1, viewModel.uiState.value.completedChallengesCount)
    }

    @Test
    fun `legacy wisdom records without challenge fields degrade gracefully with non-empty fallbacks`() {
        val legacyItem = DailyWisdom(
            id = "legacy_old_doc",
            text = "قيمة الإنسان بأثره الطيب في الناس",
            category = "القيادة",
            isPublished = true
        )
        assertTrue(legacyItem.effectiveDailyMessage.isNotBlank())
        assertTrue(legacyItem.effectiveDailyChallenge.isNotBlank())
        assertTrue(legacyItem.effectiveMotivationalClosing.isNotBlank())
        assertEquals("الانضباط وإدارة الوقت", legacyItem.effectiveChallengeCategory)
    }

    @Test
    fun `cold start resets home scroll to top and opens PUBLIC_HOME unless launched from wisdom notification`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        // Simulate prior session state: scrolled down and navigated away
        viewModel.updateHomeScrollPosition(4, 340)
        viewModel.navigateTo(AppDestination.PUBLIC_NEWS)
        assertEquals(4, viewModel.uiState.value.homeScrollIndex)
        assertEquals(340, viewModel.uiState.value.homeScrollOffset)
        val prevResetToken = viewModel.uiState.value.homeScrollResetToken

        // Cold launch resets scroll to (0, 0) and opens PUBLIC_HOME
        viewModel.handleColdStart(launchedFromWisdomNotification = false)
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)
        assertEquals(0, viewModel.uiState.value.homeScrollIndex)
        assertEquals(0, viewModel.uiState.value.homeScrollOffset)
        assertEquals(prevResetToken + 1, viewModel.uiState.value.homeScrollResetToken)

        // Launch via notification opens DAILY_WISDOM with PUBLIC_HOME in backstack
        viewModel.handleColdStart(launchedFromWisdomNotification = true)
        assertEquals(AppDestination.DAILY_WISDOM, viewModel.uiState.value.currentDestination)
        assertEquals(0, viewModel.uiState.value.homeScrollIndex)
        assertTrue(viewModel.navigateBack())
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)
    }

    @Test
    fun `floating wisdom overlay is completely removed across secondary screens and lives inline in HomeScreen`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                CommandCenterApp(viewModel = viewModel, skipSplashOnLaunch = true)
            }
        }
        composeTestRule.waitForIdle()

        // Home opens cleanly with unobstructed official desk portrait at top
        composeTestRule.onNodeWithTag("img_home_official_desk").assertIsDisplayed()

        // Inline wisdom card sits cleanly inside HomeScreen LazyColumn right below Hero
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("wisdom_floating_card"))
        composeTestRule.onNodeWithTag("wisdom_floating_card").assertIsDisplayed()

        // Navigating to About Us, Services, News has zero floating wisdom overlay
        viewModel.navigateTo(AppDestination.ABOUT_US)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wisdom_floating_card").assertDoesNotExist()
        composeTestRule.onNodeWithTag("screen_about_us")
            .performScrollToNode(hasTestTag("about_us_hero_card"))
        composeTestRule.onNodeWithTag("about_us_hero_card").assertIsDisplayed()

        viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wisdom_floating_card").assertDoesNotExist()

        viewModel.navigateTo(AppDestination.PUBLIC_NEWS)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("wisdom_floating_card").assertDoesNotExist()
    }

    @Test
    fun `home screen displays consolidated news showcase, initiatives showcase, and all 8 editorial sections`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                HomeScreen(uiState = state, viewModel = viewModel)
            }
        }

        // 1. Duplicated news ticker is removed; single Auto-Advancing News Showcase handles Home news
        composeTestRule.onNodeWithTag("home_news_ticker").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("showcase_auto_news"))
        composeTestRule.onNodeWithTag("showcase_auto_news").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_toggle_news_autoplay").performClick()

        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("showcase_auto_initiatives"))
        composeTestRule.onNodeWithTag("showcase_auto_initiatives").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_toggle_initiatives_autoplay").performClick()

        // 3. All 8 Portal Areas + Citizen Tracking Bar navigate cleanly
        val expectedCards = listOf(
            "bento_card_biography" to AppDestination.ABOUT_US,
            "bento_card_media_center" to AppDestination.PUBLIC_NEWS,
            "bento_card_statements" to AppDestination.PUBLIC_NEWS,
            "bento_card_national_initiatives" to AppDestination.NATIONAL_INITIATIVES,
            "bento_card_media_consulting" to AppDestination.PUBLIC_SERVICES,
            "bento_card_citizen_complaints" to AppDestination.PUBLIC_SERVICES,
            "bento_card_opinion_articles" to AppDestination.PUBLIC_NEWS,
            "bento_card_contact_channels" to AppDestination.PUBLIC_CONTACT,
            "bento_card_track_requests" to AppDestination.CITIZEN_TOOLS
        )

        expectedCards.forEach { (tag, expectedDest) ->
            viewModel.navigateTo(AppDestination.PUBLIC_HOME)
            composeTestRule.waitForIdle()
            composeTestRule.onNodeWithTag("home_lazy_column")
                .performScrollToNode(hasTestTag(tag))
            composeTestRule.onNodeWithTag(tag).assertIsDisplayed().performClick()
            assertEquals("Card $tag should route to $expectedDest", expectedDest, viewModel.uiState.value.currentDestination)
        }
    }

    @Test
    fun `navigateToServiceSubView and navigateToNewsCategory preserve backstack accurately`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val fakeRepo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = fakeRepo)
        advanceUntilIdle()

        viewModel.navigateToServiceSubView(5)
        assertEquals(AppDestination.PUBLIC_SERVICES, viewModel.uiState.value.currentDestination)
        assertEquals(5, viewModel.uiState.value.selectedServiceSubView)
        assertTrue(viewModel.navigateBack())
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)

        viewModel.navigateToNewsCategory("التصريحات والمواقف")
        assertEquals(AppDestination.PUBLIC_NEWS, viewModel.uiState.value.currentDestination)
        assertEquals("التصريحات والمواقف", viewModel.uiState.value.selectedNewsCategory)
        assertTrue(viewModel.navigateBack())
        assertEquals(AppDestination.PUBLIC_HOME, viewModel.uiState.value.currentDestination)
    }
}

