package com.example.model

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * تصنيف أهداف الزيارات المعتمدة داخل تطبيق مركز القيادة والتواصل (والويب العام مستقبلاً).
 */
enum class VisitTargetType(val wireValue: String, val labelArabic: String) {
    APP_SCREEN("APP_SCREEN", "الأقسام والشاشات"),
    OFFICIAL_ENTITY("OFFICIAL_ENTITY", "الكيانات الرسمية الـ 12"),
    NEWS_POST("NEWS_POST", "الأخبار والمنشورات"),
    BIO_PROFILE("BIO_PROFILE", "السيرة المهنية");

    companion object {
        fun fromWire(raw: String?): VisitTargetType? =
            entries.firstOrNull { it.wireValue == raw }
    }
}

/**
 * مصدر الحدث الموثّق تشفيرياً من بوابة Cloudflare Worker فقط.
 * لا يُسمح للتطبيق بانتحال PUBLIC_WEB ولا للويب بانتحال ANDROID_APP.
 */
enum class VisitSource(val wireValue: String, val labelArabic: String) {
    ANDROID_APP("ANDROID_APP", "تطبيق Android"),
    PUBLIC_WEB("PUBLIC_WEB", "الويب العام (Cloudflare Pages)");

    companion object {
        fun fromWire(raw: String?): VisitSource? =
            entries.firstOrNull { it.wireValue == raw }
    }
}

/**
 * دورة حياة كل وثيقة حدث زيارة في analytics_visit_events:
 * PENDING -> COMMITTED أو IGNORED_INVALID (تُحذف فقط بعد التثبيت ووجود إيصال دفعة).
 */
enum class VisitEventState(val wireValue: String) {
    PENDING("PENDING"),
    COMMITTED("COMMITTED"),
    IGNORED_INVALID("IGNORED_INVALID");

    companion object {
        fun fromWire(raw: String?): VisitEventState =
            entries.firstOrNull { it.wireValue == raw } ?: PENDING
    }
}

enum class AnalyticsPeriodFilter(val labelArabic: String, val daysCount: Int?) {
    TODAY("اليوم", 1),
    LAST_7_DAYS("الأسبوع (7 أيام)", 7),
    LAST_30_DAYS("الشهر (30 يوماً)", 30),
    ALL_TIME("الكل", null)
}

enum class AnalyticsContentFilter(val labelArabic: String, val targetType: VisitTargetType?) {
    ALL("كل المحتوى", null),
    SECTIONS("الأقسام", VisitTargetType.APP_SCREEN),
    ENTITIES_12("الكيانات الـ 12", VisitTargetType.OFFICIAL_ENTITY),
    NEWS_POSTS("الأخبار والمنشورات", VisitTargetType.NEWS_POST),
    BIO_PROFILE("السيرة المهنية", VisitTargetType.BIO_PROFILE)
}

enum class AnalyticsGatewayStatus(val labelArabic: String) {
    STANDBY_UNCONFIGURED("وضع الاستعداد — بوابة Cloudflare Worker غير مضبوطة بعد"),
    READY_AWAITING_APP_CHECK("بوابة Worker مضبوطة — بانتظار تفعيل App Check"),
    ACTIVE_CONNECTED("جاهز ومتصل ببوابة Cloudflare Worker الموثّقة"),
    OFFLINE_OR_ERROR("تعذر الاتصال المؤقت بالبوابة")
}

data class VisitTarget(
    val targetType: VisitTargetType,
    val targetId: String,
    val displayName: String
) {
    val targetKey: String
        get() = "${targetType.wireValue}__${targetId}"
}

@Keep
@IgnoreExtraProperties
data class VisitEventRecord(
    val eventId: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val targetKey: String = "",
    val source: String = "",
    val cairoDate: String = "",
    val createdAtMillis: Long = 0L,
    val state: String = VisitEventState.PENDING.wireValue,
    val processedAtMillis: Long? = null,
    val processedByBatchId: String? = null
)

