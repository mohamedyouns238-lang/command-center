package com.example.data

import android.content.Context
import android.net.Uri

class AppPreferences(context: Context) {

    private val prefs = context.getSharedPreferences("command_center_prefs", Context.MODE_PRIVATE)

    companion object {
        private const val KEY_CUSTOM_AVATAR_URI = "custom_avatar_uri"
        private const val KEY_CUSTOM_FALLBACK_IMAGE_URL = "custom_fallback_image_url"
        private const val KEY_CUSTOM_NEWS_OVERRIDES = "custom_news_overrides"
        private const val KEY_NEWS_CATEGORIES = "news_categories"
        private const val KEY_CACHED_NEWS = "cached_news_articles"
        private const val KEY_LAST_NEWS_SYNC = "last_news_sync_timestamp"
        private const val KEY_BG_MUSIC_MUTED = "bg_music_muted"
        private const val KEY_AUTH_SESSION_UID = "auth_session_uid"
        private const val KEY_AUTH_SESSION_ROLE = "auth_session_role_json"
        private const val KEY_AUTH_SESSION_VERIFIED = "auth_session_verified"
        private const val KEY_AUTH_SESSION_TIMESTAMP = "auth_session_timestamp"
        private const val KEY_WISDOM_USER_NOTIF_ENABLED = "wisdom_user_notif_enabled"
        private const val KEY_WISDOM_ADMIN_NOTIF_ENABLED = "wisdom_admin_notif_enabled"
        private const val KEY_WISDOM_NOTIF_HOUR = "wisdom_notif_hour"
        private const val KEY_WISDOM_NOTIF_MINUTE = "wisdom_notif_minute"
        private const val KEY_WISDOM_LAST_NOTIFIED_DATE = "wisdom_last_notified_date"
        private const val KEY_CACHED_WISDOM_LIST = "cached_wisdom_list_json"
        private const val KEY_CHALLENGE_COMPLETED_DATE = "wisdom_challenge_completed_date"
        private const val KEY_CHALLENGE_COMPLETED_IDS = "wisdom_challenge_completed_ids"
        private const val KEY_CHALLENGE_COMPLETED_COUNT = "wisdom_challenge_completed_count"
        private const val KEY_OFFICIAL_ENTITIES_JSON = "phase3_official_entities_json"
        private const val KEY_MEDIA_UNION_APPS_JSON = "phase3_media_union_apps_json"
        private const val KEY_PERSONAL_SOCIAL_JSON = "phase3_personal_social_json"
        private const val KEY_RADIO_CONFIG_JSON = "phase3_radio_config_json"
        private const val KEY_ANALYTICS_WORKER_BASE_URL = "analytics_worker_base_url"
        private const val KEY_ANALYTICS_DEVICE_TOKEN = "analytics_server_signed_device_token"
        private const val KEY_ANALYTICS_DEDUPE_JSON = "analytics_daily_dedupe_json"
        private const val KEY_ANALYTICS_OWNER_DEVICE_ID = "analytics_owner_device_uuid"
        private const val KEY_APP_LANGUAGE = "app_ui_language"
    }

    fun getAppLanguage(): String {
        val raw = prefs.getString(KEY_APP_LANGUAGE, "ar")?.trim()?.lowercase()
        return if (raw == "en") "en" else "ar"
    }

    fun setAppLanguage(langCode: String) {
        val normalized = if (langCode.trim().lowercase() == "en") "en" else "ar"
        prefs.edit().putString(KEY_APP_LANGUAGE, normalized).apply()
    }

    fun saveOfficialEntitiesJson(jsonString: String) {
        prefs.edit().putString(KEY_OFFICIAL_ENTITIES_JSON, jsonString).apply()
    }

    fun getOfficialEntitiesJson(): String {
        return prefs.getString(KEY_OFFICIAL_ENTITIES_JSON, "") ?: ""
    }

    fun saveMediaUnionApplicationsJson(jsonString: String) {
        prefs.edit().putString(KEY_MEDIA_UNION_APPS_JSON, jsonString).apply()
    }

    fun getMediaUnionApplicationsJson(): String {
        return prefs.getString(KEY_MEDIA_UNION_APPS_JSON, "") ?: ""
    }

    fun savePersonalSocialChannelsJson(jsonString: String) {
        prefs.edit().putString(KEY_PERSONAL_SOCIAL_JSON, jsonString).apply()
    }

    fun getPersonalSocialChannelsJson(): String {
        return prefs.getString(KEY_PERSONAL_SOCIAL_JSON, "") ?: ""
    }

    fun saveRadioStationConfigJson(jsonString: String) {
        prefs.edit().putString(KEY_RADIO_CONFIG_JSON, jsonString).apply()
    }

