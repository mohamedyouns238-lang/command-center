package com.example.ui.util

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import com.example.R
import com.example.model.EntityCategory
import com.example.model.OfficialEntity
import java.text.NumberFormat
import java.util.Locale

/**
 * Provides the active UI language flag (`true` = English LTR, `false` = Arabic RTL)
 * across the entire Compose hierarchy.
 */
val LocalIsEnglish = staticCompositionLocalOf { false }

@Composable
fun isEnglishUi(): Boolean = LocalIsEnglish.current

fun tr(isEnglish: Boolean, ar: String, en: String): String = if (isEnglish) en else ar

/**
 * Wraps LTR tokens (reference codes like INIT-2026-0001, URLs, phone numbers, email addresses,
 * and Latin badges) in Unicode Left-To-Right Isolate (U+2066 ... U+2069) so they never invert
 * slashes, hyphens, or leading symbols inside Arabic RTL text.
 */
fun ltrIsolate(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""
    return "\u2066$trimmed\u2069"
}

/**
 * Formats course fees cleanly without exposing raw `0.0 ج.م` / `0.0 EGP` placeholders.
 */
fun formatCourseFee(fees: Double, currency: String, isEnglish: Boolean): String {
    if (fees <= 0.0) {
        return tr(isEnglish, "يُحدد عند التسجيل", "Determined upon registration")
    }
    val formattedNumber = if (fees % 1.0 == 0.0) {
        NumberFormat.getIntegerInstance(Locale.US).format(fees.toLong())
    } else {
        String.format(Locale.US, "%.2f", fees)
    }
    val localizedCurrency = when (currency.trim().uppercase(Locale.US)) {
        "EGP", "ج.م", "" -> if (isEnglish) "EGP" else "ج.م"
        "USD", "$" -> if (isEnglish) "USD" else "دولار"
        else -> currency.trim()
    }
    return ltrIsolate("$formattedNumber $localizedCurrency")
}

enum class NewsImageCategory {
    INITIATIVE_LOGO,
    ARCHIVE_PHOTO,
    DESIGN_POSTER,
    NEUTRAL_EDITORIAL
}

/**
 * Resolves approved local original archive visuals (`local://...`) for published press articles.
 * Strictly excludes personal profile avatar (`img_hanafy_avatar_formal`) and vertical personal
 * seated portrait (`img_hanafy_formal_seated`) from news card assignments.
 */
@DrawableRes
fun resolveLocalNewsDrawableRes(imageKey: String): Int? {
    val key = imageKey.trim().lowercase(Locale.US)
    if (!key.startsWith("local://")) return null
    return when (key.removePrefix("local://")) {
        "logo_entity_anfaakum" -> R.drawable.logo_entity_anfaakum
        "img_hanafy_official_desk" -> R.drawable.img_hanafy_official_desk
        "enn_fallback_news_banner" -> R.drawable.enn_fallback_news_banner
        "img_hanafy_honorary_podium" -> R.drawable.img_hanafy_honorary_podium
        else -> null
    }
}

fun classifyLocalNewsImage(imageKey: String): NewsImageCategory {
    val key = imageKey.trim().lowercase(Locale.US)
    return when {
        key.startsWith("local://logo_") -> NewsImageCategory.INITIATIVE_LOGO
        key == "local://enn_fallback_news_banner" -> NewsImageCategory.DESIGN_POSTER
        key.startsWith("local://editorial_neutral_") -> NewsImageCategory.NEUTRAL_EDITORIAL
        key.startsWith("local://") && resolveLocalNewsDrawableRes(key) != null -> NewsImageCategory.ARCHIVE_PHOTO
        else -> NewsImageCategory.NEUTRAL_EDITORIAL
    }
}

fun isNeutralEditorialNewsKey(imageKey: String): Boolean {
    return imageKey.trim().lowercase(Locale.US).startsWith("local://editorial_neutral_")
}

fun isLogoStyleNewsImage(imageKey: String): Boolean {
    return classifyLocalNewsImage(imageKey) == NewsImageCategory.INITIATIVE_LOGO
}