@Keep
@IgnoreExtraProperties
data class ContentVisitStats(
    val targetKey: String = "",
    val targetType: String = VisitTargetType.APP_SCREEN.wireValue,
    val targetId: String = "",
    val displayName: String = "",
    val totalViews: Long = 0L,
    val androidViews: Long = 0L,
    val webViews: Long = 0L,
    val lastViewedAtMillis: Long = 0L,
    val lastBatchId: String = ""
) {
    val parsedTargetType: VisitTargetType
        get() = VisitTargetType.fromWire(targetType) ?: VisitTargetType.APP_SCREEN
}

@Keep
@IgnoreExtraProperties
data class DailyVisitStats(
    val docId: String = "",
    val cairoDate: String = "",
    val targetKey: String = "",
    val targetType: String = VisitTargetType.APP_SCREEN.wireValue,
    val targetId: String = "",
    val totalViews: Long = 0L,
    val androidViews: Long = 0L,
    val webViews: Long = 0L,
    val lastBatchId: String = ""
) {
    val parsedTargetType: VisitTargetType
        get() = VisitTargetType.fromWire(targetType) ?: VisitTargetType.APP_SCREEN
}

@Keep
@IgnoreExtraProperties
data class GlobalVisitSummary(
    val totalViews: Long = 0L,
    val androidViews: Long = 0L,
    val webViews: Long = 0L,
    val lastCommittedBatchId: String = "",
    val lastAggregatedAtMillis: Long = 0L,
    val totalCommittedBatches: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class RollupBatchReceipt(
    val batchId: String = "",
    val eventCount: Int = 0,
    val committedEventCount: Int = 0,
    val ignoredEventCount: Int = 0,
    val totalViewsDelta: Long = 0L,
    val androidViewsDelta: Long = 0L,
    val webViewsDelta: Long = 0L,
    val committedAtMillis: Long = 0L,
    val deviceId: String = "",
    val processedEventIds: List<String> = emptyList()
)

@Keep
@IgnoreExtraProperties
data class AggregatorLeaseLock(
    val lockOwnerDeviceId: String = "",
    val acquiredAtMillis: Long = 0L,
    val leaseExpiresAtMillis: Long = 0L
)

data class DailyTrendPoint(
    val cairoDate: String,
    val totalViews: Long,
    val androidViews: Long,
    val webViews: Long
)

data class AggregationRunReport(
    val batchesCommitted: Int = 0,
    val eventsCommitted: Int = 0,
    val eventsIgnoredInvalid: Int = 0,
    val eventsSkippedAlreadyProcessed: Int = 0,
    val lockContentionAborted: Boolean = false,
    val purgedEventsCount: Int = 0,
    val lastBatchId: String? = null,
    val errorMessage: String? = null
) {
    val succeeded: Boolean get() = errorMessage == null
}

enum class VisitDispatchOutcome {
    RECORDED,
    DUPLICATE_LOCAL_SKIPPED,
    DUPLICATE_SERVER_SKIPPED,
    STANDBY_WORKER_NOT_CONFIGURED,
    STANDBY_APP_CHECK_NOT_READY,
    INVALID_TARGET_REJECTED,
    NETWORK_OR_GATEWAY_ERROR
}

data class OwnerAnalyticsDashboardState(
    val isLoading: Boolean = false,
    val isAggregating: Boolean = false,
    val gatewayStatus: AnalyticsGatewayStatus = AnalyticsGatewayStatus.STANDBY_UNCONFIGURED,
    val configuredWorkerUrl: String = "",
    val isAppCheckProviderReady: Boolean = false,
    val globalSummary: GlobalVisitSummary = GlobalVisitSummary(),
    val todayViews: Long = 0L,
    val weekViews: Long = 0L,
    val monthViews: Long = 0L,
    val contentStats: List<ContentVisitStats> = emptyList(),
    val dailyStats: List<DailyVisitStats> = emptyList(),
    val dailyTrend: List<DailyTrendPoint> = emptyList(),
    val selectedPeriod: AnalyticsPeriodFilter = AnalyticsPeriodFilter.LAST_30_DAYS,
    val selectedContentFilter: AnalyticsContentFilter = AnalyticsContentFilter.ALL,
    val pendingEventsCount: Int = 0,
    val lastAggregationReport: AggregationRunReport? = null,
    val lastSyncTimeText: String = "",
    val statusNotice: String? = null,
    val errorMessage: String? = null
)

/**
 * القائمة المرجعية الرسمية المعتمدة للتحقق من صحة أهداف الزيارات ومنع حقن أهداف وهمية.
 */
object OfficialAnalyticsCatalog {
    const val BIO_PROFILE_ID = "counselor_hanafy_official"
    private val SAFE_ID_REGEX = Regex("^[A-Za-z0-9_-]{1,120}$")

    val approvedScreenLabels: Map<String, String> = linkedMapOf(
        "PUBLIC_HOME" to "الصفحة الرئيسية",
        "ABOUT_US" to "السيرة المهنية ومن نحن",
        "PUBLIC_NEWS" to "المركز الإعلامي والأخبار",
        "PUBLIC_SERVICES" to "بوابة الخدمات والاستشارات",
        "PUBLIC_CONTACT" to "قنوات الاتصال والمقر الرسمي",
        "NATIONAL_INITIATIVES" to "منظومة الكيانات الرسمية (12)",
        "CITIZEN_TOOLS" to "أدوات المواطن والمتابعة",
        "DAILY_WISDOM" to "حكمة اليوم",
        "PRIVACY_POLICY" to "سياسة الخصوصية",
        "MEDIA_UNION_PORTAL" to "بوابة اتحاد إعلاميين مصر",
        "RADIO_EGYPT_NOW" to "إذاعة راديو مصر الآن (RNN)"
    )

    val approvedEntityIds: Set<String> = OfficialEntityCatalog.entities.map { it.id }.toSet()

    fun isValidTarget(targetType: VisitTargetType, targetId: String): Boolean {
        val cleanId = targetId.trim()
        if (!SAFE_ID_REGEX.matches(cleanId)) return false
        return when (targetType) {
            VisitTargetType.APP_SCREEN -> approvedScreenLabels.containsKey(cleanId)
            VisitTargetType.OFFICIAL_ENTITY -> approvedEntityIds.contains(cleanId)
            VisitTargetType.BIO_PROFILE -> cleanId == BIO_PROFILE_ID
            VisitTargetType.NEWS_POST -> true
        }
    }

    fun isValidTargetKey(targetTypeRaw: String, targetId: String): Boolean {
        val parsed = VisitTargetType.fromWire(targetTypeRaw) ?: return false
        return isValidTarget(parsed, targetId)
    }

    fun resolveDisplayName(
        targetType: VisitTargetType,
        targetId: String,
        entities: List<OfficialEntity> = OfficialEntityCatalog.entities,
        newsList: List<NewsArticle> = emptyList()
    ): String {
        return when (targetType) {
            VisitTargetType.APP_SCREEN -> approvedScreenLabels[targetId] ?: targetId
            VisitTargetType.OFFICIAL_ENTITY -> entities.firstOrNull { it.id == targetId }?.let {
                it.shortName.ifBlank { it.name }
            } ?: targetId
            VisitTargetType.BIO_PROFILE -> "الملف المهني الرسمي — المستشار د. محمد صالح حنفي"
            VisitTargetType.NEWS_POST -> newsList.firstOrNull { it.id == targetId }?.title ?: "خبر / بيان ($targetId)"
        }
    }

    fun formatCairoDate(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        formatter.timeZone = TimeZone.getTimeZone("Africa/Cairo")
        return formatter.format(Date(nowMillis))
    }

    fun cairoDateDaysAgo(daysAgo: Int, nowMillis: Long = System.currentTimeMillis()): String {
        val targetMillis = nowMillis - daysAgo.toLong() * 24L * 60L * 60L * 1000L
        return formatCairoDate(targetMillis)
    }
}
