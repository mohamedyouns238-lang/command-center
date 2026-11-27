package com.example.data

import com.example.model.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * تخزين محلي منظم لبيانات المرحلة الثالثة (الكيانات الـ 12، طلبات اتحاد إعلاميين مصر،
 * الحسابات الشخصية الستة، وإعدادات إذاعة راديو مصر الآن) دون تعديل بنية Firestore السحابية
 * أو قواعد الأمان قبل الحصول على الاعتماد المستقل من المالك.
 */
object Phase3LocalStore {

    fun loadOfficialEntities(prefs: AppPreferences): List<OfficialEntity> {
        val raw = prefs.getOfficialEntitiesJson()
        if (raw.isBlank()) return OfficialEntityCatalog.entities
        return try {
            val arr = JSONArray(raw)
            val parsed = mutableListOf<OfficialEntity>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val id = obj.optString("id", "")
                val baseline = OfficialEntityCatalog.entities.find { it.id == id } ?: continue
                val objectivesArr = obj.optJSONArray("objectives")
                val objectives = if (objectivesArr != null) {
                    (0 until objectivesArr.length()).mapNotNull { idx ->
                        objectivesArr.optString(idx, "").takeIf { it.isNotBlank() }
                    }
                } else baseline.objectives

                val annArr = obj.optJSONArray("announcements")
                val announcements = if (annArr != null) {
                    (0 until annArr.length()).map { idx ->
                        val a = annArr.getJSONObject(idx)
                        EntityAnnouncement(
                            id = a.optString("id", "ann_$idx"),
                            entityId = id,
                            title = a.optString("title", ""),
                            summary = a.optString("summary", ""),
                            date = a.optString("date", ""),
                            isPinned = a.optBoolean("isPinned", false)
                        )
                    }.filter { it.title.isNotBlank() }
                } else baseline.announcements

                parsed.add(
                    baseline.copy(
                        name = obj.optString("name", baseline.name).ifBlank { baseline.name },
                        tagline = obj.optString("tagline", baseline.tagline),
                        status = obj.optString("status", baseline.status).ifBlank { baseline.status },
                        summary = obj.optString("summary", baseline.summary).ifBlank { baseline.summary },
                        vision = obj.optString("vision", baseline.vision),
                        objectives = objectives.ifEmpty { baseline.objectives },
                        beneficiariesOrScope = obj.optString("beneficiariesOrScope", baseline.beneficiariesOrScope),
                        externalUrl = obj.optString("externalUrl", baseline.externalUrl).ifBlank { baseline.externalUrl },
                        facebookUrl = obj.optString("facebookUrl", baseline.facebookUrl).ifBlank { baseline.facebookUrl },
                        isVisible = obj.optBoolean("isVisible", baseline.isVisible),
                        announcements = announcements,
                        // Enforce delegation disabled in Phase 3 regardless of stored payload
                        delegationStatus = EntityDelegationStatus.OWNER_ONLY_ACTIVE,
                        futureDelegationSlot = baseline.futureDelegationSlot.copy(isEnabled = false),
                        updatedAt = obj.optString("updatedAt", baseline.updatedAt)
                    )
                )
            }
            // Merge any catalog entities that might not exist in saved JSON yet
            val parsedById = parsed.associateBy { it.id }
            OfficialEntityCatalog.entities.map { base -> parsedById[base.id] ?: base }
                .sortedBy { it.displayOrder }
        } catch (_: Exception) {
            OfficialEntityCatalog.entities
        }
    }

    fun saveOfficialEntities(prefs: AppPreferences, entities: List<OfficialEntity>) {
        val arr = JSONArray()
        entities.sortedBy { it.displayOrder }.forEach { entity ->
            val obj = JSONObject().apply {
                put("id", entity.id)
                put("name", entity.name)
                put("tagline", entity.tagline)
                put("status", entity.status)
                put("summary", entity.summary)
                put("vision", entity.vision)
                put("beneficiariesOrScope", entity.beneficiariesOrScope)
                put("externalUrl", entity.externalUrl)
                put("facebookUrl", entity.facebookUrl)
                put("isVisible", entity.isVisible)
                put("updatedAt", entity.updatedAt)
                put("objectives", JSONArray(entity.objectives))
                val annArr = JSONArray()
                entity.announcements.forEach { ann ->
                    annArr.put(JSONObject().apply {
                        put("id", ann.id)
                        put("title", ann.title)
                        put("summary", ann.summary)
                        put("date", ann.date)
                        put("isPinned", ann.isPinned)
                    })
                }
                put("announcements", annArr)
            }
            arr.put(obj)
        }
        prefs.saveOfficialEntitiesJson(arr.toString())
    }

    fun loadMediaUnionApplications(prefs: AppPreferences): List<MediaUnionApplication> {
        val raw = prefs.getMediaUnionApplicationsJson()
        if (raw.isBlank()) return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                MediaUnionApplication(
                    id = obj.optString("id", "emu_$i"),
                    referenceCode = obj.optString("referenceCode", ""),
                    fullName = obj.optString("fullName", ""),
                    phone = obj.optString("phone", ""),
                    email = obj.optString("email", ""),
                    governorate = obj.optString("governorate", ""),
                    mediaSpecialty = obj.optString("mediaSpecialty", "الصحافة الإلكترونية"),
                    organizationOrPlatform = obj.optString("organizationOrPlatform", ""),
                    yearsOfExperience = obj.optString("yearsOfExperience", ""),
                    portfolioUrl = obj.optString("portfolioUrl", ""),
                    membershipType = obj.optString("membershipType", "عضو عامل"),
                    notes = obj.optString("notes", ""),
                    submittedAt = obj.optString("submittedAt", ""),
                    status = obj.optString("status", "قيد المراجعة لدى لجنة القيد"),
                    reviewerNotes = obj.optString("reviewerNotes", "")
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveMediaUnionApplications(prefs: AppPreferences, apps: List<MediaUnionApplication>) {
        val arr = JSONArray()
        apps.forEach { app ->
            arr.put(JSONObject().apply {
                put("id", app.id)
                put("referenceCode", app.referenceCode)
                put("fullName", app.fullName)
                put("phone", app.phone)
                put("email", app.email)
                put("governorate", app.governorate)
                put("mediaSpecialty", app.mediaSpecialty)
                put("organizationOrPlatform", app.organizationOrPlatform)
                put("yearsOfExperience", app.yearsOfExperience)
                put("portfolioUrl", app.portfolioUrl)
                put("membershipType", app.membershipType)
                put("notes", app.notes)
                put("submittedAt", app.submittedAt)
                put("status", app.status)
                put("reviewerNotes", app.reviewerNotes)
            })
        }
        prefs.saveMediaUnionApplicationsJson(arr.toString())
    }

    fun loadPersonalSocialChannels(prefs: AppPreferences): List<ContactChannel> {
        val raw = prefs.getPersonalSocialChannelsJson()
        if (raw.isBlank()) return DefaultContactData.approvedPersonalSocialChannels
        return try {
            val arr = JSONArray(raw)
            val parsed = (0 until arr.length()).mapNotNull { i ->
                val obj = arr.getJSONObject(i)
                val ch = ContactChannel(
                    id = obj.optString("id", ""),
                    channelType = obj.optString("channelType", ""),
                    sectionCategory = "PERSONAL_SOCIAL",
                    title = obj.optString("title", ""),
                    value = obj.optString("value", ""),
                    badgeText = obj.optString("badgeText", ""),
                    displayOrder = obj.optInt("displayOrder", i + 1),
                    isVisible = obj.optBoolean("isVisible", true),
                    notes = obj.optString("notes", ""),
                    updatedAt = obj.optString("updatedAt", "")
                )
                ch.takeIf { it.isApprovedPersonalSocialChannel() }
            }
            if (parsed.isEmpty()) DefaultContactData.approvedPersonalSocialChannels
            else parsed.sortedBy { it.displayOrder }
        } catch (_: Exception) {
            DefaultContactData.approvedPersonalSocialChannels
        }
    }

    fun savePersonalSocialChannels(prefs: AppPreferences, channels: List<ContactChannel>) {
        val safeChannels = channels.filter { it.isApprovedPersonalSocialChannel() }.sortedBy { it.displayOrder }
        val arr = JSONArray()
        safeChannels.forEach { ch ->
            arr.put(JSONObject().apply {
                put("id", ch.id)
                put("channelType", ch.channelType)
                put("sectionCategory", "PERSONAL_SOCIAL")
                put("title", ch.title)
                put("value", ch.value)
                put("badgeText", ch.badgeText)
                put("displayOrder", ch.displayOrder)
                put("isVisible", ch.isVisible)
                put("notes", ch.notes)
                put("updatedAt", ch.updatedAt)
            })
        }
        prefs.savePersonalSocialChannelsJson(arr.toString())
    }

    fun loadRadioStationConfig(prefs: AppPreferences): RadioStationConfig {
        val raw = prefs.getRadioStationConfigJson()
        if (raw.isBlank()) return RadioStationConfig()
        return try {
            val obj = JSONObject(raw)
            val base = RadioStationConfig()
            base.copy(
                broadcastStatus = obj.optString("broadcastStatus", base.broadcastStatus).ifBlank { base.broadcastStatus },
                isLiveStreamConfigured = obj.optBoolean("isLiveStreamConfigured", false),
                liveStreamUrl = obj.optString("liveStreamUrl", ""),
                officialNotice = obj.optString("officialNotice", base.officialNotice).ifBlank { base.officialNotice },
                updatedAt = obj.optString("updatedAt", "")
            )
        } catch (_: Exception) {
            RadioStationConfig()
        }
    }

    fun saveRadioStationConfig(prefs: AppPreferences, config: RadioStationConfig) {
        val obj = JSONObject().apply {
            put("broadcastStatus", config.broadcastStatus)
            put("isLiveStreamConfigured", config.isLiveStreamConfigured)
            put("liveStreamUrl", config.liveStreamUrl)
            put("officialNotice", config.officialNotice)
            put("updatedAt", config.updatedAt)
        }
        prefs.saveRadioStationConfigJson(obj.toString())
    }
}
