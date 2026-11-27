package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import java.util.UUID

/**
 * Validated metadata for a locally selected file prior to upload.
 */
data class SelectedLocalAttachment(
    val uri: Uri,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long
) {
    val isImage: Boolean
        get() = mimeType.startsWith("image/", ignoreCase = true)

    val formattedSize: String
        get() = when {
            sizeBytes >= 1024 * 1024 -> String.format("%.2f م.ب", sizeBytes / (1024.0 * 1024.0))
            sizeBytes >= 1024 -> String.format("%.1f ك.ب", sizeBytes / 1024.0)
            else -> "$sizeBytes بايت"
        }
}

sealed class AttachmentValidationResult {
    data class Valid(val attachment: SelectedLocalAttachment) : AttachmentValidationResult()
    data class Invalid(val errorMessageArabic: String) : AttachmentValidationResult()
}

/**
 * Handles MIME/size validation and real Firebase Storage uploads with progress callbacks
 * for Citizen Complaint attachments (max 3 files) and News Publishing featured images.
 */
object StorageUploadManager {

    const val MAX_COMPLAINT_ATTACHMENTS = 3
    const val MAX_IMAGE_SIZE_BYTES = 5L * 1024L * 1024L // 5 MB
    const val MAX_COMPLAINT_FILE_SIZE_BYTES = 8L * 1024L * 1024L // 8 MB

    val ALLOWED_IMAGE_MIME_TYPES = setOf(
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp"
    )

