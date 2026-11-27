package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.text.Layout
import android.text.StaticLayout
import android.text.TextDirectionHeuristics
import android.text.TextPaint
import android.text.TextUtils
import androidx.annotation.DrawableRes
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class PressTemplateType(
    val id: Int,
    val titleArabic: String,
    val subtitleArabic: String,
    val defaultBadge: String,
    val defaultHeadline: String,
    val defaultBody: String
) {
    OFFICIAL_STATEMENT(
        id = 0,
        titleArabic = "البيان الرسمي بالتوقيع المصور",
        subtitleArabic = "وثيقة رسمية بهوية MSH وENN وتوقيع المستشار المصور ورمز QR",
        defaultBadge = "بيان رسمي معتمد",
        defaultHeadline = "بيان رسمي صادر عن مركز القيادة والتواصل وخدمة المواطنين",
        defaultBody = "في إطار التزام المركز بالشفافية والتواصل المؤسسي المسؤول، نعلن استمرار تلقي طلبات واستشارات المواطنين ومبادراتهم الوطنية عبر المنصة الرسمية المعتمدة بالتعاون مع شبكة أخبار مصر الآن ENN."
    ),
    BREAKING_NEWS(
        id = 1,
        titleArabic = "الخبر العاجل والتغطية الصحفية",
        subtitleArabic = "مساحة صورة خبر بارزة وعنوان صحفي عريض وشارة عاجل ومصدر ENN",
        defaultBadge = "خبر عاجل",
        defaultHeadline = "تغطية خاصة: إطلاق حزمة تطوير مؤسسية جديدة لتعزيز التواصل الرقمي وخدمة المواطنين",
        defaultBody = "أعلن المكتب الإعلامي عن خطة توسع شاملة تربط الأخبار الموثقة والخدمات الميدانية والمبادرات الوطنية ضمن منظومة إعلامية متكاملة."
    ),
    QUOTE_CARD(
        id = 2,
        titleArabic = "بطاقة الاقتباس والتصريح",
        subtitleArabic = "تصميم تحريري فاخر بعلامات اقتباس ذهبية وخطوط عربية واضحة",
        defaultBadge = "تصريح خاص",
        defaultHeadline = "الإعلام المسؤول هو الجسر الحقيقي بين وعي المواطن واستقرار المؤسسات الوطنية.",
        defaultBody = "من كلمة المستشار الدكتور محمد صالح حنفي حول أخلاقيات الاتصال الاستراتيجي وإدارة الأزمات."
    ),
    INITIATIVE_POSTER(
        id = 3,
        titleArabic = "ملصق المبادرة أو الفعالية",
        subtitleArabic = "يدعم هوية الكيان أو المبادرة وألوانها الثانوية مع ختم MSH وENN",
        defaultBadge = "مبادرة وطنية",
        defaultHeadline = "مبادرة أنفعكم للناس لإحياء القيم والأخلاق والمشاركة المجتمعية",
        defaultBody = "انضم إلى فعاليات المبادرة الوطنية لبناء الوعي المجتمعي وتعزيز التكافل والعمل التطوعي المنظم في مختلف المحافظات."
    ),
    PROFESSIONAL_CARD(
        id = 4,
        titleArabic = "البطاقة المهنية الشخصية",
        subtitleArabic = "الصورة الرسمية والخبرات والخدمات ورابط الملف المهني ورمز QR",
        defaultBadge = "الملف المهني الرسمي",
        defaultHeadline = "المستشار الدكتور محمد صالح حنفي",
        defaultBody = "دكتوراه في الإعلام • مستشار إعلامي وإداري • خبير إدارة الأزمات والاتصال الاستراتيجي"
    );

    companion object {
        fun fromId(id: Int): PressTemplateType = entries.firstOrNull { it.id == id } ?: OFFICIAL_STATEMENT
    }
}

enum class PressAspectRatio(
    val label: String,
    val ratioLabel: String,
    val pixelWidth: Int,
    val pixelHeight: Int
) {
    SQUARE("مربع 1:1", "إنستغرام / واتساب", 1080, 1080),
    LANDSCAPE("أفقي 16:9", "فيسبوك / إكس", 1200, 675),
    PORTRAIT("طولي 4:5", "لينكد إن / بوست", 1080, 1350),
    STORY("ستوري 9:16", "قصص / ريلز", 1080, 1920);

    val aspectFloat: Float get() = pixelWidth.toFloat() / pixelHeight.toFloat()
}

data class PressDesignSpec(
    val templateType: PressTemplateType = PressTemplateType.OFFICIAL_STATEMENT,
    val aspectRatio: PressAspectRatio = PressAspectRatio.SQUARE,
    val headline: String = templateType.defaultHeadline,
    val body: String = templateType.defaultBody,
    val badge: String = templateType.defaultBadge,
    val isUrgent: Boolean = templateType == PressTemplateType.BREAKING_NEWS,
    val sourceUrl: String = OfficialDeepLinks.OFFICIAL_WEB_URL,
    val deepLinkUrl: String = OfficialDeepLinks.statementDeepLink("official"),
    val includeQrCode: Boolean = true,
    val showPortraitInQuote: Boolean = true,
    val entityName: String = "مبادرة أنفعكم للناس",
    @DrawableRes val entityEmblemRes: Int = R.drawable.ic_initiative_anfaakum,
    val entityAccentHex: String = "#1D4561",
    val eventMetaLabel: String = "دعوة عامة للمشاركة والتفاعل المجتمعي",
    val expertiseHighlights: List<String> = listOf(
        "استشارات الاتصال الاستراتيجي وإدارة الأزمات",
        "رئاسة وإطلاق المنصات الإعلامية والمبادرات الوطنية",
        "التدريب القيادي وصياغة المحتوى المؤسسي"
    ),
    val servicesHighlights: String = "الاستشارات الإعلامية • التدريب القيادي • المبادرات المجتمعية • خدمة المواطنين",
    val newsPhotoUri: Uri? = null,
    val officialDateLabel: String = PressMediaShareHelper.currentOfficialDateString()
)

/**
 * Single-Source-of-Truth Press Template Renderer.
 * Both the live Compose preview and the exported high-resolution PNG render directly from this engine,
 * guaranteeing 100% visual consistency across fonts (Cairo/Tajawal/Amiri), colors, RTL alignment,
 * ENN ivory emblem aspect ratio, Counselor's official portrait (img_hanafy_bio_portrait), and scannable QR codes.
 */
object PressDesignRenderer {

    // Approved Official Institutional Brand Palette (Phase 1)
    private val COLOR_LEADERSHIP_BLUE = Color.parseColor("#142C45")
    private val COLOR_LEADERSHIP_ANCHOR = Color.parseColor("#0D1F33")
    private val COLOR_PETROLEUM_BLUE = Color.parseColor("#1D4561")
    private val COLOR_PETROLEUM_ELEVATED = Color.parseColor("#28597A")
    private val COLOR_WARM_IVORY = Color.parseColor("#F4EEE6")
    private val COLOR_IVORY_ELEVATED = Color.parseColor("#FAF6F0")
    private val COLOR_CHAMPAGNE_GOLD = Color.parseColor("#C6A66B")
    private val COLOR_CHAMPAGNE_GOLD_LIGHT = Color.parseColor("#EAD9B7")
    private val COLOR_CHAMPAGNE_GOLD_DARK = Color.parseColor("#9E7D42")
    private val COLOR_SAND_BEIGE = Color.parseColor("#D8C9B8")
    private val COLOR_CHARCOAL = Color.parseColor("#1F2730")
    private val COLOR_URGENT_RED = Color.parseColor("#B71C1C")

    private const val RLM = "\u200F"

    private data class FontBundle(
        val cairoBold: Typeface,
        val tajawalRegular: Typeface,
        val amiriBold: Typeface
    )

    private fun loadFonts(context: Context): FontBundle {
        val cairo = runCatching { ResourcesCompat.getFont(context, R.font.cairo) }.getOrNull()
        val tajawal = runCatching { ResourcesCompat.getFont(context, R.font.tajawal) }.getOrNull()
        val amiri = runCatching { ResourcesCompat.getFont(context, R.font.amiri) }.getOrNull()
        return FontBundle(
            cairoBold = Typeface.create(cairo ?: Typeface.SANS_SERIF, Typeface.BOLD),
            tajawalRegular = Typeface.create(tajawal ?: cairo ?: Typeface.SANS_SERIF, Typeface.NORMAL),
            amiriBold = Typeface.create(amiri ?: cairo ?: Typeface.SERIF, Typeface.BOLD)
        )
    }