fun EntityCategory.localizedLabel(isEnglish: Boolean): String {
    if (!isEnglish) return labelArabic
    return when (this) {
        EntityCategory.MEDIA_NETWORK -> "Media & Press"
        EntityCategory.SYNDICATE_UNION -> "Syndicate & Union"
        EntityCategory.POLITICAL_COALITION -> "Political & National"
        EntityCategory.NATIONAL_CAMPAIGN -> "National Campaign"
        EntityCategory.COMMUNITY_INITIATIVE -> "Community Initiative"
    }
}

fun OfficialEntity.localizedName(isEnglish: Boolean): String {
    if (!isEnglish) return name
    return when (id) {
        "entity_anfaakum" -> "Anfa'akum Lil-Nas Initiative (Values & Ethics)"
        "entity_anti_corruption" -> "National Campaign Against Administrative & Financial Corruption in Egypt"
        "entity_future_leaders_2030" -> "Future Leaders Coalition – Egypt Future 2030"
        "entity_enn_network" -> "Egypt Now News Network (ENN)"
        "entity_egypt_without_cancer" -> "Egypt Without Cancer Initiative"
        "entity_egyptian_leaders_party" -> "Egyptian Leaders Party (Under Founding)"
        "entity_anti_harassment" -> "National Campaign Against Harassment & Child Abuse"
        "entity_together_for_change" -> "Together for Change Initiative"
        "entity_lessa_eldonia_bkhair" -> "Lessa El-Donia Bkhair Initiative"
        "entity_radio_rnn" -> "Radio Egypt Now (RNN)"
        "entity_media_union" -> "Egyptian Media Union (Under Founding)"
        "entity_tawazon" -> "Tawazon Initiative (Balance for Stability)"
        else -> name
    }
}

fun OfficialEntity.localizedShortName(isEnglish: Boolean): String {
    if (!isEnglish) return shortName.ifBlank { name }
    return when (id) {
        "entity_anfaakum" -> "Anfa'akum Lil-Nas"
        "entity_anti_corruption" -> "Anti-Corruption"
        "entity_future_leaders_2030" -> "Future Leaders 2030"
        "entity_enn_network" -> "ENN News Network"
        "entity_egypt_without_cancer" -> "Egypt Without Cancer"
        "entity_egyptian_leaders_party" -> "Egyptian Leaders Party"
        "entity_anti_harassment" -> "Child Protection"
        "entity_together_for_change" -> "Together for Change"
        "entity_lessa_eldonia_bkhair" -> "Lessa El-Donia Bkhair"
        "entity_radio_rnn" -> "Radio Egypt Now RNN"
        "entity_media_union" -> "Egyptian Media Union"
        "entity_tawazon" -> "Tawazon Initiative"
        else -> shortName.ifBlank { name }
    }
}

fun OfficialEntity.localizedStatus(isEnglish: Boolean): String {
    if (!isEnglish) return status
    return when {
        status.contains("تحت التأسيس") && status.contains("عضوية") -> "Under Founding • Accepting Applications"
        status.contains("تحت التأسيس") -> "Under Founding"
        status.contains("قيد التجهيز") -> "Operational Setup"
        status.contains("منصة إعلامية") -> "Active Media Platform"
        status.contains("حملة وطنية") -> "Active National Campaign"
        status.contains("ائتلاف وطني") -> "Active National Coalition"
        else -> "Active & Ongoing"
    }
}

fun OfficialEntity.localizedTagline(isEnglish: Boolean): String {
    if (!isEnglish) return tagline
    return when (id) {
        "entity_anfaakum" -> "By values we rise... by ethics we transform"
        "entity_anti_corruption" -> "Integrity, transparency, and institutional accountability"
        "entity_future_leaders_2030" -> "Together toward a stronger, more sustainable Egypt"
        "entity_enn_network" -> "Responsible professional news coverage around the clock"
        "entity_egypt_without_cancer" -> "Awareness and early detection bring hope and healing"
        "entity_egyptian_leaders_party" -> "Conscious leadership, institutional work, strong nation"
        "entity_anti_harassment" -> "Safe childhood in a conscious society protecting its youth"
        "entity_together_for_change" -> "Conscious society, sustainable development, brighter future"
        "entity_lessa_eldonia_bkhair" -> "Hope, support, solidarity, and a better life"
        "entity_radio_rnn" -> "The voice of national awareness and responsible media"
        "entity_media_union" -> "A professional umbrella empowering media cadres"
        "entity_tawazon" -> "Balance is the foundation of stability"
        else -> tagline
    }
}

