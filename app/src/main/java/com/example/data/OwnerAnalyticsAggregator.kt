package com.example.data

import com.example.model.AggregationRunReport
import com.example.model.AggregatorLeaseLock
import com.example.model.ContentVisitStats
import com.example.model.DailyVisitStats
import com.example.model.GlobalVisitSummary
import com.example.model.NewsArticle
import com.example.model.OfficialAnalyticsCatalog
import com.example.model.OfficialEntity
import com.example.model.OfficialEntityCatalog
import com.example.model.RollupBatchReceipt
import com.example.model.VisitEventRecord
import com.example.model.VisitEventState
import com.example.model.VisitSource
import com.example.model.VisitTargetType
import java.util.UUID
import kotlin.coroutines.cancellation.CancellationException

/**
 * سياق معاملة ذرية (ACID Transaction Context) يلتزم بقاعدة Firestore الصارمة:
 * إتمام كافة القراءات أولاً قبل تنفيذ أي عملية كتابة واحدة.
 */
interface AnalyticsTransactionScope {
    fun getLeaseLock(): AggregatorLeaseLock?
    fun setLeaseLock(lock: AggregatorLeaseLock)

    fun getEvent(eventId: String): VisitEventRecord?
    fun markEventProcessed(
        eventId: String,
        newState: VisitEventState,
        processedAtMillis: Long,
        batchId: String
    )

    fun getContentStats(targetKey: String): ContentVisitStats?
    fun setContentStats(stats: ContentVisitStats)

    fun getDailyStats(docId: String): DailyVisitStats?
    fun setDailyStats(stats: DailyVisitStats)

    fun getGlobalSummary(): GlobalVisitSummary?
    fun setGlobalSummary(summary: GlobalVisitSummary)

    fun createBatchReceipt(receipt: RollupBatchReceipt)
}

/**
 * واجهة التخزين التي ينفذها كل من Firestore الحقيقي (عبر db.runTransaction) ومخزن الذاكرة في الاختبارات.
 */
interface AnalyticsLedgerStore {
    suspend fun fetchPendingEventIds(limit: Int): List<String>

    suspend fun <T> runAtomicTransaction(block: (AnalyticsTransactionScope) -> T): T

    suspend fun fetchPurgeableEvents(processedBeforeMillis: Long, limit: Int): List<VisitEventRecord>

    /**
     * يتحقق من أن إيصال الدفعة analytics_rollup_batches/{batchId} موجود فعلياً
     * وأن معرّف الحدث eventId مُدرج صراحةً داخل قائمة processedEventIds الخاصة بهذا الإيصال.
     */
    suspend fun isEventVerifiedInBatchReceipt(batchId: String, eventId: String): Boolean

    suspend fun deleteVerifiedProcessedEvent(eventId: String): Boolean
}

/**
 * المجمّع الذري لإحصائيات المالك (OwnerAnalyticsAggregator):
 *
 * الضمانات الهندسية والأمنية المتطابقة 1:1 مع firestore.analytics.proposed.rules:
 * 1. يقتصر التشغيل حصرياً على حساب المالك OWNER.
 * 2. يلتزم بقاعدة Firestore الذرية: جميع القراءات (Lease Lock، الأحداث، العدادات، الملخص)
 *    تُنفّذ قبل أي كتابة واحدة لمنع IllegalStateException في معاملات Firestore الحقيقية.
 * 3. يعيد قراءة كل حدث داخل المعاملة ويتحقق أنه PENDING، ويزيل أي تكرار في candidateIds.
 * 4. في التزام ذري واحد (All-or-Nothing) يحدّث العدادات التراكمية واليومية والملخص العام
 *    بشكل تصاعدي غير سالب، ويربط كل مستند بـ lastBatchId، ويحوّل الأحداث إلى COMMITTED أو
 *    IGNORED_INVALID، وينشئ إيصال دفعة غير قابل للتعديل يتضمن قائمة processedEventIds الفعلية.
 * 5. في المرحلة الثانية (الحذف الآمن)، لا يُحذف أي حدث إلا بعد التحقق من وجود إيصال الدفعة
 *    وإدراج eventId فعلياً ضمن processedEventIds في ذلك الإيصال.
 */