    /**
     * Generates a scannable QR bitmap using the bundled zxing-core library.
     */
    fun generateQrBitmap(content: String, sizePx: Int = 220): Bitmap? {
        val trimmed = content.trim()
        if (trimmed.isEmpty() || sizePx <= 0) return null
        return try {
            val hints = mapOf(
                EncodeHintType.CHARACTER_SET to "UTF-8",
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
                EncodeHintType.MARGIN to 1
            )
            val matrix = QRCodeWriter().encode(trimmed, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            for (y in 0 until sizePx) {
                val rowOffset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[rowOffset + x] = if (matrix[x, y]) COLOR_LEADERSHIP_BLUE else Color.WHITE
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        } catch (_: Exception) {
            null
        }
    }

    /**
     * Calculates the aspect-preserving target rectangle for the ENN logo (natural 512x268 ~ 1.91:1)
     * inside an intended Warm Ivory container so it is NEVER squeezed into a 1:1 square.
     */
    fun calculateEnnLogoDrawSize(
        bitmapWidth: Int,
        bitmapHeight: Int,
        targetHeight: Float
    ): Pair<Float, Float> {
        val safeW = max(1, bitmapWidth).toFloat()
        val safeH = max(1, bitmapHeight).toFloat()
        val ratio = safeW / safeH
        val drawHeight = max(16f, targetHeight)
        val drawWidth = drawHeight * ratio
        return drawWidth to drawHeight
    }

    /**
     * Renders any of the 5 official templates at full export resolution or scaled preview resolution
     * using identical coordinates normalized to the aspect ratio dimensions.
     */
    fun renderPressDesignBitmap(
        context: Context,
        spec: PressDesignSpec,
        scaleFactor: Float = 1.0f
    ): Bitmap {
        val safeScale = scaleFactor.coerceIn(0.35f, 1.0f)
        val baseW = spec.aspectRatio.pixelWidth
        val baseH = spec.aspectRatio.pixelHeight
        val outW = (baseW * safeScale).roundToInt().coerceAtLeast(320)
        val outH = (baseH * safeScale).roundToInt().coerceAtLeast(240)

        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (safeScale != 1.0f) {
            canvas.scale(outW.toFloat() / baseW.toFloat(), outH.toFloat() / baseH.toFloat())
        }

        val fonts = loadFonts(context)
        val mshLogo = decodeDrawableSafely(context, R.drawable.msh_official_logo)
        val ennLogo = decodeDrawableSafely(context, R.drawable.ic_enn_logo)
        val bioPortrait = decodeDrawableSafely(context, R.drawable.img_hanafy_bio_portrait)
        val qrUrl = OfficialDeepLinks.resolveQrUrl(spec.sourceUrl, spec.deepLinkUrl)
        val qrBitmap = if (spec.includeQrCode) generateQrBitmap(qrUrl, 220) else null

        when (spec.templateType) {
            PressTemplateType.OFFICIAL_STATEMENT -> drawOfficialStatementTemplate(
                canvas = canvas, w = baseW.toFloat(), h = baseH.toFloat(),
                spec = spec, fonts = fonts, mshLogo = mshLogo, ennLogo = ennLogo,
                bioPortrait = bioPortrait, qrBitmap = qrBitmap
            )
            PressTemplateType.BREAKING_NEWS -> drawBreakingNewsTemplate(
                context = context, canvas = canvas, w = baseW.toFloat(), h = baseH.toFloat(),
                spec = spec, fonts = fonts, mshLogo = mshLogo, ennLogo = ennLogo,
                qrBitmap = qrBitmap
            )
            PressTemplateType.QUOTE_CARD -> drawQuoteCardTemplate(
                canvas = canvas, w = baseW.toFloat(), h = baseH.toFloat(),
                spec = spec, fonts = fonts, mshLogo = mshLogo, ennLogo = ennLogo,
                bioPortrait = bioPortrait, qrBitmap = qrBitmap
            )
            PressTemplateType.INITIATIVE_POSTER -> drawInitiativePosterTemplate(
                context = context, canvas = canvas, w = baseW.toFloat(), h = baseH.toFloat(),
                spec = spec, fonts = fonts, mshLogo = mshLogo, ennLogo = ennLogo,
                qrBitmap = qrBitmap
            )
            PressTemplateType.PROFESSIONAL_CARD -> drawProfessionalCardTemplate(
                canvas = canvas, w = baseW.toFloat(), h = baseH.toFloat(),
                spec = spec, fonts = fonts, mshLogo = mshLogo, ennLogo = ennLogo,
                bioPortrait = bioPortrait, qrBitmap = qrBitmap
            )
        }

        return bitmap
    }

    // =========================================================================
    // TEMPLATE 1: OFFICIAL STATEMENT WITH ILLUSTRATED SIGNATURE
    // Formal dark institutional top header + Warm Ivory document sheet + Dark Signature Footer + QR
    // =========================================================================
    private fun drawOfficialStatementTemplate(
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: PressDesignSpec,
        fonts: FontBundle,
        mshLogo: Bitmap?,
        ennLogo: Bitmap?,
        bioPortrait: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val isLandscape = spec.aspectRatio == PressAspectRatio.LANDSCAPE
        val pad = if (isLandscape) 34f else 44f

        // Background: Deep Leadership Blue gradient
        drawLinearGradientRect(canvas, 0f, 0f, w, h, COLOR_LEADERSHIP_ANCHOR, COLOR_LEADERSHIP_BLUE)
        drawOuterGoldFrame(canvas, w, h, outerStroke = 10f, inset = 22f)

        // 1. Top Institutional Header Band
        val headerH = if (isLandscape) 118f else 156f
        val headerRect = RectF(pad, pad, w - pad, pad + headerH)
        drawRoundedPanel(canvas, headerRect, 20f, COLOR_LEADERSHIP_ANCHOR, COLOR_CHAMPAGNE_GOLD, 2.5f)

        val mshSize = if (isLandscape) 82f else 108f
        val mshRect = RectF(headerRect.right - 22f - mshSize, headerRect.centerY() - mshSize / 2f, headerRect.right - 22f, headerRect.centerY() + mshSize / 2f)
        drawBitmapFitRounded(canvas, mshLogo, mshRect, 14f, COLOR_CHAMPAGNE_GOLD, 2f)

        val ennBadgeH = if (isLandscape) 56f else 68f
        val ennBadgeRect = drawEnnLogoIvoryBadgeRightOf(
            canvas = canvas, ennLogo = ennLogo,
            leftX = headerRect.left + 20f, centerY = headerRect.centerY(),
            badgeHeight = ennBadgeH
        )

        // Header center-right text (strictly between ENN badge and MSH logo)
        val titleRight = mshRect.left - 20f
        val titleLeft = ennBadgeRect.right + 18f
        val headerTextWidth = max(120f, titleRight - titleLeft)
        val headerTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 26f else 31f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, "مركز القيادة والتواصل وخدمة المواطنين",
            titleLeft, headerRect.top + (if (isLandscape) 20f else 28f),
            headerTextWidth, headerH * 0.45f, headerTitlePaint, minTextSize = 18f, maxLines = 1
        )
        val headerSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (isLandscape) 20f else 23f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, "${spec.badge.ifBlank { "بيان رسمي معتمد" }} • ${spec.officialDateLabel}",
            titleLeft, headerRect.top + (if (isLandscape) 60f else 82f),
            headerTextWidth, headerH * 0.40f, headerSubPaint, minTextSize = 15f, maxLines = 1
        )

        // 2. Bottom Illustrated Official Signature Strip
        val footerH = if (isLandscape) 144f else 198f
        val footerRect = RectF(pad, h - pad - footerH, w - pad, h - pad)
        drawRoundedPanel(canvas, footerRect, 20f, COLOR_LEADERSHIP_ANCHOR, COLOR_CHAMPAGNE_GOLD, 2.5f)

        // Portrait on the right side of the signature footer (RTL reading start)
        val avatarSize = if (isLandscape) 104f else 138f
        val avatarRect = RectF(
            footerRect.right - 22f - avatarSize,
            footerRect.centerY() - avatarSize / 2f,
            footerRect.right - 22f,
            footerRect.centerY() + avatarSize / 2f
        )
        drawCircularPortraitTopAligned(canvas, bioPortrait, avatarRect, COLOR_CHAMPAGNE_GOLD, 4f)

        // Optional QR Code on the left side of the footer
        var leftTextBound = footerRect.left + 22f
        if (qrBitmap != null) {
            val qrBoxSize = if (isLandscape) 106f else 138f
            val qrBoxRect = RectF(
                footerRect.left + 20f,
                footerRect.centerY() - qrBoxSize / 2f,
                footerRect.left + 20f + qrBoxSize,
                footerRect.centerY() + qrBoxSize / 2f
            )
            drawQrCodeBox(canvas, qrBitmap, qrBoxRect)
            leftTextBound = qrBoxRect.right + 18f
        }

        // Signature Text (Name + Role + Official Source URL)
        val sigRight = avatarRect.left - 20f
        val sigWidth = max(140f, sigRight - leftTextBound)
        val sigNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 26f else 33f
            typeface = fonts.amiriBold
        }
        drawRtlAutoFitText(
            canvas, "المستشار الدكتور محمد صالح حنفي",
            leftTextBound, footerRect.top + (if (isLandscape) 18f else 26f),
            sigWidth, footerH * 0.34f, sigNamePaint, minTextSize = 18f, maxLines = 1
        )
        val sigRolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (isLandscape) 18f else 22f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, "دكتوراه بالإعلام • مستشار إعلامي وإداري وخبير إدارة الأزمات",
            leftTextBound, footerRect.top + (if (isLandscape) 58f else 78f),
            sigWidth, footerH * 0.30f, sigRolePaint, minTextSize = 14f, maxLines = 1
        )
        val sigUrlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD
            textSize = if (isLandscape) 18f else 21f
            typeface = fonts.cairoBold
        }
        val sourceLabel = formatShortLinkDisplay(spec.sourceUrl)
        drawRtlAutoFitText(
            canvas, "المصدر الرسمي: $sourceLabel",
            leftTextBound, footerRect.top + (if (isLandscape) 96f else 128f),
            sigWidth, footerH * 0.28f, sigUrlPaint, minTextSize = 14f, maxLines = 1
        )

        // 3. Central Warm Ivory Official Statement Document Card
        val docTop = headerRect.bottom + (if (isLandscape) 16f else 24f)
        val docBottom = footerRect.top - (if (isLandscape) 16f else 24f)
        val docRect = RectF(pad, docTop, w - pad, docBottom)
        drawRoundedPanel(canvas, docRect, 22f, COLOR_WARM_IVORY, COLOR_CHAMPAGNE_GOLD, 2.5f)

        // Right-side gold editorial stripe inside the ivory document
        val accentStripe = RectF(docRect.right - 14f, docRect.top + 22f, docRect.right - 4f, docRect.bottom - 22f)
        canvas.drawRoundRect(accentStripe, 6f, 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_CHAMPAGNE_GOLD })

        // Badge pill inside document top-right
        val badgeText = spec.badge.ifBlank { "بيان رسمي معتمد" }
        val badgeH = if (isLandscape) 40f else 48f
        val badgeRect = drawPillBadgeRightAligned(
            canvas = canvas, text = badgeText,
            rightX = docRect.right - 34f, topY = docRect.top + (if (isLandscape) 18f else 26f),
            height = badgeH, fillColor = COLOR_LEADERSHIP_BLUE, textColor = COLOR_CHAMPAGNE_GOLD_LIGHT,
            typeface = fonts.cairoBold
        )

        val contentLeft = docRect.left + 32f
        val contentWidth = (docRect.right - 36f) - contentLeft
        val headlineTop = badgeRect.bottom + (if (isLandscape) 12f else 20f)
        val availableBodyZone = docRect.bottom - headlineTop - 22f
        val headlineMaxH = availableBodyZone * (if (isLandscape) 0.42f else 0.36f)

        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LEADERSHIP_BLUE
            textSize = if (isLandscape) 34f else 44f
            typeface = fonts.cairoBold
        }
        val usedHeadlineH = drawRtlAutoFitText(
            canvas, spec.headline.ifBlank { PressTemplateType.OFFICIAL_STATEMENT.defaultHeadline },
            contentLeft, headlineTop, contentWidth, headlineMaxH,
            headlinePaint, minTextSize = 20f, maxLines = if (isLandscape) 2 else 3
        )

        // Fine gold divider between headline and statement body
        val dividerY = headlineTop + usedHeadlineH + (if (isLandscape) 10f else 18f)
        canvas.drawLine(
            contentLeft, dividerY, docRect.right - 36f, dividerY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD
                strokeWidth = 2.5f
            }
        )

        val bodyTop = dividerY + (if (isLandscape) 10f else 18f)
        val bodyMaxH = max(44f, docRect.bottom - bodyTop - 20f)
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = if (isLandscape) 25f else 33f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, spec.body.ifBlank { PressTemplateType.OFFICIAL_STATEMENT.defaultBody },
            contentLeft, bodyTop, contentWidth, bodyMaxH,
            bodyPaint, minTextSize = 17f, maxLines = if (isLandscape) 4 else 10
        )
    }

    // =========================================================================
    // TEMPLATE 2: BREAKING NEWS & PRESS COVERAGE
    // Full-bleed top News Photo Frame + Live Breaking Badge + ENN Ivory Pill + Lower News Broadcast Panel
    // =========================================================================
    private fun drawBreakingNewsTemplate(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: PressDesignSpec,
        fonts: FontBundle,
        mshLogo: Bitmap?,
        ennLogo: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val isLandscape = spec.aspectRatio == PressAspectRatio.LANDSCAPE
        val photoHeightRatio = when (spec.aspectRatio) {
            PressAspectRatio.LANDSCAPE -> 0.48f
            PressAspectRatio.SQUARE -> 0.46f
            PressAspectRatio.PORTRAIT -> 0.45f
            PressAspectRatio.STORY -> 0.42f
        }
        val photoH = h * photoHeightRatio

        // 1. News Photo Area (user picked photo or official ENN fallback news banner — center cropped, never stretched!)
        val newsPhoto = decodeUriBitmapSafely(context, spec.newsPhotoUri)
            ?: decodeDrawableSafely(context, R.drawable.enn_fallback_news_banner)
        val photoRect = RectF(0f, 0f, w, photoH)
        if (newsPhoto != null) {
            drawBitmapCenterCrop(canvas, newsPhoto, photoRect)
        } else {
            drawLinearGradientRect(canvas, 0f, 0f, w, photoH, COLOR_PETROLEUM_BLUE, COLOR_LEADERSHIP_BLUE)
        }

        // Cinematic dark gradient scrim over bottom of photo for legibility
        val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, photoH,
                intArrayOf(Color.argb(120, 13, 31, 51), Color.argb(30, 13, 31, 51), Color.argb(225, 20, 44, 69)),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(photoRect, scrimPaint)

        // Top-right ENN Logo inside clean Warm Ivory Gold-Bordered Pill (natural 1.91:1 aspect ratio!)
        val ennBadgeH = if (isLandscape) 58f else 72f
        val ennW = if (ennLogo != null) {
            calculateEnnLogoDrawSize(ennLogo.width, ennLogo.height, ennBadgeH - 16f).first + 24f
        } else 140f
        drawEnnLogoIvoryBadgeRightOf(
            canvas = canvas, ennLogo = ennLogo,
            leftX = w - 36f - ennW, centerY = 34f + ennBadgeH / 2f,
            badgeHeight = ennBadgeH
        )

        // Top-left Breaking / Coverage Badge with broadcast dot
        val badgeColor = if (spec.isUrgent) COLOR_URGENT_RED else COLOR_CHAMPAGNE_GOLD
        val badgeTextColor = if (spec.isUrgent) Color.WHITE else COLOR_LEADERSHIP_BLUE
        val badgeText = spec.badge.ifBlank { if (spec.isUrgent) "خبر عاجل" else "تغطية صحفية" }
        drawPillBadgeLeftAligned(
            canvas = canvas,
            text = if (spec.isUrgent) "●  $badgeText" else badgeText,
            leftX = 36f, topY = 38f,
            height = if (isLandscape) 50f else 60f,
            fillColor = badgeColor, textColor = badgeTextColor,
            typeface = fonts.cairoBold
        )

        // 2. Lower Deep Leadership Blue Broadcast Panel separated by Double Champagne Gold Ribbon
        drawLinearGradientRect(canvas, 0f, photoH, w, h, COLOR_LEADERSHIP_BLUE, COLOR_LEADERSHIP_ANCHOR)
        canvas.drawRect(0f, photoH - 6f, w, photoH + 6f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (spec.isUrgent) COLOR_URGENT_RED else COLOR_CHAMPAGNE_GOLD
        })
        canvas.drawRect(0f, photoH + 6f, w, photoH + 11f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD
        })

        // 3. Bottom News Ticker Bar (MSH Seal + Source Link + Optional QR)
        val tickerH = if (isLandscape) 104f else 146f
        val tickerTop = h - tickerH
        canvas.drawRect(0f, tickerTop, w, h, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_LEADERSHIP_ANCHOR })
        canvas.drawLine(0f, tickerTop, w, tickerTop, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD
            strokeWidth = 3f
        })

        val mshSize = if (isLandscape) 72f else 98f
        val mshRect = RectF(w - 36f - mshSize, tickerTop + (tickerH - mshSize) / 2f, w - 36f, tickerTop + (tickerH + mshSize) / 2f)
        drawBitmapFitRounded(canvas, mshLogo, mshRect, 12f, COLOR_CHAMPAGNE_GOLD, 2f)

        var tickerLeftBound = 36f
        if (qrBitmap != null) {
            val qrSize = if (isLandscape) 80f else 112f
            val qrRect = RectF(36f, tickerTop + (tickerH - qrSize) / 2f, 36f + qrSize, tickerTop + (tickerH + qrSize) / 2f)
            drawQrCodeBox(canvas, qrBitmap, qrRect)
            tickerLeftBound = qrRect.right + 18f
        }

        val tickerTextWidth = max(140f, mshRect.left - 18f - tickerLeftBound)
        val sourceLinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 22f else 27f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, "شبكة أخبار مصر الآن ENN • مركز القيادة والتواصل",
            tickerLeftBound, tickerTop + (if (isLandscape) 18f else 28f),
            tickerTextWidth, tickerH * 0.42f, sourceLinePaint, minTextSize = 15f, maxLines = 1
        )
        val linkLinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (isLandscape) 18f else 22f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, "${formatShortLinkDisplay(spec.sourceUrl)}  •  ${spec.officialDateLabel}",
            tickerLeftBound, tickerTop + (if (isLandscape) 54f else 76f),
            tickerTextWidth, tickerH * 0.38f, linkLinePaint, minTextSize = 14f, maxLines = 1
        )

        // 4. Prominent Breaking Headline & Brief Summary
        val textPadX = 44f
        val contentTop = photoH + (if (isLandscape) 22f else 32f)
        val availableH = max(80f, tickerTop - contentTop - 20f)
        val headlineMaxH = availableH * (if (isLandscape) 0.56f else 0.50f)

        val headlinePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (spec.isUrgent) COLOR_CHAMPAGNE_GOLD_LIGHT else Color.WHITE
            textSize = if (isLandscape) 38f else 50f
            typeface = fonts.cairoBold
        }
        val usedHeadlineH = drawRtlAutoFitText(
            canvas, spec.headline.ifBlank { PressTemplateType.BREAKING_NEWS.defaultHeadline },
            textPadX, contentTop, w - (textPadX * 2), headlineMaxH,
            headlinePaint, minTextSize = 22f, maxLines = if (isLandscape) 2 else 3
        )

        val summaryTop = contentTop + usedHeadlineH + (if (isLandscape) 10f else 18f)
        val summaryMaxH = max(36f, tickerTop - summaryTop - 16f)
        val summaryPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (isLandscape) 24f else 32f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, spec.body.ifBlank { PressTemplateType.BREAKING_NEWS.defaultBody },
            textPadX, summaryTop, w - (textPadX * 2), summaryMaxH,
            summaryPaint, minTextSize = 17f, maxLines = if (isLandscape) 3 else 6
        )
    }

    // =========================================================================
    // TEMPLATE 3: EDITORIAL QUOTE & STATEMENT CARD
    // Architectural double gold frame + oversized Amiri golden quotation marks + optional portrait medallion
    // =========================================================================
    private fun drawQuoteCardTemplate(
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: PressDesignSpec,
        fonts: FontBundle,
        mshLogo: Bitmap?,
        ennLogo: Bitmap?,
        bioPortrait: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val isLandscape = spec.aspectRatio == PressAspectRatio.LANDSCAPE
        drawLinearGradientRect(canvas, 0f, 0f, w, h, COLOR_LEADERSHIP_ANCHOR, COLOR_PETROLEUM_BLUE)

        // Subtle architectural vertical gold sheen panel
        val decoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(30, 198, 166, 107)
            style = Paint.Style.FILL
        }
        canvas.drawCircle(w * 0.14f, h * 0.18f, min(w, h) * 0.24f, decoPaint)
        canvas.drawCircle(w * 0.88f, h * 0.82f, min(w, h) * 0.28f, decoPaint)

        // Ornate Double Gold Frame
        drawOuterGoldFrame(canvas, w, h, outerStroke = 8f, inset = 28f)
        val innerFrame = RectF(46f, 46f, w - 46f, h - 46f)
        canvas.drawRoundRect(
            innerFrame, 24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, 198, 166, 107)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )

        // Top row: Pill tag centered-right + MSH emblem
        val topPad = 68f
        val mshSize = if (isLandscape) 66f else 84f
        val mshRect = RectF(w - 72f - mshSize, topPad, w - 72f, topPad + mshSize)
        drawBitmapFitRounded(canvas, mshLogo, mshRect, 12f, COLOR_CHAMPAGNE_GOLD, 2f)

        val ennBadgeH = if (isLandscape) 52f else 62f
        drawEnnLogoIvoryBadgeRightOf(
            canvas = canvas, ennLogo = ennLogo,
            leftX = 72f, centerY = topPad + mshSize / 2f,
            badgeHeight = ennBadgeH
        )

        // Centered gold quote badge
        val quoteBadgePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 24f else 28f
            typeface = fonts.cairoBold
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "$RLM—  ${spec.badge.ifBlank { "تصريح خاص" }}  —",
            w / 2f, topPad + mshSize / 2f + 10f, quoteBadgePaint
        )

        // Bottom Attribution & Optional Portrait Medallion + QR
        val footerH = if (isLandscape) 150f else 220f
        val footerTop = h - 68f - footerH

        if (spec.showPortraitInQuote && bioPortrait != null) {
            val portraitSize = if (isLandscape) 114f else 150f
            val portraitRect = RectF(
                w - 76f - portraitSize,
                footerTop + (footerH - portraitSize) / 2f,
                w - 76f,
                footerTop + (footerH + portraitSize) / 2f
            )
            drawCircularPortraitTopAligned(canvas, bioPortrait, portraitRect, COLOR_CHAMPAGNE_GOLD, 4.5f)
        }

        var attrLeft = 76f
        if (qrBitmap != null) {
            val qrSize = if (isLandscape) 104f else 132f
            val qrRect = RectF(
                76f,
                footerTop + (footerH - qrSize) / 2f,
                76f + qrSize,
                footerTop + (footerH + qrSize) / 2f
            )
            drawQrCodeBox(canvas, qrBitmap, qrRect)
            attrLeft = qrRect.right + 22f
        }

        val attrRight = if (spec.showPortraitInQuote && bioPortrait != null) {
            w - 76f - (if (isLandscape) 136f else 174f)
        } else {
            w - 76f
        }
        val attrWidth = max(140f, attrRight - attrLeft)

        val attrNamePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 28f else 36f
            typeface = fonts.amiriBold
        }
        drawRtlAutoFitText(
            canvas, "المستشار الدكتور محمد صالح حنفي",
            attrLeft, footerTop + (if (isLandscape) 22f else 34f),
            attrWidth, footerH * 0.34f, attrNamePaint, minTextSize = 20f, maxLines = 1
        )
        val attrSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (isLandscape) 20f else 24f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, spec.body.ifBlank { PressTemplateType.QUOTE_CARD.defaultBody },
            attrLeft, footerTop + (if (isLandscape) 64f else 90f),
            attrWidth, footerH * 0.36f, attrSubPaint, minTextSize = 15f, maxLines = 2
        )
        val attrUrlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD
            textSize = if (isLandscape) 18f else 21f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, formatShortLinkDisplay(spec.sourceUrl),
            attrLeft, footerTop + footerH - (if (isLandscape) 28f else 36f),
            attrWidth, 34f, attrUrlPaint, minTextSize = 14f, maxLines = 1
        )

        // Central Oversized Golden Arabic Quotation Marks (« ») + Editorial Amiri Quote
        val quoteZoneTop = topPad + mshSize + (if (isLandscape) 14f else 28f)
        val quoteZoneBottom = footerTop - (if (isLandscape) 16f else 26f)
        val quoteZoneH = max(100f, quoteZoneBottom - quoteZoneTop)

        val bigQuotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD
            textSize = if (isLandscape) 94f else 128f
            typeface = fonts.amiriBold
            alpha = 200
        }
        canvas.drawText("«", w - 120f, quoteZoneTop + (if (isLandscape) 66f else 88f), bigQuotePaint)
        canvas.drawText("»", 72f, quoteZoneBottom - 6f, bigQuotePaint)

        val quoteTextLeft = 112f
        val quoteTextWidth = w - 224f
        val quotePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isLandscape) 42f else 54f
            typeface = fonts.amiriBold
        }
        val cleanQuote = spec.headline.trim().trim('«', '»', '"').ifBlank {
            PressTemplateType.QUOTE_CARD.defaultHeadline
        }
        drawRtlAutoFitText(
            canvas = canvas,
            text = "«$cleanQuote»",
            left = quoteTextLeft,
            top = quoteZoneTop + (if (isLandscape) 20f else 42f),
            width = quoteTextWidth,
            maxHeight = quoteZoneH - (if (isLandscape) 34f else 72f),
            paint = quotePaint,
            minTextSize = 24f,
            maxLines = if (isLandscape) 4 else 7,
            centered = true
        )

        // Gold hairline separating quote from attribution
        canvas.drawLine(
            w * 0.28f, footerTop - 10f, w * 0.72f, footerTop - 10f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD
                strokeWidth = 3f
            }
        )
    }

    // =========================================================================
    // TEMPLATE 4: INITIATIVE / EVENT / ENTITY ANNOUNCEMENT POSTER
    // Dual-identity poster with customizable Entity Emblem & Secondary Accent inside MSH + ENN master frame
    // =========================================================================
    private fun drawInitiativePosterTemplate(
        context: Context,
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: PressDesignSpec,
        fonts: FontBundle,
        mshLogo: Bitmap?,
        ennLogo: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val isLandscape = spec.aspectRatio == PressAspectRatio.LANDSCAPE
        val secondaryAccent = parseHexOrFallback(spec.entityAccentHex, COLOR_PETROLEUM_BLUE)
        val pad = if (isLandscape) 34f else 44f

        // Base canvas: Warm Ivory poster backdrop framed by Deep Leadership Blue & Secondary Accent banner
        canvas.drawColor(COLOR_WARM_IVORY)
        drawOuterGoldFrame(canvas, w, h, outerStroke = 12f, inset = 18f)

        // 1. Top Dual-Identity Banner (Deep Leadership Blue -> Entity Secondary Accent)
        val bannerH = if (isLandscape) 184f else 264f
        val bannerRect = RectF(pad, pad, w - pad, pad + bannerH)
        drawLinearGradientRoundedRect(canvas, bannerRect, 24f, COLOR_LEADERSHIP_BLUE, secondaryAccent)
        canvas.drawRoundRect(
            bannerRect, 24f, 24f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        )

        // Entity Emblem Medallion on right of banner
        val emblemSize = if (isLandscape) 124f else 168f
        val emblemRect = RectF(
            bannerRect.right - 28f - emblemSize,
            bannerRect.centerY() - emblemSize / 2f,
            bannerRect.right - 28f,
            bannerRect.centerY() + emblemSize / 2f
        )
        val entityEmblem = decodeDrawableSafely(context, spec.entityEmblemRes)
        drawCircularEmblem(canvas, entityEmblem, emblemRect, COLOR_LEADERSHIP_ANCHOR, COLOR_CHAMPAGNE_GOLD)

        val bannerTextLeft = bannerRect.left + 28f
        val bannerTextWidth = max(140f, emblemRect.left - 24f - bannerTextLeft)
        val entityBadgeRect = drawPillBadgeRightAligned(
            canvas = canvas, text = spec.badge.ifBlank { "مبادرة وطنية" },
            rightX = emblemRect.left - 24f, topY = bannerRect.top + (if (isLandscape) 20f else 32f),
            height = if (isLandscape) 42f else 50f,
            fillColor = COLOR_CHAMPAGNE_GOLD, textColor = COLOR_LEADERSHIP_BLUE,
            typeface = fonts.cairoBold
        )
        val entityTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (isLandscape) 32f else 42f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, spec.entityName.ifBlank { "مبادرة أنفعكم للناس" },
            bannerTextLeft, entityBadgeRect.bottom + (if (isLandscape) 10f else 18f),
            bannerTextWidth, bannerH * 0.48f, entityTitlePaint, minTextSize = 20f, maxLines = 2
        )

        // 2. Bottom Endorsement Bar (MSH Official Logo + ENN Ivory Badge + QR)
        val footerH = if (isLandscape) 126f else 168f
        val footerRect = RectF(pad, h - pad - footerH, w - pad, h - pad)
        drawRoundedPanel(canvas, footerRect, 20f, COLOR_LEADERSHIP_BLUE, COLOR_CHAMPAGNE_GOLD, 2.5f)

        val mshSize = if (isLandscape) 86f else 112f
        val mshRect = RectF(
            footerRect.right - 20f - mshSize,
            footerRect.centerY() - mshSize / 2f,
            footerRect.right - 20f,
            footerRect.centerY() + mshSize / 2f
        )
        drawBitmapFitRounded(canvas, mshLogo, mshRect, 14f, COLOR_CHAMPAGNE_GOLD, 2f)

        var leftFooterX = footerRect.left + 20f
        if (qrBitmap != null) {
            val qrSize = if (isLandscape) 92f else 124f
            val qrRect = RectF(
                leftFooterX, footerRect.centerY() - qrSize / 2f,
                leftFooterX + qrSize, footerRect.centerY() + qrSize / 2f
            )
            drawQrCodeBox(canvas, qrBitmap, qrRect)
            leftFooterX = qrRect.right + 16f
        }

        val ennBadgeH = if (isLandscape) 54f else 66f
        val ennRect = drawEnnLogoIvoryBadgeRightOf(
            canvas = canvas, ennLogo = ennLogo,
            leftX = leftFooterX, centerY = footerRect.centerY(),
            badgeHeight = ennBadgeH
        )

        val endTextLeft = ennRect.right + 16f
        val endTextWidth = max(100f, mshRect.left - 18f - endTextLeft)
        val endTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 21f else 26f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, "برعاية مركز القيادة والتواصل",
            endTextLeft, footerRect.top + (if (isLandscape) 24f else 34f),
            endTextWidth, footerH * 0.42f, endTitlePaint, minTextSize = 15f, maxLines = 1
        )
        val endSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (isLandscape) 17f else 21f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, formatShortLinkDisplay(spec.sourceUrl),
            endTextLeft, footerRect.top + (if (isLandscape) 62f else 88f),
            endTextWidth, footerH * 0.36f, endSubPaint, minTextSize = 13f, maxLines = 1
        )

        // 3. Central Poster Content + Event/Callout Strip
        val bodyCardTop = bannerRect.bottom + (if (isLandscape) 14f else 24f)
        val bodyCardBottom = footerRect.top - (if (isLandscape) 14f else 24f)
        val bodyCardRect = RectF(pad, bodyCardTop, w - pad, bodyCardBottom)
        drawRoundedPanel(canvas, bodyCardRect, 20f, COLOR_IVORY_ELEVATED, secondaryAccent, 2.5f)

        val calloutH = if (isLandscape) 50f else 66f
        val calloutRect = RectF(
            bodyCardRect.left + 24f,
            bodyCardRect.bottom - 18f - calloutH,
            bodyCardRect.right - 24f,
            bodyCardRect.bottom - 18f
        )
        drawRoundedPanel(canvas, calloutRect, 14f, secondaryAccent, COLOR_CHAMPAGNE_GOLD, 2f)
        val calloutPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (isLandscape) 21f else 26f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, "${spec.eventMetaLabel.ifBlank { "دعوة مفتوحة للمشاركة" }}  •  ${spec.officialDateLabel}",
            calloutRect.left + 16f, calloutRect.top + (if (isLandscape) 10f else 15f),
            calloutRect.width() - 32f, calloutH - 16f, calloutPaint, minTextSize = 14f, maxLines = 1, centered = true
        )

        val posterTextLeft = bodyCardRect.left + 32f
        val posterTextWidth = bodyCardRect.width() - 64f
        val posterTop = bodyCardRect.top + (if (isLandscape) 16f else 26f)
        val posterAvailH = max(70f, calloutRect.top - posterTop - 16f)

        val posterHeadPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LEADERSHIP_BLUE
            textSize = if (isLandscape) 33f else 44f
            typeface = fonts.cairoBold
        }
        val usedPosterHead = drawRtlAutoFitText(
            canvas, spec.headline.ifBlank { PressTemplateType.INITIATIVE_POSTER.defaultHeadline },
            posterTextLeft, posterTop, posterTextWidth, posterAvailH * 0.48f,
            posterHeadPaint, minTextSize = 20f, maxLines = if (isLandscape) 2 else 3
        )

        val posterBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = if (isLandscape) 23f else 31f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, spec.body.ifBlank { PressTemplateType.INITIATIVE_POSTER.defaultBody },
            posterTextLeft, posterTop + usedPosterHead + (if (isLandscape) 8f else 16f),
            posterTextWidth, max(36f, posterAvailH - usedPosterHead - 16f),
            posterBodyPaint, minTextSize = 16f, maxLines = if (isLandscape) 3 else 7
        )
    }

    // =========================================================================
    // TEMPLATE 5: EXECUTIVE PERSONAL PROFESSIONAL CARD
    // Prominent square/portrait framing of img_hanafy_bio_portrait + credentials bullets + services + QR
    // =========================================================================
    private fun drawProfessionalCardTemplate(
        canvas: Canvas,
        w: Float,
        h: Float,
        spec: PressDesignSpec,
        fonts: FontBundle,
        mshLogo: Bitmap?,
        ennLogo: Bitmap?,
        bioPortrait: Bitmap?,
        qrBitmap: Bitmap?
    ) {
        val isLandscape = spec.aspectRatio == PressAspectRatio.LANDSCAPE
        val pad = if (isLandscape) 32f else 42f

        drawLinearGradientRect(canvas, 0f, 0f, w, h, COLOR_LEADERSHIP_ANCHOR, COLOR_LEADERSHIP_BLUE)
        drawOuterGoldFrame(canvas, w, h, outerStroke = 10f, inset = 20f)

        if (isLandscape) {
            // Executive Split Card for 16:9 Landscape (Portrait + Identity on Right | Credentials + Services + QR on Left)
            val rightColW = w * 0.39f
            val rightPanel = RectF(w - pad - rightColW, pad, w - pad, h - pad)
            drawRoundedPanel(canvas, rightPanel, 22f, COLOR_PETROLEUM_BLUE, COLOR_CHAMPAGNE_GOLD, 2.5f)

            val portraitSize = min(rightPanel.width() - 60f, 260f)
            val portraitRect = RectF(
                rightPanel.centerX() - portraitSize / 2f,
                rightPanel.top + 28f,
                rightPanel.centerX() + portraitSize / 2f,
                rightPanel.top + 28f + portraitSize
            )
            drawSquarePortraitRounded(canvas, bioPortrait, portraitRect, 20f, COLOR_CHAMPAGNE_GOLD, 4f)

            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = 31f
                typeface = fonts.amiriBold
            }
            val nameTop = portraitRect.bottom + 18f
            val usedNameH = drawRtlAutoFitText(
                canvas, spec.headline.ifBlank { PressTemplateType.PROFESSIONAL_CARD.defaultHeadline },
                rightPanel.left + 18f, nameTop, rightPanel.width() - 36f, 92f,
                namePaint, minTextSize = 20f, maxLines = 2, centered = true
            )

            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD_LIGHT
                textSize = 21f
                typeface = fonts.tajawalRegular
            }
            drawRtlAutoFitText(
                canvas, spec.body.ifBlank { PressTemplateType.PROFESSIONAL_CARD.defaultBody },
                rightPanel.left + 18f, nameTop + usedNameH + 8f, rightPanel.width() - 36f,
                max(40f, rightPanel.bottom - (nameTop + usedNameH + 92f)),
                rolePaint, minTextSize = 15f, maxLines = 3, centered = true
            )

            val mshSize = 68f
            val mshRect = RectF(rightPanel.right - 22f - mshSize, rightPanel.bottom - 18f - mshSize, rightPanel.right - 22f, rightPanel.bottom - 18f)
            drawBitmapFitRounded(canvas, mshLogo, mshRect, 12f, COLOR_CHAMPAGNE_GOLD, 2f)
            drawEnnLogoIvoryBadgeRightOf(canvas, ennLogo, rightPanel.left + 20f, mshRect.centerY(), 50f)

            // Left Warm Ivory Credentials & Services Panel
            val leftPanel = RectF(pad, pad, rightPanel.left - 22f, h - pad)
            drawRoundedPanel(canvas, leftPanel, 22f, COLOR_WARM_IVORY, COLOR_CHAMPAGNE_GOLD, 2.5f)
            drawProfessionalDetailsPanel(canvas, leftPanel, spec, fonts, qrBitmap, compact = true)
        } else {
            // Vertical Luxury Executive Profile Card for 1:1, 4:5, 9:16
            val heroH = when (spec.aspectRatio) {
                PressAspectRatio.SQUARE -> h * 0.36f
                PressAspectRatio.PORTRAIT -> h * 0.35f
                PressAspectRatio.STORY -> h * 0.33f
                else -> h * 0.36f
            }
            val heroRect = RectF(pad, pad, w - pad, pad + heroH)
            drawLinearGradientRoundedRect(canvas, heroRect, 24f, COLOR_PETROLEUM_BLUE, COLOR_LEADERSHIP_ANCHOR)
            canvas.drawRoundRect(
                heroRect, 24f, 24f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = COLOR_CHAMPAGNE_GOLD
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
            )

            // Prominent square aspect-preserved Counselor portrait on right
            val portraitSize = min(heroH - 56f, 280f)
            val portraitRect = RectF(
                heroRect.right - 28f - portraitSize,
                heroRect.centerY() - portraitSize / 2f,
                heroRect.right - 28f,
                heroRect.centerY() + portraitSize / 2f
            )
            drawSquarePortraitRounded(canvas, bioPortrait, portraitRect, 22f, COLOR_CHAMPAGNE_GOLD, 4.5f)

            // Identity details on left of portrait
            val idLeft = heroRect.left + 28f
            val idWidth = max(160f, portraitRect.left - 26f - idLeft)
            val mshSize = 76f
            val mshRect = RectF(idLeft, heroRect.top + 24f, idLeft + mshSize, heroRect.top + 24f + mshSize)
            drawBitmapFitRounded(canvas, mshLogo, mshRect, 14f, COLOR_CHAMPAGNE_GOLD, 2f)

            drawPillBadgeRightAligned(
                canvas, spec.badge.ifBlank { "الملف المهني الرسمي" },
                portraitRect.left - 26f, heroRect.top + 28f, 46f,
                COLOR_CHAMPAGNE_GOLD, COLOR_LEADERSHIP_BLUE, fonts.cairoBold
            )

            val nameTop = heroRect.top + 106f
            val namePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = if (spec.aspectRatio == PressAspectRatio.STORY) 44f else 38f
                typeface = fonts.amiriBold
            }
            val usedNameH = drawRtlAutoFitText(
                canvas, spec.headline.ifBlank { PressTemplateType.PROFESSIONAL_CARD.defaultHeadline },
                idLeft, nameTop, idWidth, heroH * 0.34f, namePaint, minTextSize = 24f, maxLines = 2
            )

            val rolePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD_LIGHT
                textSize = 24f
                typeface = fonts.tajawalRegular
            }
            drawRtlAutoFitText(
                canvas, spec.body.ifBlank { PressTemplateType.PROFESSIONAL_CARD.defaultBody },
                idLeft, nameTop + usedNameH + 10f, idWidth,
                max(46f, heroRect.bottom - (nameTop + usedNameH + 24f)),
                rolePaint, minTextSize = 16f, maxLines = 3
            )

            // Bottom Warm Ivory Credentials, Services, ENN & QR Panel
            val detailsRect = RectF(pad, heroRect.bottom + 22f, w - pad, h - pad)
            drawRoundedPanel(canvas, detailsRect, 24f, COLOR_WARM_IVORY, COLOR_CHAMPAGNE_GOLD, 2.5f)
            drawProfessionalDetailsPanel(canvas, detailsRect, spec, fonts, qrBitmap, compact = false, ennLogo = ennLogo)
        }
    }

    private fun drawProfessionalDetailsPanel(
        canvas: Canvas,
        panel: RectF,
        spec: PressDesignSpec,
        fonts: FontBundle,
        qrBitmap: Bitmap?,
        compact: Boolean,
        ennLogo: Bitmap? = null
    ) {
        val innerPad = if (compact) 22f else 32f

        // Bottom strip inside panel: QR + Official Profile Link + optional ENN badge
        val bottomStripH = if (compact) 118f else 166f
        val bottomStripRect = RectF(
            panel.left + innerPad,
            panel.bottom - innerPad - bottomStripH,
            panel.right - innerPad,
            panel.bottom - innerPad
        )
        drawRoundedPanel(canvas, bottomStripRect, 18f, COLOR_LEADERSHIP_BLUE, COLOR_CHAMPAGNE_GOLD, 2f)

        var linkLeft = bottomStripRect.left + 18f
        if (qrBitmap != null) {
            val qrSize = if (compact) 88f else 124f
            val qrRect = RectF(
                linkLeft, bottomStripRect.centerY() - qrSize / 2f,
                linkLeft + qrSize, bottomStripRect.centerY() + qrSize / 2f
            )
            drawQrCodeBox(canvas, qrBitmap, qrRect)
            linkLeft = qrRect.right + 16f
        }

        var linkRight = bottomStripRect.right - 20f
        if (!compact && ennLogo != null) {
            val ennBadgeH = 62f
            val ennW = calculateEnnLogoDrawSize(ennLogo.width, ennLogo.height, ennBadgeH - 16f).first + 24f
            drawEnnLogoIvoryBadgeRightOf(canvas, ennLogo, linkRight - ennW, bottomStripRect.centerY(), ennBadgeH)
            linkRight -= (ennW + 18f)
        }

        val linkWidth = max(120f, linkRight - linkLeft)
        val profileLblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHAMPAGNE_GOLD_LIGHT
            textSize = if (compact) 21f else 26f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, "الملف المهني الرسمي • امسح الرمز للوصول المباشر",
            linkLeft, bottomStripRect.top + (if (compact) 20f else 32f),
            linkWidth, bottomStripH * 0.42f, profileLblPaint, minTextSize = 14f, maxLines = 1
        )
        val profileUrlPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_WARM_IVORY
            textSize = if (compact) 18f else 22f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, formatShortLinkDisplay(spec.sourceUrl),
            linkLeft, bottomStripRect.top + (if (compact) 58f else 86f),
            linkWidth, bottomStripH * 0.38f, profileUrlPaint, minTextSize = 14f, maxLines = 1
        )

        // Services Highlight Box just above bottom strip
        val servicesH = if (compact) 86f else 118f
        val servicesRect = RectF(
            panel.left + innerPad,
            bottomStripRect.top - (if (compact) 14f else 22f) - servicesH,
            panel.right - innerPad,
            bottomStripRect.top - (if (compact) 14f else 22f)
        )
        drawRoundedPanel(canvas, servicesRect, 16f, COLOR_IVORY_ELEVATED, COLOR_SAND_BEIGE, 2f)
        val servicesTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_PETROLEUM_BLUE
            textSize = if (compact) 20f else 25f
            typeface = fonts.cairoBold
        }
        drawRtlAutoFitText(
            canvas, "الخدمات والمسارات المؤسسية المعتمدة",
            servicesRect.left + 16f, servicesRect.top + (if (compact) 10f else 16f),
            servicesRect.width() - 32f, 34f, servicesTitlePaint, minTextSize = 15f, maxLines = 1
        )
        val servicesBodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = if (compact) 18f else 24f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, spec.servicesHighlights,
            servicesRect.left + 16f, servicesRect.top + (if (compact) 42f else 56f),
            servicesRect.width() - 32f, max(32f, servicesH - (if (compact) 48f else 66f)),
            servicesBodyPaint, minTextSize = 14f, maxLines = 2
        )

        // Expertise & Credentials Bullets Area at top of panel
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_LEADERSHIP_BLUE
            textSize = if (compact) 24f else 31f
            typeface = fonts.cairoBold
        }
        val titleTop = panel.top + innerPad
        drawRtlAutoFitText(
            canvas, "أبرز الخبرات والمؤهلات القيادية",
            panel.left + innerPad, titleTop, panel.width() - innerPad * 2, 44f,
            sectionTitlePaint, minTextSize = 18f, maxLines = 1
        )
        val ruleY = titleTop + (if (compact) 38f else 50f)
        canvas.drawLine(
            panel.left + innerPad, ruleY, panel.right - innerPad, ruleY,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD
                strokeWidth = 3f
            }
        )

        val bulletsTop = ruleY + (if (compact) 14f else 22f)
        val bulletsAvailH = max(60f, servicesRect.top - bulletsTop - 14f)
        val bulletsText = spec.expertiseHighlights
            .filter { it.isNotBlank() }
            .joinToString("\n") { "◆  ${it.trim()}" }
            .ifBlank { "◆  الاستشارات الإعلامية وإدارة الأزمات والاتصال الاستراتيجي" }

        val bulletPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = COLOR_CHARCOAL
            textSize = if (compact) 21f else 29f
            typeface = fonts.tajawalRegular
        }
        drawRtlAutoFitText(
            canvas, bulletsText,
            panel.left + innerPad, bulletsTop,
            panel.width() - innerPad * 2, bulletsAvailH,
            bulletPaint, minTextSize = 16f, maxLines = 8
        )
    }

    // =========================================================================
    // SHARED DRAWING PRIMITIVES (RTL TEXT, ENN IVORY BADGE, PORTRAIT, QR)
    // =========================================================================

    private fun drawEnnLogoIvoryBadgeRightOf(
        canvas: Canvas,
        ennLogo: Bitmap?,
        leftX: Float,
        centerY: Float,
        badgeHeight: Float
    ): RectF {
        val paddingH = 14f
        val paddingV = 9f
        val innerH = max(18f, badgeHeight - paddingV * 2f)
        val (logoW, logoH) = if (ennLogo != null) {
            calculateEnnLogoDrawSize(ennLogo.width, ennLogo.height, innerH)
        } else {
            (innerH * 1.91f) to innerH
        }
        val badgeW = logoW + paddingH * 2f
        val rect = RectF(leftX, centerY - badgeHeight / 2f, leftX + badgeW, centerY + badgeHeight / 2f)
        drawRoundedPanel(canvas, rect, 14f, COLOR_WARM_IVORY, COLOR_CHAMPAGNE_GOLD, 2.2f)
        if (ennLogo != null) {
            val dst = RectF(
                rect.centerX() - logoW / 2f,
                rect.centerY() - logoH / 2f,
                rect.centerX() + logoW / 2f,
                rect.centerY() + logoH / 2f
            )
            canvas.drawBitmap(ennLogo, null, dst, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        return rect
    }

    private fun drawQrCodeBox(canvas: Canvas, qrBitmap: Bitmap, boxRect: RectF) {
        drawRoundedPanel(canvas, boxRect, 14f, Color.WHITE, COLOR_CHAMPAGNE_GOLD, 2.5f)
        val inset = 8f
        val dst = RectF(boxRect.left + inset, boxRect.top + inset, boxRect.right - inset, boxRect.bottom - inset)
        canvas.drawBitmap(qrBitmap, null, dst, Paint(Paint.ANTI_ALIAS_FLAG))
    }

    private fun drawCircularPortraitTopAligned(
        canvas: Canvas,
        bitmap: Bitmap?,
        dstRect: RectF,
        borderColor: Int,
        borderWidth: Float
    ) {
        val cx = dstRect.centerX()
        val cy = dstRect.centerY()
        val radius = min(dstRect.width(), dstRect.height()) / 2f
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = COLOR_LEADERSHIP_BLUE })
        if (bitmap != null) {
            val clipPath = Path().apply { addCircle(cx, cy, radius - borderWidth / 2f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(clipPath)
            drawBitmapTopCenterCrop(canvas, bitmap, dstRect)
            canvas.restore()
        }
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = borderWidth
        })
    }

    private fun drawSquarePortraitRounded(
        canvas: Canvas,
        bitmap: Bitmap?,
        dstRect: RectF,
        cornerRadius: Float,
        borderColor: Int,
        borderWidth: Float
    ) {
        drawRoundedPanel(canvas, dstRect, cornerRadius, COLOR_LEADERSHIP_BLUE, borderColor, borderWidth)
        if (bitmap != null) {
            val inner = RectF(
                dstRect.left + borderWidth, dstRect.top + borderWidth,
                dstRect.right - borderWidth, dstRect.bottom - borderWidth
            )
            val clipPath = Path().apply {
                addRoundRect(inner, max(4f, cornerRadius - 3f), max(4f, cornerRadius - 3f), Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            drawBitmapTopCenterCrop(canvas, bitmap, inner)
            canvas.restore()
        }
    }

    private fun drawCircularEmblem(
        canvas: Canvas,
        bitmap: Bitmap?,
        dstRect: RectF,
        bgColor: Int,
        borderColor: Int
    ) {
        val cx = dstRect.centerX()
        val cy = dstRect.centerY()
        val radius = min(dstRect.width(), dstRect.height()) / 2f
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = bgColor })
        if (bitmap != null) {
            val inset = 8f
            val inner = RectF(dstRect.left + inset, dstRect.top + inset, dstRect.right - inset, dstRect.bottom - inset)
            canvas.drawBitmap(bitmap, null, inner, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
        }
        canvas.drawCircle(cx, cy, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            style = Paint.Style.STROKE
            strokeWidth = 4f
        })
    }

    private fun drawBitmapFitRounded(
        canvas: Canvas,
        bitmap: Bitmap?,
        dstRect: RectF,
        cornerRadius: Float,
        borderColor: Int,
        borderWidth: Float
    ) {
        drawRoundedPanel(canvas, dstRect, cornerRadius, COLOR_LEADERSHIP_ANCHOR, borderColor, borderWidth)
        if (bitmap != null) {
            val pad = 4f
            val boxW = max(1f, dstRect.width() - pad * 2)
            val boxH = max(1f, dstRect.height() - pad * 2)
            val scale = min(boxW / max(1, bitmap.width), boxH / max(1, bitmap.height))
            val drawW = bitmap.width * scale
            val drawH = bitmap.height * scale
            val target = RectF(
                dstRect.centerX() - drawW / 2f,
                dstRect.centerY() - drawH / 2f,
                dstRect.centerX() + drawW / 2f,
                dstRect.centerY() + drawH / 2f
            )
            val clipPath = Path().apply {
                addRoundRect(dstRect, cornerRadius, cornerRadius, Path.Direction.CW)
            }
            canvas.save()
            canvas.clipPath(clipPath)
            canvas.drawBitmap(bitmap, null, target, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }
    }

    private fun drawBitmapCenterCrop(canvas: Canvas, bitmap: Bitmap, dstRect: RectF) {
        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        val dstRatio = dstRect.width() / max(1f, dstRect.height())
        val srcRatio = srcW / max(1f, srcH)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = srcH * dstRatio
            val left = ((srcW - cropW) / 2f).roundToInt()
            Rect(left, 0, (left + cropW).roundToInt(), bitmap.height)
        } else {
            val cropH = srcW / dstRatio
            val top = ((srcH - cropH) / 2f).roundToInt()
            Rect(0, top, bitmap.width, (top + cropH).roundToInt())
        }
        canvas.drawBitmap(bitmap, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawBitmapTopCenterCrop(canvas: Canvas, bitmap: Bitmap, dstRect: RectF) {
        val srcW = bitmap.width.toFloat()
        val srcH = bitmap.height.toFloat()
        val dstRatio = dstRect.width() / max(1f, dstRect.height())
        val srcRatio = srcW / max(1f, srcH)
        val srcRect = if (srcRatio > dstRatio) {
            val cropW = srcH * dstRatio
            val left = ((srcW - cropW) / 2f).roundToInt()
            Rect(left, 0, (left + cropW).roundToInt(), bitmap.height)
        } else {
            val cropH = srcW / dstRatio
            // Keep top anchored so the face is never clipped
            Rect(0, 0, bitmap.width, min(bitmap.height, cropH.roundToInt()))
        }
        canvas.drawBitmap(bitmap, srcRect, dstRect, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG))
    }

    private fun drawPillBadgeRightAligned(
        canvas: Canvas,
        text: String,
        rightX: Float,
        topY: Float,
        height: Float,
        fillColor: Int,
        textColor: Int,
        typeface: Typeface
    ): RectF {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = height * 0.48f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val pillW = max(130f, textPaint.measureText(text) + 46f)
        val rect = RectF(rightX - pillW, topY, rightX, topY + height)
        canvas.drawRoundRect(rect, height / 2f, height / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText("$RLM$text", rect.centerX(), baseline, textPaint)
        return rect
    }

    private fun drawPillBadgeLeftAligned(
        canvas: Canvas,
        text: String,
        leftX: Float,
        topY: Float,
        height: Float,
        fillColor: Int,
        textColor: Int,
        typeface: Typeface
    ): RectF {
        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = height * 0.48f
            this.typeface = typeface
            textAlign = Paint.Align.CENTER
        }
        val pillW = max(140f, textPaint.measureText(text) + 52f)
        val rect = RectF(leftX, topY, leftX + pillW, topY + height)
        canvas.drawRoundRect(rect, 14f, 14f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor })
        val fm = textPaint.fontMetrics
        val baseline = rect.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText("$RLM$text", rect.centerX(), baseline, textPaint)
        return rect
    }

    /**
     * Draws RTL Arabic text using StaticLayout with automatic downward font-size fitting so
     * headlines and body paragraphs NEVER clip or overflow outside their container bounds.
     */
    private fun drawRtlAutoFitText(
        canvas: Canvas,
        text: String,
        left: Float,
        top: Float,
        width: Float,
        maxHeight: Float,
        paint: TextPaint,
        minTextSize: Float,
        maxLines: Int,
        centered: Boolean = false
    ): Float {
        val safeText = "$RLM${text.trim()}"
        val safeWidth = max(40, width.roundToInt())
        val workPaint = TextPaint(paint)
        var layout = buildRtlStaticLayout(safeText, workPaint, safeWidth, maxLines, centered)
        while ((layout.height > maxHeight || layout.lineCount > maxLines) && workPaint.textSize > minTextSize) {
            workPaint.textSize = max(minTextSize, workPaint.textSize - 2f)
            layout = buildRtlStaticLayout(safeText, workPaint, safeWidth, maxLines, centered)
        }
        canvas.save()
        canvas.translate(left, top)
        layout.draw(canvas)
        canvas.restore()
        return min(maxHeight, layout.height.toFloat())
    }

    private fun buildRtlStaticLayout(
        text: String,
        paint: TextPaint,
        widthPx: Int,
        maxLines: Int,
        centered: Boolean
    ): StaticLayout {
        return StaticLayout.Builder.obtain(text, 0, text.length, paint, widthPx)
            .setAlignment(if (centered) Layout.Alignment.ALIGN_CENTER else Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.RTL)
            .setLineSpacing(6f, 1.18f)
            .setIncludePad(false)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }

    private fun drawLinearGradientRect(canvas: Canvas, left: Float, top: Float, right: Float, bottom: Float, startColor: Int, endColor: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(left, top, right, bottom, startColor, endColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(left, top, right, bottom, p)
    }

    private fun drawLinearGradientRoundedRect(canvas: Canvas, rect: RectF, radius: Float, startColor: Int, endColor: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, startColor, endColor, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(rect, radius, radius, p)
    }

    private fun drawRoundedPanel(canvas: Canvas, rect: RectF, radius: Float, fillColor: Int, strokeColor: Int, strokeWidth: Float) {
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColor
            style = Paint.Style.FILL
        })
        if (strokeWidth > 0f) {
            canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = strokeColor
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
            })
        }
    }

    private fun drawOuterGoldFrame(canvas: Canvas, w: Float, h: Float, outerStroke: Float, inset: Float) {
        canvas.drawRect(
            outerStroke / 2f, outerStroke / 2f, w - outerStroke / 2f, h - outerStroke / 2f,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = COLOR_CHAMPAGNE_GOLD
                style = Paint.Style.STROKE
                strokeWidth = outerStroke
            }
        )
        canvas.drawRect(
            inset, inset, w - inset, h - inset,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(115, 198, 166, 107)
                style = Paint.Style.STROKE
                strokeWidth = 2.5f
            }
        )
    }

    private fun decodeDrawableSafely(context: Context, @DrawableRes resId: Int): Bitmap? {
        return try {
            val bmp = BitmapFactory.decodeResource(context.resources, resId)
            if (bmp != null) return bmp
            // Fallback for VectorDrawable resources (e.g., ic_initiative_*.xml)
            val drawable = ResourcesCompat.getDrawable(context.resources, resId, context.theme) ?: return null
            val w = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 192
            val h = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 192
            val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val c = Canvas(out)
            drawable.setBounds(0, 0, w, h)
            drawable.draw(c)
            out
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeUriBitmapSafely(context: Context, uri: Uri?): Bitmap? {
        if (uri == null) return null
        return try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun parseHexOrFallback(hex: String, fallback: Int): Int {
        return try {
            Color.parseColor(hex.trim())
        } catch (_: Exception) {
            fallback
        }
    }

    private fun formatShortLinkDisplay(url: String): String {
        val clean = url.trim().removePrefix("https://").removePrefix("http://").trimEnd('/')
        return clean.ifBlank { "egyptnownews.com" }.take(38)
    }
}