    val ALLOWED_COMPLAINT_MIME_TYPES = ALLOWED_IMAGE_MIME_TYPES + setOf(
        "application/pdf",
        "application/msword",
        "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    )

    /**
     * Pure validation helper (easily testable in JVM/Robolectric unit tests).
     */
    fun validateAttachmentMetadata(
        fileName: String,
        mimeType: String?,
        sizeBytes: Long,
        imagesOnly: Boolean
    ): String? {
        val normalizedMime = mimeType?.trim()?.lowercase().orEmpty()
        val allowedSet = if (imagesOnly) ALLOWED_IMAGE_MIME_TYPES else ALLOWED_COMPLAINT_MIME_TYPES
        val maxBytes = if (imagesOnly) MAX_IMAGE_SIZE_BYTES else MAX_COMPLAINT_FILE_SIZE_BYTES
        val maxMb = maxBytes / (1024L * 1024L)

        if (normalizedMime.isBlank() || normalizedMime !in allowedSet) {
            return if (imagesOnly) {
                "صيغة الصورة غير مدعومة ($fileName). الصيغ المسموحة: JPG أو PNG أو WEBP."
            } else {
                "نوع الملف غير مدعوم ($fileName). المسموح: صور (JPG/PNG/WEBP) أو مستندات (PDF/DOC/DOCX)."
            }
        }
        if (sizeBytes <= 0L) {
            return "تعذر قراءة حجم الملف ($fileName) أو أن الملف فارغ."
        }
        if (sizeBytes > maxBytes) {
            return "حجم الملف ($fileName) يتجاوز الحد الأقصى المسموح ($maxMb ميجابايت)."
        }
        return null
    }

    /**
     * Inspects a picked content:// Uri via ContentResolver without requesting broad storage permissions.
     */
    fun inspectAndValidateUri(
        context: Context,
        uri: Uri,
        imagesOnly: Boolean
    ): AttachmentValidationResult {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(uri) ?: ""
        var fileName = "attachment_${System.currentTimeMillis()}"
        var sizeBytes = -1L

        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                        if (nameIdx >= 0) {
                            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { fileName = it }
                        }
                        if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                            sizeBytes = cursor.getLong(sizeIdx)
                        }
                    }
                }
        }

        if (sizeBytes <= 0L) {
            runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { afd ->
                    if (afd.length > 0L) sizeBytes = afd.length
                }
            }
        }

        if (sizeBytes <= 0L) {
            runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    sizeBytes = stream.readBytes().size.toLong()
                }
            }
        }

        val inferredMime = mimeType.ifBlank { inferMimeFromFileName(fileName) }
        val validationError = validateAttachmentMetadata(
            fileName = fileName,
            mimeType = inferredMime,
            sizeBytes = sizeBytes,
            imagesOnly = imagesOnly
        )
        return if (validationError != null) {
            AttachmentValidationResult.Invalid(validationError)
        } else {
            AttachmentValidationResult.Valid(
                SelectedLocalAttachment(
                    uri = uri,
                    fileName = fileName,
                    mimeType = inferredMime,
                    sizeBytes = sizeBytes
                )
            )
        }
    }

    private fun inferMimeFromFileName(fileName: String): String {
        val lower = fileName.lowercase()
        return when {
            lower.endsWith(".jpg") || lower.endsWith(".jpeg") -> "image/jpeg"
            lower.endsWith(".png") -> "image/png"
            lower.endsWith(".webp") -> "image/webp"
            lower.endsWith(".pdf") -> "application/pdf"
            lower.endsWith(".doc") -> "application/msword"
            lower.endsWith(".docx") -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
            else -> ""
        }
    }

    private fun sanitizeFileName(name: String): String {
        val safe = name.replace(Regex("[^A-Za-z0-9._-]"), "_").take(80)
        return safe.ifBlank { "file_${UUID.randomUUID().toString().take(8)}" }
    }

    /**
     * Resolves a validated HTTPS base URL for the Cloudflare Storage Gateway (msh-storage-gateway).
     * Never reads or embeds any Backblaze B2 credentials inside the Android app.
     */
    fun resolveConfiguredStorageGatewayBaseUrl(rawUrl: String = com.example.BuildConfig.STORAGE_WORKER_BASE_URL): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (trimmed.isBlank() || trimmed.equals("UNCONFIGURED", ignoreCase = true)) return null
        if (!trimmed.startsWith("https://", ignoreCase = true)) return null
        return trimmed
    }

    /**
     * Maps internal app folder names to the strict allowlisted folders in msh-storage-gateway.
     */
    fun normalizeGatewayFolder(folder: String): String {
        val lower = folder.trim().lowercase()
        return when {
            lower.contains("complaint") -> "complaints"
            lower.contains("membership") -> "membership_docs"
            lower.contains("news_submission") || lower.contains("submission") -> "news_submissions"
            lower.contains("news") || lower.contains("article") -> "news_images"
            lower == "releases" -> "releases"
            else -> "complaints"
        }
    }

    /**
     * Primary production upload entry point for Android screens/ViewModel.
     * Routes directly to the configured Cloudflare Storage Gateway (msh-storage-gateway -> Backblaze B2)
     * using the signed-in Firebase user's ID Token, without embedding any Backblaze credentials in the APK.
     */
    suspend fun uploadAttachmentAuto(
        context: Context,
        folder: String,
        entityId: String,
        attachment: SelectedLocalAttachment,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        val gatewayUrl = resolveConfiguredStorageGatewayBaseUrl()
            ?: return Result.failure(
                IllegalStateException("بوابة التخزين السحابي (STORAGE_WORKER_BASE_URL) غير مضبوطة.")
            )
        val currentUser = runCatching { com.google.firebase.auth.FirebaseAuth.getInstance().currentUser }.getOrNull()
            ?: return Result.failure(
                IllegalStateException("يتطلب رفع المرفقات تسجيل الدخول بحساب موثق لحماية التخزين السحابي.")
            )
        val idToken = runCatching { currentUser.getIdToken(false).await().token }.getOrNull().orEmpty()
        if (idToken.isBlank()) {
            return Result.failure(
                IllegalStateException("تعذر الحصول على رمز مصادقة Firebase صالح لرفع الملف.")
            )
        }
        return uploadViaStorageGateway(
            context = context,
            gatewayBaseUrl = gatewayUrl,
            folder = folder,
            entityId = entityId,
            attachment = attachment,
            firebaseIdToken = idToken,
            onProgress = onProgress
        )
    }

    /**
     * Uploads a validated attachment through the hardened Cloudflare Worker storage gateway
     * (msh-storage-gateway) backed by private Backblaze B2 bucket msh-command-center-vault-2026.
     * Authentication uses the signed-in user's Firebase ID token; ZERO Backblaze secrets exist in APK.
     */
    suspend fun uploadViaStorageGateway(
        context: Context,
        gatewayBaseUrl: String,
        folder: String,
        entityId: String,
        attachment: SelectedLocalAttachment,
        firebaseIdToken: String,
        onProgress: (Float) -> Unit = {},
        allowLocalhostForTest: Boolean = false
    ): Result<String> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val baseUrl = resolveGatewayUrlInternal(gatewayBaseUrl, allowLocalhostForTest)
                ?: return@withContext Result.failure(
                    IllegalStateException("بوابة التخزين السحابي (msh-storage-gateway) غير مفعلة أو غير صالحة.")
                )
            if (firebaseIdToken.isBlank()) {
                return@withContext Result.failure(
                    IllegalStateException("يتطلب رفع المرفقات عبر بوابة التخزين تسجيل دخول موثق.")
                )
            }
            val bytes = context.contentResolver.openInputStream(attachment.uri)?.use { it.readBytes() }
                ?: return@withContext Result.failure(
                    IllegalStateException("تعذر قراءة بيانات الملف المحدد (${attachment.fileName}).")
                )
            if (bytes.isEmpty()) {
                return@withContext Result.failure(
                    IllegalStateException("الملف المحدد فارغ ولا يمكن رفعه.")
                )
            }
            onProgress(0.25f)

            val client = buildGatewayHttpClient()
            val mediaType = attachment.mimeType.toMediaTypeOrNull()
                ?: "application/octet-stream".toMediaTypeOrNull()
            val requestBody = bytes.toRequestBody(mediaType)
            val normalizedFolder = normalizeGatewayFolder(folder)
            val safeName = sanitizeFileName(attachment.fileName)
            val safeEntity = sanitizeFileName(entityId)

            val request = okhttp3.Request.Builder()
                .url("$baseUrl/v1/files/upload")
                .addHeader("Authorization", "Bearer $firebaseIdToken")
                .addHeader("X-File-Folder", normalizedFolder)
                .addHeader("X-Entity-Id", safeEntity)
                .addHeader("X-File-Name", safeName)
                .post(requestBody)
                .build()

            onProgress(0.6f)
            client.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(mapGatewayHttpError(response.code, rawBody))
                    )
                }
                val json = org.json.JSONObject(rawBody)
                val downloadUrl = json.optString("downloadUrl", "").trim()
                val validPrefix = if (allowLocalhostForTest) {
                    downloadUrl.startsWith("https://") || downloadUrl.startsWith("http://127.0.0.1")
                } else {
                    downloadUrl.startsWith("https://")
                }
                if (!validPrefix) {
                    return@withContext Result.failure(
                        IllegalStateException("لم تُعد بوابة التخزين رابطاً صالحاً بعد الرفع.")
                    )
                }
                onProgress(1f)
                Result.success(downloadUrl)
            }
        } catch (e: Exception) {
            Result.failure(
                Exception("تعذر الاتصال ببوابة التخزين السحابي: ${e.localizedMessage ?: "خطأ شبكة"}", e)
            )
        }
    }

    /**
     * Checks whether a stored object exists in Backblaze B2 via msh-storage-gateway.
     */
    suspend fun checkExistsViaStorageGateway(
        gatewayBaseUrl: String,
        objectKey: String,
        firebaseIdToken: String,
        allowLocalhostForTest: Boolean = false
    ): Result<Boolean> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val baseUrl = resolveGatewayUrlInternal(gatewayBaseUrl, allowLocalhostForTest)
                ?: return@withContext Result.failure(IllegalStateException("عنوان بوابة التخزين غير صالح."))
            if (firebaseIdToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("مطلوب رمز مصادقة صالح."))
            }
            val encodedKey = java.net.URLEncoder.encode(objectKey.trim(), "UTF-8")
            val request = okhttp3.Request.Builder()
                .url("$baseUrl/v1/files/exists?key=$encodedKey")
                .addHeader("Authorization", "Bearer $firebaseIdToken")
                .get()
                .build()
            buildGatewayHttpClient().newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext Result.failure(
                        IllegalStateException(mapGatewayHttpError(response.code, rawBody))
                    )
                }
                val json = org.json.JSONObject(rawBody)
                Result.success(json.optBoolean("exists", false))
            }
        } catch (e: Exception) {
            Result.failure(Exception("تعذر التحقق من وجود الملف: ${e.localizedMessage ?: "خطأ شبكة"}", e))
        }
    }

    /**
     * Downloads a protected file from Backblaze B2 via msh-storage-gateway using the signed-in Firebase ID token.
     */
    suspend fun downloadViaStorageGateway(
        gatewayBaseUrl: String,
        objectKey: String,
        firebaseIdToken: String,
        allowLocalhostForTest: Boolean = false
    ): Result<ByteArray> = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        try {
            val baseUrl = resolveGatewayUrlInternal(gatewayBaseUrl, allowLocalhostForTest)
                ?: return@withContext Result.failure(IllegalStateException("عنوان بوابة التخزين غير صالح."))
            if (firebaseIdToken.isBlank()) {
                return@withContext Result.failure(IllegalStateException("مطلوب رمز مصادقة صالح لتنزيل الملف."))
            }
            val encodedKey = java.net.URLEncoder.encode(objectKey.trim(), "UTF-8")
            val request = okhttp3.Request.Builder()
                .url("$baseUrl/v1/files/download?key=$encodedKey")
                .addHeader("Authorization", "Bearer $firebaseIdToken")
                .get()
                .build()
            buildGatewayHttpClient().newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    val rawBody = response.body?.string().orEmpty()
                    return@withContext Result.failure(
                        IllegalStateException(mapGatewayHttpError(response.code, rawBody))
                    )
                }
                val data = response.body?.bytes()
                    ?: return@withContext Result.failure(IllegalStateException("الاستجابة فارغة أثناء تنزيل الملف."))
                Result.success(data)
            }
        } catch (e: Exception) {
            Result.failure(Exception("تعذر تنزيل الملف من بوابة التخزين: ${e.localizedMessage ?: "خطأ شبكة"}", e))
        }
    }

    private fun resolveGatewayUrlInternal(rawUrl: String, allowLocalhostForTest: Boolean): String? {
        val trimmed = rawUrl.trim().trimEnd('/')
        if (allowLocalhostForTest && trimmed.startsWith("http://127.0.0.1:")) {
            return trimmed
        }
        return resolveConfiguredStorageGatewayBaseUrl(trimmed)
    }

    private fun buildGatewayHttpClient(): okhttp3.OkHttpClient {
        return okhttp3.OkHttpClient.Builder()
            .connectTimeout(20, java.util.concurrent.TimeUnit.SECONDS)
            .writeTimeout(45, java.util.concurrent.TimeUnit.SECONDS)
            .readTimeout(30, java.util.concurrent.TimeUnit.SECONDS)
            .build()
    }

    private fun mapGatewayHttpError(statusCode: Int, rawBody: String): String {
        val errCode = runCatching { org.json.JSONObject(rawBody).optString("error", "") }.getOrDefault("")
        return when {
            errCode == "b2_bad_auth_token" ->
                "رفضت Backblaze B2 بيانات المصادقة في بوابة التخزين. يلزم مراجعة أسرار Worker."
            errCode == "b2_master_key_forbidden" || errCode == "b2_overprivileged_key_rejected" ->
                "مفتاح Backblaze المستخدم يحتوي على صلاحيات غير مطابقة لسياسة أقل صلاحية."
            statusCode == 401 -> "انتهت جلسة المصادقة أو لم يتم التحقق من الهوية."
            statusCode == 403 -> "غير مصرح بتنفيذ هذه العملية على هذا الملف."
            statusCode == 404 -> "مسار بوابة التخزين غير منشور بعد أو الملف غير موجود (404)."
            statusCode == 413 -> "حجم الملف يتجاوز الحد الأقصى المسموح به في بوابة التخزين."
            statusCode == 415 -> "صيغة الملف غير مدعومة في بوابة التخزين."
            statusCode == 503 -> "بوابة التخزين السحابي (Cloudflare Worker / Backblaze B2) غير مهيأة بالأسرار بعد."
            else -> "تعذر إتمام العملية عبر بوابة التخزين (رمز الحالة $statusCode)."
        }
    }

    /**
     * Uploads a validated file to Firebase Storage and returns its HTTPS download URL.
     */
    suspend fun uploadToFirebaseStorage(
        folder: String,
        entityId: String,
        attachment: SelectedLocalAttachment,
        onProgress: (Float) -> Unit = {}
    ): Result<String> {
        return try {
            val storage = FirebaseStorage.getInstance()
            val safeName = "${System.currentTimeMillis()}_${sanitizeFileName(attachment.fileName)}"
            val ref = storage.reference.child("$folder/$entityId/$safeName")
            val metadata = com.google.firebase.storage.StorageMetadata.Builder()
                .setContentType(attachment.mimeType)
                .build()

            val uploadTask = ref.putFile(attachment.uri, metadata)
            uploadTask.addOnProgressListener { snapshot ->
                val total = snapshot.totalByteCount
                if (total > 0L) {
                    val fraction = (snapshot.bytesTransferred.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                    onProgress(fraction)
                }
            }

            uploadTask.await()
            val downloadUrl = ref.downloadUrl.await().toString()
            if (!downloadUrl.startsWith("https://") && !downloadUrl.startsWith("http://")) {
                return Result.failure(IllegalStateException("لم يتم استلام رابط تحميل سحابي صالح من Firebase Storage."))
            }
            onProgress(1f)
            Result.success(downloadUrl)
        } catch (e: Exception) {
            val friendlyMessage = when {
                e.message?.contains("403", ignoreCase = true) == true ||
                e.message?.contains("permission", ignoreCase = true) == true ||
                e.message?.contains("unauthorized", ignoreCase = true) == true ->
                    "تعذر رفع الملف لرفض الصلاحيات في Firebase Storage. يرجى التأكد من تفعيل Storage ونشر قواعد storage.rules في لوحة Firebase."
                e.message?.contains("network", ignoreCase = true) == true ->
                    "تعذر رفع الملف بسبب انقطاع الاتصال بالإنترنت. يرجى التحقق من الشبكة وإعادة المحاولة."
                else ->
                    "فشل رفع الملف (${attachment.fileName}): ${e.localizedMessage ?: "خطأ غير متوقع"}"
            }
            Result.failure(Exception(friendlyMessage, e))
        }
    }
}
