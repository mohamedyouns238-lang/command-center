package com.example.util

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AppPreferences
import com.example.data.SampleDataProvider
import com.example.model.DailyWisdom
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DailyWisdomSelector {
    const val EGYPT_TIMEZONE_ID = "Africa/Cairo"
    private const val MILLIS_PER_DAY = 86_400_000L

    fun egyptTimeZone(): TimeZone = TimeZone.getTimeZone(EGYPT_TIMEZONE_ID)

    fun getTodayEgyptDate(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = egyptTimeZone()
        }
        return formatter.format(Date(nowMillis))
    }

    fun getEgyptDisplayDate(nowMillis: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("EEEE dd MMMM yyyy", Locale.forLanguageTag("ar-EG")).apply {
            timeZone = egyptTimeZone()
        }
        return formatter.format(Date(nowMillis))
    }

    fun getEgyptEpochDay(nowMillis: Long = System.currentTimeMillis()): Long {
        val tz = egyptTimeZone()
        val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
        val utcMidnight = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(
                cal.get(Calendar.YEAR),
                cal.get(Calendar.MONTH),
                cal.get(Calendar.DAY_OF_MONTH),
                0,
                0,
                0
            )
            set(Calendar.MILLISECOND, 0)
        }
        return utcMidnight.timeInMillis / MILLIS_PER_DAY
    }

    fun selectTodayWisdom(
        wisdomList: List<DailyWisdom>,
        todayDateEgypt: String = getTodayEgyptDate(),
        epochDayEgypt: Long = getEgyptEpochDay(),
        onlyPublished: Boolean = true
    ): DailyWisdom? {
        val pool = wisdomList
            .filter { (!onlyPublished || it.isPublished) && it.text.isNotBlank() }
        if (pool.isEmpty()) return null

        // 1. Pinned wisdom takes top priority (e.g. set by owner for today)
        val pinned = pool.filter { it.isPinnedToday }
            .sortedWith(compareByDescending<DailyWisdom> { it.updatedAt }.thenBy { it.sequenceOrder })
            .firstOrNull()
        if (pinned != null) return pinned

        // 2. Wisdom explicitly scheduled for today's Cairo date
        val scheduledForToday = pool.filter { it.scheduledDate.trim() == todayDateEgypt }
            .sortedBy { it.sequenceOrder }
            .firstOrNull()
        if (scheduledForToday != null) return scheduledForToday

        // 3. Deterministic sequential daily rotation without repeating until full cycle completes
        val sortedLibrary = pool.sortedWith(
            compareBy<DailyWisdom> { it.sequenceOrder }
                .thenBy { it.createdAt }
                .thenBy { it.id }
        )
        val rawIndex = (epochDayEgypt % sortedLibrary.size.toLong()).toInt()
        val safeIndex = if (rawIndex < 0) rawIndex + sortedLibrary.size else rawIndex
        return sortedLibrary[safeIndex]
    }

    fun computeNextCairoTriggerMillis(
        hour: Int,
        minute: Int,
        alreadyNotifiedToday: Boolean,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        val tz = egyptTimeZone()
        val target = Calendar.getInstance(tz).apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (alreadyNotifiedToday || target.timeInMillis <= nowMillis) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun formatTimeArabic(hour: Int, minute: Int): String {
        val safeH = hour.coerceIn(0, 23)
        val safeM = minute.coerceIn(0, 59)
        val period = if (safeH < 12) "صباحاً" else "مساءً"
        val hour12 = when {
            safeH == 0 -> 12
            safeH > 12 -> safeH - 12
            else -> safeH
        }
        val minStr = safeM.toString().padStart(2, '0')
        return "$hour12:$minStr $period بتوقيت مصر"
    }
}

