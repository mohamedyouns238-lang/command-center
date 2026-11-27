package com.example

import android.app.Application
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.core.content.IntentCompat
import androidx.test.core.app.ApplicationProvider
import com.example.ui.screens.SocialPublishingScreen
import com.example.ui.theme.OfficialCommandCenterTheme
import com.example.util.DeepLinkTarget
import com.example.util.OfficialDeepLinks
import com.example.util.PressAspectRatio
import com.example.util.PressDesignRenderer
import com.example.util.PressDesignSpec
import com.example.util.PressMediaShareHelper
import com.example.util.PressTemplateType
import com.google.firebase.FirebaseApp
import com.google.zxing.BinaryBitmap
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class Phase2PressStudioTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext<Application>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
    }

    @Test
    fun allFiveTemplatesRenderRealValidPngFiles() {
        val pngMagic = byteArrayOf(
            0x89.toByte(), 0x50, 0x4E, 0x47,
            0x0D, 0x0A, 0x1A, 0x0A
        )
        assertEquals(5, PressTemplateType.entries.size)

        PressTemplateType.entries.forEach { template ->
            val spec = PressDesignSpec(
                templateType = template,
                aspectRatio = PressAspectRatio.SQUARE,
                headline = template.defaultHeadline,
                body = template.defaultBody,
                badge = template.defaultBadge,
                sourceUrl = "https://egyptnownews.com/news/${template.name.lowercase()}",
                includeQrCode = true
            )
            val bitmap = PressDesignRenderer.renderPressDesignBitmap(context, spec, scaleFactor = 1.0f)
            assertEquals("Width mismatch for ${template.name}", 1080, bitmap.width)
            assertEquals("Height mismatch for ${template.name}", 1080, bitmap.height)

            val file: File = PressMediaShareHelper.saveBitmapToShareCache(
                context = context,
                bitmap = bitmap,
                filePrefix = "test_${template.name.lowercase()}"
            )
            assertTrue("PNG file missing for ${template.name}", file.exists())
            assertTrue("PNG file empty for ${template.name}", file.length() > 1000L)

            val header = file.inputStream().use { stream ->
                ByteArray(8).also { stream.read(it) }
            }
            assertTrue(
                "Invalid PNG signature for ${template.name}",
                header.contentEquals(pngMagic)
            )
        }
    }

    @Test
    fun allFourAspectRatiosMatchExactPixelDimensions() {
        val expected = mapOf(
            PressAspectRatio.SQUARE to (1080 to 1080),
            PressAspectRatio.LANDSCAPE to (1200 to 675),
            PressAspectRatio.PORTRAIT to (1080 to 1350),
            PressAspectRatio.STORY to (1080 to 1920)
        )
        expected.forEach { (ratio, dims) ->
            val spec = PressDesignSpec(
                templateType = PressTemplateType.OFFICIAL_STATEMENT,
                aspectRatio = ratio
            )
            val bitmap = PressDesignRenderer.renderPressDesignBitmap(context, spec, scaleFactor = 1.0f)
            assertEquals("Width for ${ratio.name}", dims.first, bitmap.width)
            assertEquals("Height for ${ratio.name}", dims.second, bitmap.height)
        }
    }

    @Test
    fun fiveTemplatesProduceDistinctVisualLayouts() {
        val gridSamplesByTemplate = LinkedHashMap<PressTemplateType, IntArray>()
        val gridSteps = 20 // 20 x 20 = 400 sampled pixels across each rendered template

        PressTemplateType.entries.forEach { template ->
            val bitmap = PressDesignRenderer.renderPressDesignBitmap(
                context = context,
                spec = PressDesignSpec(
                    templateType = template,
                    aspectRatio = PressAspectRatio.SQUARE,
                    includeQrCode = true
                ),
                scaleFactor = 0.5f
            )
            val samples = IntArray(gridSteps * gridSteps)
            var idx = 0
            for (gy in 0 until gridSteps) {
                val y = ((gy + 0.5f) / gridSteps * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
                for (gx in 0 until gridSteps) {
                    val x = ((gx + 0.5f) / gridSteps * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
                    samples[idx++] = bitmap.getPixel(x, y)
                }
            }
            val uniqueColors = samples.toSet()
            assertTrue(
                "Template ${template.name} rendered blank/monochrome (${uniqueColors.size} unique colors)",
                uniqueColors.size >= 5
            )
            gridSamplesByTemplate[template] = samples
        }

        // Verify all 5 full pixel signatures are unique
        val uniqueSignatures = gridSamplesByTemplate.values.map { it.contentHashCode() }.toSet()
        assertEquals(
            "Expected 5 genuinely distinct template layouts, but found collisions",
            5,
            uniqueSignatures.size
        )

        // Verify substantial pairwise visual difference between every pair of templates
        val templates = PressTemplateType.entries
        for (i in templates.indices) {
            for (j in i + 1 until templates.size) {
                val a = gridSamplesByTemplate.getValue(templates[i])
                val b = gridSamplesByTemplate.getValue(templates[j])
                var diffCount = 0
                for (k in a.indices) {
                    if (a[k] != b[k]) diffCount++
                }
                val diffRatio = diffCount.toFloat() / a.size.toFloat()
                assertTrue(
                    "Templates ${templates[i].name} and ${templates[j].name} are too visually similar (diffRatio=$diffRatio)",
                    diffRatio >= 0.15f
                )
            }
        }
    }

    @Test
    fun previewAndExportUseSameRendererWithProportionalDimensions() {
        val spec = PressDesignSpec(
            templateType = PressTemplateType.QUOTE_CARD,
            aspectRatio = PressAspectRatio.PORTRAIT,
            includeQrCode = true
        )
        val preview = PressDesignRenderer.renderPressDesignBitmap(context, spec, scaleFactor = 0.5f)
        val export = PressDesignRenderer.renderPressDesignBitmap(context, spec, scaleFactor = 1.0f)

        assertEquals(540, preview.width)
        assertEquals(675, preview.height)
        assertEquals(1080, export.width)
        assertEquals(1350, export.height)

        val previewRatio = preview.width.toFloat() / preview.height.toFloat()
        val exportRatio = export.width.toFloat() / export.height.toFloat()
        assertEquals(exportRatio, previewRatio, 0.005f)
    }

    @Test
    fun generatedQrBitmapDecodesBackToExactUrl() {
        val testUrls = listOf(
            "https://egyptnownews.com/news/phase2-verified",
            OfficialDeepLinks.profileDeepLink()
        )
        val reader = QRCodeReader()

        testUrls.forEach { targetUrl ->
            val qrBitmap: Bitmap? = PressDesignRenderer.generateQrBitmap(targetUrl, 240)
            assertNotNull("QR bitmap should not be null for $targetUrl", qrBitmap)
            val bmp = qrBitmap!!
            val pixels = IntArray(bmp.width * bmp.height)
            bmp.getPixels(pixels, 0, bmp.width, 0, 0, bmp.width, bmp.height)

            val source = RGBLuminanceSource(bmp.width, bmp.height, pixels)
            val binaryBitmap = BinaryBitmap(HybridBinarizer(source))
            val decoded = reader.decode(binaryBitmap).text
            assertEquals("QR decoded payload mismatch", targetUrl, decoded)
        }
    }

    @Test
    fun ennLogoAspectRatioPreservedAndNeverSqueezedToSquare() {
        // Real ic_enn_logo.webp dimensions: 512 x 268 (~1.91:1)
        val (drawW, drawH) = PressDesignRenderer.calculateEnnLogoDrawSize(
            bitmapWidth = 512,
            bitmapHeight = 268,
            targetHeight = 50f
        )
        val ratio = drawW / drawH
        assertEquals(512f / 268f, ratio, 0.02f)
        assertTrue("ENN logo must remain horizontal rectangle, not square", ratio > 1.8f)
    }

    @Test
    fun deepLinksParseAllOfficialRoutesAccurately() {
        assertEquals(
            DeepLinkTarget.News("article-42"),
            OfficialDeepLinks.parseDeepLink(Uri.parse(OfficialDeepLinks.articleDeepLink("article-42")))
        )
        assertEquals(
            DeepLinkTarget.Statement("st-99"),
            OfficialDeepLinks.parseDeepLink(Uri.parse(OfficialDeepLinks.statementDeepLink("st-99")))
        )
        assertEquals(
            DeepLinkTarget.Profile,
            OfficialDeepLinks.parseDeepLink(Uri.parse(OfficialDeepLinks.profileDeepLink()))
        )
        assertEquals(
            DeepLinkTarget.Initiative("anfaakum"),
            OfficialDeepLinks.parseDeepLink(Uri.parse(OfficialDeepLinks.initiativeDeepLink("anfaakum")))
        )
        assertEquals(
            DeepLinkTarget.News("article-42"),
            OfficialDeepLinks.parseDeepLink(Uri.parse("https://egyptnownews.com/app/news/article-42"))
        )
        assertNull(
            OfficialDeepLinks.parseDeepLink(Uri.parse("https://example.com/unrelated"))
        )
    }

    @Test
    fun shareCaptionIncludesOfficialLinksAndNeverFabricatesPlayStoreLink() {
        assertNull(OfficialDeepLinks.officialAppInstallUrl)
        val caption = OfficialDeepLinks.buildShareCaption(
            title = "بيان رسمي",
            body = "نص البيان التجريبي",
            originalSourceUrl = "https://egyptnownews.com/news/101",
            inAppDeepLink = OfficialDeepLinks.articleDeepLink("101")
        )
        assertTrue(caption.contains("https://egyptnownews.com/news/101"))
        assertTrue(caption.contains(OfficialDeepLinks.OFFICIAL_WEB_URL))
        assertTrue(caption.contains("msh://commandcenter/news/101"))
        assertFalse("Must never fabricate Play Store URL", caption.contains("play.google.com"))
    }

    @Test
    fun sharePngIntentHasImageMimeFileProviderUriPermissionAndCompanionText() {
        val spec = PressDesignSpec(templateType = PressTemplateType.OFFICIAL_STATEMENT)
        val bmp = PressDesignRenderer.renderPressDesignBitmap(context, spec, scaleFactor = 0.5f)
        val pngFile = PressMediaShareHelper.saveBitmapToShareCache(context, bmp, "intent_test")
        val caption = OfficialDeepLinks.buildShareCaption(
            title = "بيان اختباري",
            originalSourceUrl = "https://egyptnownews.com/news/55",
            inAppDeepLink = OfficialDeepLinks.statementDeepLink("55")
        )

        val intent = PressMediaShareHelper.createSharePngIntent(context, pngFile, "بيان اختباري", caption)
        assertEquals(Intent.ACTION_SEND, intent.action)
        assertEquals("image/png", intent.type)
        val streamUri = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java)
        assertNotNull(streamUri)
        assertEquals(caption, intent.getStringExtra(Intent.EXTRA_TEXT))
        assertTrue(
            "FLAG_GRANT_READ_URI_PERMISSION must be set",
            (intent.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION) != 0
        )

        val textIntent = PressMediaShareHelper.createShareTextIntent("عنوان", caption)
        assertEquals("text/plain", textIntent.type)
        assertEquals(caption, textIntent.getStringExtra(Intent.EXTRA_TEXT))
    }

    @Test
    fun mediaStoreSaveAndDynamicTimestampsWorkCorrectly() {
        val bmp = PressDesignRenderer.renderPressDesignBitmap(
            context = context,
            spec = PressDesignSpec(templateType = PressTemplateType.PROFESSIONAL_CARD),
            scaleFactor = 0.5f
        )
        val saveResult = PressMediaShareHelper.saveBitmapToGalleryMediaStore(context, bmp, "MSH_Test")
        assertTrue("MediaStore save should succeed", saveResult.success)
        assertTrue("Saved display path should not be blank", saveResult.displayPath.isNotBlank())

        val dateTime = PressMediaShareHelper.currentOfficialDateTimeString()
        val dateOnly = PressMediaShareHelper.currentOfficialDateString()
        assertFalse("Must not use hardcoded 2026-11-07 14:00", dateTime == "2026-11-07 14:00")
        assertFalse("Must not use hardcoded 2026-11-12", dateOnly == "2026-11-12")
        assertTrue(dateTime.matches(Regex("\\d{4}-\\d{2}-\\d{2} \\d{2}:\\d{2}")))
    }

    @Test
    fun socialPublishingTabRoutingOpensStudioForTab1AndCalendarForTab2() {
        val vm = MainViewModel(context as Application)
        val uiState = vm.uiState.value

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                SocialPublishingScreen(
                    uiState = uiState,
                    viewModel = vm,
                    initialTab = 1
                )
            }
        }
        composeTestRule.onNodeWithTag("card_visual_studio_header").assertIsDisplayed()
        composeTestRule.onNodeWithText("استوديو القوالب الصحفية").assertIsDisplayed()
    }

    @Test
    fun socialPublishingTabRoutingOpensMediaCalendarForTab2() {
        val vm = MainViewModel(context as Application)
        val uiState = vm.uiState.value

        composeTestRule.setContent {
            OfficialCommandCenterTheme {
                SocialPublishingScreen(
                    uiState = uiState,
                    viewModel = vm,
                    initialTab = 2
                )
            }
        }
        composeTestRule.onNodeWithTag("btn_add_calendar_event").assertIsDisplayed()
        composeTestRule.onNodeWithText("التقويم الإعلامي للمكتب التنفيذي").assertIsDisplayed()
    }
}
