package com.example

import android.app.Application
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleDataProvider
import com.example.model.*
import com.example.ui.screens.ContactScreen
import com.example.ui.screens.EntityAdminCenterScreen
import com.example.ui.screens.InitiativesScreen
import com.example.ui.screens.RadioEgyptNowScreen
import com.example.ui.theme.OfficialCommandCenterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
 * Phase 3 comprehensive verification suite covering:
 * 1. Navigation Drawer auto-open root-cause fix in Arabic RTL (with and without splash).
 * 2. The 12 Official Entities ecosystem, exact logo mappings, and exclusion of «قاوم أنت مش لوحدك».
 * 3. Dedicated routing for Media Union Portal, Radio Egypt Now (RNN), and Entity Detail pages.
 * 4. Media Union Membership Portal validation, reference generation, persistence, and OWNER review.
 * 5. Radio Egypt Now (RNN) honest broadcast status (zero fake streaming URLs).
 * 6. Entity Admin Center strict OWNER-only enforcement & locked future delegation slot.
 * 7. The 6 Official Personal Social Media accounts cleanly separated from ENN with zero phone/email leakage.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class Phase3EntitiesAndDrawerTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `drawer starts strictly closed after splash dismissal in RTL and opens only on menu tap`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CommandCenterApp(
                        viewModel = viewModel,
                        skipSplashOnLaunch = false
                    )
                }
            }
        }

        // Splash screen appears first, then dismisses via button
        composeTestRule.onNodeWithTag("official_splash_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_splash_enter").assertIsDisplayed().performClick()
        advanceUntilIdle()
        composeTestRule.mainClock.advanceTimeBy(200)
        composeTestRule.waitForIdle()

        // Home screen is visible and drawer MUST remain strictly closed (not displayed)
        composeTestRule.onNodeWithTag("home_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_topbar_menu").assertIsDisplayed()
        composeTestRule.onNodeWithTag("official_navigation_drawer_sheet").assertIsNotDisplayed()

        // Explicit tap on menu button opens the drawer
        composeTestRule.onNodeWithTag("btn_topbar_menu").performClick()
        advanceUntilIdle()
        composeTestRule.mainClock.advanceTimeBy(600)
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("official_navigation_drawer_sheet").assertIsDisplayed()
    }

    @Test
    fun `drawer starts strictly closed on direct launch without splash in RTL`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    CommandCenterApp(
                        viewModel = viewModel,
                        skipSplashOnLaunch = true
                    )
                }
            }
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithTag("home_lazy_column").assertIsDisplayed()
        composeTestRule.onNodeWithTag("official_navigation_drawer_sheet").assertIsNotDisplayed()
    }

    @Test
    fun `12 official entities have exact logo bindings, exclude Qawem, and lock future delegation`() {
        val entities = OfficialEntityCatalog.entities
        assertEquals("Catalog must contain exactly 12 official entities", 12, entities.size)
        assertEquals("SampleDataProvider must mirror all 12 entities", 12, SampleDataProvider.sampleInitiatives.size)

        // Qawem strictly excluded
        assertTrue(entities.none { it.name.contains("قاوم") || it.id.contains("qawem", ignoreCase = true) })

        // 12 unique real drawable IDs
        val drawables = entities.map { OfficialEntityCatalog.resolveLogoRes(it.logoKey) }
        assertEquals("All 12 entities must resolve to 12 unique drawables", 12, drawables.toSet().size)

        // Verify critical logo bindings requested by OWNER
        assertEquals(R.drawable.ic_enn_logo, OfficialEntityCatalog.resolveLogoRes("ic_enn_logo"))
        assertEquals(R.drawable.logo_entity_together_for_change, OfficialEntityCatalog.resolveLogoRes("logo_entity_together_for_change"))
        assertEquals(R.drawable.logo_entity_future_leaders_2030, OfficialEntityCatalog.resolveLogoRes("logo_entity_future_leaders_2030"))
        assertEquals(R.drawable.logo_entity_egyptian_leaders_party, OfficialEntityCatalog.resolveLogoRes("logo_entity_egyptian_leaders_party"))
        assertEquals(R.drawable.logo_entity_tawazon, OfficialEntityCatalog.resolveLogoRes("logo_entity_tawazon"))
        assertEquals(R.drawable.logo_entity_radio_rnn, OfficialEntityCatalog.resolveLogoRes("logo_entity_radio_rnn"))
        assertEquals(R.drawable.logo_entity_media_union, OfficialEntityCatalog.resolveLogoRes("logo_entity_media_union"))

        // Future delegation slot is prepared architecturally but strictly disabled in Phase 3
        entities.forEach { entity ->
            assertFalse(
                "Entity ${entity.id} futureDelegationSlot must be disabled in Phase 3",
                entity.futureDelegationSlot.isEnabled
            )
            assertEquals(
                EntityDelegationStatus.OWNER_ONLY_ACTIVE,
                entity.delegationStatus
            )
        }
    }

    @Test
    fun `openOfficialEntity routes Media Union, Radio RNN, and standard entities to their dedicated screens`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        val mediaUnion = viewModel.uiState.value.officialEntities.first { it.specialRoute == EntitySpecialRoute.MEDIA_UNION_PORTAL }
        viewModel.openOfficialEntity(mediaUnion)
        advanceUntilIdle()
        assertEquals(AppDestination.MEDIA_UNION_PORTAL, viewModel.uiState.value.currentDestination)
        assertEquals(mediaUnion.id, viewModel.uiState.value.selectedOfficialEntityId)

        val radioRnn = viewModel.uiState.value.officialEntities.first { it.specialRoute == EntitySpecialRoute.RADIO_EGYPT_NOW }
        viewModel.openOfficialEntity(radioRnn)
        advanceUntilIdle()
        assertEquals(AppDestination.RADIO_EGYPT_NOW, viewModel.uiState.value.currentDestination)
        assertEquals(radioRnn.id, viewModel.uiState.value.selectedOfficialEntityId)

        val tawazon = viewModel.uiState.value.officialEntities.first { it.logoKey == "logo_entity_tawazon" }
        viewModel.openOfficialEntity(tawazon)
        advanceUntilIdle()
        assertEquals(AppDestination.ENTITY_DETAIL, viewModel.uiState.value.currentDestination)
        assertEquals(tawazon.id, viewModel.uiState.value.selectedOfficialEntity?.id)
    }

    @Test
    fun `Media Union application validates inputs, generates EMU-2026 ref, persists locally, and restricts review to OWNER`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        // Invalid short name rejected
        var invalidPassed = false
        viewModel.submitMediaUnionApplication(
            fullName = "أ",
            phone = "01012345678",
            email = "test@example.com",
            governorate = "القاهرة",
            mediaSpecialty = MediaUnionConstants.mediaSpecialties.first(),
            organizationOrPlatform = "شبكة أخبار مصر الآن",
            yearsOfExperience = "5",
            portfolioUrl = "",
            membershipType = MediaUnionConstants.membershipTypes.first(),
            notes = "",
            onSuccess = { invalidPassed = true }
        )
        advanceUntilIdle()
        assertFalse("Short name must be rejected", invalidPassed)

        // Valid submission succeeds
        var generatedRef = ""
        viewModel.submitMediaUnionApplication(
            fullName = "أحمد عبد الرحمن حسن",
            phone = "01011223344",
            email = "ahmed.media@example.com",
            governorate = "الجيزة",
            mediaSpecialty = "الصحافة الإلكترونية",
            organizationOrPlatform = "مؤسسة إعلامية وطنية",
            yearsOfExperience = "7 سنوات",
            portfolioUrl = "https://example.com/portfolio",
            membershipType = "عضو عامل",
            notes = "خبرة في التحرير الصحفي",
            onSuccess = { ref -> generatedRef = ref }
        )
        advanceUntilIdle()

        assertTrue("Reference code must start with EMU-2026-", generatedRef.startsWith("EMU-2026-"))
        val savedApp = viewModel.uiState.value.mediaUnionApplications.first { it.referenceCode == generatedRef }

        // Non-owner cannot change status
        viewModel.setStaffRoleForTesting(
            role = StaffRole(id = "sec_uid", role = "SECRETARY", isActive = true),
            isLoggedIn = true
        )
        advanceUntilIdle()
        viewModel.updateMediaUnionApplicationStatus(savedApp.id, "مقبول مبدئياً", "محاولة غير مصرح بها")
        advanceUntilIdle()
        assertNotEquals(
            "Non-owner must not update Media Union application status",
            "مقبول مبدئياً",
            viewModel.uiState.value.mediaUnionApplications.first { it.id == savedApp.id }.status
        )

        // OWNER can update status and changes persist across ViewModel reload
        viewModel.setStaffRoleForTesting(
            role = StaffRole(id = "owner_uid", role = "OWNER", isActive = true),
            isLoggedIn = true
        )
        advanceUntilIdle()
        viewModel.updateMediaUnionApplicationStatus(savedApp.id, "مقبول مبدئياً", "تمت المراجعة")
        advanceUntilIdle()
        assertEquals(
            "مقبول مبدئياً",
            viewModel.uiState.value.mediaUnionApplications.first { it.id == savedApp.id }.status
        )

        // Persistence check on fresh ViewModel instance
        val reloadedVm = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()
        val persisted = reloadedVm.uiState.value.mediaUnionApplications.find { it.referenceCode == generatedRef }
        assertNotNull("Media Union application must persist locally", persisted)
        assertEquals("مقبول مبدئياً", persisted?.status)
    }

    @Test
    fun `Radio Egypt Now RNN ships with zero fake live stream URLs and renders honest status`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        val radioConfig = viewModel.uiState.value.radioStationConfig
        assertFalse("Radio RNN must NOT claim live stream configured by default", radioConfig.isLiveStreamConfigured)
        assertTrue("Radio RNN must have blank default stream URL (zero fake streams)", radioConfig.liveStreamUrl.isBlank())
        assertFalse("hasValidLiveStream must be false by default", radioConfig.hasValidLiveStream)

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                RadioEgyptNowScreen(uiState = state, viewModel = viewModel)
            }
        }
        composeTestRule.onNodeWithTag("radio_egypt_now_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("card_radio_broadcast_status").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_radio_open_live_stream").assertDoesNotExist()
    }

    @Test
    fun `EntityAdminCenter is strictly locked to OWNER and keeps future delegation disabled`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        // 1. Guest blocked
        viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER)
        advanceUntilIdle()
        assertNotEquals(AppDestination.ENTITY_ADMIN_CENTER, viewModel.uiState.value.currentDestination)

        // 2. Non-owner staff blocked
        listOf("SECRETARY", "EDITOR", "DEPARTMENT_MANAGER").forEach { roleName ->
            viewModel.setStaffRoleForTesting(
                role = StaffRole(id = "uid_$roleName", role = roleName, isActive = true),
                isLoggedIn = true
            )
            advanceUntilIdle()
            viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER)
            advanceUntilIdle()
            assertNotEquals("$roleName must be blocked from ENTITY_ADMIN_CENTER", AppDestination.ENTITY_ADMIN_CENTER, viewModel.uiState.value.currentDestination)
        }

        // 3. Direct composition by non-owner shows lock screen
        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                EntityAdminCenterScreen(uiState = state, viewModel = viewModel)
            }
        }
        composeTestRule.onNodeWithTag("entity_admin_access_denied").assertIsDisplayed()

        // 4. OWNER can access and edit an entity, while futureDelegationSlot remains locked false
        viewModel.setStaffRoleForTesting(
            role = StaffRole(id = "owner_uid", role = "OWNER", isActive = true),
            isLoggedIn = true
        )
        advanceUntilIdle()
        viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER)
        advanceUntilIdle()
        assertEquals(AppDestination.ENTITY_ADMIN_CENTER, viewModel.uiState.value.currentDestination)

        val target = viewModel.uiState.value.officialEntities.first()
        var saved = false
        viewModel.updateOfficialEntity(
            updatedEntity = target.copy(
                tagline = "رسالة محدثة من المالك",
                futureDelegationSlot = target.futureDelegationSlot.copy(isEnabled = true) // Attempt to force-enable must be stripped!
            ),
            onSuccess = { saved = true }
        )
        advanceUntilIdle()
        assertTrue(saved)
        val updated = viewModel.uiState.value.officialEntities.first { it.id == target.id }
        assertEquals("رسالة محدثة من المالك", updated.tagline)
        assertFalse("Future delegation slot must remain strictly disabled in Phase 3", updated.futureDelegationSlot.isEnabled)
    }

    @Test
    fun `6 personal official social links are cleanly separated from ENN and reject personal phones or emails`() = runTest(testDispatcher) {
        val defaults = DefaultContactData.approvedPersonalSocialChannels
        assertEquals("Exactly 6 approved personal social links must exist", 6, defaults.size)

        val expectedUrls = listOf(
            "https://www.facebook.com/share/18yFSjGvjK/",
            "https://www.tiktok.com/@dr.mohamed.saleh.eg?_r=1&_t=ZS-9BgSX5eeAjQ",
            "https://youtube.com/@mohammed.saleh.hanafy?si=bRTQdTU8LxyBu3e8",
            "https://www.instagram.com/dr.mohamed.saleh.eg?jplx=MWx4anEzYjFsMTFseQ==",
            "https://www.linkedin.com/in/المستشار-الدكتور-محمد-صالح-حنفى-6ab473446?utm_source=share_via&utm_content=profile&utm_medium=member_android",
            "https://x.com/saleh_hanafy777"
        )
        assertEquals(expectedUrls, defaults.map { it.value })

        defaults.forEach { channel ->
            assertTrue("Personal social ${channel.id} must pass personal policy", channel.isApprovedPersonalSocialChannel())
            assertFalse("Personal social ${channel.id} must NOT leak into ENN public channel filter", channel.isApprovedPublicChannel())
        }

        // Personal phones and emails must be strictly rejected
        val forbidden = listOf(
            ContactChannel(id = "bad_p1", channelType = "PHONE", sectionCategory = "PERSONAL_SOCIAL", value = "+201554309222"),
            ContactChannel(id = "bad_p2", channelType = "PHONE", sectionCategory = "PERSONAL_SOCIAL", value = "+201274488080"),
            ContactChannel(id = "bad_e1", channelType = "EMAIL", sectionCategory = "PERSONAL_SOCIAL", value = "mohamed4saleh9@gmail.com"),
            ContactChannel(id = "bad_wa", channelType = "SOCIAL_FACEBOOK", sectionCategory = "PERSONAL_SOCIAL", value = "https://wa.me/201554309222"),
            ContactChannel(id = "bad_tel", channelType = "SOCIAL_FACEBOOK", sectionCategory = "PERSONAL_SOCIAL", value = "tel:+201274488080")
        )
        forbidden.forEach { bad ->
            assertFalse("Forbidden channel ${bad.id} must be rejected by personal social policy", bad.isApprovedPersonalSocialChannel())
            assertFalse("Forbidden channel ${bad.id} must be rejected by ENN public policy", bad.isApprovedPublicChannel())
        }

        // Verify ContactScreen renders the dedicated personal social section cleanly
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                ContactScreen(viewModel = viewModel)
            }
        }
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("section_personal_official_socials"))
        composeTestRule.onNodeWithTag("section_personal_official_socials").assertIsDisplayed()
        composeTestRule.onNodeWithTag("personal_social_personal_facebook").assertExists()
        composeTestRule.onNodeWithTag("personal_social_personal_x").assertExists()
    }

    @Test
    fun `InitiativesScreen displays 12-entity directory without Qawem`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                InitiativesScreen(uiState = state, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("official_entities_directory_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_shortcut_media_union").assertDoesNotExist()
        composeTestRule.onNodeWithTag("btn_shortcut_radio_rnn").assertDoesNotExist()
        composeTestRule.onNodeWithText("قاوم أنت مش لوحدك", substring = true).assertDoesNotExist()
        composeTestRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("entity_card_entity_media_union"))
        composeTestRule.onNodeWithTag("entity_card_entity_media_union").assertExists()
        composeTestRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("entity_card_entity_radio_rnn"))
        composeTestRule.onNodeWithTag("entity_card_entity_radio_rnn").assertExists()
    }
}
