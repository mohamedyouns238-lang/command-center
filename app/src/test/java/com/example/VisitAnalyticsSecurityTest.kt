package com.example

import android.app.Application
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import com.example.data.AnalyticsGatewayClient
import com.example.data.AnalyticsLedgerStore
import com.example.data.AnalyticsTransactionScope
import com.example.data.AppPreferences
import com.example.data.AppPreferencesDedupePersistence
import com.example.data.GatewaySendResult
import com.example.data.OwnerAnalyticsAggregator
import com.example.data.VisitAnalyticsRepository
import com.example.data.VisitDeduplicationManager
import com.example.model.AggregatorLeaseLock
import com.example.model.AnalyticsContentFilter
import com.example.model.AnalyticsPeriodFilter
import com.example.model.ContentVisitStats
import com.example.model.DailyVisitStats
import com.example.model.GlobalVisitSummary
import com.example.model.OfficialAnalyticsCatalog
import com.example.model.OwnerAnalyticsDashboardState
import com.example.model.RollupBatchReceipt
import com.example.model.StaffRole
import com.example.model.VisitDispatchOutcome
import com.example.model.VisitEventRecord
import com.example.model.VisitEventState
import com.example.model.VisitSource
import com.example.model.VisitTarget
import com.example.model.VisitTargetType
import com.example.ui.screens.OwnerAnalyticsScreen
import com.example.ui.theme.OfficialCommandCenterTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp")
class VisitAnalyticsSecurityTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var app: Application
    private lateinit var appPreferences: AppPreferences

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        appPreferences = AppPreferences(app)
        appPreferences.saveAnalyticsWorkerBaseUrl("")
        appPreferences.saveAnalyticsDeviceToken("")
        appPreferences.saveAnalyticsDedupeStateJson("")
    }

    // ==================== 1. Duplicate Visit Prevention ====================

    @Test
    fun duplicateVisits_sameDayRefreshRotationAndAppReopen_sentOnceAndResetNextCairoDay() = runBlocking {
        var fakeNowMillis = 1_795_514_400_000L // 2026-11-24 12:00:00 Cairo
        val sendCount = AtomicInteger(0)
        val registerCount = AtomicInteger(0)

        val fakeGateway = object : AnalyticsGatewayClient {
            override suspend fun registerDevice(workerBaseUrl: String, appCheckToken: String): String {
                registerCount.incrementAndGet()
                return "11111111-2222-3333-4444-555555555555.signed_server_hmac_token"
            }

            override suspend fun sendAndroidVisit(
                workerBaseUrl: String,
                appCheckToken: String,
                deviceToken: String,
                targetType: VisitTargetType,
                targetId: String
            ): GatewaySendResult {
                sendCount.incrementAndGet()
                return GatewaySendResult.RECORDED
            }
        }

        val repoSession1 = VisitAnalyticsRepository(
            context = app,
            appPreferences = appPreferences,
            dedupeManager = VisitDeduplicationManager(
                persistence = AppPreferencesDedupePersistence(appPreferences),
                clockMillis = { fakeNowMillis }
            ),
            gatewayClient = fakeGateway,
            appCheckProvider = { "valid.appcheck.jwt_token_for_unit_test_only_1234567890" },
            buildConfigWorkerUrlProvider = { "https://msh-analytics.example.workers.dev" },
            clockMillis = { fakeNowMillis }
        )

        val entityTarget = VisitTarget(
            targetType = VisitTargetType.OFFICIAL_ENTITY,
            targetId = "entity_enn_network",
            displayName = "شبكة أخبار مصر الآن (ENN)"
        )

        // First open -> recorded
        assertEquals(VisitDispatchOutcome.RECORDED, repoSession1.recordAndroidVisit(entityTarget))
        // Refresh / recomposition / rotation in same session -> locally deduplicated
        assertEquals(VisitDispatchOutcome.DUPLICATE_LOCAL_SKIPPED, repoSession1.recordAndroidVisit(entityTarget))
        assertEquals(1, sendCount.get())
        assertEquals(1, registerCount.get())

        // Simulate app process kill & reopen on SAME Cairo day (new repository + new dedupe manager)
        val repoSession2 = VisitAnalyticsRepository(
            context = app,
            appPreferences = appPreferences,
            dedupeManager = VisitDeduplicationManager(
                persistence = AppPreferencesDedupePersistence(appPreferences),
                clockMillis = { fakeNowMillis + 3_600_000L } // +1 hour same Cairo day
            ),
            gatewayClient = fakeGateway,
            appCheckProvider = { "valid.appcheck.jwt_token_for_unit_test_only_1234567890" },
            buildConfigWorkerUrlProvider = { "https://msh-analytics.example.workers.dev" },
            clockMillis = { fakeNowMillis + 3_600_000L }
        )
        assertEquals(VisitDispatchOutcome.DUPLICATE_LOCAL_SKIPPED, repoSession2.recordAndroidVisit(entityTarget))
        assertEquals(1, sendCount.get())

        // Advance clock by 24 hours -> next Cairo day allows exactly 1 new visit
        fakeNowMillis += 24L * 60L * 60L * 1000L
        assertEquals(VisitDispatchOutcome.RECORDED, repoSession2.recordAndroidVisit(entityTarget))
        assertEquals(2, sendCount.get())
    }

    // ==================== 2. Standby Without Fake Values & Invalid Targets ====================

    @Test
    fun unconfiguredWorkerOrMissingAppCheck_staysInStandbyWithoutNetworkOrFakeValues() = runBlocking {
        val networkCalls = AtomicInteger(0)
        val fakeGateway = object : AnalyticsGatewayClient {
            override suspend fun registerDevice(workerBaseUrl: String, appCheckToken: String): String? {
                networkCalls.incrementAndGet()
                return null
            }

            override suspend fun sendAndroidVisit(
                workerBaseUrl: String,
                appCheckToken: String,
                deviceToken: String,
                targetType: VisitTargetType,
                targetId: String
            ): GatewaySendResult {
                networkCalls.incrementAndGet()
                return GatewaySendResult.RECORDED
            }
        }

        val target = VisitTarget(VisitTargetType.APP_SCREEN, "PUBLIC_HOME", "الرئيسية")

        // Case A: Blank Worker URL -> STANDBY_WORKER_NOT_CONFIGURED
        val repoNoWorker = VisitAnalyticsRepository(
            context = app,
            appPreferences = appPreferences,
            gatewayClient = fakeGateway,
            appCheckProvider = { "valid.appcheck.jwt_token_12345678901234567890" },
            buildConfigWorkerUrlProvider = { "" }
        )
        assertEquals(VisitDispatchOutcome.STANDBY_WORKER_NOT_CONFIGURED, repoNoWorker.recordAndroidVisit(target))

        // Case B: Worker URL configured, App Check unavailable -> STANDBY_APP_CHECK_NOT_READY
        val repoNoAppCheck = VisitAnalyticsRepository(
            context = app,
            appPreferences = appPreferences,
            gatewayClient = fakeGateway,
            appCheckProvider = { null },
            buildConfigWorkerUrlProvider = { "https://msh-analytics.example.workers.dev" }
        )
        assertEquals(VisitDispatchOutcome.STANDBY_APP_CHECK_NOT_READY, repoNoAppCheck.recordAndroidVisit(target))

        // Case C: Unapproved target (admin screen or traversal) -> INVALID_TARGET_REJECTED
        val forgedTarget = VisitTarget(VisitTargetType.APP_SCREEN, "ADMIN_DASHBOARD", "تزوير")
        assertEquals(VisitDispatchOutcome.INVALID_TARGET_REJECTED, repoNoAppCheck.recordAndroidVisit(forgedTarget))
        assertEquals(0, networkCalls.get())

        // Non-owner cannot modify Worker URL; non-HTTPS URL rejected for owner
        assertTrue(repoNoWorker.saveRuntimeWorkerBaseUrl(isOwnerAuthenticated = false, "https://worker.dev").isFailure)
        assertTrue(repoNoWorker.saveRuntimeWorkerBaseUrl(isOwnerAuthenticated = true, "http://insecure.example").isFailure)
        assertTrue(repoNoWorker.saveRuntimeWorkerBaseUrl(isOwnerAuthenticated = true, "https://msh-analytics.workers.dev/").isSuccess)
        assertEquals("https://msh-analytics.workers.dev", repoNoWorker.resolveConfiguredWorkerBaseUrl())
    }

    // ==================== 3. Concurrent Aggregation From Two OWNER Devices ====================

    @Test
    fun concurrentAggregationFromTwoOwnerDevices_countsEveryEventExactlyOnceWithZeroDoubleCounting() = runBlocking {
        val nowMillis = 1_795_514_400_000L
        val store = InMemoryTransactionalAnalyticsStore()
        repeat(25) { idx ->
            store.seedPendingEvent(
                VisitEventRecord(
                    eventId = String.format("%064x", idx + 1),
                    targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                    targetId = if (idx % 2 == 0) "entity_enn_network" else "entity_media_union",
                    targetKey = if (idx % 2 == 0) "OFFICIAL_ENTITY__entity_enn_network" else "OFFICIAL_ENTITY__entity_media_union",
                    source = if (idx % 3 == 0) VisitSource.PUBLIC_WEB.wireValue else VisitSource.ANDROID_APP.wireValue,
                    cairoDate = "2026-11-24",
                    createdAtMillis = nowMillis - (idx * 1000L),
                    state = VisitEventState.PENDING.wireValue
                )
            )
        }

        val aggregatorPhoneA = OwnerAnalyticsAggregator(store, ownerDeviceId = "owner_phone_A", clockMillis = { nowMillis })
        val aggregatorTabletB = OwnerAnalyticsAggregator(store, ownerDeviceId = "owner_tablet_B", clockMillis = { nowMillis })

        // Launch two OWNER devices concurrently on Dispatchers.Default
        val (reportA, reportB) = listOf(
            async(Dispatchers.Default) { aggregatorPhoneA.runAggregation(isOwnerAuthenticated = true) },
            async(Dispatchers.Default) { aggregatorTabletB.runAggregation(isOwnerAuthenticated = true) }
        ).awaitAll()

        assertTrue(reportA.succeeded)
        assertTrue(reportB.succeeded)
        assertEquals(25, reportA.eventsCommitted + reportB.eventsCommitted)
        assertEquals(25L, store.globalSummary.totalViews)
        assertEquals(
            store.globalSummary.androidViews + store.globalSummary.webViews,
            store.globalSummary.totalViews
        )
        assertTrue(store.events.values.all { it.state == VisitEventState.COMMITTED.wireValue })
        assertTrue(store.batchReceipts.isNotEmpty())
    }

    // ==================== 4. Connection Drop Recovery & Safe Two-Phase Purge ====================

    @Test
    fun connectionDropBeforeAndAfterCommit_causesZeroLossAndZeroDoubleCounting() = runBlocking {
        val nowMillis = 1_795_514_400_000L
        val store = InMemoryTransactionalAnalyticsStore()
        repeat(5) { idx ->
            store.seedPendingEvent(
                VisitEventRecord(
                    eventId = String.format("a%063x", idx + 1),
                    targetType = VisitTargetType.APP_SCREEN.wireValue,
                    targetId = "PUBLIC_HOME",
                    targetKey = "APP_SCREEN__PUBLIC_HOME",
                    source = VisitSource.ANDROID_APP.wireValue,
                    cairoDate = "2026-11-24",
                    createdAtMillis = nowMillis - 10_000L,
                    state = VisitEventState.PENDING.wireValue
                )
            )
        }

        val aggregator = OwnerAnalyticsAggregator(store, ownerDeviceId = "owner_phone_1", clockMillis = { nowMillis })

        // A. Simulate connection drop BEFORE commit -> rollback -> 0 views, 5 still PENDING
        store.failNextTransactionBeforeCommit = true
        val failedReport = aggregator.runAggregation(isOwnerAuthenticated = true)
        assertFalse(failedReport.succeeded)
        assertEquals(0L, store.globalSummary.totalViews)
        assertEquals(5, store.events.values.count { it.state == VisitEventState.PENDING.wireValue })

        // B. Simulate connection drop AFTER server commit (client missed ACK) -> server committed atomically
        store.failNextTransactionAfterCommit = true
        val lostAckReport = aggregator.runAggregation(isOwnerAuthenticated = true)
        assertFalse(lostAckReport.succeeded)
        assertEquals(5L, store.globalSummary.totalViews)
        assertEquals(5, store.events.values.count { it.state == VisitEventState.COMMITTED.wireValue })

        // C. Reconnect and re-run aggregation -> 0 double-counting!
        val recoveryReport = aggregator.runAggregation(isOwnerAuthenticated = true)
        assertTrue(recoveryReport.succeeded)
        assertEquals(0, recoveryReport.eventsCommitted)
        assertEquals(5L, store.globalSummary.totalViews)
    }

    @Test
    fun safeTwoPhasePurge_refusesPendingOrUnreceiptedEventsAndPurgesVerifiedOldEvents() = runBlocking {
        var nowMillis = 1_795_514_400_000L
        val store = InMemoryTransactionalAnalyticsStore()

        val validEventId = "b".repeat(64)
        val invalidTargetEventId = "c".repeat(64)
        val uncountedPendingId = "d".repeat(64)

        store.seedPendingEvent(
            VisitEventRecord(
                eventId = validEventId,
                targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                targetId = "entity_tawazon",
                targetKey = "OFFICIAL_ENTITY__entity_tawazon",
                source = VisitSource.ANDROID_APP.wireValue,
                cairoDate = "2026-11-24",
                createdAtMillis = nowMillis - 1000L,
                state = VisitEventState.PENDING.wireValue
            )
        )
        store.seedPendingEvent(
            VisitEventRecord(
                eventId = invalidTargetEventId,
                targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                targetId = "forged_unknown_entity",
                targetKey = "OFFICIAL_ENTITY__forged_unknown_entity",
                source = VisitSource.ANDROID_APP.wireValue,
                cairoDate = "2026-11-24",
                createdAtMillis = nowMillis - 1000L,
                state = VisitEventState.PENDING.wireValue
            )
        )

        val aggregator = OwnerAnalyticsAggregator(store, ownerDeviceId = "owner_1", clockMillis = { nowMillis })

        // Before aggregation, purge deletes 0 events
        assertEquals(0, aggregator.runVerifiedPurge(isOwnerAuthenticated = true, retentionDays = 1))

        // Aggregate -> 1 valid COMMITTED, 1 invalid IGNORED_INVALID
        val aggReport = aggregator.runAggregation(isOwnerAuthenticated = true, runPurgeAfterwards = false)
        assertEquals(1, aggReport.eventsCommitted)
        assertEquals(1, aggReport.eventsIgnoredInvalid)
        assertEquals(1L, store.globalSummary.totalViews)
        assertEquals(VisitEventState.COMMITTED.wireValue, store.events[validEventId]?.state)
        assertEquals(VisitEventState.IGNORED_INVALID.wireValue, store.events[invalidTargetEventId]?.state)

        // Add another PENDING event that arrives later and is never aggregated
        store.seedPendingEvent(
            VisitEventRecord(
                eventId = uncountedPendingId,
                targetType = VisitTargetType.APP_SCREEN.wireValue,
                targetId = "PUBLIC_HOME",
                targetKey = "APP_SCREEN__PUBLIC_HOME",
                source = VisitSource.ANDROID_APP.wireValue,
                cairoDate = "2026-11-24",
                createdAtMillis = nowMillis - 1000L,
                state = VisitEventState.PENDING.wireValue
            )
        )

        // Advance time by 8 days -> ONLY the 2 verified processed events (with receipts) are purged; PENDING stays untouched!
        nowMillis += 8L * 24L * 60L * 60L * 1000L
        val purged = aggregator.runVerifiedPurge(isOwnerAuthenticated = true, retentionDays = 7)
        assertEquals(2, purged)
        assertFalse(store.events.containsKey(validEventId))
        assertFalse(store.events.containsKey(invalidTargetEventId))
        assertTrue(store.events.containsKey(uncountedPendingId))
    }

    @Test
    fun safeTwoPhasePurge_refusesDeletionWhenBatchReceiptDoesNotListEventId() = runBlocking {
        val nowMillis = 1_795_514_400_000L
        val store = InMemoryTransactionalAnalyticsStore()

        val unlinkedEventId = "e".repeat(64)
        val unrelatedEventId = "f".repeat(64)
        val batchId = "batch_unrelated_receipt_01"

        // Seed an existing batch receipt that lists ONLY unrelatedEventId, NOT unlinkedEventId
        store.batchReceipts[batchId] = RollupBatchReceipt(
            batchId = batchId,
            eventCount = 1,
            committedEventCount = 1,
            ignoredEventCount = 0,
            totalViewsDelta = 1L,
            androidViewsDelta = 1L,
            webViewsDelta = 0L,
            committedAtMillis = nowMillis - (10L * 24L * 60L * 60L * 1000L),
            deviceId = "owner_phone_1",
            processedEventIds = listOf(unrelatedEventId)
        )
        // Seed a COMMITTED old event pointing to that batchId even though it's NOT listed in processedEventIds
        store.seedPendingEvent(
            VisitEventRecord(
                eventId = unlinkedEventId,
                targetType = VisitTargetType.APP_SCREEN.wireValue,
                targetId = "PUBLIC_HOME",
                targetKey = "APP_SCREEN__PUBLIC_HOME",
                source = VisitSource.ANDROID_APP.wireValue,
                cairoDate = "2026-11-10",
                createdAtMillis = nowMillis - (10L * 24L * 60L * 60L * 1000L),
                state = VisitEventState.COMMITTED.wireValue,
                processedAtMillis = nowMillis - (10L * 24L * 60L * 60L * 1000L),
                processedByBatchId = batchId
            )
        )

        val aggregator = OwnerAnalyticsAggregator(store, ownerDeviceId = "owner_1", clockMillis = { nowMillis })
        val purged = aggregator.runVerifiedPurge(isOwnerAuthenticated = true, retentionDays = 7)

        assertEquals(0, purged)
        assertTrue(store.events.containsKey(unlinkedEventId))
    }

    @Test
    fun canonicalBioProfileIdAndBatchReceiptDeltaParity_matchHardenedFirestoreRules() = runBlocking {
        // Canonical BIO_PROFILE ID parity check
        assertEquals("counselor_hanafy_official", OfficialAnalyticsCatalog.BIO_PROFILE_ID)
        assertTrue(OfficialAnalyticsCatalog.isValidTarget(VisitTargetType.BIO_PROFILE, "counselor_hanafy_official"))
        assertFalse(OfficialAnalyticsCatalog.isValidTarget(VisitTargetType.BIO_PROFILE, "counselor_profile"))
        assertEquals(11, OfficialAnalyticsCatalog.approvedScreenLabels.size)
        assertEquals(12, OfficialAnalyticsCatalog.approvedEntityIds.size)

        val nowMillis = 1_795_514_400_000L
        val store = InMemoryTransactionalAnalyticsStore()
        val evBioWeb = "1".repeat(64)
        val evEntityAndroid = "2".repeat(64)
        val evLegacyInvalid = "3".repeat(64)

        store.seedPendingEvent(
            VisitEventRecord(
                eventId = evBioWeb,
                targetType = VisitTargetType.BIO_PROFILE.wireValue,
                targetId = "counselor_hanafy_official",
                targetKey = "BIO_PROFILE__counselor_hanafy_official",
                source = VisitSource.PUBLIC_WEB.wireValue,
                cairoDate = "2026-11-24",
                createdAtMillis = nowMillis - 2000L,
                state = VisitEventState.PENDING.wireValue
            )
        )
        store.seedPendingEvent(
            VisitEventRecord(
                eventId = evEntityAndroid,
                targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                targetId = "entity_enn_network",
                targetKey = "OFFICIAL_ENTITY__entity_enn_network",
                source = VisitSource.ANDROID_APP.wireValue,
                cairoDate = "2026-11-24",
                createdAtMillis = nowMillis - 1500L,
                state = VisitEventState.PENDING.wireValue
            )
        )
        store.seedPendingEvent(
            VisitEventRecord(
                eventId = evLegacyInvalid,
                targetType = VisitTargetType.BIO_PROFILE.wireValue,
                targetId = "counselor_profile",
                targetKey = "BIO_PROFILE__counselor_profile",
                source = VisitSource.PUBLIC_WEB.wireValue,
                cairoDate = "2026-11-24",
                createdAtMillis = nowMillis - 1000L,
                state = VisitEventState.PENDING.wireValue
            )
        )

        val aggregator = OwnerAnalyticsAggregator(store, ownerDeviceId = "owner_phone_1", clockMillis = { nowMillis })
        val report = aggregator.runAggregation(isOwnerAuthenticated = true, runPurgeAfterwards = false)

        assertTrue(report.succeeded)
        assertEquals(2, report.eventsCommitted)
        assertEquals(1, report.eventsIgnoredInvalid)
        val batchId = report.lastBatchId
        assertNotNull(batchId)

        val receipt = store.batchReceipts[batchId]
        assertNotNull(receipt)
        assertEquals(3, receipt!!.eventCount)
        assertEquals(2, receipt.committedEventCount)
        assertEquals(1, receipt.ignoredEventCount)
        assertEquals(2L, receipt.totalViewsDelta)
        assertEquals(1L, receipt.androidViewsDelta)
        assertEquals(1L, receipt.webViewsDelta)
        assertEquals(setOf(evBioWeb, evEntityAndroid, evLegacyInvalid), receipt.processedEventIds.toSet())

        // Verify stats and global summary link back to the exact committed batchId
        assertEquals(batchId, store.globalSummary.lastCommittedBatchId)
        assertEquals(1L, store.globalSummary.totalCommittedBatches)
        assertEquals(batchId, store.contentStats["BIO_PROFILE__counselor_hanafy_official"]?.lastBatchId)
        assertEquals(batchId, store.dailyStats["2026-11-24__BIO_PROFILE__counselor_hanafy_official"]?.lastBatchId)
    }

    // ==================== 5. Unauthorized Access Denial (Aggregator, Repo & Compose UI) ====================

    @Test
    fun nonOwnerAccess_deniedInAggregatorRepositoryAndOwnerAnalyticsUi() = runBlocking {
        val store = InMemoryTransactionalAnalyticsStore()
        val aggregator = OwnerAnalyticsAggregator(store, ownerDeviceId = "non_owner_dev")
        val deniedAgg = aggregator.runAggregation(isOwnerAuthenticated = false)
        assertFalse(deniedAgg.succeeded)
        assertNotNull(deniedAgg.errorMessage)

        val repo = VisitAnalyticsRepository(
            context = app,
            appPreferences = appPreferences,
            customLedgerStore = store
        )
        val deniedLoad = repo.loadOwnerDashboard(isOwnerAuthenticated = false)
        assertTrue(deniedLoad.isFailure)
        assertTrue(deniedLoad.exceptionOrNull() is SecurityException)

        // Compose UI check for non-owner staff (EDITOR)
        val viewModel = MainViewModel(app)
        val nonOwnerStaffState = UiState(
            isAdminLoggedIn = true,
            currentStaffRole = StaffRole(
                id = "staff_editor_1",
                holderName = "محرر",
                email = "editor@example.com",
                role = "EDITOR",
                isActive = true
            )
        )

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                OwnerAnalyticsScreen(uiState = nonOwnerStaffState, viewModel = viewModel)
            }
        }
        composeTestRule.onNodeWithTag("owner_analytics_access_denied").assertIsDisplayed()
        composeTestRule.onNodeWithTag("owner_analytics_screen").assertDoesNotExist()
        composeTestRule.onNodeWithTag("kpi_total_views").assertDoesNotExist()
    }

    @Test
    fun ownerAnalyticsScreen_displaysMetricsFiltersAndExportsValidCsvForOwner() {
        val viewModel = MainViewModel(app)
        val sampleAnalyticsState = OwnerAnalyticsDashboardState(
            globalSummary = GlobalVisitSummary(totalViews = 42, androidViews = 35, webViews = 7),
            todayViews = 12,
            weekViews = 28,
            monthViews = 42,
            contentStats = listOf(
                ContentVisitStats(
                    targetKey = "OFFICIAL_ENTITY__entity_enn_network",
                    targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                    targetId = "entity_enn_network",
                    displayName = "شبكة أخبار مصر الآن (ENN)",
                    totalViews = 20,
                    androidViews = 17,
                    webViews = 3
                )
            ),
            dailyStats = listOf(
                DailyVisitStats(
                    docId = "2026-11-24__OFFICIAL_ENTITY__entity_enn_network",
                    cairoDate = OfficialAnalyticsCatalog.formatCairoDate(),
                    targetKey = "OFFICIAL_ENTITY__entity_enn_network",
                    targetType = VisitTargetType.OFFICIAL_ENTITY.wireValue,
                    targetId = "entity_enn_network",
                    totalViews = 12,
                    androidViews = 10,
                    webViews = 2
                )
            ),
            selectedPeriod = AnalyticsPeriodFilter.LAST_30_DAYS,
            selectedContentFilter = AnalyticsContentFilter.ALL
        )

        val ownerUiState = UiState(
            isAdminLoggedIn = true,
            currentStaffRole = StaffRole(
                id = "CNafwbZtPpNLNpIbHeYQcLgvKp83",
                holderName = "المستشار الدكتور محمد صالح حنفي",
                email = "mohamed4saleh9@gmail.com",
                role = "OWNER",
                isActive = true
            ),
            ownerAnalyticsState = sampleAnalyticsState
        )

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                OwnerAnalyticsScreen(uiState = ownerUiState, viewModel = viewModel)
            }
        }

        composeTestRule.onNodeWithTag("owner_analytics_screen").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_total_views").assertIsDisplayed()
        composeTestRule.onNodeWithTag("kpi_today_views").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_owner_analytics_aggregate").assertIsDisplayed()
        composeTestRule.onNodeWithTag("btn_owner_analytics_export_csv").assertIsDisplayed()
        composeTestRule.onNodeWithTag("owner_analytics_access_denied").assertDoesNotExist()

        val csv = VisitAnalyticsRepository.buildOwnerAnalyticsCsvReport(sampleAnalyticsState)
        assertTrue(csv.contains("إجمالي الزيارات التراكمي,42"))
        assertTrue(csv.contains("entity_enn_network"))
    }

    // ==================== In-Memory Transactional Store Mirroring Real Firestore Invariants ====================

    private class InMemoryTransactionalAnalyticsStore : AnalyticsLedgerStore {
        private val monitor = Any()
        val events = LinkedHashMap<String, VisitEventRecord>()
        val contentStats = LinkedHashMap<String, ContentVisitStats>()
        val dailyStats = LinkedHashMap<String, DailyVisitStats>()
        val batchReceipts = LinkedHashMap<String, RollupBatchReceipt>()
        var globalSummary: GlobalVisitSummary = GlobalVisitSummary()
        var leaseLock: AggregatorLeaseLock? = null

        @Volatile
        var failNextTransactionBeforeCommit: Boolean = false

        @Volatile
        var failNextTransactionAfterCommit: Boolean = false

        fun seedPendingEvent(event: VisitEventRecord) {
            synchronized(monitor) {
                events[event.eventId] = event
            }
        }

        override suspend fun fetchPendingEventIds(limit: Int): List<String> = synchronized(monitor) {
            events.values
                .filter { it.state == VisitEventState.PENDING.wireValue }
                .take(limit)
                .map { it.eventId }
        }

        override suspend fun <T> runAtomicTransaction(block: (AnalyticsTransactionScope) -> T): T {
            return synchronized(monitor) {
                if (failNextTransactionBeforeCommit) {
                    failNextTransactionBeforeCommit = false
                    throw IOException("Simulated network drop before Firestore transaction commit")
                }

                // Stage all writes and enforce Firestore's strict read-before-write transaction invariant
                val stagedEvents = LinkedHashMap(events)
                val stagedContent = LinkedHashMap(contentStats)
                val stagedDaily = LinkedHashMap(dailyStats)
                val stagedReceipts = LinkedHashMap(batchReceipts)
                var stagedSummary = globalSummary
                var stagedLock = leaseLock
                var hasWritten = false

                fun requireReadPhase() {
                    check(!hasWritten) {
                        "Firestore transactions require all reads to be executed before all writes."
                    }
                }

                val scope = object : AnalyticsTransactionScope {
                    override fun getLeaseLock(): AggregatorLeaseLock? {
                        requireReadPhase()
                        return stagedLock
                    }

                    override fun setLeaseLock(lock: AggregatorLeaseLock) {
                        hasWritten = true
                        stagedLock = lock
                    }

                    override fun getEvent(eventId: String): VisitEventRecord? {
                        requireReadPhase()
                        return stagedEvents[eventId]
                    }

                    override fun markEventProcessed(
                        eventId: String,
                        newState: VisitEventState,
                        processedAtMillis: Long,
                        batchId: String
                    ) {
                        hasWritten = true
                        val existing = stagedEvents[eventId] ?: return
                        stagedEvents[eventId] = existing.copy(
                            state = newState.wireValue,
                            processedAtMillis = processedAtMillis,
                            processedByBatchId = batchId
                        )
                    }

                    override fun getContentStats(targetKey: String): ContentVisitStats? {
                        requireReadPhase()
                        return stagedContent[targetKey]
                    }

                    override fun setContentStats(stats: ContentVisitStats) {
                        hasWritten = true
                        stagedContent[stats.targetKey] = stats
                    }

                    override fun getDailyStats(docId: String): DailyVisitStats? {
                        requireReadPhase()
                        return stagedDaily[docId]
                    }

                    override fun setDailyStats(stats: DailyVisitStats) {
                        hasWritten = true
                        stagedDaily[stats.docId] = stats
                    }

                    override fun getGlobalSummary(): GlobalVisitSummary {
                        requireReadPhase()
                        return stagedSummary
                    }

                    override fun setGlobalSummary(summary: GlobalVisitSummary) {
                        hasWritten = true
                        stagedSummary = summary
                    }

                    override fun createBatchReceipt(receipt: RollupBatchReceipt) {
                        hasWritten = true
                        stagedReceipts[receipt.batchId] = receipt
                    }
                }

                val result = block(scope)

                // Atomic commit
                events.clear()
                events.putAll(stagedEvents)
                contentStats.clear()
                contentStats.putAll(stagedContent)
                dailyStats.clear()
                dailyStats.putAll(stagedDaily)
                batchReceipts.clear()
                batchReceipts.putAll(stagedReceipts)
                globalSummary = stagedSummary
                leaseLock = stagedLock

                if (failNextTransactionAfterCommit) {
                    failNextTransactionAfterCommit = false
                    throw IOException("Simulated network drop after server commit before client ACK")
                }
                result
            }
        }

        override suspend fun fetchPurgeableEvents(processedBeforeMillis: Long, limit: Int): List<VisitEventRecord> =
            synchronized(monitor) {
                events.values
                    .filter { it.processedAtMillis != null && it.processedAtMillis < processedBeforeMillis }
                    .take(limit)
            }

        override suspend fun isEventVerifiedInBatchReceipt(batchId: String, eventId: String): Boolean =
            synchronized(monitor) {
                val receipt = batchReceipts[batchId] ?: return@synchronized false
                receipt.batchId == batchId && receipt.processedEventIds.contains(eventId)
            }

        override suspend fun deleteVerifiedProcessedEvent(eventId: String): Boolean = synchronized(monitor) {
            val ev = events[eventId] ?: return@synchronized false
            val isProcessed = ev.state == VisitEventState.COMMITTED.wireValue ||
                ev.state == VisitEventState.IGNORED_INVALID.wireValue
            val batchId = ev.processedByBatchId
            val receipt = batchId?.let { batchReceipts[it] }
            if (
                !isProcessed ||
                ev.processedAtMillis == null ||
                batchId.isNullOrBlank() ||
                receipt == null ||
                !receipt.processedEventIds.contains(eventId)
            ) {
                return@synchronized false
            }
            events.remove(eventId) != null
        }
    }
}
