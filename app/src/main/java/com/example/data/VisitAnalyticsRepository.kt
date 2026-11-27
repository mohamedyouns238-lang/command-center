package com.example.data

import android.content.Context
import android.util.Log
import com.example.BuildConfig
import com.example.R
import com.example.model.AggregationRunReport
import com.example.model.AggregatorLeaseLock
import com.example.model.AnalyticsContentFilter
import com.example.model.AnalyticsGatewayStatus
import com.example.model.AnalyticsPeriodFilter
import com.example.model.ContentVisitStats
import com.example.model.DailyTrendPoint
import com.example.model.DailyVisitStats
import com.example.model.GlobalVisitSummary
import com.example.model.NewsArticle
import com.example.model.OfficialAnalyticsCatalog
import com.example.model.OfficialEntity
import com.example.model.OfficialEntityCatalog
import com.example.model.OwnerAnalyticsDashboardState
import com.example.model.RollupBatchReceipt
import com.example.model.VisitDispatchOutcome
import com.example.model.VisitEventRecord
import com.example.model.VisitEventState
import com.example.model.VisitSource
import com.example.model.VisitTarget
import com.example.model.VisitTargetType
import com.google.firebase.Timestamp
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Transaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * مزوّد رمز Firebase App Check للتطبيق.
 * يلتزم بالشفافية: إذا لم يُفعّل Firebase App Check في المشروع بعد، يعيد null ولا يصدر رموزاً وهمية أبداً.
 */
fun interface AnalyticsAppCheckTokenProvider {
    suspend fun fetchValidTokenOrNull(): String?
}

/**
 * مزود افتراضي يتحقق برمجياً من تهيئة Firebase App Check في وقت التشغيل دون كسر البناء
 * ودون إنتاج أي رموز تجريبية مزيفة إذا لم يكن App Check مفعّلاً.
 */
class RuntimeReflectionAppCheckTokenProvider : AnalyticsAppCheckTokenProvider {
    override suspend fun fetchValidTokenOrNull(): String? {
        return try {
            val clazz = Class.forName("com.google.firebase.appcheck.FirebaseAppCheck")
            val getInstance = clazz.getMethod("getInstance")
            val instance = getInstance.invoke(null) ?: return null
            val getTokenMethod = clazz.getMethod("getAppCheckToken", Boolean::class.javaPrimitiveType)
            val task = getTokenMethod.invoke(instance, false) as? com.google.android.gms.tasks.Task<*>
                ?: return null
            val result = task.await() ?: return null
            val tokenMethod = result.javaClass.getMethod("getToken")
            val token = tokenMethod.invoke(result) as? String
            token?.takeIf { it.count { ch -> ch == '.' } == 2 && it.length > 32 }
        } catch (_: Throwable) {
            // App Check غير مفعّل أو غير مهيأ بعد -> البقاء في وضع الاستعداد بأمان
            null
        }
    }
}

/**
 * بوابة HTTP للاتصال بـ Cloudflare Worker (تستخدم OkHttp).
 * تفصل تماماً بين تسجيل الزوار (عبر Worker فقط) وبين قراءة/تجميع المالك OWNER (عبر Firestore).
 */
interface AnalyticsGatewayClient {
    suspend fun registerDevice(workerBaseUrl: String, appCheckToken: String): String?
    suspend fun sendAndroidVisit(
        workerBaseUrl: String,
        appCheckToken: String,
        deviceToken: String,
        targetType: VisitTargetType,
        targetId: String
    ): GatewaySendResult
}

enum class GatewaySendResult {
    RECORDED,
    DUPLICATE,
    INVALID_DEVICE_TOKEN,
    UNAUTHORIZED_OR_REJECTED,
    STANDBY_UNCONFIGURED,
    NETWORK_ERROR
}