    fun getRadioStationConfigJson(): String {
        return prefs.getString(KEY_RADIO_CONFIG_JSON, "") ?: ""
    }

    fun isWisdomChallengeCompletedToday(todayEgyptDate: String, wisdomId: String): Boolean {
        val savedDate = prefs.getString(KEY_CHALLENGE_COMPLETED_DATE, "") ?: ""
        if (savedDate != todayEgyptDate || wisdomId.isBlank()) return false
        val savedIds = prefs.getStringSet(KEY_CHALLENGE_COMPLETED_IDS, emptySet()) ?: emptySet()
        return savedIds.contains(wisdomId)
    }

    fun markWisdomChallengeCompletedToday(todayEgyptDate: String, wisdomId: String): Boolean {
        if (todayEgyptDate.isBlank() || wisdomId.isBlank()) return false
        val savedDate = prefs.getString(KEY_CHALLENGE_COMPLETED_DATE, "") ?: ""
        val currentIds = if (savedDate == todayEgyptDate) {
            (prefs.getStringSet(KEY_CHALLENGE_COMPLETED_IDS, emptySet()) ?: emptySet()).toMutableSet()
        } else {
            mutableSetOf()
        }
        val isNewCompletion = currentIds.add(wisdomId)
        val newTotal = if (isNewCompletion) {
            prefs.getInt(KEY_CHALLENGE_COMPLETED_COUNT, 0) + 1
        } else {
            prefs.getInt(KEY_CHALLENGE_COMPLETED_COUNT, 0)
        }
        prefs.edit()
            .putString(KEY_CHALLENGE_COMPLETED_DATE, todayEgyptDate)
            .putStringSet(KEY_CHALLENGE_COMPLETED_IDS, currentIds)
            .putInt(KEY_CHALLENGE_COMPLETED_COUNT, newTotal)
            .apply()
        return isNewCompletion
    }

    fun getCompletedChallengesCount(): Int {
        return prefs.getInt(KEY_CHALLENGE_COMPLETED_COUNT, 0).coerceAtLeast(0)
    }

    fun isWisdomNotificationsUserEnabled(): Boolean {
        return prefs.getBoolean(KEY_WISDOM_USER_NOTIF_ENABLED, true)
    }

    fun setWisdomNotificationsUserEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WISDOM_USER_NOTIF_ENABLED, enabled).apply()
    }

    fun isWisdomNotificationsAdminEnabled(): Boolean {
        return prefs.getBoolean(KEY_WISDOM_ADMIN_NOTIF_ENABLED, true)
    }

    fun setWisdomNotificationsAdminEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WISDOM_ADMIN_NOTIF_ENABLED, enabled).apply()
    }

    fun getWisdomNotificationHour(): Int {
        return prefs.getInt(KEY_WISDOM_NOTIF_HOUR, 9).coerceIn(0, 23)
    }

    fun getWisdomNotificationMinute(): Int {
        return prefs.getInt(KEY_WISDOM_NOTIF_MINUTE, 0).coerceIn(0, 59)
    }

    fun setWisdomNotificationTime(hour: Int, minute: Int) {
        prefs.edit()
            .putInt(KEY_WISDOM_NOTIF_HOUR, hour.coerceIn(0, 23))
            .putInt(KEY_WISDOM_NOTIF_MINUTE, minute.coerceIn(0, 59))
            .apply()
    }

    fun getLastWisdomNotifiedDate(): String {
        return prefs.getString(KEY_WISDOM_LAST_NOTIFIED_DATE, "") ?: ""
    }

    fun setLastWisdomNotifiedDate(dateStr: String) {
        prefs.edit().putString(KEY_WISDOM_LAST_NOTIFIED_DATE, dateStr).apply()
    }

    fun saveCachedWisdomListJson(jsonString: String) {
        prefs.edit().putString(KEY_CACHED_WISDOM_LIST, jsonString).apply()
    }

    fun getCachedWisdomListJson(): String {
        return prefs.getString(KEY_CACHED_WISDOM_LIST, "") ?: ""
    }

    fun saveAuthenticatedSession(uid: String, roleJson: String) {
        prefs.edit()
            .putString(KEY_AUTH_SESSION_UID, uid)
            .putString(KEY_AUTH_SESSION_ROLE, roleJson)
            .putBoolean(KEY_AUTH_SESSION_VERIFIED, true)
            .putLong(KEY_AUTH_SESSION_TIMESTAMP, System.currentTimeMillis())
            .apply()
    }

    fun isSessionAuthenticated(): Boolean {
        return prefs.getBoolean(KEY_AUTH_SESSION_VERIFIED, false) &&
               !prefs.getString(KEY_AUTH_SESSION_UID, null).isNullOrBlank()
    }

    fun getAuthenticatedSessionUid(): String? {
        return prefs.getString(KEY_AUTH_SESSION_UID, null)
    }

    fun getAuthenticatedSessionRoleJson(): String? {
        return prefs.getString(KEY_AUTH_SESSION_ROLE, null)
    }

    fun clearAuthenticatedSession() {
        prefs.edit()
            .remove(KEY_AUTH_SESSION_UID)
            .remove(KEY_AUTH_SESSION_ROLE)
            .remove(KEY_AUTH_SESSION_VERIFIED)
            .remove(KEY_AUTH_SESSION_TIMESTAMP)
            .apply()
    }

    fun isBackgroundMusicMuted(): Boolean {
        return prefs.getBoolean(KEY_BG_MUSIC_MUTED, false)
    }

    fun setBackgroundMusicMuted(muted: Boolean) {
        prefs.edit().putBoolean(KEY_BG_MUSIC_MUTED, muted).apply()
    }

    fun saveCustomAvatarUri(uri: Uri?) {
        prefs.edit().apply {
            if (uri != null) {
                putString(KEY_CUSTOM_AVATAR_URI, uri.toString())
            } else {
                remove(KEY_CUSTOM_AVATAR_URI)
            }
            apply()
        }
    }

    fun getCustomAvatarUri(): Uri? {
        val uriStr = prefs.getString(KEY_CUSTOM_AVATAR_URI, null) ?: return null
        return try {
            Uri.parse(uriStr)
        } catch (e: Exception) {
            saveCustomAvatarUri(null)
            null
        }
    }

    fun saveCustomFallbackImageUrl(url: String?) {
        prefs.edit().apply {
            if (!url.isNullOrBlank()) {
                putString(KEY_CUSTOM_FALLBACK_IMAGE_URL, url.trim())
            } else {
                remove(KEY_CUSTOM_FALLBACK_IMAGE_URL)
            }
            apply()
        }
    }

    fun getCustomFallbackImageUrl(): String {
        return prefs.getString(KEY_CUSTOM_FALLBACK_IMAGE_URL, "") ?: ""
    }

    fun saveCustomNewsOverrides(jsonString: String) {
        prefs.edit().putString(KEY_CUSTOM_NEWS_OVERRIDES, jsonString).apply()
    }

    fun getCustomNewsOverrides(): String {
        return prefs.getString(KEY_CUSTOM_NEWS_OVERRIDES, "") ?: ""
    }

    fun saveNewsCategories(jsonString: String) {
        prefs.edit().putString(KEY_NEWS_CATEGORIES, jsonString).apply()
    }

    fun getNewsCategories(): String {
        return prefs.getString(KEY_NEWS_CATEGORIES, "") ?: ""
    }

    fun saveCachedNews(jsonString: String) {
        prefs.edit().putString(KEY_CACHED_NEWS, jsonString).apply()
    }

    fun getCachedNews(): String {
        return prefs.getString(KEY_CACHED_NEWS, "") ?: ""
    }

    fun saveLastNewsSyncTime(timeStr: String) {
        prefs.edit().putString(KEY_LAST_NEWS_SYNC, timeStr).apply()
    }

    fun getLastNewsSyncTime(): String {
        return prefs.getString(KEY_LAST_NEWS_SYNC, "") ?: ""
    }

    fun getAnalyticsWorkerBaseUrl(): String {
        return prefs.getString(KEY_ANALYTICS_WORKER_BASE_URL, "") ?: ""
    }

    fun saveAnalyticsWorkerBaseUrl(url: String) {
        prefs.edit().putString(KEY_ANALYTICS_WORKER_BASE_URL, url.trim()).apply()
    }

    fun getAnalyticsDeviceToken(): String {
        return prefs.getString(KEY_ANALYTICS_DEVICE_TOKEN, "") ?: ""
    }

    fun saveAnalyticsDeviceToken(token: String) {
        prefs.edit().putString(KEY_ANALYTICS_DEVICE_TOKEN, token.trim()).apply()
    }

    fun getAnalyticsDedupeStateJson(): String {
        return prefs.getString(KEY_ANALYTICS_DEDUPE_JSON, "") ?: ""
    }

    fun saveAnalyticsDedupeStateJson(jsonString: String) {
        prefs.edit().putString(KEY_ANALYTICS_DEDUPE_JSON, jsonString).apply()
    }

    fun getOrCreateAnalyticsOwnerDeviceId(): String {
        val existing = prefs.getString(KEY_ANALYTICS_OWNER_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = "owner_dev_" + java.util.UUID.randomUUID().toString()
        prefs.edit().putString(KEY_ANALYTICS_OWNER_DEVICE_ID, created).apply()
        return created
    }
}