class OwnerAnalyticsAggregator(
    private val store: AnalyticsLedgerStore,
    private val ownerDeviceId: String,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    companion object {
        const val MAX_EVENTS_PER_BATCH = 20
        const val MAX_BATCHES_PER_RUN = 15
        const val LEASE_DURATION_MILLIS = 90_000L
        const val DEFAULT_PURGE_RETENTION_DAYS = 7L
        private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    }

    private data class MicroBatchOutcome(
        val committedCount: Int = 0,
        val ignoredInvalidCount: Int = 0,
        val skippedAlreadyProcessed: Int = 0,
        val lockContentionAborted: Boolean = false,
        val batchId: String? = null
    )

    suspend fun runAggregation(
        isOwnerAuthenticated: Boolean,
        entities: List<OfficialEntity> = OfficialEntityCatalog.entities,
        newsList: List<NewsArticle> = emptyList(),
        runPurgeAfterwards: Boolean = true,
        retentionDays: Long = DEFAULT_PURGE_RETENTION_DAYS
    ): AggregationRunReport {
        if (!isOwnerAuthenticated) {
            return AggregationRunReport(
                errorMessage = "عملية تجميع الإحصائيات مقصورة حصرياً على حساب المالك OWNER."
            )
        }

        var batchesCommitted = 0
        var totalCommitted = 0
        var totalIgnored = 0
        var totalSkipped = 0
        var lastBatchId: String? = null

        try {
            for (iteration in 0 until MAX_BATCHES_PER_RUN) {
                val candidateIds = store.fetchPendingEventIds(MAX_EVENTS_PER_BATCH).distinct()
                if (candidateIds.isEmpty()) break

                val outcome = store.runAtomicTransaction { tx ->
                    // ================= PHASE 1: READS ONLY (Firestore Strict Invariant) =================
                    val now = clockMillis()
                    val existingLock = tx.getLeaseLock()
                    if (
                        existingLock != null &&
                        existingLock.lockOwnerDeviceId.isNotBlank() &&
                        existingLock.lockOwnerDeviceId != ownerDeviceId &&
                        existingLock.leaseExpiresAtMillis > now
                    ) {
                        return@runAtomicTransaction MicroBatchOutcome(lockContentionAborted = true)
                    }

                    val validPending = mutableListOf<VisitEventRecord>()
                    val invalidPending = mutableListOf<VisitEventRecord>()
                    var skipped = 0

                    for (eventId in candidateIds) {
                        val event = tx.getEvent(eventId)
                        if (event == null || event.state != VisitEventState.PENDING.wireValue) {
                            skipped++
                            continue
                        }
                        val parsedType = VisitTargetType.fromWire(event.targetType)
                        val parsedSource = VisitSource.fromWire(event.source)
                        val expectedTargetKey = "${event.targetType}__${event.targetId}"
                        val isTargetValid = parsedType != null &&
                            parsedSource != null &&
                            event.targetKey == expectedTargetKey &&
                            OfficialAnalyticsCatalog.isValidTarget(parsedType, event.targetId)

                        if (isTargetValid) {
                            validPending.add(event)
                        } else {
                            invalidPending.add(event)
                        }
                    }

                    if (validPending.isEmpty() && invalidPending.isEmpty()) {
                        return@runAtomicTransaction MicroBatchOutcome(skippedAlreadyProcessed = skipped)
                    }

                    val contentIncrements = LinkedHashMap<String, MutableList<VisitEventRecord>>()
                    val dailyIncrements = LinkedHashMap<String, MutableList<VisitEventRecord>>()

                    for (ev in validPending) {
                        contentIncrements.getOrPut(ev.targetKey) { mutableListOf() }.add(ev)
                        val dailyDocId = "${ev.cairoDate}__${ev.targetKey}"
                        dailyIncrements.getOrPut(dailyDocId) { mutableListOf() }.add(ev)
                    }

                    val existingContentMap = contentIncrements.keys.associateWith { key ->
                        tx.getContentStats(key)
                    }
                    val existingDailyMap = dailyIncrements.keys.associateWith { docId ->
                        tx.getDailyStats(docId)
                    }
                    val existingGlobal = tx.getGlobalSummary()

                    // ================= PHASE 2: ATOMIC WRITES ONLY =================
                    val safeNow = maxOf(
                        now,
                        existingGlobal?.lastAggregatedAtMillis ?: 0L,
                        existingContentMap.values.filterNotNull().maxOfOrNull { it.lastViewedAtMillis } ?: 0L
                    ).coerceAtLeast(1L)

                    val batchId = "batch_${safeNow}_${UUID.randomUUID().toString().replace("-", "").take(8)}"

                    // 1. تجديد قفل التنسيق الموزع داخل مرحلة الكتابة
                    tx.setLeaseLock(
                        AggregatorLeaseLock(
                            lockOwnerDeviceId = ownerDeviceId,
                            acquiredAtMillis = safeNow,
                            leaseExpiresAtMillis = safeNow + LEASE_DURATION_MILLIS
                        )
                    )

                    var batchTotalDelta = 0L
                    var batchAndroidDelta = 0L
                    var batchWebDelta = 0L

                    // 2. تحديث عدادات المحتوى التراكمية (تصاعدياً + ربط بـ lastBatchId)
                    for ((targetKey, events) in contentIncrements) {
                        val sample = events.first()
                        val targetType = VisitTargetType.fromWire(sample.targetType) ?: VisitTargetType.APP_SCREEN
                        val androidDelta = events.count { it.source == VisitSource.ANDROID_APP.wireValue }.toLong()
                        val webDelta = events.count { it.source == VisitSource.PUBLIC_WEB.wireValue }.toLong()
                        val totalDelta = androidDelta + webDelta
                        val latestTs = maxOf(events.maxOf { it.createdAtMillis }, safeNow)

                        val prev = existingContentMap[targetKey]
                        val displayName = OfficialAnalyticsCatalog.resolveDisplayName(
                            targetType = targetType,
                            targetId = sample.targetId,
                            entities = entities,
                            newsList = newsList
                        ).ifBlank { sample.targetId }.take(200)

                        tx.setContentStats(
                            ContentVisitStats(
                                targetKey = targetKey,
                                targetType = sample.targetType,
                                targetId = sample.targetId,
                                displayName = displayName,
                                totalViews = (prev?.totalViews ?: 0L) + totalDelta,
                                androidViews = (prev?.androidViews ?: 0L) + androidDelta,
                                webViews = (prev?.webViews ?: 0L) + webDelta,
                                lastViewedAtMillis = maxOf(prev?.lastViewedAtMillis ?: 0L, latestTs),
                                lastBatchId = batchId
                            )
                        )
                        batchTotalDelta += totalDelta
                        batchAndroidDelta += androidDelta
                        batchWebDelta += webDelta
                    }

                    // 3. تحديث العدادات اليومية (تصاعدياً + ربط بـ lastBatchId)
                    for ((dailyDocId, events) in dailyIncrements) {
                        val sample = events.first()
                        val androidDelta = events.count { it.source == VisitSource.ANDROID_APP.wireValue }.toLong()
                        val webDelta = events.count { it.source == VisitSource.PUBLIC_WEB.wireValue }.toLong()
                        val totalDelta = androidDelta + webDelta
                        val prev = existingDailyMap[dailyDocId]
                        tx.setDailyStats(
                            DailyVisitStats(
                                docId = dailyDocId,
                                cairoDate = sample.cairoDate,
                                targetKey = sample.targetKey,
                                targetType = sample.targetType,
                                targetId = sample.targetId,
                                totalViews = (prev?.totalViews ?: 0L) + totalDelta,
                                androidViews = (prev?.androidViews ?: 0L) + androidDelta,
                                webViews = (prev?.webViews ?: 0L) + webDelta,
                                lastBatchId = batchId
                            )
                        )
                    }

                    // 4. تحديث الملخص العام دائماً في نفس المعاملة لمطابقة getAfter() في قواعد Firestore
                    val prevTotal = existingGlobal?.totalViews ?: 0L
                    val prevAndroid = existingGlobal?.androidViews ?: 0L
                    val prevWeb = existingGlobal?.webViews ?: 0L
                    val prevBatches = existingGlobal?.totalCommittedBatches ?: 0L

                    tx.setGlobalSummary(
                        GlobalVisitSummary(
                            totalViews = prevTotal + batchTotalDelta,
                            androidViews = prevAndroid + batchAndroidDelta,
                            webViews = prevWeb + batchWebDelta,
                            lastCommittedBatchId = batchId,
                            lastAggregatedAtMillis = safeNow,
                            totalCommittedBatches = prevBatches + 1L
                        )
                    )

                    // 5. تحويل حالات الأحداث المرتبطة بهذا الإيصال
                    for (ev in validPending) {
                        tx.markEventProcessed(
                            eventId = ev.eventId,
                            newState = VisitEventState.COMMITTED,
                            processedAtMillis = safeNow,
                            batchId = batchId
                        )
                    }

                    for (ev in invalidPending) {
                        tx.markEventProcessed(
                            eventId = ev.eventId,
                            newState = VisitEventState.IGNORED_INVALID,
                            processedAtMillis = safeNow,
                            batchId = batchId
                        )
                    }

                    // 6. إنشاء إيصال الدفعة غير القابل للتعديل شاملاً قائمة الأحداث المعالَجة فعلياً
                    val allProcessedIds = (validPending + invalidPending).map { it.eventId }.distinct()
                    tx.createBatchReceipt(
                        RollupBatchReceipt(
                            batchId = batchId,
                            eventCount = allProcessedIds.size,
                            committedEventCount = validPending.size,
                            ignoredEventCount = invalidPending.size,
                            totalViewsDelta = batchTotalDelta,
                            androidViewsDelta = batchAndroidDelta,
                            webViewsDelta = batchWebDelta,
                            committedAtMillis = safeNow,
                            deviceId = ownerDeviceId,
                            processedEventIds = allProcessedIds
                        )
                    )

                    MicroBatchOutcome(
                        committedCount = validPending.size,
                        ignoredInvalidCount = invalidPending.size,
                        skippedAlreadyProcessed = skipped,
                        batchId = batchId
                    )
                }

                if (outcome.lockContentionAborted) {
                    return AggregationRunReport(
                        batchesCommitted = batchesCommitted,
                        eventsCommitted = totalCommitted,
                        eventsIgnoredInvalid = totalIgnored,
                        eventsSkippedAlreadyProcessed = totalSkipped,
                        lockContentionAborted = true,
                        lastBatchId = lastBatchId
                    )
                }

                totalCommitted += outcome.committedCount
                totalIgnored += outcome.ignoredInvalidCount
                totalSkipped += outcome.skippedAlreadyProcessed
                if (outcome.batchId != null) {
                    batchesCommitted++
                    lastBatchId = outcome.batchId
                }

                if (candidateIds.size < MAX_EVENTS_PER_BATCH) break
                if (outcome.committedCount == 0 && outcome.ignoredInvalidCount == 0) break
            }

            val purged = if (runPurgeAfterwards) {
                runVerifiedPurge(
                    isOwnerAuthenticated = true,
                    retentionDays = retentionDays
                )
            } else {
                0
            }

            return AggregationRunReport(
                batchesCommitted = batchesCommitted,
                eventsCommitted = totalCommitted,
                eventsIgnoredInvalid = totalIgnored,
                eventsSkippedAlreadyProcessed = totalSkipped,
                purgedEventsCount = purged,
                lastBatchId = lastBatchId
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            return AggregationRunReport(
                batchesCommitted = batchesCommitted,
                eventsCommitted = totalCommitted,
                eventsIgnoredInvalid = totalIgnored,
                eventsSkippedAlreadyProcessed = totalSkipped,
                lastBatchId = lastBatchId,
                errorMessage = e.message ?: "تعذر إتمام دورة التجميع الذري"
            )
        }
    }

    /**
     * المرحلة الثانية المستقلة (الحذف الآمن بعد التحقق التام):
     * لا تحذف أي حدث إطلاقاً إلا إذا:
     * 1. كان المنفذ OWNER.
     * 2. كانت حالته COMMITTED أو IGNORED_INVALID (تستحيل مع PENDING).
     * 3. مضت مدة الاحتفاظ بعد processedAtMillis.
     * 4. تم التحقق من وجود إيصال الدفعة analytics_rollup_batches/{processedByBatchId}
     *    وأن eventId مُدرج فعلياً داخل processedEventIds في هذا الإيصال.
     */
    suspend fun runVerifiedPurge(
        isOwnerAuthenticated: Boolean,
        retentionDays: Long = DEFAULT_PURGE_RETENTION_DAYS,
        limit: Int = 50
    ): Int {
        if (!isOwnerAuthenticated) return 0
        val cutoffMillis = clockMillis() - (retentionDays.coerceAtLeast(1L) * MILLIS_PER_DAY)
        val candidates = store.fetchPurgeableEvents(processedBeforeMillis = cutoffMillis, limit = limit)
        var purgedCount = 0
        for (ev in candidates) {
            val isProcessedState = ev.state == VisitEventState.COMMITTED.wireValue ||
                ev.state == VisitEventState.IGNORED_INVALID.wireValue
            val processedAt = ev.processedAtMillis
            val batchId = ev.processedByBatchId
            if (!isProcessedState || processedAt == null || processedAt >= cutoffMillis || batchId.isNullOrBlank()) {
                continue
            }
            if (!store.isEventVerifiedInBatchReceipt(batchId = batchId, eventId = ev.eventId)) {
                continue
            }
            if (store.deleteVerifiedProcessedEvent(ev.eventId)) {
                purgedCount++
            }
        }
        return purgedCount
    }
}
