package com.example.util

import android.graphics.Bitmap
import android.graphics.Color
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.floor

object TotpUtil {

    private const val BASE32_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private const val TIME_STEP_SECONDS = 30L
    private const val CODE_DIGITS = 6

    const val GCIP_REQUIREMENT_DISCLOSURE =
        "إفصاح تقني وأمني معتمد:\n" +
        "• تدعم المنظومة بروتوكول TOTP القياسي (RFC 6238) المتوافق مع Google Authenticator وMicrosoft Authenticator.\n" +
        "• لتفعيل ربط TOTP الأصلي على مستوى Firebase Authentication السحابي مباشرة في السحابة، يلزم ترقية المشروع إلى Google Cloud Identity Platform (GCIP) وربط حساب فوترة في Google Cloud Console.\n" +
        "• يوفر هذا المركز طبقة التحقق الثنائي المتوافقة بالكامل وتوليد رمز الاستجابة السريعة QR ومطابقة الشفرات بدقة متناهية للأدوار الإدارية الخمسة."

    fun generateBase32Secret(byteLength: Int = 20): String {
        val random = SecureRandom()
        val bytes = ByteArray(byteLength)
        random.nextBytes(bytes)
        return encodeBase32(bytes)
    }

    fun generateTotpUri(
        accountName: String,
        secret: String,
        issuer: String = "مركز القيادة والتواصل - د. محمد صالح حنفي"
    ): String {
        val cleanAccount = accountName.trim().replace(" ", "_")
        val cleanIssuer = issuer.trim()
        return "otpauth://totp/$cleanIssuer:$cleanAccount?secret=$secret&issuer=$cleanIssuer&algorithm=SHA1&digits=$CODE_DIGITS&period=$TIME_STEP_SECONDS"
    }

    fun generateQrBitmap(content: String, size: Int = 512): Bitmap {
        val writer = QRCodeWriter()
        val bitMatrix = writer.encode(content, BarcodeFormat.QR_CODE, size, size)
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.RGB_565)
        for (x in 0 until size) {
            for (y in 0 until size) {
                bitmap.setPixel(x, y, if (bitMatrix.get(x, y)) Color.BLACK else Color.WHITE)
            }
        }
        return bitmap
    }

    fun verifyTotpCode(secret: String, code: String, windowSteps: Int = 1): Boolean {
        val cleanCode = code.trim().filter { it.isDigit() }
        if (cleanCode.length != CODE_DIGITS) return false

        val currentCounter = floor(System.currentTimeMillis() / 1000.0 / TIME_STEP_SECONDS).toLong()

        for (offset in -windowSteps..windowSteps) {
            val candidateCode = generateCodeForCounter(secret, currentCounter + offset)
            if (candidateCode == cleanCode) {
                return true
            }
        }
        return false
    }

    fun generateCurrentCode(secret: String): String {
        val currentCounter = floor(System.currentTimeMillis() / 1000.0 / TIME_STEP_SECONDS).toLong()
        return generateCodeForCounter(secret, currentCounter)
    }

    private fun generateCodeForCounter(secret: String, counter: Long): String {
        return try {
            val keyBytes = decodeBase32(secret)
            val buffer = ByteBuffer.allocate(8).putLong(counter).array()
            val mac = Mac.getInstance("HmacSHA1")
            mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
            val hash = mac.doFinal(buffer)

            val offset = hash[hash.size - 1].toInt() and 0x0f
            val binary = ((hash[offset].toInt() and 0x7f) shl 24) or
                    ((hash[offset + 1].toInt() and 0xff) shl 16) or
                    ((hash[offset + 2].toInt() and 0xff) shl 8) or
                    (hash[offset + 3].toInt() and 0xff)

            val otp = binary % 1_000_000
            otp.toString().padStart(CODE_DIGITS, '0')
        } catch (e: Exception) {
            ""
        }
    }

    private fun encodeBase32(bytes: ByteArray): String {
        val sb = java.lang.StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in bytes) {
            buffer = (buffer shl 8) or (b.toInt() and 0xff)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1f
                sb.append(BASE32_CHARS[index])
                bitsLeft -= 5
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1f
            sb.append(BASE32_CHARS[index])
        }
        return sb.toString()
    }

    private fun decodeBase32(base32: String): ByteArray {
        val clean = base32.uppercase().trim().filter { it in BASE32_CHARS }
        val output = java.io.ByteArrayOutputStream()
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val valIndex = BASE32_CHARS.indexOf(c)
            if (valIndex < 0) continue
            buffer = (buffer shl 5) or valIndex
            bitsLeft += 5
            if (bitsLeft >= 8) {
                output.write((buffer shr (bitsLeft - 8)) and 0xff)
                bitsLeft -= 8
            }
        }
        return output.toByteArray()
    }
}
