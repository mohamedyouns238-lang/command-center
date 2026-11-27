package com.example

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.example.data.SampleDataProvider
import com.example.data.StorageUploadManager
import com.example.data.WisdomLibraryCatalog
import com.example.model.*
import com.example.ui.components.resolveInitiativeEmblemRes
import com.example.ui.screens.CitizenToolsScreen
import com.example.ui.screens.DailyNotesScreen
import com.example.ui.screens.MediaConsultationForm
import com.example.ui.screens.NewsScreen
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
 * Comprehensive verification suite for the MSH Rebrand, Privacy Hardening,
 * Fixed Advertising Packages, Multi-Select Consultations, Mandatory Article Types,
 * Complaint & News Attachments Validation, 7 Distinct Initiative Emblems,
 * News CTA Ordering, and 12-Axis Daily Wisdom Catalog.
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MshComprehensiveUpgradeTest {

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
    fun `daily_notes is strictly locked to OWNER only and hidden from guest, secretary, editor, and department manager`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        // 1. Guest cannot see any daily notes or navigate to DAILY_NOTES
        assertTrue("Guest dailyNotesList must be empty", viewModel.uiState.value.dailyNotesList.isEmpty())
        viewModel.navigateTo(AppDestination.DAILY_NOTES)
        advanceUntilIdle()
        assertNotEquals("Guest must never reach DAILY_NOTES", AppDestination.DAILY_NOTES, viewModel.uiState.value.currentDestination)

        // 2. Non-owner staff (SECRETARY, EDITOR, DEPARTMENT_MANAGER) are blocked from DAILY_NOTES & CRUD even when logged in
        listOf("SECRETARY", "EDITOR", "DEPARTMENT_MANAGER").forEach { nonOwnerRole ->
            viewModel.setStaffRoleForTesting(
                role = StaffRole(id = "uid_$nonOwnerRole", role = nonOwnerRole, isActive = true),
                isLoggedIn = true
            )
            advanceUntilIdle()
            assertFalse("$nonOwnerRole must not be owner", viewModel.uiState.value.isCurrentStaffOwner)

            viewModel.navigateTo(AppDestination.DAILY_NOTES)
            advanceUntilIdle()
            assertNotEquals("$nonOwnerRole must be blocked from DAILY_NOTES", AppDestination.DAILY_NOTES, viewModel.uiState.value.currentDestination)

            var noteAdded = false
            viewModel.createDailyNote(
                title = "محاولة غير مصرح بها",
                content = "نص اختباري",
                category = "عام",
                priority = "متوسطة",
                onSuccess = { noteAdded = true }
            )
            advanceUntilIdle()
            assertFalse("$nonOwnerRole must be blocked from creating daily notes", noteAdded)
        }

        // 3. Authenticated OWNER can navigate to DAILY_NOTES and create a note cleanly
        viewModel.setStaffRoleForTesting(
            role = StaffRole(id = "owner-uid-verified", role = "OWNER", isActive = true),
            isLoggedIn = true
        )
        advanceUntilIdle()
        assertTrue("OWNER flag must be true", viewModel.uiState.value.isCurrentStaffOwner)

        viewModel.navigateTo(AppDestination.DAILY_NOTES)
        advanceUntilIdle()
        assertEquals("OWNER must access DAILY_NOTES", AppDestination.DAILY_NOTES, viewModel.uiState.value.currentDestination)

        var ownerNoteAdded = false
        viewModel.createDailyNote(
            title = "ملاحظة خاصة بالمالك",
            content = "ملف سري خاص بالمستشار",
            category = "أجندة",
            priority = "عاجلة",
            onSuccess = { ownerNoteAdded = true }
        )
        advanceUntilIdle()
        assertTrue("OWNER must be able to create daily notes", ownerNoteAdded)
    }

    @Test
    fun `DailyNotesScreen renders access-denied lock screen when non-owner enters`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                DailyNotesScreen(uiState = state, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("daily_notes_access_denied").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_add_daily_note").assertDoesNotExist()
    }

    @Test
    fun `CitizenToolsScreen has removed personal notes scratchpad completely`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                CitizenToolsScreen(uiState = state, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("input_personal_note").assertDoesNotExist()
        composeTestRule.onNodeWithText("المفكرة الشخصية").assertDoesNotExist()
        // Request tracking must remain functional
        composeTestRule.onNode(hasScrollAction())
            .performScrollToNode(hasTestTag("input_tracking_reference_code"))
        composeTestRule.onNodeWithTag("input_tracking_reference_code").assertIsDisplayed()
    }

    @Test
    fun `public contact policy strictly allows ENN channels and blocks personal phones, emails, and social accounts`() {
        val defaults = DefaultContactData.approvedContactChannels
        assertEquals(5, defaults.size)
        assertTrue(defaults.all { it.sectionCategory == "ENN" && it.isApprovedPublicChannel() })

        val personalSamples = listOf(
            ContactChannel(id = "p1", channelType = "PHONE", sectionCategory = "OFFICIAL", value = "+201554309222"),
            ContactChannel(id = "p2", channelType = "PHONE", sectionCategory = "OFFICIAL", value = "+201274488080"),
            ContactChannel(id = "e1", channelType = "EMAIL", sectionCategory = "OFFICIAL", value = "mohamed4saleh9@gmail.com"),
            ContactChannel(id = "w1", channelType = "WEBSITE", sectionCategory = "PERSONAL", value = "https://elmostachar-mohamedsaleh.com/"),
            ContactChannel(id = "fb1", channelType = "SOCIAL_FACEBOOK", sectionCategory = "PERSONAL", value = "https://www.facebook.com/share/1A7twb51jB/")
        )
        personalSamples.forEach { sample ->
            assertFalse("Personal channel ${sample.id} must be blocked", sample.isApprovedPublicChannel())
        }
    }

    @Test
    fun `all 12 official entities map to 12 completely distinct logo resources and exclude Qawem`() {
        val initiatives = SampleDataProvider.sampleInitiatives
        assertEquals("Exactly 12 official entities must exist", 12, initiatives.size)
        assertTrue(
            "Qawem must be excluded from active initiatives",
            initiatives.none { it.name.contains("قاوم") || it.id.contains("qawem", ignoreCase = true) }
        )

        val resolvedDrawables = initiatives.map { resolveInitiativeEmblemRes(it) }
        assertEquals(
            "All 12 official entities must each have a unique drawable resource ID",
            12,
            resolvedDrawables.toSet().size
        )
    }

    @Test
    fun `advertising packages contain exact 4 fixed annual tiers and support simultaneous Phone and WhatsApp contact`() = runTest(testDispatcher) {
        val packages = AdvertisingPackages.list
        assertEquals(4, packages.size)
        assertEquals(listOf(5000, 10000, 30000, 50000), packages.map { it.priceEgp })
        assertTrue(packages.all { it.durationLabel == "لمدة عام" })

        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        val goldPkg = packages.last()
        var submitted = false
        viewModel.submitAdvertising(
            campaignTitle = "حملة التغطية السنوية",
            entity = "مؤسسة الأفق الوطنية",
            selectedPackage = goldPkg,
            applicantName = "أحمد محمود",
            phone = "01012345678",
            contactMethod = "اتصال هاتفي + واتساب",
            contactViaPhone = true,
            contactViaWhatsApp = true,
            adDetails = "تفاصيل الرعاية الذهبية",
            onSuccess = { submitted = true }
        )
        advanceUntilIdle()

        assertTrue(submitted)
        val savedAd = viewModel.uiState.value.submittedAdvertising.first()
        assertEquals("pkg_gold", savedAd.packageId)
        assertEquals("الباقة الذهبية", savedAd.packageName)
        assertEquals(50000, savedAd.packagePriceEgp)
        assertEquals("لمدة عام", savedAd.packageDuration)
        assertTrue(savedAd.contactViaPhone)
        assertTrue(savedAd.contactViaWhatsApp)
        assertEquals("اتصال هاتفي + واتساب", savedAd.formattedContactMethods)
    }

    @Test
    fun `multi-select media consultations save all selected specialties and show zero demo badges`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        val chosen = listOf(
            ConsultationType.CRISIS_MANAGEMENT,
            ConsultationType.MEDIA_APPEARANCE,
            ConsultationType.COMMUNICATION_STRATEGY
        )
        var submitted = false
        viewModel.submitConsultation(
            type = chosen.first(),
            selectedTypes = chosen,
            clientName = "خالد عبد الله",
            entity = "مؤسسة إعلامية",
            phone = "01099887766",
            email = "khaled@example.com",
            details = "طلب جلسة استشارية متعددة المحاور",
            onSuccess = { submitted = true }
        )
        advanceUntilIdle()

        assertTrue(submitted)
        val saved = viewModel.uiState.value.submittedConsultations.first()
        assertEquals(3, saved.effectiveSelectedTypeTitles.size)
        assertTrue(saved.formattedSelectedTypes.contains(ConsultationType.CRISIS_MANAGEMENT.titleArabic))
        assertTrue(saved.formattedSelectedTypes.contains(ConsultationType.MEDIA_APPEARANCE.titleArabic))
        assertTrue(saved.formattedSelectedTypes.contains(ConsultationType.COMMUNICATION_STRATEGY.titleArabic))

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    MediaConsultationForm(uiState = state, viewModel = viewModel)
                }
            }
        }
        composeTestRule.onNodeWithText("نموذج تجريبي").assertDoesNotExist()
        composeTestRule.onNodeWithTag("consultation_selected_summary").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `article submission dropdown enforces exact 6 approved Arabic types`() = runTest(testDispatcher) {
        val expectedTypes = listOf(
            "مقال رأي",
            "مقال سياسي",
            "مقال اجتماعي",
            "مقال بحثي",
            "مقال طبي",
            "مقال تعليمي"
        )
        assertEquals(expectedTypes, ArticleSubmissionTypes.list)

        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        var submitted = false
        viewModel.submitArticle(
            author = "د. سارة حسين",
            bio = "أستاذة علوم الاتصال",
            title = "الإعلام المسؤول وبناء الوعي",
            field = "مقال بحثي",
            articleType = "مقال بحثي",
            body = "نص المقال البحثي الكامل...",
            phone = "01122334455",
            onSuccess = { submitted = true }
        )
        advanceUntilIdle()
        assertTrue(submitted)
        val saved = viewModel.uiState.value.submittedArticles.first()
        assertEquals("مقال بحثي", saved.articleType)
        assertEquals("مقال بحثي", saved.effectiveArticleType)
    }

    @Test
    fun `complaint attachments and news featured image validation enforces MIME, size, and max 3 limit`() {
        // Valid complaint image & PDF
        assertNull(StorageUploadManager.validateAttachmentMetadata("photo.jpg", "image/jpeg", 2_000_000L, imagesOnly = false))
        assertNull(StorageUploadManager.validateAttachmentMetadata("doc.pdf", "application/pdf", 5_000_000L, imagesOnly = false))
        assertNull(StorageUploadManager.validateAttachmentMetadata("letter.docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", 1_000_000L, imagesOnly = false))

        // Invalid MIME / oversized / empty
        assertNotNull(StorageUploadManager.validateAttachmentMetadata("script.exe", "application/x-msdownload", 1024L, imagesOnly = false))
        assertNotNull(StorageUploadManager.validateAttachmentMetadata("huge.pdf", "application/pdf", 12_000_000L, imagesOnly = false))
        assertNotNull(StorageUploadManager.validateAttachmentMetadata("empty.jpg", "image/jpeg", 0L, imagesOnly = false))

        // News featured image must reject PDF and > 5MB
        assertNull(StorageUploadManager.validateAttachmentMetadata("cover.webp", "image/webp", 3_000_000L, imagesOnly = true))
        assertNotNull(StorageUploadManager.validateAttachmentMetadata("cover.pdf", "application/pdf", 500_000L, imagesOnly = true))
        assertNotNull(StorageUploadManager.validateAttachmentMetadata("huge.png", "image/png", 6_000_000L, imagesOnly = true))

        // Max 3 attachments constant
        assertEquals(3, StorageUploadManager.MAX_COMPLAINT_ATTACHMENTS)

        // NewsPublishingRequest must never treat local content:// URI as valid cloud URL
        val localUriReq = NewsPublishingRequest(featuredImageUrl = "content://media/picker/123")
        assertEquals("", localUriReq.effectiveFeaturedImageUrl)
        val cloudUriReq = NewsPublishingRequest(featuredImageUrl = "https://firebasestorage.googleapis.com/v0/b/test/o/img.jpg")
        assertEquals("https://firebasestorage.googleapis.com/v0/b/test/o/img.jpg", cloudUriReq.effectiveFeaturedImageUrl)
    }

    @Test
    fun `daily wisdom library provides 120 authentic 4-part messages covering all 12 requested axes`() {
        val entries = WisdomLibraryCatalog.entries
        assertEquals(120, entries.size)
        assertEquals(12, WisdomCategories.list.size)

        val representedAxes = entries.map { it.category }.toSet()
        WisdomCategories.list.forEach { axis ->
            assertTrue("Axis «$axis» must be represented in WisdomLibraryCatalog", axis in representedAxes)
        }

        entries.forEach { item ->
            assertTrue("Wisdom text non-blank for ${item.id}", item.text.isNotBlank())
            assertTrue("Daily message non-blank for ${item.id}", item.dailyMessage.isNotBlank())
            assertTrue("Daily challenge non-blank for ${item.id}", item.dailyChallenge.isNotBlank())
            assertTrue("Motivational closing non-blank for ${item.id}", item.motivationalClosing.isNotBlank())
        }
    }

    @Test
    fun `NewsScreen places Citizen Article CTA card after news items at the bottom`() = runTest(testDispatcher) {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val repo = FakeSuccessFirestoreRepo(app)
        val viewModel = MainViewModel(application = app, firestoreRepo = repo)
        advanceUntilIdle()

        composeTestRule.setContent {
            val state by viewModel.uiState.collectAsState()
            OfficialCommandCenterTheme {
                NewsScreen(uiState = state, viewModel = viewModel)
            }
        }

        // First visible news item renders before scrolling to bottom CTA
        val firstArticle = SampleDataProvider.sampleNews.first { it.isVisible && !it.isDraft }
        composeTestRule.onNodeWithTag("detailed_news_${firstArticle.id}").assertExists()

        // Scrolling down the vertical News LazyColumn reveals the Citizen Article CTA at the very bottom
        composeTestRule.onAllNodes(hasScrollAction()).onFirst()
            .performScrollToNode(hasTestTag("btn_citizen_submit_article_cta"))
        composeTestRule.onNodeWithTag("btn_citizen_submit_article_cta").assertIsDisplayed()
    }
}
