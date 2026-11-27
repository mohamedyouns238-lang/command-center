package com.example.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed class DeepLinkTarget {
    data class News(val articleId: String) : DeepLinkTarget()
    data class Statement(val statementId: String) : DeepLinkTarget()
    data object Profile : DeepLinkTarget()
    data class Initiative(val initiativeId: String) : DeepLinkTarget()
    data object Home : DeepLinkTarget()
}

data class SavedImageResult(
    val success: Boolean,
    val displayPath: String = "",
    val uri: Uri? = null,
    val errorMessage: String? = null
)

/**
 * Official links, deep links, timestamp formatting, Android 10+ MediaStore persistence,
 * and FileProvider PNG/text sharing utilities for the Unified Publishing Center & Press Studio.
 */
object OfficialDeepLinks {
    const val OFFICIAL_WEB_URL = "https://egyptnownews.com"
    const val DEEP_LINK_SCHEME = "msh"
    const val DEEP_LINK_HOST = "commandcenter"

    /**
     * Strictly null unless a real, verified official Play Store / download URL is configured.
     * Never fabricate a store link.
     */
    val officialAppInstallUrl: String? = null

    fun articleDeepLink(articleId: String): String {
        val cleanId = Uri.encode(articleId.trim().ifBlank { "latest" })
        return "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST/news/$cleanId"
    }

    fun statementDeepLink(statementId: String): String {
        val cleanId = Uri.encode(statementId.trim().ifBlank { "official" })
        return "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST/statement/$cleanId"
    }

    fun profileDeepLink(): String = "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST/profile"

    fun initiativeDeepLink(initiativeId: String): String {
        val cleanId = Uri.encode(initiativeId.trim().ifBlank { "all" })
        return "$DEEP_LINK_SCHEME://$DEEP_LINK_HOST/initiative/$cleanId"
    }

    fun isValidHttpUrl(url: String?): Boolean {
        val trimmed = url?.trim().orEmpty()
        return (trimmed.startsWith("https://") || trimmed.startsWith("http://")) && trimmed.length >= 12
    }

    fun resolveQrUrl(preferredSourceUrl: String?, fallbackDeepLink: String? = null): String {
        if (isValidHttpUrl(preferredSourceUrl)) {
            return preferredSourceUrl!!.trim()
        }
        val cleanDeepLink = fallbackDeepLink?.trim().orEmpty()
        if (cleanDeepLink.startsWith("$DEEP_LINK_SCHEME://")) {
            return cleanDeepLink
        }
        return OFFICIAL_WEB_URL
    }

    fun parseDeepLink(uri: Uri?): DeepLinkTarget? {
        if (uri == null) return null
        val isCustomScheme = uri.scheme.equals(DEEP_LINK_SCHEME, ignoreCase = true) &&
            uri.host.equals(DEEP_LINK_HOST, ignoreCase = true)
        val isOfficialHttps = (uri.scheme.equals("https", ignoreCase = true) || uri.scheme.equals("http", ignoreCase = true)) &&
            (uri.host.equals("egyptnownews.com", ignoreCase = true) || uri.host.equals("www.egyptnownews.com", ignoreCase = true)) &&
            (uri.pathSegments.firstOrNull()?.equals("app", ignoreCase = true) == true)

        if (!isCustomScheme && !isOfficialHttps) return null

        val segments = if (isOfficialHttps) uri.pathSegments.drop(1) else uri.pathSegments
        val section = segments.firstOrNull()?.lowercase(Locale.US) ?: return DeepLinkTarget.Home
        val itemId = segments.getOrNull(1)?.let { Uri.decode(it) }.orEmpty()

        return when (section) {
            "news", "article" -> DeepLinkTarget.News(itemId)
            "statement", "press" -> DeepLinkTarget.Statement(itemId)
            "profile", "about", "bio" -> DeepLinkTarget.Profile
            "initiative", "entity" -> DeepLinkTarget.Initiative(itemId)
            else -> DeepLinkTarget.Home
        }
    }

    fun buildShareCaption(
        title: String,
        body: String = "",
        originalSourceUrl: String? = null,
        inAppDeepLink: String? = null,
        installUrl: String? = officialAppInstallUrl,
        includeOfficialSignature: Boolean = true,
        includeOfficialPortalUrl: Boolean = true
    ): String = buildString {
        if (title.isNotBlank()) {
            append(title.trim())
            append("\n\n")
        }
        if (body.isNotBlank()) {
            append(body.trim())
            append("\n\n")
        }
        if (includeOfficialSignature) {
            append("────────────────\n")
            append("المستشار الدكتور محمد صالح حنفي\n")
            append("مركز القيادة والتواصل وخدمة المواطنين • شبكة أخبار مصر الآن ENN\n")
        }
        if (isValidHttpUrl(originalSourceUrl)) {
            append("\nرابط الخبر / المصدر الأصلي:\n")
            append(originalSourceUrl!!.trim())
            append("\n")
        }
        if (includeOfficialPortalUrl) {
            append("\nالموقع الرسمي:\n")
            append(OFFICIAL_WEB_URL)
        }
        if (!inAppDeepLink.isNullOrBlank()) {
            append("\n\nفتح داخل التطبيق:\n")
            append(inAppDeepLink.trim())
        }
        if (isValidHttpUrl(installUrl)) {
            append("\n\nتثبيت التطبيق الرسمي:\n")
            append(installUrl!!.trim())
        }
    }.trim()
}

