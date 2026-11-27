package com.example

import android.app.Application
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.example.data.SelectedLocalAttachment
import com.example.data.StorageUploadManager
import com.sun.net.httpserver.HttpServer
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.net.InetSocketAddress
import java.net.URLDecoder
import java.util.concurrent.ConcurrentHashMap

/**
 * Local end-to-end integration test verifying Android StorageUploadManager <-> Cloudflare Storage Gateway
 * HTTP contract (upload, exists, download integrity, unauthorized rejection, and zero secrets in APK).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StorageGatewayIntegrationTest {

    @Test
    fun `BuildConfig points to approved msh-storage-gateway HTTPS URL and never embeds Backblaze secrets`() {
        val resolved = StorageUploadManager.resolveConfiguredStorageGatewayBaseUrl()
        assertEquals("https://msh-storage-gateway.mohamed4saleh9.workers.dev", resolved)

        val fieldNames = BuildConfig::class.java.declaredFields.map { it.name }.toSet()
        assertFalse("B2_APPLICATION_KEY must never exist in Android BuildConfig", fieldNames.contains("B2_APPLICATION_KEY"))
        assertFalse("B2_KEY_ID must never exist in Android BuildConfig", fieldNames.contains("B2_KEY_ID"))
        assertFalse("B2_BUCKET_ID must never exist in Android BuildConfig", fieldNames.contains("B2_BUCKET_ID"))

        assertEquals("complaints", StorageUploadManager.normalizeGatewayFolder("complaint_attachments"))
        assertEquals("news_submissions", StorageUploadManager.normalizeGatewayFolder("news_submission_images"))
        assertEquals("membership_docs", StorageUploadManager.normalizeGatewayFolder("membership_docs"))
        assertEquals("news_images", StorageUploadManager.normalizeGatewayFolder("news_images"))
    }

    @Test
    fun `StorageUploadManager completes full upload, exists, download integrity cycle and rejects unauthorized calls`() = runTest {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val store = ConcurrentHashMap<String, ByteArray>()
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)

        server.createContext("/v1/files/upload") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            if (auth != "Bearer valid-owner-token") {
                val err = """{"error":"unauthorized"}""".toByteArray()
                exchange.sendResponseHeaders(401, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }
            val folder = exchange.requestHeaders.getFirst("X-File-Folder").orEmpty()
            val entity = exchange.requestHeaders.getFirst("X-Entity-Id").orEmpty()
            val fileName = exchange.requestHeaders.getFirst("X-File-Name").orEmpty()
            val payload = exchange.requestBody.use { it.readBytes() }
            val objectKey = "$folder/$entity/$fileName"
            store[objectKey] = payload
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val resp = """{"ok":true,"objectKey":"$objectKey","downloadUrl":"$baseUrl/v1/files/download?key=$objectKey"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(201, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }

        server.createContext("/v1/files/exists") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            if (auth != "Bearer valid-owner-token") {
                val err = """{"error":"forbidden_private_file"}""".toByteArray()
                exchange.sendResponseHeaders(403, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }
            val key = URLDecoder.decode(exchange.requestURI.rawQuery.removePrefix("key="), "UTF-8")
            val exists = store.containsKey(key)
            val resp = """{"exists":$exists,"objectKey":"$key"}""".toByteArray()
            exchange.responseHeaders.add("Content-Type", "application/json")
            exchange.sendResponseHeaders(200, resp.size.toLong())
            exchange.responseBody.use { it.write(resp) }
        }

        server.createContext("/v1/files/download") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            if (auth != "Bearer valid-owner-token") {
                val err = """{"error":"forbidden_private_file"}""".toByteArray()
                exchange.sendResponseHeaders(403, err.size.toLong())
                exchange.responseBody.use { it.write(err) }
                return@createContext
            }
            val key = URLDecoder.decode(exchange.requestURI.rawQuery.removePrefix("key="), "UTF-8")
            val bytes = store[key]
            if (bytes == null) {
                exchange.sendResponseHeaders(404, 0)
                exchange.responseBody.close()
                return@createContext
            }
            exchange.responseHeaders.add("Content-Type", "application/pdf")
            exchange.sendResponseHeaders(200, bytes.size.toLong())
            exchange.responseBody.use { it.write(bytes) }
        }

        server.start()
        try {
            val baseUrl = "http://127.0.0.1:${server.address.port}"
            val tempFile = File(app.cacheDir, "b2_local_smoke.pdf")
            val expectedContent = "MSH-ANDROID-TO-WORKER-B2-VERIFIED-2026".toByteArray()
            tempFile.writeBytes(expectedContent)

            val attachment = SelectedLocalAttachment(
                uri = Uri.fromFile(tempFile),
                fileName = "b2_local_smoke.pdf",
                mimeType = "application/pdf",
                sizeBytes = expectedContent.size.toLong()
            )

            // 1. Unauthorized upload rejected cleanly
            val unauthRes = StorageUploadManager.uploadViaStorageGateway(
                context = app,
                gatewayBaseUrl = baseUrl,
                folder = "complaint_attachments",
                entityId = "cmp-test-1",
                attachment = attachment,
                firebaseIdToken = "forged-token",
                allowLocalhostForTest = true
            )
            assertTrue("Unauthorized upload must fail", unauthRes.isFailure)

            // 2. Authorized upload succeeds and returns gateway download URL
            val uploadRes = StorageUploadManager.uploadViaStorageGateway(
                context = app,
                gatewayBaseUrl = baseUrl,
                folder = "complaint_attachments",
                entityId = "cmp-test-1",
                attachment = attachment,
                firebaseIdToken = "valid-owner-token",
                allowLocalhostForTest = true
            )
            assertTrue("Authorized upload must succeed: ${uploadRes.exceptionOrNull()?.message}", uploadRes.isSuccess)
            val objectKey = "complaints/cmp-test-1/b2_local_smoke.pdf"
            assertTrue(uploadRes.getOrNull().orEmpty().contains(objectKey))

            // 3. Unauthorized exists/download rejected with 403
            val unauthExists = StorageUploadManager.checkExistsViaStorageGateway(
                gatewayBaseUrl = baseUrl,
                objectKey = objectKey,
                firebaseIdToken = "forged-token",
                allowLocalhostForTest = true
            )
            assertTrue(unauthExists.isFailure)

            // 4. Authorized exists confirms object presence
            val existsRes = StorageUploadManager.checkExistsViaStorageGateway(
                gatewayBaseUrl = baseUrl,
                objectKey = objectKey,
                firebaseIdToken = "valid-owner-token",
                allowLocalhostForTest = true
            )
            assertEquals(true, existsRes.getOrNull())

            // 5. Authorized download matches uploaded bytes byte-for-byte
            val downloadRes = StorageUploadManager.downloadViaStorageGateway(
                gatewayBaseUrl = baseUrl,
                objectKey = objectKey,
                firebaseIdToken = "valid-owner-token",
                allowLocalhostForTest = true
            )
            assertTrue(downloadRes.isSuccess)
            assertArrayEquals(expectedContent, downloadRes.getOrNull())
            tempFile.delete()
        } finally {
            server.stop(0)
        }
    }
}
