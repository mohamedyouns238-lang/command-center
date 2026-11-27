package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.example.MainViewModel
import com.example.UiState
import java.io.File
import java.io.FileOutputStream
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*

@Composable
fun ReportsAndAssistantScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    initialTab: Int = 0, // 0 = مركز التقارير والتصدير, 1 = المساعد الذكي
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var activeTab by remember { mutableStateOf(initialTab) }
    var selectedReportType by remember { mutableStateOf("تقرير الأداء الإداري والمهام") }
    var customAssistantPrompt by remember { mutableStateOf("") }

    val reportTypes = listOf(
        "تقرير الأداء الإداري والمهام",
        "تقرير الشكاوى واستجابة المواطنين",
        "تقرير المشروعات والمبادرات",
        "تقرير الإيرادات والتحصيل المالي"
    )

    // Generate real dynamic report text based on current actual uiState
    val currentReportContent = remember(selectedReportType, uiState) {
        val sb = StringBuilder()
        when (selectedReportType) {
            "تقرير الأداء الإداري والمهام" -> {
                val totalTasks = uiState.tasksList.size
                val completed = uiState.tasksList.count { it.isCompleted }
                val overdue = uiState.tasksList.count { it.status == "متأخرة" || (it.deadline.contains("أمس") && !it.isCompleted) }
                val decisionsCount = uiState.decisionsList.size

                sb.append("═══════════════════════════════════════════\n")
                sb.append("تقرير الأداء الإداري وسير العمل التنفيذي\n")
                sb.append("مركز القيادة والتواصل - د. محمد صالح حنفي\n")
                sb.append("تاريخ التقرير: 2026-11-07\n")
                sb.append("═══════════════════════════════════════════\n\n")
                sb.append("• إجمالي المهام المسجلة: $totalTasks مهمة\n")
                sb.append("• المهام المكتملة بنجاح: $completed مهمة (${if (totalTasks > 0) (completed * 100) / totalTasks else 0}%)\n")
                sb.append("• المهام المتأخرة أو العاجلة: $overdue مهمة\n")
                sb.append("• إجمالي القرارات الإدارية الموثقة: $decisionsCount قرار\n\n")
                sb.append("تفاصيل المهام النشطة:\n")
                uiState.tasksList.take(5).forEachIndexed { idx, task ->
                    sb.append("${idx + 1}. ${task.title} | المكلف: ${task.assignee} | الأولوية: ${task.priority} | الحالة: ${task.status}\n")
                }
            }
            "تقرير الشكاوى واستجابة المواطنين" -> {
                val totalComplaints = uiState.submittedComplaints.size
                val urgentCount = uiState.submittedComplaints.count { it.isUrgent }
                val resolvedCount = uiState.submittedComplaints.count { it.status.contains("مغلقة") || it.status.contains("تم") }

                sb.append("═══════════════════════════════════════════\n")
                sb.append("تقرير شكاوى واستغاثات المواطنين\n")
                sb.append("مركز القيادة والتواصل - د. محمد صالح حنفي\n")
                sb.append("═══════════════════════════════════════════\n\n")
                sb.append("• إجمالي الشكاوى والاستغاثات: $totalComplaints\n")
                sb.append("• الحالات الإنسانية العاجلة: $urgentCount\n")
                sb.append("• الشكاوى المعالجة والمنجزة: $resolvedCount\n\n")
                sb.append("بيان بأحدث الشكاوى:\n")
                uiState.submittedComplaints.take(5).forEachIndexed { idx, comp ->
                    sb.append("${idx + 1}. ${comp.subject} | المواطن: ${comp.citizenName} (${comp.governorate}) | عاجل: ${if (comp.isUrgent) "نعم" else "لا"} | الحالة: ${comp.status}\n")
                }
            }
            "تقرير المشروعات والمبادرات" -> {
                val totalProjects = uiState.projectsList.size
                val avgProgress = if (totalProjects > 0) uiState.projectsList.sumOf { it.completionPercentage } / totalProjects else 0

                sb.append("═══════════════════════════════════════════\n")
                sb.append("تقرير المشروعات والمبادرات الوطنية\n")
                sb.append("مركز القيادة والتواصل - د. محمد صالح حنفي\n")
                sb.append("═══════════════════════════════════════════\n\n")
                sb.append("• إجمالي المشروعات والمبادرات: $totalProjects مشروع\n")
                sb.append("• متوسط نسبة الإنجاز العام: $avgProgress%\n\n")
                sb.append("موقف المشروعات:\n")
                uiState.projectsList.forEachIndexed { idx, proj ->
                    sb.append("${idx + 1}. ${proj.name} | الإشراف: ${proj.manager} | الإنجاز: ${proj.completionPercentage}% | الحالة: ${proj.status}\n")
                }
            }
            else -> {
                val totalCourses = uiState.coursesList.size
                val totalEnrollments = uiState.submittedCourseEnrollments.size
                val paidEnrollments = uiState.submittedCourseEnrollments.count { it.paymentStatus == "مسدد بالكامل" }
                val adsCount = uiState.submittedAdvertising.size

                sb.append("═══════════════════════════════════════════\n")
                sb.append("تقرير الإيرادات والتحصيل المالي والتدريب\n")
                sb.append("مركز القيادة والتواصل - د. محمد صالح حنفي\n")
                sb.append("═══════════════════════════════════════════\n\n")
                sb.append("• عدد البرامج التدريبية المعتمدة: $totalCourses\n")
                sb.append("• إجمالي قيود المتدربين: $totalEnrollments\n")
                sb.append("• القيود المسددة بالكامل: $paidEnrollments\n")
                sb.append("• طلبات الإعلان والرعايات الواردة: $adsCount\n")
                sb.append("• قناة السداد الرسمية: إنستاباي والمحافظ الإلكترونية المعتمدة\n")
            }
        }
        sb.toString()
    }

    Scaffold(
        topBar = {
            Surface(
                color = NavyDeep,
                shadowElevation = 4.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = { viewModel.navigateBack() }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "رجوع", tint = GoldLight)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Column {
                                Text(
                                    text = if (activeTab == 0) "مركز التقارير وتصدير البيانات" else "المساعد الإداري الذكي للمركز",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = WhiteSurface,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                                Text(
                                    text = if (activeTab == 0) "توليد تقارير أداء فورية وتصديرها ومشاركتها" else "تحليل تشغيلي لحظي ودعم اتخاذ القرار",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = GoldLight,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (activeTab == 0) {
                            Button(
                                onClick = {
                                    val intent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, selectedReportType)
                                        putExtra(Intent.EXTRA_TEXT, currentReportContent)
                                    }
                                    context.startActivity(Intent.createChooser(intent, "تصدير ومشاركة التقرير الإداري"))
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("btn_export_report")
                            ) {
                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تصدير ومشاركة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    TabRow(
                        selectedTabIndex = activeTab,
                        containerColor = NavyMedium,
                        contentColor = GoldPrimary,
                        modifier = Modifier.clip(RoundedCornerShape(10.dp))
                    ) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = {
                                Text("تصدير التقارير الإدارية", fontWeight = if (activeTab == 0) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false)
                            }
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = {
                                Text("المساعد الإداري الذكي", fontWeight = if (activeTab == 1) FontWeight.Bold else FontWeight.Normal, maxLines = 1, softWrap = false)
                            }
                        )
                    }
                }
            }
        }
    ) { paddingValues ->
        if (activeTab == 0) {
            // REPORTS EXPORT TAB
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Report Type Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("اختر نوع التقرير الإداري المطلوب استخراجه:", style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)

                            reportTypes.forEach { type ->
                                val isSelected = selectedReportType == type
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isSelected) GoldContainer else WhiteSurface,
                                    border = BorderStroke(1.dp, if (isSelected) GoldDark else CardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { selectedReportType = type }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            type,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) OnGoldContainer else TextPrimary
                                        )
                                        RadioButton(
                                            selected = isSelected,
                                            onClick = { selectedReportType = type },
                                            colors = RadioButtonDefaults.colors(selectedColor = GoldDark)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Preview Card
                item {
                    SectionHeader(
                        title = "معاينة التقرير الجاهز للتصدير والمشاركة",
                        subtitle = "بيانات حية مستمدة من قواعد البيانات الفعلية"
                    )
                }

                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = currentReportContent,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextPrimary,
                                lineHeight = 20.sp
                            )
                        }
                    }
                }

                item {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = {
                                exportReportToPdf(context, selectedReportType, currentReportContent)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_export_pdf")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = GoldPrimary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تصدير وطباعة تقرير PDF رسمي", fontWeight = FontWeight.Bold, color = WhiteSurface)
                        }

                        Button(
                            onClick = {
                                exportReportToCsv(context, selectedReportType, selectedReportType, uiState)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = GoldDark),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_export_csv")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, tint = WhiteSurface)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("تصدير جدول بيانات Excel (CSV معتمد)", fontWeight = FontWeight.Bold, color = WhiteSurface)
                        }

                        OutlinedButton(
                            onClick = {
                                val intent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, selectedReportType)
                                    putExtra(Intent.EXTRA_TEXT, currentReportContent)
                                }
                                context.startActivity(Intent.createChooser(intent, "إرسال التقرير عبر واتساب أو البريد"))
                            },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, NavyDeep),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_share_text")
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = NavyDeep)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("مشاركة التقرير نصياً (WhatsApp / Email)", fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                    }
                }
            }
        } else {
            // SMART ASSISTANT TAB
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .background(WhiteBackground),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header Banner
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NavyDeep,
                        border = BorderStroke(1.2.dp, GoldPrimary),
                        shadowElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("المساعد الإداري الذكي لمنظومة القيادة", style = MaterialTheme.typography.titleMedium, color = WhiteSurface, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "يقوم بتحليل المؤشرات التشغيلية والمهام والشكاوى والمصروفات فورياً وتقديم توصيات تنفيذية مباشرة.",
                                style = MaterialTheme.typography.bodySmall,
                                color = GoldLight
                            )
                        }
                    }
                }

                // Preset Queries
                item {
                    Text("الاستفسارات والتقارير التنفيذية السريعة:", style = MaterialTheme.typography.labelMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                }

                item {
                    val presets = listOf(
                        "ما هي المهام العاجلة المتأخرة التي تتطلب تدخلاً فورياً؟",
                        "ما هو موقف الشكاوى الإنسانية العاجلة اليوم؟",
                        "لخص موقف الإيرادات ومتحصلات الدورات والإعلانات",
                        "ما هي المواعيد واللقاءات القادمة هذا الأسبوع؟",
                        "أعطني تقريراً تحليلياً شاملاً عن حالة المركز"
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { preset ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WhiteSurface,
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.askSmartAssistant(preset)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        Icon(Icons.Default.HelpOutline, contentDescription = null, tint = GoldDark, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(preset, style = MaterialTheme.typography.bodySmall, color = NavyDeep, fontWeight = FontWeight.SemiBold)
                                    }
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Custom Query Input
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("أو اكتب استفسارك الإداري المخصص:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            OutlinedTextField(
                                value = customAssistantPrompt,
                                onValueChange = { customAssistantPrompt = it },
                                placeholder = { Text("مثال: اعرض لي ملخص المشروعات المتأخرة...") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = {
                                    if (customAssistantPrompt.isNotBlank()) {
                                        viewModel.askSmartAssistant(customAssistantPrompt)
                                        customAssistantPrompt = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Icon(Icons.Default.Send, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("تحليل الإجابة", style = MaterialTheme.typography.labelSmall, color = WhiteSurface)
                            }
                        }
                    }
                }

                // Assistant Response
                val assistantReply = uiState.smartAssistantResponse
                if (!assistantReply.isNullOrBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.2.dp, GoldPrimary),
                            shadowElevation = 2.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Psychology, contentDescription = null, tint = GoldDark)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("نتيجة التحليل الإداري الذكي", style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                                    }

                                    IconButton(onClick = { viewModel.clearSmartAssistantResponse() }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح", tint = TextMuted)
                                    }
                                }

                                HorizontalDivider(color = GoldPrimary.copy(alpha = 0.3f))

                                Text(
                                    text = assistantReply,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun exportReportToPdf(context: Context, title: String, content: String) {
    try {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // Header Background
        val headerPaint = Paint().apply {
            color = AndroidColor.parseColor("#142C45")
            style = Paint.Style.FILL
        }
        canvas.drawRect(0f, 0f, 595f, 70f, headerPaint)

        // Gold separator line
        val goldPaint = Paint().apply {
            color = AndroidColor.parseColor("#C6A66B")
            strokeWidth = 3f
        }
        canvas.drawLine(0f, 70f, 595f, 70f, goldPaint)

        // Title in header
        val titlePaint = Paint().apply {
            color = AndroidColor.WHITE
            textSize = 14f
            isFakeBoldText = true
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("مركز القيادة والتواصل - د. محمد صالح حنفي", 565f, 32f, titlePaint)

        val subTitlePaint = Paint().apply {
            color = AndroidColor.parseColor("#EAD9B7")
            textSize = 11f
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText(title, 565f, 52f, subTitlePaint)

        // Content lines
        val textPaint = Paint().apply {
            color = AndroidColor.parseColor("#1F2730")
            textSize = 10f
            textAlign = Paint.Align.RIGHT
        }

        var yPos = 105f
        val lines = content.lines()
        for (line in lines) {
            if (yPos > 800f) break
            val trimmed = line.trim()
            if (trimmed.startsWith("═") || trimmed.startsWith("─")) {
                canvas.drawLine(30f, yPos, 565f, yPos, goldPaint)
                yPos += 14f
                continue
            }
            if (trimmed.isNotBlank()) {
                canvas.drawText(trimmed, 565f, yPos, textPaint)
            }
            yPos += 15f
        }

        pdfDocument.finishPage(page)

        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()
        val outputFile = File(reportsDir, "report_${System.currentTimeMillis()}.pdf")
        val outputStream = FileOutputStream(outputFile)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        val fileUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "تصدير وحفظ ملف PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "فشل إنشاء ملف PDF: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

private fun exportReportToCsv(context: Context, title: String, reportType: String, uiState: UiState) {
    try {
        val sb = StringBuilder()
        // UTF-8 BOM so Excel displays Arabic cleanly
        sb.append("\uFEFF")

        when (reportType) {
            "تقرير الأداء الإداري والمهام" -> {
                sb.append("م,عنوان المهمة,المكلف,الأولوية,الحالة,موعد التسليم,القسم\n")
                uiState.tasksList.forEachIndexed { idx, task ->
                    sb.append("${idx + 1},\"${task.title.replace("\"", "\"\"")}\",\"${task.assignee}\",\"${task.priority}\",\"${task.status}\",\"${task.deadline}\",\"${task.department}\"\n")
                }
            }
            "تقرير الشكاوى واستجابة المواطنين" -> {
                sb.append("م,كود المرجع,المواطن,المحافظة,الموضوع,عاجل,الحالة,تاريخ التسجيل\n")
                uiState.submittedComplaints.forEachIndexed { idx, c ->
                    sb.append("${idx + 1},\"${c.referenceCode}\",\"${c.citizenName}\",\"${c.governorate}\",\"${c.subject.replace("\"", "\"\"")}\",\"${if (c.isUrgent) "عاجل" else "عادي"}\",\"${c.status}\",\"${c.createdAt}\"\n")
                }
            }
            "تقرير المشروعات والمبادرات" -> {
                sb.append("م,اسم المشروع,المشرف,نسبة الإنجاز,الحالة,المهام المكتملة\n")
                uiState.projectsList.forEachIndexed { idx, p ->
                    sb.append("${idx + 1},\"${p.name.replace("\"", "\"\"")}\",\"${p.manager}\",${p.completionPercentage}%,\"${p.status}\",${p.completedSubtasksCount}\n")
                }
            }
            else -> {
                sb.append("م,كود الحجز,اسم المتدرب,رقم الهاتف,اسم الدورة,حالة السداد,حالة الحضور\n")
                uiState.submittedCourseEnrollments.forEachIndexed { idx, e ->
                    sb.append("${idx + 1},\"${e.referenceCode}\",\"${e.traineeName}\",\"${e.phone}\",\"${e.courseTitle.replace("\"", "\"\"")}\",\"${e.paymentStatus}\",\"${e.attendanceStatus}\"\n")
                }
            }
        }

        val reportsDir = File(context.cacheDir, "reports")
        if (!reportsDir.exists()) reportsDir.mkdirs()
        val outputFile = File(reportsDir, "report_${System.currentTimeMillis()}.csv")
        outputFile.writeText(sb.toString(), Charsets.UTF_8)

        val fileUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outputFile
        )

        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, fileUri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "تصدير جدول بيانات Excel (CSV)"))
    } catch (e: Exception) {
        Toast.makeText(context, "فشل تصدير ملف Excel: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