object PressMediaShareHelper {

    fun currentOfficialDateTimeString(nowMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        return formatter.format(Date(nowMs))
    }

    fun currentOfficialDateString(nowMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(nowMs))
    }

    fun currentOfficialTimeString(nowMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("HH:mm", Locale.US)
        return formatter.format(Date(nowMs))
    }

    fun saveBitmapToShareCache(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "msh_press_design"
    ): File {
        val imagesDir = File(context.cacheDir, "images")
        if (!imagesDir.exists()) imagesDir.mkdirs()
        val safePrefix = filePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val file = File(imagesDir, "${safePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            val ok = bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            if (!ok) {
                throw IllegalStateException("تعذر ضغط الصورة بصيغة PNG")
            }
            out.flush()
        }
        return file
    }

    fun createSharePngIntent(
        context: Context,
        pngFile: File,
        subject: String,
        caption: String
    ): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pngFile
        )
        return Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, caption)
            clipData = ClipData.newUri(context.contentResolver, subject.ifBlank { "MSH Design" }, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun sharePngWithCaption(
        context: Context,
        pngFile: File,
        subject: String,
        caption: String,
        chooserTitle: String = "مشاركة التصميم الصحفي الرسمي (PNG)"
    ) {
        val sendIntent = createSharePngIntent(context, pngFile, subject, caption)
        val chooser = Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(chooser)
    }

    fun createShareTextIntent(subject: String, text: String): Intent {
        return Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
    }

    fun shareTextOnly(
        context: Context,
        subject: String,
        text: String,
        chooserTitle: String = "مشاركة النص والرابط الرسمي"
    ) {
        val sendIntent = createShareTextIntent(subject, text)
        context.startActivity(Intent.createChooser(sendIntent, chooserTitle))
    }

    fun copyLinkToClipboard(
        context: Context,
        link: String,
        label: String = "الرابط الرسمي",
        toastMessage: String = "تم نسخ الرابط الرسمي بنجاح"
    ) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, link))
        Toast.makeText(context, toastMessage, Toast.LENGTH_SHORT).show()
    }

    /**
     * Android 10+ (API 29+) MediaStore compliant PNG saving, with legacy fallback for API < 29.
     */
    fun saveBitmapToGalleryMediaStore(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "MSH_Design"
    ): SavedImageResult {
        val safePrefix = filePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "${safePrefix}_${System.currentTimeMillis()}.png"

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/MSH_Official")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            var insertedUri: Uri? = null
            try {
                insertedUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                if (insertedUri != null) {
                    val written = resolver.openOutputStream(insertedUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    } ?: false
                    if (!written) {
                        resolver.delete(insertedUri, null, null)
                        return fallbackSaveToAppFiles(context, bitmap, fileName)
                    }
                    contentValues.clear()
                    contentValues.put(MediaStore.Images.Media.IS_PENDING, 0)
                    resolver.update(insertedUri, contentValues, null, null)
                    SavedImageResult(
                        success = true,
                        displayPath = "Pictures/MSH_Official/$fileName",
                        uri = insertedUri
                    )
                } else {
                    fallbackSaveToAppFiles(context, bitmap, fileName)
                }
            } catch (e: Exception) {
                insertedUri?.let { runCatching { resolver.delete(it, null, null) } }
                fallbackSaveToAppFiles(context, bitmap, fileName)
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
                val dir = File(picturesDir, "MSH_Official")
                if (!dir.exists()) dir.mkdirs()
                val file = File(dir, fileName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                SavedImageResult(
                    success = true,
                    displayPath = file.absolutePath,
                    uri = Uri.fromFile(file)
                )
            } catch (_: Exception) {
                fallbackSaveToAppFiles(context, bitmap, fileName)
            }
        }
    }

    private fun fallbackSaveToAppFiles(
        context: Context,
        bitmap: Bitmap,
        fileName: String
    ): SavedImageResult {
        return try {
            val outDir = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES) ?: context.filesDir, "MSH_Official")
            if (!outDir.exists()) outDir.mkdirs()
            val file = File(outDir, fileName)
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            SavedImageResult(
                success = true,
                displayPath = file.absolutePath,
                uri = Uri.fromFile(file)
            )
        } catch (e: Exception) {
            SavedImageResult(success = false, errorMessage = e.message)
        }
    }
}