fun OfficialEntity.localizedSummary(isEnglish: Boolean): String {
    if (!isEnglish) return summary
    return when (id) {
        "entity_anfaakum" -> "A comprehensive community initiative to revive positive ethics and values, strengthen family solidarity, and support youth and families in need."
        "entity_anti_corruption" -> "A national civic awareness campaign promoting integrity, administrative and financial transparency, and public awareness of sound governance."
        "entity_future_leaders_2030" -> "A national development coalition bringing together youth and community leaders to contribute positively to sustainable development and Egypt Vision 2030."
        "entity_enn_network" -> "The official news portal and media network chaired by Counselor Dr. Mohamed Saleh Hanafy, delivering professional press coverage, analyses, and public statements."
        "entity_egypt_without_cancer" -> "A humanitarian health initiative raising awareness of early cancer detection while offering moral and community support to patients and their families."
        "entity_egyptian_leaders_party" -> "A national political party project under founding focused on engaging qualified leaders and developing balanced administrative, economic, and social programs."
        "entity_anti_harassment" -> "A national awareness and protection campaign defending child safety, combating harassment and abuse, and providing preventive family guidance."
        "entity_together_for_change" -> "A national development initiative empowering youth with leadership and communication skills and encouraging organized volunteerism for sustainable growth."
        "entity_lessa_eldonia_bkhair" -> "A humanitarian solidarity initiative spreading hope and providing organized community support for vulnerable families across Egypt."
        "entity_radio_rnn" -> "The official digital radio arm complementing Egypt Now News (ENN), offering purposeful civic, talk, and awareness audio programs."
        "entity_media_union" -> "A professional media entity under founding bringing together journalists and content creators committed to the Media Code of Ethics, with a structured membership portal."
        "entity_tawazon" -> "A national and professional initiative promoting economic, psychological, and institutional balance for sustainable family and workplace stability."
        else -> summary
    }
}

fun OfficialEntity.localizedVision(isEnglish: Boolean): String {
    if (!isEnglish) return vision
    return when (id) {
        "entity_anfaakum" -> "Building a cohesive society grounded in giving, mutual respect, and sustainable humanitarian solidarity."
        "entity_anti_corruption" -> "More transparent and efficient institutions that safeguard public funds and citizens' rights."
        "entity_future_leaders_2030" -> "Preparing a conscious national leadership generation actively contributing to sustainable development."
        "entity_enn_network" -> "Delivering credible Egyptian digital journalism committed to accuracy and countering rumors with verified facts."
        "entity_egypt_without_cancer" -> "Increasing early-detection awareness and easing psychological and social burdens on patients and families."
        "entity_egyptian_leaders_party" -> "Establishing modern institutional political work built on competence, national belonging, and citizen service."
        "entity_anti_harassment" -> "Safe family, school, and community environments that protect every child's dignity and well-being."
        "entity_together_for_change" -> "Proactive youth equipped with awareness and leadership tools to create positive community impact."
        "entity_lessa_eldonia_bkhair" -> "Strengthening humanitarian solidarity and bringing reassurance and support to families most in need."
        "entity_radio_rnn" -> "A modern digital radio platform amplifying the citizen's voice with trustworthy, purposeful audio content."
        "entity_media_union" -> "Advancing professional and ethical standards for media practitioners through structured collaboration and training."
        "entity_tawazon" -> "A balanced, resilient society combining professional excellence, quality of life, and sound economic awareness."
        else -> vision
    }
}