class OkHttpAnalyticsGatewayClient(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()
) : AnalyticsGatewayClient {

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    override suspend fun registerDevice(workerBaseUrl: String, appCheckToken: String): String? =
        withContext(Dispatchers.IO) {
            try {
                val base = normalizeWorkerBaseUrl(workerBaseUrl) ?: return@withContext null
                val request = Request.Builder()
                    .url("$base/v1/device/register")
                    .post("{}".toRequestBody(jsonMediaType))
                    .header("X-Firebase-AppCheck", appCheckToken)
                    .header("Accept", "application/json")
                    .build()
                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@withContext null
                    val raw = response.body?.string().orEmpty()
                    val token = JSONObject(raw).optString("deviceToken", "").trim()
                    token.takeIf { it.contains('.') && it.length >= 24 }
                }
            } catch (_: Exception) {
                null
            }
        }

    override suspend fun sendAndroidVisit(
        workerBaseUrl: String,
        appCheckToken: String,
        deviceToken: String,
        targetType: VisitTargetType,
        targetId: String
    ): GatewaySendResult = withContext(Dispatchers.IO) {
        try {
            val base = normalizeWorkerBaseUrl(workerBaseUrl) ?: return@withContext GatewaySendResult.STANDBY_UNCONFIGURED
            // لا يرسل التطبيق أبداً eventId أو source أو cairoDate — جميعها تُحسب وتُفرض على خادم Worker فقط
            val payload = JSONObject().apply {
                put("targetType", targetType.wireValue)
                put("targetId", targetId)
            }
            val request = Request.Builder()
                .url("$base/v1/collect/android")
                .post(payload.toString().toRequestBody(jsonMediaType))
                .header("X-Firebase-AppCheck", appCheckToken)
                .header("X-Device-Token", deviceToken)
                .header("Accept", "application/json")
                .build()
            httpClient.newCall(request).execute().use { response ->
                when (response.code) {
                    201 -> GatewaySendResult.RECORDED
                    200 -> GatewaySendResult.DUPLICATE
                    503 -> GatewaySendResult.STANDBY_UNCONFIGURED
                    401 -> {
                        val bodyText = response.body?.string().orEmpty()
                        if (bodyText.contains("INVALID_DEVICE_TOKEN")) {
                            GatewaySendResult.INVALID_DEVICE_TOKEN
                        } else {
                            GatewaySendResult.UNAUTHORIZED_OR_REJECTED
                        }
                    }
                    400, 403, 429 -> GatewaySendResult.UNAUTHORIZED_OR_REJECTED
                    else -> GatewaySendResult.NETWORK_ERROR
                }
            }
        } catch (_: Exception) {
            GatewaySendResult.NETWORK_ERROR
        }
    }

    companion object {
        fun normalizeWorkerBaseUrl(raw: String?): String? {
            val trimmed = raw?.trim()?.trimEnd('/') ?: return null
            if (!trimmed.startsWith("https://")) return null
            if (trimmed.length <= "https://".length + 3) return null
            if (trimmed.contains(" ") || trimmed.contains("\n")) return null
            return trimmed
        }
    }
}

/**
 * تنفيذ Firestore الحقيقي لدفتر الأحداث (يُستخدم حصراً لجلسات المالك OWNER على قاعدة البيانات المسمّاة).
 */