object DailyWisdomSerializer {
    fun toJson(list: List<DailyWisdom>): String {
        val array = JSONArray()
        list.forEach { w ->
            val obj = JSONObject().apply {
                put("id", w.id)
                put("text", w.text)
                put("author", w.author)
                put("category", w.category)
                put("dailyMessage", w.dailyMessage)
                put("dailyChallenge", w.dailyChallenge)
                put("motivationalClosing", w.motivationalClosing)
                put("challengeCategory", w.challengeCategory)
                put("scheduledDate", w.scheduledDate)
                put("sequenceOrder", w.sequenceOrder)
                put("isPublished", w.isPublished)
                put("isPinnedToday", w.isPinnedToday)
                put("createdAt", w.createdAt)
                put("updatedAt", w.updatedAt)
                put("createdByUid", w.createdByUid)
            }
            array.put(obj)
        }
        return array.toString()
    }

    fun fromJson(json: String): List<DailyWisdom> {
        if (json.isBlank()) return emptyList()
        return try {
            val array = JSONArray(json)
            val parsed = buildList {
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val text = obj.optString("text", "").trim()
                    if (text.isNotBlank()) {
                        add(
                            DailyWisdom(
                                id = obj.optString("id", "wisdom_$i"),
                                text = text,
                                author = obj.optString("author", ""),
                                category = obj.optString("category", "الحكمة الإنسانية"),
                                dailyMessage = obj.optString("dailyMessage", ""),
                                dailyChallenge = obj.optString("dailyChallenge", ""),
                                motivationalClosing = obj.optString("motivationalClosing", ""),
                                challengeCategory = obj.optString("challengeCategory", ""),
                                scheduledDate = obj.optString("scheduledDate", ""),
                                sequenceOrder = obj.optInt("sequenceOrder", i + 1),
                                isPublished = obj.optBoolean("isPublished", true),
                                isPinnedToday = obj.optBoolean("isPinnedToday", false),
                                createdAt = obj.optString("createdAt", ""),
                                updatedAt = obj.optString("updatedAt", ""),
                                createdByUid = obj.optString("createdByUid", "")
                            )
                        )
                    }
                }
            }
            // Upgrade legacy pre-v2 bundled 21-item cache transparently to the full 120-item catalog
            val isLegacyBundledCache = parsed.isNotEmpty() &&
                parsed.size <= 21 &&
                parsed.all {
                    it.id.matches("^wisdom_\\d{2}$".toRegex()) &&
                        it.dailyMessage.isBlank() &&
                        it.dailyChallenge.isBlank()
                }
            if (isLegacyBundledCache) emptyList() else parsed
        } catch (e: Exception) {
            Log.w("DailyWisdomSerializer", "Failed to parse cached wisdom JSON: ${e.message}")
            emptyList()
        }
    }
}

object DailyWisdomNotificationHelper {
    const val CHANNEL_ID = "daily_wisdom_channel"
    const val NOTIFICATION_ID = 7001
    const val REQUEST_CODE_ALARM = 7002
    const val REQUEST_CODE_CONTENT = 7003
    const val EXTRA_OPEN_DESTINATION = "open_destination"
    const val DEST_DAILY_WISDOM = "DAILY_WISDOM"
    const val ACTION_DAILY_WISDOM_ALARM = "com.example.action.DAILY_WISDOM_ALARM"

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            val existing = manager.getNotificationChannel(CHANNEL_ID)
            if (existing == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    "إشعارات حكمة اليوم",
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = "إشعار يومي يتضمن حكمة اليوم ويدعوك للاطلاع على رسالتك وتحديك اليومي بتوقيت مصر"
                    enableVibration(true)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun buildAlarmPendingIntent(context: Context): PendingIntent {
        val intent = Intent(context, DailyWisdomAlarmReceiver::class.java).apply {
            action = ACTION_DAILY_WISDOM_ALARM
        }
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_ALARM,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun scheduleDailyWisdomAlarm(context: Context) {
        try {
            val prefs = AppPreferences(context)
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val pendingIntent = buildAlarmPendingIntent(context)

            if (!prefs.isWisdomNotificationsUserEnabled() || !prefs.isWisdomNotificationsAdminEnabled()) {
                alarmManager.cancel(pendingIntent)
                return
            }

            createChannel(context)

            val todayEgypt = DailyWisdomSelector.getTodayEgyptDate()
            val alreadyNotifiedToday = prefs.getLastWisdomNotifiedDate() == todayEgypt
            val triggerMillis = DailyWisdomSelector.computeNextCairoTriggerMillis(
                hour = prefs.getWisdomNotificationHour(),
                minute = prefs.getWisdomNotificationMinute(),
                alreadyNotifiedToday = alreadyNotifiedToday
            )

            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerMillis,
                pendingIntent
            )
        } catch (e: Exception) {
            Log.w("DailyWisdomNotif", "Unable to schedule daily wisdom alarm: ${e.message}")
        }
    }

    fun cancelDailyWisdomAlarm(context: Context) {
        try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            alarmManager.cancel(buildAlarmPendingIntent(context))
        } catch (e: Exception) {
            Log.w("DailyWisdomNotif", "Unable to cancel daily wisdom alarm: ${e.message}")
        }
    }

