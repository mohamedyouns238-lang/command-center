package com.example.data

import com.example.model.OfficialAnalyticsCatalog
import org.json.JSONArray
import org.json.JSONObject

/**
 * واجهة حفظ محلي لحالة منع التكرار اليومي (تُنفذ عبر AppPreferences أو في الذاكرة للاختبارات).
 */
interface VisitDedupePersistence {
    fun loadDedupeJson(): String
    fun saveDedupeJson(json: String)
}

class AppPreferencesDedupePersistence(
    private val appPreferences: AppPreferences
) : VisitDedupePersistence {
    override fun loadDedupeJson(): String = appPreferences.getAnalyticsDedupeStateJson()
    override fun saveDedupeJson(json: String) = appPreferences.saveAnalyticsDedupeStateJson(json)
}

/**
 * مدير منع تكرار إرسال أحداث الزيارات من جهاز المستخدم:
 * - يمنع تكرار الإرسال عند إعادة الرسم (Recomposition) أو التحديث (Refresh) أو تدوير الشاشة (Rotation).
 * - يمنع تكرار الإرسال عند إغلاق التطبيق وإعادة فتحه في نفس اليوم بتوقيت القاهرة (Africa/Cairo).
 * - يعيد ضبط القائمة المحلية تلقائياً عند دخول يوم جديد بتوقيت القاهرة.
 *
 * ملاحظة أمنية: هذا المدير طبقة تحسين وتوفير لحصة البوابة فقط؛ ولا يولّد eventId أبداً
 * (يتم توليد eventId حصراً على خادم Cloudflare Worker باستخدام HMAC-SHA256 والملح اليومي السري).
 */
class VisitDeduplicationManager(
    private val persistence: VisitDedupePersistence,
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val lock = Any()
    private var loadedCairoDate: String = ""
    private val recordedTargetKeysToday = LinkedHashSet<String>()
    private val inFlightTargetKeys = HashSet<String>()

    /**
     * يحاول حجز فتحة إرسال لهذا الهدف في اليوم الحالي بتوقيت القاهرة.
     * يعيد true فقط إذا لم يُرسل الهدف اليوم ولم يكن قيد الإرسال حالياً.
     */
    fun tryAcquireDispatchSlot(targetKey: String): Boolean {
        val cleanKey = targetKey.trim()
        if (cleanKey.isBlank()) return false
        synchronized(lock) {
            val today = OfficialAnalyticsCatalog.formatCairoDate(clockMillis())
            ensureLoadedForDateLocked(today)
            if (recordedTargetKeysToday.contains(cleanKey) || inFlightTargetKeys.contains(cleanKey)) {
                return false
            }
            inFlightTargetKeys.add(cleanKey)
            return true
        }
    }

    /**
     * يُستدعى بعد قبول البوابة للحدث (RECORDED أو DUPLICATE) لتثبيت منع التكرار طوال اليوم.
     */
    fun markDispatchConfirmed(targetKey: String) {
        val cleanKey = targetKey.trim()
        if (cleanKey.isBlank()) return
        synchronized(lock) {
            val today = OfficialAnalyticsCatalog.formatCairoDate(clockMillis())
            ensureLoadedForDateLocked(today)
            inFlightTargetKeys.remove(cleanKey)
            if (recordedTargetKeysToday.add(cleanKey)) {
                persistLocked(today)
            }
        }
    }

    /**
     * يُستدعى إذا لم يُرسل الحدث (وضع استعداد أو انقطاع شبكة) لتحرير الفتحة دون تثبيت زائف.
     */
    fun releaseDispatchSlot(targetKey: String) {
        val cleanKey = targetKey.trim()
        if (cleanKey.isBlank()) return
        synchronized(lock) {
            inFlightTargetKeys.remove(cleanKey)
        }
    }

    fun isRecordedToday(targetKey: String): Boolean {
        synchronized(lock) {
            val today = OfficialAnalyticsCatalog.formatCairoDate(clockMillis())
            ensureLoadedForDateLocked(today)
            return recordedTargetKeysToday.contains(targetKey.trim())
        }
    }

    fun clearAll() {
        synchronized(lock) {
            loadedCairoDate = ""
            recordedTargetKeysToday.clear()
            inFlightTargetKeys.clear()
            persistence.saveDedupeJson("")
        }
    }

    private fun ensureLoadedForDateLocked(today: String) {
        if (loadedCairoDate == today) return
        recordedTargetKeysToday.clear()
        inFlightTargetKeys.clear()
        loadedCairoDate = today

        val rawJson = persistence.loadDedupeJson()
        if (rawJson.isBlank()) return
        try {
            val root = JSONObject(rawJson)
            val savedDate = root.optString("cairoDate", "")
            if (savedDate == today) {
                val arr = root.optJSONArray("keys")
                if (arr != null) {
                    for (i in 0 until arr.length()) {
                        val key = arr.optString(i, "").trim()
                        if (key.isNotBlank()) recordedTargetKeysToday.add(key)
                    }
                }
            } else {
                // يوم جديد بتوقيت القاهرة: تفريغ السجل القديم تلقائياً
                persistLocked(today)
            }
        } catch (_: Exception) {
            persistLocked(today)
        }
    }

    private fun persistLocked(today: String) {
        val root = JSONObject().apply {
            put("cairoDate", today)
            val arr = JSONArray()
            recordedTargetKeysToday.forEach { arr.put(it) }
            put("keys", arr)
        }
        persistence.saveDedupeJson(root.toString())
    }
}
