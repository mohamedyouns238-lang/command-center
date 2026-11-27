package com.example

import android.app.Application
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.lifecycle.viewModelScope
import androidx.test.core.app.ApplicationProvider
import com.example.data.AppPreferences
import com.example.data.SampleDataProvider
import com.example.model.DefaultContactData
import com.example.model.OfficialEntityCatalog
import com.example.ui.components.buildOfficialBiographyShareText
import com.example.ui.screens.AboutUsScreen
import com.example.ui.screens.EntityDetailScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.InitiativesScreen
import com.example.ui.screens.PrivacyPolicyScreen
import com.example.ui.screens.RadioEgyptNowScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.theme.OfficialCommandCenterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * End-to-end Robolectric + Compose verification suite for the Unified Executive Pro Upgrade
 * (Group 1 + Group 2):
 * 1. Consolidated Home news showcase (zero duplicate ticker, zero duplicate recent news section).
 * 2. Full unclipped Home hero brief bio and inline Daily Wisdom & Challenge card.
 * 3. Clean Institutional Privacy Policy (zero developer box, zero Firebase/Firestore internals,
 *    zero fake emails, November 2026 date, official in-app contact CTA).
 * 4. Biography 7-pillar multi-expand without scroll jump, clean share text (zero egyptnownews.com),
 *    and all 6 exact verified personal social links preserved.
 * 5. Strict 12 Official Entities list (zero «قاوم أنت مش لوحدك»), rebuilt Home 12-entity showcase,
 *    unified Home footer quick-gateway, and unified Directory (zero standalone Media Union/RNN buttons).
 * 6. Category-specialized Entity Detail templates (Community Initiative, National Campaign,
 *    Media Network ENN with real published press preview, Political Coalition) & honest Radio RNN.
 * 7. Full Arabic (RTL) <-> English (LTR) bilingual switching, persistence across ViewModel reload,
 *    and localized rendering across Home, Privacy Policy, Biography, Directory, and Settings.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class ProUpgradeVerificationTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()
    private val createdViewModels = mutableListOf<MainViewModel>()

    private fun createTrackedViewModel(app: Application): MainViewModel {
        val repo = FakeSuccessFirestoreRepo(app)
        return MainViewModel(application = app, firestoreRepo = repo).also { createdViewModels.add(it) }
    }

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        val app = ApplicationProvider.getApplicationContext<Application>()
        AppPreferences(app).setAppLanguage("ar")
    }

    @After
    fun tearDown() {
        createdViewModels.forEach { it.viewModelScope.cancel() }
        createdViewModels.clear()
        val app = ApplicationProvider.getApplicationContext<Application>()
        AppPreferences(app).setAppLanguage("ar")
        Dispatchers.resetMain()
    }

    @Test
    fun `Group 1 - HomeScreen consolidates news into single showcase and displays unclipped hero bio and wisdom`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                HomeScreen(uiState = state, viewModel = viewModel)
            }
        }

        // Hero brief bio is present and visible
        composeTestRule.onNodeWithTag("home_hero_brief_bio").assertIsDisplayed()

        // Inline Daily Wisdom & Challenge is displayed cleanly (not floating overlay)
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("wisdom_floating_card"))
        composeTestRule.onNodeWithTag("wisdom_floating_card").assertIsDisplayed()
        composeTestRule.onNodeWithTag("wisdom_inline_daily_message").assertExists()
        composeTestRule.onNodeWithTag("wisdom_inline_daily_challenge").assertExists()

        // Single consolidated news showcase exists; old ticker & duplicate list are absent
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("showcase_auto_news"))
        composeTestRule.onNodeWithTag("showcase_auto_news").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_news_ticker").assertDoesNotExist()
        composeTestRule.onNodeWithText("أحدث أخبار وتقارير مصر الآن", substring = true).assertDoesNotExist()
    }

    @Test
    fun `Group 1 - PrivacyPolicyScreen is clean institutional policy without developer or Firebase internals`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                PrivacyPolicyScreen(viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("screen_privacy_policy").assertIsDisplayed()
        composeTestRule.onNodeWithText("نوفمبر 2026", substring = true).assertExists()

        // Strictly prohibited technical/developer strings must not exist
        composeTestRule.onNodeWithText("Google Play", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Firebase", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("Firestore", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("com.example", substring = true, ignoreCase = true).assertDoesNotExist()
        composeTestRule.onNodeWithText("@gmail.com", substring = true, ignoreCase = true).assertDoesNotExist()

        // Official in-app contact CTA exists
        composeTestRule.onNodeWithTag("screen_privacy_policy")
            .performScrollToNode(hasTestTag("btn_privacy_open_contact"))
        composeTestRule.onNodeWithTag("btn_privacy_open_contact").assertIsDisplayed()
    }

    @Test
    fun `Group 1 - AboutUsScreen supports multi-expand 7 pillars and clean personal share card without ENN domain`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        val bio = viewModel.uiState.value.officialBiography
        val shareAr = buildOfficialBiographyShareText(bio, isEnglish = false)
        val shareEn = buildOfficialBiographyShareText(bio, isEnglish = true)
        assertFalse("Arabic share card must not leak egyptnownews.com", shareAr.contains("egyptnownews.com", ignoreCase = true))
        assertFalse("English share card must not leak egyptnownews.com", shareEn.contains("egyptnownews.com", ignoreCase = true))

        // Verify all 6 exact verified personal social links remain intact
        val expectedPersonalUrls = setOf(
            "https://www.facebook.com/share/18yFSjGvjK/",
            "https://www.tiktok.com/@dr.mohamed.saleh.eg?_r=1&_t=ZS-9BgSX5eeAjQ",
            "https://youtube.com/@mohammed.saleh.hanafy?si=bRTQdTU8LxyBu3e8",
            "https://www.instagram.com/dr.mohamed.saleh.eg?jplx=MWx4anEzYjFsMTFseQ==",
            "https://www.linkedin.com/in/المستشار-الدكتور-محمد-صالح-حنفى-6ab473446?utm_source=share_via&utm_content=profile&utm_medium=member_android",
            "https://x.com/saleh_hanafy777"
        )
        val actualPersonalUrls = DefaultContactData.approvedPersonalSocialChannels.map { it.value }.toSet()
        assertEquals(6, actualPersonalUrls.size)
        assertEquals(expectedPersonalUrls, actualPersonalUrls)

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                AboutUsScreen(uiState = state, viewModel = viewModel)
            }
        }

        // Pillar 1 starts expanded; expanding Pillar 2 keeps Pillar 1 expanded (no scroll jump)
        composeTestRule.onNodeWithTag("screen_about_us")
            .performScrollToNode(hasTestTag("bio_accordion_card_2"))
        composeTestRule.onNodeWithTag("bio_accordion_card_2")
            .onChildren()
            .filterToOne(hasClickAction())
            .performClick()
        composeTestRule.waitForIdle()
        // Both Pillar 1 and Pillar 2 now show "طي المحور" (Collapse) confirming multi-expand
        composeTestRule.onNodeWithTag("screen_about_us")
            .performScrollToNode(hasTestTag("bio_accordion_card_1"))
        composeTestRule.onAllNodesWithContentDescription("طي المحور").assertCountEquals(2)
    }

    @Test
    fun `Group 2 - HomeScreen features rebuilt 12-entity showcase and unified 12-entity footer gateway`() = runTest(testDispatcher) {
        // Strict 12-entity catalog guard
        assertEquals(12, OfficialEntityCatalog.entities.size)
        assertTrue(OfficialEntityCatalog.entities.none { it.name.contains("قاوم") })

        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                HomeScreen(uiState = state, viewModel = viewModel)
            }
        }

        // Rebuilt 12-entity auto-advancing showcase with direct CTA
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("showcase_auto_initiatives"))
        composeTestRule.onNodeWithTag("showcase_auto_initiatives").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_showcase_open_entity_entity_anfaakum").assertExists()

        // Unified 12-entity footer gateway replaces the 2 isolated Radio/Media Union buttons
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("home_footer_entities_strip"))
        composeTestRule.onNodeWithTag("home_footer_entities_strip").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_footer_all_entities").assertExists()
        composeTestRule.onNodeWithTag("home_footer_media_union").assertDoesNotExist()
        composeTestRule.onNodeWithTag("home_footer_radio_rnn").assertDoesNotExist()
    }

    @Test
    fun `Group 2 - EntityDetailScreen renders specialized templates per entity category and Radio RNN remains honest`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        // 1. Community Initiative template
        val initiativeEntity = OfficialEntityCatalog.entities.first { it.id == "entity_anfaakum" }
        viewModel.openOfficialEntity(initiativeEntity)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                when (state.currentDestination) {
                    AppDestination.ENTITY_DETAIL -> EntityDetailScreen(uiState = state, viewModel = viewModel)
                    AppDestination.RADIO_EGYPT_NOW -> RadioEgyptNowScreen(uiState = state, viewModel = viewModel)
                    else -> EntityDetailScreen(uiState = state, viewModel = viewModel)
                }
            }
        }

        composeTestRule.onNodeWithTag("entity_template_initiative").assertExists()

        // 2. National Campaign template (includes Civic Awareness & Reporting Guidance card)
        val campaignEntity = OfficialEntityCatalog.entities.first { it.id == "entity_anti_corruption" }
        viewModel.openOfficialEntity(campaignEntity)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("entity_template_campaign").assertExists()
        composeTestRule.onNodeWithTag("entity_template_campaign")
            .performScrollToNode(hasTestTag("card_campaign_awareness_guidance"))
        composeTestRule.onNodeWithTag("card_campaign_awareness_guidance").assertIsDisplayed()

        // 3. Media Network ENN template (includes real published press coverage preview)
        val ennEntity = OfficialEntityCatalog.entities.first { it.id == "entity_enn_network" }
        viewModel.openOfficialEntity(ennEntity)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("entity_template_media_enn").assertExists()
        composeTestRule.onNodeWithTag("entity_template_media_enn")
            .performScrollToNode(hasTestTag("card_enn_latest_preview"))
        composeTestRule.onNodeWithTag("card_enn_latest_preview").assertIsDisplayed()

        // 4. Political Coalition template
        val politicalEntity = OfficialEntityCatalog.entities.first { it.id == "entity_future_leaders_2030" }
        viewModel.openOfficialEntity(politicalEntity)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("entity_template_political").assertExists()

        // 5. Radio RNN remains honest (no fake stream player button)
        val radioEntity = OfficialEntityCatalog.entities.first { it.id == "entity_radio_rnn" }
        viewModel.openOfficialEntity(radioEntity)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("radio_egypt_now_screen").assertExists()
        composeTestRule.onNodeWithTag("btn_radio_play_live").assertDoesNotExist()
    }

    @Test
    fun `Group 2 - Bilingual Arabic RTL to English LTR switching persists and updates screens cleanly`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        // Default is Arabic
        assertFalse(viewModel.uiState.value.isEnglish)
        assertEquals("ar", AppPreferences(app).getAppLanguage())

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                CommandCenterApp(
                    viewModel = viewModel,
                    skipSplashOnLaunch = true
                )
            }
        }

        // Toggle via TopBar language button
        composeTestRule.onNodeWithTag("btn_topbar_language_toggle").assertIsDisplayed().performClick()
        advanceUntilIdle()
        composeTestRule.waitForIdle()

        // State and persistent AppPreferences switched to English
        assertTrue(viewModel.uiState.value.isEnglish)
        assertEquals("en", AppPreferences(app).getAppLanguage())
        composeTestRule.onAllNodesWithText("Counselor Dr. Mohamed Saleh Hanafy", substring = true).onFirst().assertExists()

        // Navigate to Privacy Policy in English (both TopBar and Document Header translate cleanly)
        viewModel.navigateTo(AppDestination.PRIVACY_POLICY)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onAllNodesWithText("Privacy Policy & Data Protection", substring = true).onFirst().assertExists()
        composeTestRule.onNodeWithText("November 2026", substring = true).assertExists()

        // Navigate to Official Directory in English
        viewModel.navigateTo(AppDestination.NATIONAL_INITIATIVES)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("official_entities_directory_screen").assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Official Entities", substring = true).onFirst().assertExists()

        // Persistence across fresh MainViewModel instance
        val reloadedVm = createTrackedViewModel(app)
        advanceUntilIdle()
        assertTrue("English preference must persist across ViewModel recreation", reloadedVm.uiState.value.isEnglish)

        // Return to Home and toggle back to Arabic via TopBar language button
        viewModel.navigateTo(AppDestination.PUBLIC_HOME)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_topbar_language_toggle").assertIsDisplayed().performClick()
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.isEnglish)
        assertEquals("ar", AppPreferences(app).getAppLanguage())
    }

    @Test
    fun `Group 2 - SettingsScreen language switcher card toggles and persists AR and EN cleanly`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                SettingsScreen(uiState = state, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("card_settings_language").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_settings_lang_en").assertIsDisplayed().performClick()
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        assertTrue(viewModel.uiState.value.isEnglish)
        assertEquals("en", AppPreferences(app).getAppLanguage())

        composeTestRule.onNodeWithTag("btn_settings_lang_ar").assertIsDisplayed().performClick()
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        assertFalse(viewModel.uiState.value.isEnglish)
        assertEquals("ar", AppPreferences(app).getAppLanguage())
    }

    @Test
    fun `Final Release - All 12 official entities carry exact verbatim Facebook URLs and survive local persistence`() {
        val expectedFacebookUrls = mapOf(
            "entity_anfaakum" to "https://www.facebook.com/share/1F5YLRSGi3/",
            "entity_anti_corruption" to "https://www.facebook.com/share/1A6FCxoJ9E/",
            "entity_future_leaders_2030" to "https://www.facebook.com/share/1EvtTNJhVh/",
            "entity_enn_network" to "https://www.facebook.com/share/1FF8XmuywA/",
            "entity_egypt_without_cancer" to "https://www.facebook.com/share/19raZWFkCb/",
            "entity_egyptian_leaders_party" to "https://www.facebook.com/share/1Pi2QF6DiB/",
            "entity_anti_harassment" to "https://www.facebook.com/share/19mbMgFbLa/",
            "entity_together_for_change" to "https://www.facebook.com/share/1G3ZexU8Hb/",
            "entity_lessa_eldonia_bkhair" to "https://www.facebook.com/share/1HnNqtp8WF/",
            "entity_radio_rnn" to "https://www.facebook.com/share/1F3uLiC9eb/",
            "entity_media_union" to "https://www.facebook.com/share/1CFsUGgNnn/",
            "entity_tawazon" to "https://www.facebook.com/share/14uu4Gy3UJ7/"
        )

        assertEquals(12, OfficialEntityCatalog.entities.size)
        OfficialEntityCatalog.entities.forEach { entity ->
            assertEquals(
                "Facebook URL mismatch for ${entity.id}",
                expectedFacebookUrls[entity.id],
                entity.facebookUrl
            )
        }

        // Verify ENN keeps its official website alongside its official Facebook link
        val enn = OfficialEntityCatalog.entities.first { it.id == "entity_enn_network" }
        assertEquals("https://egyptnownews.com/", enn.externalUrl)

        // Verify Phase3LocalStore round-trip persistence preserves all 12 Facebook URLs
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = AppPreferences(app)
        com.example.data.Phase3LocalStore.saveOfficialEntities(prefs, OfficialEntityCatalog.entities)
        val restored = com.example.data.Phase3LocalStore.loadOfficialEntities(prefs)
        assertEquals(12, restored.size)
        restored.forEach { entity ->
            assertEquals(expectedFacebookUrls[entity.id], entity.facebookUrl)
        }
    }

    @Test
    fun `Final Release - EntityDetail, Radio RNN, and Media Union screens expose accessible Facebook buttons`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        val anfaakum = OfficialEntityCatalog.entities.first { it.id == "entity_anfaakum" }
        viewModel.openOfficialEntity(anfaakum)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                when (state.currentDestination) {
                    AppDestination.ENTITY_DETAIL -> EntityDetailScreen(uiState = state, viewModel = viewModel)
                    AppDestination.RADIO_EGYPT_NOW -> RadioEgyptNowScreen(uiState = state, viewModel = viewModel)
                    AppDestination.MEDIA_UNION_PORTAL -> com.example.ui.screens.MediaUnionMembershipScreen(uiState = state, viewModel = viewModel)
                    else -> EntityDetailScreen(uiState = state, viewModel = viewModel)
                }
            }
        }

        composeTestRule.onNodeWithTag("entity_template_initiative")
            .performScrollToNode(hasTestTag("btn_entity_facebook_entity_anfaakum"))
        composeTestRule.onNodeWithTag("btn_entity_facebook_entity_anfaakum").assertIsDisplayed()

        // Radio Egypt Now screen
        val radio = OfficialEntityCatalog.entities.first { it.id == "entity_radio_rnn" }
        viewModel.openOfficialEntity(radio)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_entity_facebook_entity_radio_rnn").assertExists()

        // Media Union portal screen
        val union = OfficialEntityCatalog.entities.first { it.id == "entity_media_union" }
        viewModel.openOfficialEntity(union)
        advanceUntilIdle()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("btn_entity_facebook_entity_media_union").assertExists()
    }

    @Test
    fun `Final Release - Six published news articles obey strict image archive classification and never leak msh links`() = runTest(testDispatcher) {
        val published = SampleDataProvider.sampleNews.filter { it.isVisible && !it.isDraft }
        assertEquals(6, published.size)
        val distinctImages = published.map { it.imageUrl }.toSet()
        assertEquals("All 6 published news articles must have distinct editorial visuals", 6, distinctImages.size)

        // Strict guard: personal profile avatar & vertical seated personal portrait must NEVER be assigned to news cards
        published.forEach { article ->
            assertTrue("Expected local:// visual key for ${article.id}", article.imageUrl.startsWith("local://"))
            assertFalse("Personal avatar must not be reused as a news photo", article.imageUrl.contains("img_hanafy_avatar_formal"))
            assertFalse("Vertical personal seated portrait must not be used in horizontal news cards", article.imageUrl.contains("img_hanafy_formal_seated"))
            assertFalse("Bio portrait must not be reused arbitrarily in news cards", article.imageUrl.contains("img_hanafy_bio_portrait"))
            val resId = com.example.ui.util.resolveLocalNewsDrawableRes(article.imageUrl)
            val isNeutral = com.example.ui.util.isNeutralEditorialNewsKey(article.imageUrl)
            assertTrue("Each news visual must resolve to either an approved archive drawable or a neutral brand editorial key (${article.imageUrl})", resId != null || isNeutral)
        }

        // Verify storage gateway URL validator rejects HTTP and UNCONFIGURED while accepting HTTPS
        assertNull(com.example.data.StorageUploadManager.resolveConfiguredStorageGatewayBaseUrl("UNCONFIGURED"))
        assertNull(com.example.data.StorageUploadManager.resolveConfiguredStorageGatewayBaseUrl("http://insecure.workers.dev"))
        assertEquals(
            "https://msh-storage-gateway.mohamed4saleh9.workers.dev",
            com.example.data.StorageUploadManager.resolveConfiguredStorageGatewayBaseUrl("https://msh-storage-gateway.mohamed4saleh9.workers.dev/")
        )

        // Public news share caption without originalUrl must never contain msh:// or bare portal fallback
        val archiveOnlyCaption = com.example.util.OfficialDeepLinks.buildShareCaption(
            title = published.first().title,
            body = published.first().summary,
            originalSourceUrl = null,
            inAppDeepLink = null,
            includeOfficialPortalUrl = false
        )
        assertFalse("Public caption must never contain msh://", archiveOnlyCaption.contains("msh://"))
        assertFalse("Archive-only caption must not pretend homepage is article link", archiveOnlyCaption.contains("https://egyptnownews.com"))

        // Verify ArticleDetailDialog hides copy-link button when originalUrl is blank
        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                com.example.ui.components.ArticleDetailDialog(
                    article = published.first(),
                    onDismiss = {}
                )
            }
        }
        composeTestRule.onNodeWithTag("btn_copy_article_link").assertDoesNotExist()
        composeTestRule.onNodeWithTag("btn_read_full_on_enn").assertDoesNotExist()
        composeTestRule.onNodeWithTag("notice_archive_only_article").assertExists()
    }

    @Test
    fun `Final Release - NewsScreen shows honest local archive status before verified live sync`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                com.example.ui.screens.NewsScreen(uiState = state, viewModel = viewModel)
            }
        }

        // Default offline/test environment has NOT completed live remote sync
        composeTestRule.onNodeWithTag("banner_news_local_archive").assertExists()
        composeTestRule.onNodeWithTag("banner_news_live_sync").assertDoesNotExist()
    }

    @Test
    fun `Final Release - Bidi isolation, clean course fees, X platform URL, Radio RNN naming, and verified impact strip`() = runTest(testDispatcher) {
        // Bidi LTR isolate
        val isolated = com.example.ui.util.ltrIsolate("INIT-2026-0001")
        assertTrue(isolated.startsWith("\u2066"))
        assertTrue(isolated.endsWith("\u2069"))
        assertTrue(isolated.contains("INIT-2026-0001"))

        // Course fee formatter never exposes 0.0
        val zeroAr = com.example.ui.util.formatCourseFee(0.0, "EGP", isEnglish = false)
        val zeroEn = com.example.ui.util.formatCourseFee(0.0, "EGP", isEnglish = true)
        assertFalse(zeroAr.contains("0.0"))
        assertFalse(zeroEn.contains("0.0"))
        assertEquals("يُحدد عند التسجيل", zeroAr)
        assertEquals("Determined upon registration", zeroEn)
        assertTrue(com.example.ui.util.formatCourseFee(1500.0, "EGP", isEnglish = false).contains("1,500"))

        // X platform updated from twitter.com to x.com without legacy Twitter label
        val ennX = DefaultContactData.approvedContactChannels.first { it.id == "enn_twitter" }
        assertEquals("https://x.com/egyptnownewscom", ennX.value)
        assertEquals("منصة إكس (X)", ennX.typeDisplayNameArabic)

        // Radio Egypt Now unified as RNN (not ENN)
        val bio = com.example.model.CounselorBiography()
        assertFalse(bio.officialRole.contains("إذاعة راديو مصر الآن ENN"))
        assertTrue(bio.officialRole.contains("إذاعة راديو مصر الآن (RNN)"))
        assertTrue(bio.officialAppointments.any { it.contains("إذاعة راديو مصر الآن (RNN)") })

        // HomeScreen renders verified Institutional Impact Strip & AboutUs has no duplicate Pillar 7 button
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = createTrackedViewModel(app)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                HomeScreen(uiState = state, viewModel = viewModel)
            }
        }
        composeTestRule.onNodeWithTag("home_lazy_column")
            .performScrollToNode(hasTestTag("strip_institutional_impact"))
        composeTestRule.onNodeWithTag("strip_institutional_impact").assertIsDisplayed()
        composeTestRule.onNodeWithText("12 كياناً ومبادرة", substring = true).assertExists()
        composeTestRule.onNodeWithText("7 محاور مهنية في السيرة", substring = true).assertExists()
    }
}