    fun getBestAvailableWisdomList(context: Context): List<DailyWisdom> {
        val prefs = AppPreferences(context)
        val cached = DailyWisdomSerializer.fromJson(prefs.getCachedWisdomListJson())
        return cached.ifEmpty { SampleDataProvider.sampleWisdomList }
    }

    fun showDailyWisdomNotificationIfEligible(
        context: Context,
        forceTestPreview: Boolean = false
    ): Boolean {
        val prefs = AppPreferences(context)
        val todayEgypt = DailyWisdomSelector.getTodayEgyptDate()

        if (!forceTestPreview) {
            if (!prefs.isWisdomNotificationsUserEnabled() || !prefs.isWisdomNotificationsAdminEnabled()) {
                return false
            }
            if (prefs.getLastWisdomNotifiedDate() == todayEgypt) {
                return false
            }
        }

        if (!hasNotificationPermission(context)) {
            return false
        }

        val pool = getBestAvailableWisdomList(context)
        val wisdom = DailyWisdomSelector.selectTodayWisdom(
            wisdomList = pool,
            todayDateEgypt = todayEgypt,
            onlyPublished = true
        ) ?: return false

        createChannel(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_DESTINATION, DEST_DAILY_WISDOM)
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            REQUEST_CODE_CONTENT,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val fullBody = buildString {
            append("«").append(wisdom.text.trim()).append("»")
            append("\n• تحدي اليوم: ").append(wisdom.effectiveDailyChallenge)
            append("\nافتح التطبيق الآن لقراءة رسالتك وتنفيذ تحديك اليومي.")
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_wisdom_notification)
            .setContentTitle("حكمة اليوم • رسالتك وتحديك بانتظارك")
            .setContentText("«${wisdom.text.trim()}» — افتح للاطلاع على تحديك اليومي")
            .setStyle(NotificationCompat.BigTextStyle().bigText(fullBody))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return false
        manager.notify(NOTIFICATION_ID, notification)

        if (!forceTestPreview) {
            prefs.setLastWisdomNotifiedDate(todayEgypt)
        }
        return true
    }
}

class DailyWisdomAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        DailyWisdomNotificationHelper.showDailyWisdomNotificationIfEligible(
            context = context,
            forceTestPreview = false
        )
        DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(context)
    }
}

class DailyWisdomBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        if (
            action == Intent.ACTION_BOOT_COMPLETED ||
            action == Intent.ACTION_MY_PACKAGE_REPLACED ||
            action == Intent.ACTION_TIMEZONE_CHANGED ||
            action == Intent.ACTION_TIME_CHANGED
        ) {
            DailyWisdomNotificationHelper.scheduleDailyWisdomAlarm(context)
        }
    }
}