fun OfficialEntity.localizedObjectives(isEnglish: Boolean): List<String> {
    if (!isEnglish) return objectives
    return when (id) {
        "entity_anfaakum" -> listOf(
            "Reviving positive moral values within families and Egyptian communities",
            "Supporting modest-income families and easing essential life burdens for youth",
            "Spreading a culture of cooperation and social solidarity across all segments"
        )
        "entity_anti_corruption" -> listOf(
            "Promoting integrity and transparency against administrative and financial corruption",
            "Educating citizens on official legal and oversight reporting pathways",
            "Supporting governance and digital transformation initiatives that close corruption gaps"
        )
        "entity_future_leaders_2030" -> listOf(
            "Discovering and qualifying young leaders and national competencies across governorates",
            "Developing practical proposals supporting Egypt Vision 2030 sustainable goals",
            "Encouraging constructive national dialogue and civic participation"
        )
        "entity_enn_network" -> listOf(
            "Delivering accurate field reporting, objective analyses, and timely news coverage",
            "Providing a respected platform for opinion articles, official statements, and national coverage",
            "Training young journalists in verification standards and professional editing"
        )
        "entity_egypt_without_cancer" -> listOf(
            "Launching ongoing public awareness campaigns on periodic screening and early detection",
            "Providing moral and community solidarity for cancer fighters and their families",
            "Coordinating with health and charitable institutions to facilitate access to care"
        )
        "entity_egyptian_leaders_party" -> listOf(
            "Completing legal and organizational founding procedures and specialized committees",
            "Formulating practical visions for administrative reform and community development",
            "Preparing capable civic and political cadres to represent citizens responsibly"
        )
        "entity_anti_harassment" -> listOf(
            "Raising family and educational awareness on child protection and harassment prevention",
            "Guiding citizens toward swift official reporting and protective channels",
            "Countering bullying and abuse while strengthening a culture of child rights"
        )
        "entity_together_for_change" -> listOf(
            "Equipping youth with leadership, dialogue, and community-initiative management skills",
            "Fostering responsible volunteerism and local development engagement",
            "Connecting youth talents with structured training and professional mentorship"
        )
        "entity_lessa_eldonia_bkhair" -> listOf(
            "Organizing humanitarian relief and in-kind aid convoys for families most in need",
            "Connecting donors and volunteers with verified eligible cases transparently",
            "Reinforcing hope and social compassion in addressing daily living challenges"
        )
        "entity_radio_rnn" -> listOf(
            "Launching an integrated schedule of civic, talk, and awareness radio programs",
            "Offering a structured interactive space for citizens' voices and youth initiatives",
            "Building a professional audio archive of interviews, interventions, and national forums"
        )
        "entity_media_union" -> listOf(
            "Receiving and reviewing media membership applications through the official portal",
            "Organizing specialized workshops in digital media, crisis management, and verification",
            "Upholding the Media Code of Ethics and strengthening peer collaboration"
        )
        "entity_tawazon" -> listOf(
            "Raising awareness of sound household and career resource management for stability",
            "Delivering guidance programs for leaders and professionals on work-life balance",
            "Supporting initiatives that reinforce social and economic resilience"
        )
        else -> objectives
    }
}

fun OfficialEntity.localizedScope(isEnglish: Boolean): String {
    if (!isEnglish) return beneficiariesOrScope
    return when (id) {
        "entity_anfaakum" -> "Nationwide • Governorates"
        "entity_anti_corruption" -> "Civic Awareness & Integrity Oversight"
        "entity_future_leaders_2030" -> "Youth & Leaders Across Governorates"
        "entity_enn_network" -> "News Portal & Digital Platforms"
        "entity_egypt_without_cancer" -> "Health Awareness & Humanitarian Support"
        "entity_egyptian_leaders_party" -> "National Party Project (Under Founding)"
        "entity_anti_harassment" -> "Family & Child Protection"
        "entity_together_for_change" -> "Youth & Community Leaders"
        "entity_lessa_eldonia_bkhair" -> "Direct Humanitarian Solidarity"
        "entity_radio_rnn" -> "Official Digital Radio Station"
        "entity_media_union" -> "Media Membership & Training Portal"
        "entity_tawazon" -> "Family, Career & Social Stability"
        else -> beneficiariesOrScope
    }
}
