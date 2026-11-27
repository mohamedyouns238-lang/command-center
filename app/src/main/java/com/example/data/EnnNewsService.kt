package com.example.data

import android.util.Log
import com.example.model.NewsArticle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

/**
 * Official client for synchronizing news articles directly from Egypt Now News Network (ENN).
 * Endpoint: https://egyptnownews.com/wp-json/wp/v2/posts?_embed=1
 */
class EnnNewsService {

    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    companion object {
        const val BASE_URL = "https://egyptnownews.com"
        const val POSTS_ENDPOINT = "https://egyptnownews.com/wp-json/wp/v2/posts?_embed=1&per_page=15"
        private const val TAG = "EnnNewsService"
    }

    /**
     * Fetches the latest published news articles from Egypt Now News.
     * Extracts full permalinks, featured media, category, author, and content.
     */
    suspend fun fetchLatestNews(): Result<List<NewsArticle>> = withContext(Dispatchers.IO) {
        try {
            val request = Request.Builder()
                .url(POSTS_ENDPOINT)
                .header("User-Agent", "ENN-Android-App/2.0")
                .header("Accept", "application/json")
                .get()
                .build()

            val response = client.newCall(request).execute()
            if (!response.isSuccessful) {
                return@withContext Result.failure(Exception("HTTP ${response.code}: ${response.message}"))
            }

            val bodyString = response.body?.string().orEmpty()
            if (bodyString.isBlank()) {
                return@withContext Result.failure(Exception("استجابة خالية من خادم شبكة أخبار مصر الآن"))
            }

            val jsonArray = JSONArray(bodyString)
            val articles = mutableListOf<NewsArticle>()

            for (i in 0 until jsonArray.length()) {
                val post = jsonArray.optJSONObject(i) ?: continue
                val article = parsePost(post)
                if (article != null) {
                    articles.add(article)
                }
            }

            if (articles.isNotEmpty()) {
                Result.success(articles)
            } else {
                Result.failure(Exception("لم يتم العثور على مقالات صالحة"))
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to fetch live ENN news: ${e.message}")
            Result.failure(e)
        }
    }

    private fun parsePost(post: JSONObject): NewsArticle? {
        return try {
            val id = post.optLong("id", 0L).toString()
            if (id == "0" || id.isBlank()) return null

            val originalUrl = post.optString("link", "").trim()
            val rawTitle = post.optJSONObject("title")?.optString("rendered", "").orEmpty()
            val cleanTitle = cleanHtml(rawTitle)
            if (cleanTitle.isBlank()) return null

            val rawExcerpt = post.optJSONObject("excerpt")?.optString("rendered", "").orEmpty()
            val cleanExcerpt = cleanHtml(rawExcerpt)

            val rawContent = post.optJSONObject("content")?.optString("rendered", "").orEmpty()
            val cleanContent = cleanHtml(rawContent)

            // Extract featured image from _embedded -> wp:featuredmedia
            var featuredImageUrl = ""
            val embedded = post.optJSONObject("_embedded")
            if (embedded != null) {
                val mediaList = embedded.optJSONArray("wp:featuredmedia")
                if (mediaList != null && mediaList.length() > 0) {
                    val firstMedia = mediaList.optJSONObject(0)
                    featuredImageUrl = firstMedia?.optString("source_url", "").orEmpty()
                }
            }

            // Fallback image extraction from raw HTML if not embedded
            if (featuredImageUrl.isBlank()) {
                val imgRegex = Regex("""<img[^>]+src=["']([^"']+)["']""", RegexOption.IGNORE_CASE)
                val match = imgRegex.find(rawContent) ?: imgRegex.find(rawExcerpt)
                if (match != null) {
                    featuredImageUrl = match.groupValues[1]
                }
            }

            // Extract Category and Urgency from _embedded -> wp:term
            var rawCategory = ""
            var isUrgentArticle = false
            if (embedded != null) {
                val terms = embedded.optJSONArray("wp:term")
                if (terms != null && terms.length() > 0) {
                    val categoryArray = terms.optJSONArray(0)
                    if (categoryArray != null && categoryArray.length() > 0) {
                        for (j in 0 until categoryArray.length()) {
                            val termObj = categoryArray.optJSONObject(j) ?: continue
                            val rawName = termObj.optString("name", "").trim()
                            val slug = termObj.optString("slug", "").trim()
                            if (slug == "fast" || rawName.contains("عاجل")) {
                                isUrgentArticle = true
                            }
                            if (rawCategory.isBlank() && rawName.isNotBlank()) {
                                rawCategory = cleanHtml(rawName)
                            }
                        }
                    }
                }
            }

            // Verify if article mentions Dr. Mohamed Saleh Hanafy
            val isMentioned = mentionsDrHanafy(cleanTitle, cleanContent)
            val archiveCategory = mapPersonalArchiveCategory(cleanTitle, cleanContent, rawCategory)

            // Format date to Arabic
            val rawDate = post.optString("date", "")
            val formattedDate = formatArabicDate(rawDate)

            NewsArticle(
                id = id,
                title = cleanTitle,
                summary = if (cleanExcerpt.isNotBlank()) cleanExcerpt else cleanContent.take(160),
                fullContent = cleanContent,
                category = archiveCategory,
                publishedDate = formattedDate,
                imageUrl = featuredImageUrl,
                originalUrl = if (originalUrl.isNotBlank() && !isBareRootUrl(originalUrl)) {
                    originalUrl
                } else {
                    ""
                },
                source = "شبكة أخبار مصر الآن ENN",
                isUrgent = isUrgentArticle,
                isDraft = false,
                readingTimeMinutes = calculateReadingTime(cleanContent),
                isVisible = isMentioned, // Only automatically visible if verified related to Dr. Hanafy
                isVerifiedPersonal = isMentioned,
                reviewStatus = if (isMentioned) "معتمد" else "مكتشف بانتظار المراجعة",
                editorNotes = if (isMentioned) "تم التحقق من ارتباط المادة بمسيرة المستشار الدكتور محمد صالح حنفي" else "مادة عامة من ENN بانتظار التدقيق"
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing post object", e)
            null
        }
    }

    private fun cleanHtml(html: String): String {
        if (html.isBlank()) return ""
        var text = html
            .replace(Regex("<style[^>]*>[\\s\\S]*?</style>"), "")
            .replace(Regex("<script[^>]*>[\\s\\S]*?</script>"), "")
            .replace(Regex("<br\\s*/?>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("</p>", RegexOption.IGNORE_CASE), "\n\n")
            .replace(Regex("</div>", RegexOption.IGNORE_CASE), "\n")
            .replace(Regex("<[^>]+>"), "")

        // Decode common HTML entities
        text = text
            .replace("&nbsp;", " ")
            .replace("&#8211;", "–")
            .replace("&#8212;", "—")
            .replace("&#8216;", "‘")
            .replace("&#8217;", "’")
            .replace("&#8220;", "“")
            .replace("&#8221;", "”")
            .replace("&#8230;", "…")
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#160;", " ")

        return text.trim().replace(Regex("\n{3,}"), "\n\n")
    }

    private fun formatArabicDate(rawIsoDate: String): String {
        if (rawIsoDate.isBlank()) return "اليوم"
        return try {
            val inFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
            val date = inFormat.parse(rawIsoDate) ?: return rawIsoDate.take(10)
            val cal = java.util.Calendar.getInstance().apply { time = date }
            val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
            val month = cal.get(java.util.Calendar.MONTH)
            val year = cal.get(java.util.Calendar.YEAR)

            val arabicMonths = arrayOf(
                "يناير", "فبراير", "مارس", "أبريل", "مايو", "يونيو",
                "يوليو", "أغسطس", "سبتمبر", "أكتوبر", "نوفمبر", "ديسمبر"
            )
            val monthName = if (month in 0..11) arabicMonths[month] else ""
            "$day $monthName $year"
        } catch (e: Exception) {
            rawIsoDate.take(10)
        }
    }

    private fun calculateReadingTime(content: String): Int {
        val wordCount = content.split(Regex("\\s+")).count { it.isNotBlank() }
        val minutes = (wordCount / 180).coerceAtLeast(1)
        return minutes.coerceAtMost(15)
    }

    /**
     * Checks if the news text mentions Dr. Mohamed Saleh Hanafy using approved name variants.
     */
    fun mentionsDrHanafy(title: String, content: String): Boolean {
        val fullText = "$title $content"
        val variants = listOf(
            "محمد صالح حنفي",
            "صالح حنفي",
            "المستشار محمد صالح",
            "المستشار الدكتور محمد صالح",
            "د. محمد صالح",
            "محمد صالح",
            "Mohamed Saleh Hanafy",
            "Dr Mohamed Saleh",
            "Mohamed Saleh"
        )
        return variants.any { fullText.contains(it, ignoreCase = true) }
    }

    /**
     * Maps an article mentioning Dr. Hanafy to one of the 8 approved personal archive categories.
     */
    fun mapPersonalArchiveCategory(title: String, content: String, rawCategory: String): String {
        val full = "$title $content $rawCategory"
        return when {
            full.contains("سيرة") || full.contains("مسيرة") || full.contains("تكريم") || full.contains("محطات") -> "السيرة والمسيرة المهنية"
            full.contains("مبادرة") || full.contains("حملة") || full.contains("أنفعكم للناس") || full.contains("لسة الدنيا بخير") || full.contains("مصر بلا سرطان") || full.contains("توازن") -> "المبادرات والحملات"
            full.contains("تصريح") || full.contains("بيان") || full.contains("أكد") || full.contains("شدد") || full.contains("موقف") -> "التصريحات والمواقف"
            full.contains("مقال") || full.contains("رأي") || full.contains("بقلم") || full.contains("خواطر") -> "المقالات والآراء"
            full.contains("لقاء") || full.contains("حوار") || full.contains("مقابلة") || full.contains("تلفزيون") || full.contains("استضافة") -> "اللقاءات والمقابلات"
            full.contains("فعالية") || full.contains("مؤتمر") || full.contains("ندوة") || full.contains("حفل") || full.contains("مشاركة") -> "الفعاليات والمشاركات"
            full.contains("إعلام") || full.contains("صحف") || full.contains("تغطية") || full.contains("مصر الآن") -> "الأخبار الإعلامية"
            else -> "أخبار أخرى مرتبطة بي"
        }
    }

    private fun isBareRootUrl(url: String): Boolean {
        val clean = url.trim().removeSuffix("/")
        return clean.equals(BASE_URL, ignoreCase = true) ||
                clean.equals("https://www.egyptnownews.com", ignoreCase = true) ||
                clean.equals("http://egyptnownews.com", ignoreCase = true) ||
                clean.equals("http://www.egyptnownews.com", ignoreCase = true)
    }
}