class FirestoreAnalyticsLedgerStore(
    private val db: FirebaseFirestore
) : AnalyticsLedgerStore {

    companion object {
        const val COL_EVENTS = "analytics_visit_events"
        const val COL_CONTENT_STATS = "analytics_content_stats"
        const val COL_DAILY_STATS = "analytics_daily_stats"
        const val COL_META = "analytics_meta"
        const val COL_BATCHES = "analytics_rollup_batches"
        const val DOC_GLOBAL_SUMMARY = "global_summary"
        const val DOC_AGGREGATOR_LOCK = "aggregator_lock"
    }

    override suspend fun fetchPendingEventIds(limit: Int): List<String> {
        // استعلام حقل مفرد (بدون orderBy) فلا يتطلب أي فهرس مركّب يدوي
        val snap = db.collection(COL_EVENTS)
            .whereEqualTo("state", VisitEventState.PENDING.wireValue)
            .limit(limit.toLong())
            .get()
            .await()
        return snap.documents.map { it.id }
    }

    override suspend fun <T> runAtomicTransaction(block: (AnalyticsTransactionScope) -> T): T {
        return db.runTransaction { tx ->
            block(FirestoreTransactionScopeAdapter(db, tx))
        }.await()
    }

    override suspend fun fetchPurgeableEvents(processedBeforeMillis: Long, limit: Int): List<VisitEventRecord> {
        // استعلام حقل مفرد على processedAt: في Firestore لا يطابق أبداً processedAt == null (أي لا يمس PENDING)
        val cutoffTs = Timestamp(Date(processedBeforeMillis))
        val snap = db.collection(COL_EVENTS)
            .whereLessThan("processedAt", cutoffTs)
            .limit(limit.toLong())
            .get()
            .await()
        return snap.documents.mapNotNull { doc ->
            val data = doc.data ?: return@mapNotNull null
            VisitEventRecord(
                eventId = doc.id,
                targetType = data["targetType"] as? String ?: "",
                targetId = data["targetId"] as? String ?: "",
                targetKey = data["targetKey"] as? String ?: "",
                source = data["source"] as? String ?: "",
                cairoDate = data["cairoDate"] as? String ?: "",
                createdAtMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
                state = data["state"] as? String ?: VisitEventState.PENDING.wireValue,
                processedAtMillis = (data["processedAt"] as? Timestamp)?.toDate()?.time,
                processedByBatchId = data["processedByBatchId"] as? String
            )
        }
    }

    override suspend fun isEventVerifiedInBatchReceipt(batchId: String, eventId: String): Boolean {
        if (batchId.isBlank() || eventId.isBlank()) return false
        val snap = db.collection(COL_BATCHES).document(batchId).get().await()
        if (!snap.exists()) return false
        val data = snap.data ?: return false
        if (data["batchId"] as? String != batchId) return false
        val processedIds = (data["processedEventIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return processedIds.contains(eventId)
    }

    override suspend fun deleteVerifiedProcessedEvent(eventId: String): Boolean {
        if (eventId.isBlank()) return false
        db.collection(COL_EVENTS).document(eventId).delete().await()
        return true
    }

    private class FirestoreTransactionScopeAdapter(
        private val db: FirebaseFirestore,
        private val tx: Transaction
    ) : AnalyticsTransactionScope {

        override fun getLeaseLock(): AggregatorLeaseLock? {
            val snap = tx.get(db.collection(COL_META).document(DOC_AGGREGATOR_LOCK))
            if (!snap.exists()) return null
            val data = snap.data ?: return null
            return AggregatorLeaseLock(
                lockOwnerDeviceId = data["lockOwnerDeviceId"] as? String ?: "",
                acquiredAtMillis = (data["acquiredAtMillis"] as? Number)?.toLong() ?: 0L,
                leaseExpiresAtMillis = (data["leaseExpiresAtMillis"] as? Number)?.toLong() ?: 0L
            )
        }

        override fun setLeaseLock(lock: AggregatorLeaseLock) {
            tx.set(
                db.collection(COL_META).document(DOC_AGGREGATOR_LOCK),
                hashMapOf(
                    "lockOwnerDeviceId" to lock.lockOwnerDeviceId,
                    "acquiredAtMillis" to lock.acquiredAtMillis,
                    "leaseExpiresAtMillis" to lock.leaseExpiresAtMillis
                )
            )
        }

        override fun getEvent(eventId: String): VisitEventRecord? {
            val snap = tx.get(db.collection(COL_EVENTS).document(eventId))
            if (!snap.exists()) return null
            val data = snap.data ?: return null
            return VisitEventRecord(
                eventId = snap.id,
                targetType = data["targetType"] as? String ?: "",
                targetId = data["targetId"] as? String ?: "",
                targetKey = data["targetKey"] as? String ?: "",
                source = data["source"] as? String ?: "",
                cairoDate = data["cairoDate"] as? String ?: "",
                createdAtMillis = (data["createdAt"] as? Timestamp)?.toDate()?.time ?: 0L,
                state = data["state"] as? String ?: VisitEventState.PENDING.wireValue,
                processedAtMillis = (data["processedAt"] as? Timestamp)?.toDate()?.time,
                processedByBatchId = data["processedByBatchId"] as? String
            )
        }

        override fun markEventProcessed(
            eventId: String,
            newState: VisitEventState,
            processedAtMillis: Long,
            batchId: String
        ) {
            tx.update(
                db.collection(COL_EVENTS).document(eventId),
                mapOf(
                    "state" to newState.wireValue,
                    "processedAt" to FieldValue.serverTimestamp(),
                    "processedByBatchId" to batchId
                )
            )
        }

        override fun getContentStats(targetKey: String): ContentVisitStats? {
            val snap = tx.get(db.collection(COL_CONTENT_STATS).document(targetKey))
            if (!snap.exists()) return null
            val data = snap.data ?: return null
            return ContentVisitStats(
                targetKey = snap.id,
                targetType = data["targetType"] as? String ?: VisitTargetType.APP_SCREEN.wireValue,
                targetId = data["targetId"] as? String ?: "",
                displayName = data["displayName"] as? String ?: "",
                totalViews = (data["totalViews"] as? Number)?.toLong() ?: 0L,
                androidViews = (data["androidViews"] as? Number)?.toLong() ?: 0L,
                webViews = (data["webViews"] as? Number)?.toLong() ?: 0L,
                lastViewedAtMillis = (data["lastViewedAtMillis"] as? Number)?.toLong() ?: 0L,
                lastBatchId = data["lastBatchId"] as? String ?: ""
            )
        }

        override fun setContentStats(stats: ContentVisitStats) {
            tx.set(
                db.collection(COL_CONTENT_STATS).document(stats.targetKey),
                hashMapOf(
                    "targetKey" to stats.targetKey,
                    "targetType" to stats.targetType,
                    "targetId" to stats.targetId,
                    "displayName" to stats.displayName,
                    "totalViews" to stats.totalViews,
                    "androidViews" to stats.androidViews,
                    "webViews" to stats.webViews,
                    "lastViewedAtMillis" to stats.lastViewedAtMillis,
                    "lastBatchId" to stats.lastBatchId
                )
            )
        }

        override fun getDailyStats(docId: String): DailyVisitStats? {
            val snap = tx.get(db.collection(COL_DAILY_STATS).document(docId))
            if (!snap.exists()) return null
            val data = snap.data ?: return null
            return DailyVisitStats(
                docId = snap.id,
                cairoDate = data["cairoDate"] as? String ?: "",
                targetKey = data["targetKey"] as? String ?: "",
                targetType = data["targetType"] as? String ?: VisitTargetType.APP_SCREEN.wireValue,
                targetId = data["targetId"] as? String ?: "",
                totalViews = (data["totalViews"] as? Number)?.toLong() ?: 0L,
                androidViews = (data["androidViews"] as? Number)?.toLong() ?: 0L,
                webViews = (data["webViews"] as? Number)?.toLong() ?: 0L,
                lastBatchId = data["lastBatchId"] as? String ?: ""
            )
        }

        override fun setDailyStats(stats: DailyVisitStats) {
            tx.set(
                db.collection(COL_DAILY_STATS).document(stats.docId),
                hashMapOf(
                    "docId" to stats.docId,
                    "cairoDate" to stats.cairoDate,
                    "targetKey" to stats.targetKey,
                    "targetType" to stats.targetType,
                    "targetId" to stats.targetId,
                    "totalViews" to stats.totalViews,
                    "androidViews" to stats.androidViews,
                    "webViews" to stats.webViews,
                    "lastBatchId" to stats.lastBatchId
                )
            )
        }

        override fun getGlobalSummary(): GlobalVisitSummary? {
            val snap = tx.get(db.collection(COL_META).document(DOC_GLOBAL_SUMMARY))
            if (!snap.exists()) return null
            val data = snap.data ?: return null
            return GlobalVisitSummary(
                totalViews = (data["totalViews"] as? Number)?.toLong() ?: 0L,
                androidViews = (data["androidViews"] as? Number)?.toLong() ?: 0L,
                webViews = (data["webViews"] as? Number)?.toLong() ?: 0L,
                lastCommittedBatchId = data["lastCommittedBatchId"] as? String ?: "",
                lastAggregatedAtMillis = (data["lastAggregatedAtMillis"] as? Number)?.toLong() ?: 0L,
                totalCommittedBatches = (data["totalCommittedBatches"] as? Number)?.toLong() ?: 0L
            )
        }

        override fun setGlobalSummary(summary: GlobalVisitSummary) {
            tx.set(
                db.collection(COL_META).document(DOC_GLOBAL_SUMMARY),
                hashMapOf(
                    "totalViews" to summary.totalViews,
                    "androidViews" to summary.androidViews,
                    "webViews" to summary.webViews,
                    "lastCommittedBatchId" to summary.lastCommittedBatchId,
                    "lastAggregatedAtMillis" to summary.lastAggregatedAtMillis,
                    "totalCommittedBatches" to summary.totalCommittedBatches
                )
            )
        }

        override fun createBatchReceipt(receipt: RollupBatchReceipt) {
            tx.set(
                db.collection(COL_BATCHES).document(receipt.batchId),
                hashMapOf(
                    "batchId" to receipt.batchId,
                    "eventCount" to receipt.eventCount,
                    "committedEventCount" to receipt.committedEventCount,
                    "ignoredEventCount" to receipt.ignoredEventCount,
                    "totalViewsDelta" to receipt.totalViewsDelta,
                    "androidViewsDelta" to receipt.androidViewsDelta,
                    "webViewsDelta" to receipt.webViewsDelta,
                    "committedAt" to FieldValue.serverTimestamp(),
                    "deviceId" to receipt.deviceId,
                    "processedEventIds" to receipt.processedEventIds
                )
            )
        }
    }
}

/**
 * المستودع الموحد لنظام عدادات الزيارات والإحصائيات:
 * - مسار الزائر (Android App): يمر حصراً عبر بوابة Cloudflare Workers Free بعد التحقق من
 *   App Check و deviceToken الموقّع خادمياً ومنع التكرار اليومي المحلي (لا يكتب أبداً في Firestore مباشرةً).
 * - مسار المالك (OWNER): يقرأ الإحصائيات ويشغّل OwnerAnalyticsAggregator الذري حصراً بعد التحقق من صلاحية OWNER.
 */
class VisitAnalyticsRepository(
    private val context: Context,
    private val appPreferences: AppPreferences,
    private val dedupeManager: VisitDeduplicationManager = VisitDeduplicationManager(
        AppPreferencesDedupePersistence(appPreferences)
    ),
    private val gatewayClient: AnalyticsGatewayClient = OkHttpAnalyticsGatewayClient(),
    private val appCheckProvider: AnalyticsAppCheckTokenProvider = RuntimeReflectionAppCheckTokenProvider(),
    private val customLedgerStore: AnalyticsLedgerStore? = null,
    private val buildConfigWorkerUrlProvider: () -> String = { BuildConfig.ANALYTICS_WORKER_BASE_URL },
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val db: FirebaseFirestore by lazy {
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    }

    private val ledgerStore: AnalyticsLedgerStore by lazy {
        customLedgerStore ?: FirestoreAnalyticsLedgerStore(db)
    }

    private val aggregator: OwnerAnalyticsAggregator by lazy {
        OwnerAnalyticsAggregator(
            store = ledgerStore,
            ownerDeviceId = appPreferences.getOrCreateAnalyticsOwnerDeviceId(),
            clockMillis = clockMillis
        )
    }

    /**
     * عنوان Cloudflare Worker قابل للضبط دون تعديل الكود:
     * يأخذ أولوية الإعداد المحفوظ للمالك في AppPreferences، ثم قيمة .env (BuildConfig.ANALYTICS_WORKER_BASE_URL).
     */
    fun resolveConfiguredWorkerBaseUrl(): String {
        val runtimeOverride = OkHttpAnalyticsGatewayClient.normalizeWorkerBaseUrl(
            appPreferences.getAnalyticsWorkerBaseUrl()
        )
        if (runtimeOverride != null) return runtimeOverride
        return OkHttpAnalyticsGatewayClient.normalizeWorkerBaseUrl(
            buildConfigWorkerUrlProvider()
        ) ?: ""
    }

    fun saveRuntimeWorkerBaseUrl(isOwnerAuthenticated: Boolean, rawUrl: String): Result<String> {
        if (!isOwnerAuthenticated) {
            return Result.failure(SecurityException("تعديل عنوان بوابة الإحصائيات مقصور على المالك OWNER فقط."))
        }
        val clean = rawUrl.trim()
        if (clean.isEmpty()) {
            appPreferences.saveAnalyticsWorkerBaseUrl("")
            appPreferences.saveAnalyticsDeviceToken("")
            return Result.success("")
        }
        val normalized = OkHttpAnalyticsGatewayClient.normalizeWorkerBaseUrl(clean)
            ?: return Result.failure(IllegalArgumentException("يجب أن يكون عنوان Cloudflare Worker رابطاً آمناً يبدأ بـ https://"))
        appPreferences.saveAnalyticsWorkerBaseUrl(normalized)
        // تصفير deviceToken السابق عند تغيير البوابة لإعادة التسجيل الموثق
        appPreferences.saveAnalyticsDeviceToken("")
        return Result.success(normalized)
    }

    suspend fun evaluateGatewayStatus(): Pair<AnalyticsGatewayStatus, Boolean> {
        val workerUrl = resolveConfiguredWorkerBaseUrl()
        val appCheckToken = appCheckProvider.fetchValidTokenOrNull()
        val hasAppCheck = !appCheckToken.isNullOrBlank()
        val status = when {
            workerUrl.isBlank() -> AnalyticsGatewayStatus.STANDBY_UNCONFIGURED
            !hasAppCheck -> AnalyticsGatewayStatus.READY_AWAITING_APP_CHECK
            else -> AnalyticsGatewayStatus.ACTIVE_CONNECTED
        }
        return status to hasAppCheck
    }

    /**
     * تسجيل زيارة صفحة/كيان/خبر من تطبيق Android فقط.
     * - يرفض أي هدف خارج القائمة المعتمدة.
     * - يمتنع عن الإرسال إذا لم تكن بوابة Worker أو App Check جاهزة (بدون قيم مزيفة وبدون كتابة مباشرة لـ Firestore).
     * - يطبق منع التكرار اليومي المحلي قبل أي طلب شبكة.
     */
    suspend fun recordAndroidVisit(target: VisitTarget): VisitDispatchOutcome {
        if (!OfficialAnalyticsCatalog.isValidTarget(target.targetType, target.targetId)) {
            return VisitDispatchOutcome.INVALID_TARGET_REJECTED
        }

        val workerUrl = resolveConfiguredWorkerBaseUrl()
        if (workerUrl.isBlank()) {
            return VisitDispatchOutcome.STANDBY_WORKER_NOT_CONFIGURED
        }

        val appCheckToken = appCheckProvider.fetchValidTokenOrNull()
        if (appCheckToken.isNullOrBlank()) {
            return VisitDispatchOutcome.STANDBY_APP_CHECK_NOT_READY
        }

        if (!dedupeManager.tryAcquireDispatchSlot(target.targetKey)) {
            return VisitDispatchOutcome.DUPLICATE_LOCAL_SKIPPED
        }

        return try {
            var deviceToken = appPreferences.getAnalyticsDeviceToken()
            if (deviceToken.isBlank()) {
                val registered = gatewayClient.registerDevice(workerUrl, appCheckToken)
                if (registered.isNullOrBlank()) {
                    dedupeManager.releaseDispatchSlot(target.targetKey)
                    return VisitDispatchOutcome.NETWORK_OR_GATEWAY_ERROR
                }
                deviceToken = registered
                appPreferences.saveAnalyticsDeviceToken(deviceToken)
            }

            var sendResult = gatewayClient.sendAndroidVisit(
                workerBaseUrl = workerUrl,
                appCheckToken = appCheckToken,
                deviceToken = deviceToken,
                targetType = target.targetType,
                targetId = target.targetId
            )

            // إذا انتهت أو تغيرت صلاحية توقيع deviceToken نعيد التسجيل مرة واحدة فقط
            if (sendResult == GatewaySendResult.INVALID_DEVICE_TOKEN) {
                appPreferences.saveAnalyticsDeviceToken("")
                val reRegistered = gatewayClient.registerDevice(workerUrl, appCheckToken)
                if (!reRegistered.isNullOrBlank()) {
                    appPreferences.saveAnalyticsDeviceToken(reRegistered)
                    sendResult = gatewayClient.sendAndroidVisit(
                        workerBaseUrl = workerUrl,
                        appCheckToken = appCheckToken,
                        deviceToken = reRegistered,
                        targetType = target.targetType,
                        targetId = target.targetId
                    )
                }
            }

            when (sendResult) {
                GatewaySendResult.RECORDED -> {
                    dedupeManager.markDispatchConfirmed(target.targetKey)
                    VisitDispatchOutcome.RECORDED
                }
                GatewaySendResult.DUPLICATE -> {
                    dedupeManager.markDispatchConfirmed(target.targetKey)
                    VisitDispatchOutcome.DUPLICATE_SERVER_SKIPPED
                }
                GatewaySendResult.STANDBY_UNCONFIGURED -> {
                    dedupeManager.releaseDispatchSlot(target.targetKey)
                    VisitDispatchOutcome.STANDBY_WORKER_NOT_CONFIGURED
                }
                GatewaySendResult.INVALID_DEVICE_TOKEN,
                GatewaySendResult.UNAUTHORIZED_OR_REJECTED,
                GatewaySendResult.NETWORK_ERROR -> {
                    dedupeManager.releaseDispatchSlot(target.targetKey)
                    VisitDispatchOutcome.NETWORK_OR_GATEWAY_ERROR
                }
            }
        } catch (ce: CancellationException) {
            dedupeManager.releaseDispatchSlot(target.targetKey)
            throw ce
        } catch (_: Exception) {
            dedupeManager.releaseDispatchSlot(target.targetKey)
            VisitDispatchOutcome.NETWORK_OR_GATEWAY_ERROR
        }
    }

    /**
     * تشغيل التجميع الذري للمالك فقط (OWNER ONLY).
     */
    suspend fun runOwnerAggregation(
        isOwnerAuthenticated: Boolean,
        entities: List<OfficialEntity> = OfficialEntityCatalog.entities,
        newsList: List<NewsArticle> = emptyList()
    ): AggregationRunReport {
        if (!isOwnerAuthenticated) {
            return AggregationRunReport(
                errorMessage = "التجميع الذري للإحصائيات مقصور على المالك OWNER فقط."
            )
        }
        return aggregator.runAggregation(
            isOwnerAuthenticated = true,
            entities = entities,
            newsList = newsList,
            runPurgeAfterwards = true
        )
    }

    /**
     * قراءة لوحة إحصائيات المالك من Firestore (مقصورة حصرياً على OWNER).
     * لا تعيد أي بيانات وهمية عند عدم نشر قواعد Firestore المقترحة بعد؛ بل توضح الحالة بصدق.
     */
    suspend fun loadOwnerDashboard(
        isOwnerAuthenticated: Boolean,
        entities: List<OfficialEntity> = OfficialEntityCatalog.entities,
        newsList: List<NewsArticle> = emptyList(),
        selectedPeriod: AnalyticsPeriodFilter = AnalyticsPeriodFilter.LAST_30_DAYS,
        selectedContentFilter: AnalyticsContentFilter = AnalyticsContentFilter.ALL
    ): Result<OwnerAnalyticsDashboardState> {
        if (!isOwnerAuthenticated) {
            return Result.failure(SecurityException("الوصول إلى إحصائيات الزيارات محصور حصرياً بحساب المالك OWNER."))
        }

        val (gatewayStatus, appCheckReady) = evaluateGatewayStatus()
        val workerUrl = resolveConfiguredWorkerBaseUrl()

        return try {
            val contentSnap = db.collection(FirestoreAnalyticsLedgerStore.COL_CONTENT_STATS).get().await()
            val dailySnap = db.collection(FirestoreAnalyticsLedgerStore.COL_DAILY_STATS).get().await()
            val summarySnap = db.collection(FirestoreAnalyticsLedgerStore.COL_META)
                .document(FirestoreAnalyticsLedgerStore.DOC_GLOBAL_SUMMARY)
                .get()
                .await()
            val pendingSnap = db.collection(FirestoreAnalyticsLedgerStore.COL_EVENTS)
                .whereEqualTo("state", VisitEventState.PENDING.wireValue)
                .limit(50)
                .get()
                .await()

            val contentList = contentSnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                val targetType = VisitTargetType.fromWire(data["targetType"] as? String) ?: VisitTargetType.APP_SCREEN
                val targetId = data["targetId"] as? String ?: ""
                val resolvedName = (data["displayName"] as? String)?.takeIf { it.isNotBlank() }
                    ?: OfficialAnalyticsCatalog.resolveDisplayName(targetType, targetId, entities, newsList)
                ContentVisitStats(
                    targetKey = doc.id,
                    targetType = targetType.wireValue,
                    targetId = targetId,
                    displayName = resolvedName,
                    totalViews = (data["totalViews"] as? Number)?.toLong() ?: 0L,
                    androidViews = (data["androidViews"] as? Number)?.toLong() ?: 0L,
                    webViews = (data["webViews"] as? Number)?.toLong() ?: 0L,
                    lastViewedAtMillis = (data["lastViewedAtMillis"] as? Number)?.toLong() ?: 0L,
                    lastBatchId = data["lastBatchId"] as? String ?: ""
                )
            }

            val dailyList = dailySnap.documents.mapNotNull { doc ->
                val data = doc.data ?: return@mapNotNull null
                DailyVisitStats(
                    docId = doc.id,
                    cairoDate = data["cairoDate"] as? String ?: "",
                    targetKey = data["targetKey"] as? String ?: "",
                    targetType = data["targetType"] as? String ?: VisitTargetType.APP_SCREEN.wireValue,
                    targetId = data["targetId"] as? String ?: "",
                    totalViews = (data["totalViews"] as? Number)?.toLong() ?: 0L,
                    androidViews = (data["androidViews"] as? Number)?.toLong() ?: 0L,
                    webViews = (data["webViews"] as? Number)?.toLong() ?: 0L,
                    lastBatchId = data["lastBatchId"] as? String ?: ""
                )
            }

            val globalSummary = if (summarySnap.exists()) {
                val data = summarySnap.data.orEmpty()
                GlobalVisitSummary(
                    totalViews = (data["totalViews"] as? Number)?.toLong() ?: 0L,
                    androidViews = (data["androidViews"] as? Number)?.toLong() ?: 0L,
                    webViews = (data["webViews"] as? Number)?.toLong() ?: 0L,
                    lastCommittedBatchId = data["lastCommittedBatchId"] as? String ?: "",
                    lastAggregatedAtMillis = (data["lastAggregatedAtMillis"] as? Number)?.toLong() ?: 0L,
                    totalCommittedBatches = (data["totalCommittedBatches"] as? Number)?.toLong() ?: 0L
                )
            } else {
                GlobalVisitSummary(
                    totalViews = contentList.sumOf { it.totalViews },
                    androidViews = contentList.sumOf { it.androidViews },
                    webViews = contentList.sumOf { it.webViews }
                )
            }

            val now = clockMillis()
            val todayDate = OfficialAnalyticsCatalog.formatCairoDate(now)
            val weekCutoff = OfficialAnalyticsCatalog.cairoDateDaysAgo(6, now)
            val monthCutoff = OfficialAnalyticsCatalog.cairoDateDaysAgo(29, now)

            val todayViews = dailyList.filter { it.cairoDate == todayDate }.sumOf { it.totalViews }
            val weekViews = dailyList.filter { it.cairoDate >= weekCutoff }.sumOf { it.totalViews }
            val monthViews = dailyList.filter { it.cairoDate >= monthCutoff }.sumOf { it.totalViews }

            val trendPoints = buildDailyTrendPoints(dailyList, selectedPeriod, selectedContentFilter, now)
            val syncTime = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date(now))

            Result.success(
                OwnerAnalyticsDashboardState(
                    isLoading = false,
                    isAggregating = false,
                    gatewayStatus = gatewayStatus,
                    configuredWorkerUrl = workerUrl,
                    isAppCheckProviderReady = appCheckReady,
                    globalSummary = globalSummary,
                    todayViews = todayViews,
                    weekViews = weekViews,
                    monthViews = monthViews,
                    contentStats = contentList.sortedByDescending { it.totalViews },
                    dailyStats = dailyList,
                    dailyTrend = trendPoints,
                    selectedPeriod = selectedPeriod,
                    selectedContentFilter = selectedContentFilter,
                    pendingEventsCount = pendingSnap.size(),
                    lastSyncTimeText = syncTime,
                    statusNotice = if (contentList.isEmpty() && pendingSnap.isEmpty) {
                        "لا توجد زيارات مسجلة بعد — بمجرد اعتماد القواعد المقترحة ونشر بوابة Cloudflare Worker ستظهر الأرقام الحقيقية هنا."
                    } else null
                )
            )
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            Log.w("VisitAnalyticsRepo", "Owner analytics cloud read unavailable before rules deployment", e)
            val notice = if (e.message?.contains("PERMISSION_DENIED", ignoreCase = true) == true) {
                "قواعد Firestore الخاصة بالإحصائيات ما زالت في الملف المقترح (firestore.analytics.proposed.rules) ولم تُنشر بعد على السحابة — البيانات المعروضة صفرية لحين اعتماد ونشر القواعد."
            } else {
                "تعذر الاتصال بسجل الإحصائيات السحابي حالياً: ${e.localizedMessage ?: "خطأ غير معروف"}"
            }
            Result.success(
                OwnerAnalyticsDashboardState(
                    isLoading = false,
                    isAggregating = false,
                    gatewayStatus = gatewayStatus,
                    configuredWorkerUrl = workerUrl,
                    isAppCheckProviderReady = appCheckReady,
                    selectedPeriod = selectedPeriod,
                    selectedContentFilter = selectedContentFilter,
                    statusNotice = notice
                )
            )
        }
    }

    companion object {
        fun buildDailyTrendPoints(
            dailyStats: List<DailyVisitStats>,
            period: AnalyticsPeriodFilter,
            contentFilter: AnalyticsContentFilter,
            nowMillis: Long = System.currentTimeMillis()
        ): List<DailyTrendPoint> {
            val cutoffDate = period.daysCount?.let { days ->
                OfficialAnalyticsCatalog.cairoDateDaysAgo((days - 1).coerceAtLeast(0), nowMillis)
            }
            val filtered = dailyStats.filter { item ->
                val matchesPeriod = cutoffDate == null || item.cairoDate >= cutoffDate
                val matchesContent = contentFilter.targetType == null ||
                    item.parsedTargetType == contentFilter.targetType
                matchesPeriod && matchesContent
            }
            return filtered
                .groupBy { it.cairoDate }
                .entries
                .sortedBy { it.key }
                .map { (date, rows) ->
                    DailyTrendPoint(
                        cairoDate = date,
                        totalViews = rows.sumOf { it.totalViews },
                        androidViews = rows.sumOf { it.androidViews },
                        webViews = rows.sumOf { it.webViews }
                    )
                }
        }

        fun computeFilteredContentStats(
            state: OwnerAnalyticsDashboardState,
            entities: List<OfficialEntity> = OfficialEntityCatalog.entities,
            newsList: List<NewsArticle> = emptyList(),
            nowMillis: Long = System.currentTimeMillis()
        ): List<ContentVisitStats> {
            val contentTypeFilter = state.selectedContentFilter.targetType
            val days = state.selectedPeriod.daysCount

            val baseList: List<ContentVisitStats> = if (days == null) {
                state.contentStats
            } else {
                val cutoff = OfficialAnalyticsCatalog.cairoDateDaysAgo((days - 1).coerceAtLeast(0), nowMillis)
                state.dailyStats
                    .filter { it.cairoDate >= cutoff }
                    .groupBy { it.targetKey }
                    .map { (targetKey, rows) ->
                        val sample = rows.first()
                        val type = sample.parsedTargetType
                        val existingName = state.contentStats.firstOrNull { it.targetKey == targetKey }?.displayName
                        ContentVisitStats(
                            targetKey = targetKey,
                            targetType = sample.targetType,
                            targetId = sample.targetId,
                            displayName = existingName?.takeIf { it.isNotBlank() }
                                ?: OfficialAnalyticsCatalog.resolveDisplayName(type, sample.targetId, entities, newsList),
                            totalViews = rows.sumOf { it.totalViews },
                            androidViews = rows.sumOf { it.androidViews },
                            webViews = rows.sumOf { it.webViews }
                        )
                    }
            }

            return baseList
                .filter { contentTypeFilter == null || it.parsedTargetType == contentTypeFilter }
                .sortedByDescending { it.totalViews }
        }

        fun buildOwnerAnalyticsCsvReport(
            state: OwnerAnalyticsDashboardState,
            entities: List<OfficialEntity> = OfficialEntityCatalog.entities,
            newsList: List<NewsArticle> = emptyList()
        ): String {
            val sb = StringBuilder()
            // UTF-8 BOM لضمان قراءة العربية بشكل سليم في Microsoft Excel
            sb.append("\uFEFF")
            sb.append("تقرير إحصائيات الزيارات والمشاهدات السري — مقتصر على المالك OWNER\n")
            sb.append("الفترة المختارة,${state.selectedPeriod.labelArabic}\n")
            sb.append("تصفية المحتوى,${state.selectedContentFilter.labelArabic}\n")
            sb.append("إجمالي الزيارات التراكمي,${state.globalSummary.totalViews}\n")
            sb.append("زيارات تطبيق Android,${state.globalSummary.androidViews}\n")
            sb.append("زيارات الويب العام,${state.globalSummary.webViews}\n")
            sb.append("زيارات اليوم,${state.todayViews}\n")
            sb.append("زيارات الأسبوع (7 أيام),${state.weekViews}\n")
            sb.append("زيارات الشهر (30 يوماً),${state.monthViews}\n\n")

            sb.append("أولاً: إحصائيات المحتوى المصفّى\n")
            sb.append("الترتيب,النوع,الاسم,المعرّف,الإجمالي,Android,الويب العام\n")
            val filteredContent = computeFilteredContentStats(state, entities, newsList)
            filteredContent.forEachIndexed { index, item ->
                val safeName = item.displayName.replace("\"", "\"\"")
                sb.append(
                    "${index + 1},\"${item.parsedTargetType.labelArabic}\",\"$safeName\",\"${item.targetId}\",${item.totalViews},${item.androidViews},${item.webViews}\n"
                )
            }

            sb.append("\nثانياً: تطور الزيارات اليومي\n")
            sb.append("التاريخ (توقيت القاهرة),الإجمالي,Android,الويب العام\n")
            state.dailyTrend.forEach { point ->
                sb.append("${point.cairoDate},${point.totalViews},${point.androidViews},${point.webViews}\n")
            }

            return sb.toString()
        }
    }
}
