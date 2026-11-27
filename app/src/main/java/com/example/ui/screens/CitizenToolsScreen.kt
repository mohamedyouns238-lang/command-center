package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.MainViewModel
import com.example.UiState
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.tr

data class TrackingResult(
    val category: String,
    val referenceCode: String,
    val title: String,
    val date: String,
    val status: String,
    val reply: String?,
    val isPositive: Boolean
)

@Composable
fun CitizenToolsScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val isEnglish = uiState.isEnglish
    var searchCode by remember { mutableStateOf("") }
    var searchResult by remember { mutableStateOf<TrackingResult?>(null) }
    var hasSearched by remember { mutableStateOf(false) }

    var selectedCourseIndex by remember { mutableIntStateOf(0) }
    var personalNoteText by remember { mutableStateOf("") }
    var savedNoteMessage by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .background(WhiteBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Header
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDeep,
                border = BorderStroke(1.5.dp, GoldPrimary),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(GoldPrimary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Build,
                                    contentDescription = null,
                                    tint = NavyDark,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Text(
                                text = tr(isEnglish, "أدواتي وخدمات المتابعة الذاتية", "Citizen Self-Service Tools"),
                                style = MaterialTheme.typography.titleMedium,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 2,
                                lineHeight = 22.sp,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        PrototypeBadge(text = tr(isEnglish, "خدمة ذاتية", "Self-Service"))
                    }
                    Text(
                        text = tr(
                            isEnglish,
                            "بوابة رقمية مخصصة للمواطنين لتتبع مسار المعاملات والاستعلام بالرقم المرجعي وحساب رسوم البرامج.",
                            "Digital gateway to track submitted applications by reference number and explore training program fees."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = GoldLight
                    )
                }
            }
        }

        // TOOL 1: Application Tracking by Reference Code
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, CardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tr(isEnglish, "تتبع الطلبات والشكاوى بالرقم المرجعي", "Track Requests & Complaints"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyDeep
                        )
                    }

                    Text(
                        text = tr(
                            isEnglish,
                            "أدخل كود المتابعة الرسمي الصادر عند تقديم الطلب (استشارة، شكوى، إعلان، دورة تدريبية، أو مبادرة وطنية):",
                            "Enter your official reference code (consultation, complaint, sponsorship, course, or initiative):"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )

                    OutlinedTextField(
                        value = searchCode,
                        onValueChange = { searchCode = it },
                        label = {
                            Text(
                                tr(
                                    isEnglish,
                                    "الرقم المرجعي (مثال: ${com.example.ui.util.ltrIsolate("INIT-2026-0001")} أو ${com.example.ui.util.ltrIsolate("REF-...")})",
                                    "Reference Code (e.g. INIT-2026-0001)"
                                )
                            )
                        },
                        placeholder = { Text(tr(isEnglish, "أدخل الكود هنا", "Enter code here")) },
                        colors = officialLightTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_tracking_reference_code"),
                        singleLine = true,
                        leadingIcon = {
                            Icon(Icons.Default.QrCode, contentDescription = null, tint = GoldDark)
                        }
                    )

                    Button(
                        onClick = {
                            val code = searchCode.trim().uppercase()
                            hasSearched = true
                            if (code.isBlank()) {
                                searchResult = null
                                return@Button
                            }

                            // 1. Check Initiatives
                            val initMatch = uiState.initiativeRegistrations.firstOrNull {
                                it.referenceCode.equals(code, ignoreCase = true)
                            }
                            if (initMatch != null) {
                                searchResult = TrackingResult(
                                    category = "مبادرة وطنية: ${initMatch.initiativeName}",
                                    referenceCode = initMatch.referenceCode,
                                    title = "طلب انضمام: ${initMatch.applicantName}",
                                    date = initMatch.submittedAt,
                                    status = initMatch.status,
                                    reply = if (initMatch.internalNotes.isNotBlank()) initMatch.internalNotes else "الطلب قيد الفرز والمراجعة بأمانة المبادرات",
                                    isPositive = !initMatch.status.contains("مرفوض")
                                )
                                return@Button
                            }

                            // 2. Check Complaints
                            val compMatch = uiState.submittedComplaints.firstOrNull {
                                it.referenceCode.equals(code, ignoreCase = true)
                            }
                            if (compMatch != null) {
                                searchResult = TrackingResult(
                                    category = "شكوى واستغاثة مواطن",
                                    referenceCode = compMatch.referenceCode,
                                    title = compMatch.subject,
                                    date = compMatch.createdAt,
                                    status = compMatch.status,
                                    reply = if (compMatch.officialReply.isNotBlank()) compMatch.officialReply else "تم قيد الشكوى رسمياً وإحالتها للمتابعة المختصة",
                                    isPositive = true
                                )
                                return@Button
                            }

                            // 3. Check Consultations
                            val consultMatch = uiState.submittedConsultations.firstOrNull {
                                it.referenceCode.equals(code, ignoreCase = true)
                            }
                            if (consultMatch != null) {
                                searchResult = TrackingResult(
                                    category = "استشارة إعلامية",
                                    referenceCode = consultMatch.referenceCode,
                                    title = consultMatch.type.titleArabic,
                                    date = consultMatch.createdAt,
                                    status = consultMatch.status,
                                    reply = if (consultMatch.officialReply.isNotBlank()) consultMatch.officialReply else "الطلب قيد الدراسة بالمكتب الاستشاري",
                                    isPositive = true
                                )
                                return@Button
                            }

                            // 4. Check Course Enrollments
                            val courseMatch = uiState.submittedCourseEnrollments.firstOrNull {
                                it.referenceCode.equals(code, ignoreCase = true)
                            }
                            if (courseMatch != null) {
                                searchResult = TrackingResult(
                                    category = "دورة تدريبية",
                                    referenceCode = courseMatch.referenceCode,
                                    title = courseMatch.courseTitle,
                                    date = courseMatch.createdAt,
                                    status = courseMatch.status,
                                    reply = if (courseMatch.officialReply.isNotBlank()) courseMatch.officialReply else "تم تسجيل بيانات المتدرب بنجاح",
                                    isPositive = true
                                )
                                return@Button
                            }

                            // 5. Check Advertising
                            val adMatch = uiState.submittedAdvertising.firstOrNull {
                                it.referenceCode.equals(code, ignoreCase = true)
                            }
                            if (adMatch != null) {
                                searchResult = TrackingResult(
                                    category = "إعلان ورعاية",
                                    referenceCode = adMatch.referenceCode,
                                    title = adMatch.campaignTitle,
                                    date = adMatch.createdAt,
                                    status = adMatch.status,
                                    reply = if (adMatch.officialReply.isNotBlank()) adMatch.officialReply else "طلب الرعاية قيد التقييم التسويقي",
                                    isPositive = true
                                )
                                return@Button
                            }

                            searchResult = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyDeep,
                            contentColor = WhiteSurface
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_track_reference_code")
                    ) {
                        Icon(Icons.Default.Search, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(tr(isEnglish, "استعلام فوري وتحديث الحالة", "Check Status Now"), fontWeight = FontWeight.Bold)
                    }

                    // Result Display
                    if (hasSearched) {
                        if (searchResult != null) {
                            val res = searchResult!!
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WhiteSurfaceVariant,
                                border = BorderStroke(1.2.dp, GoldPrimary),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = res.category,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = NavyDeep
                                        )
                                        StatusTag(text = res.status, isPositive = res.isPositive)
                                    }
                                    Text(
                                        text = "الكود: ${com.example.ui.util.ltrIsolate(res.referenceCode)} • التاريخ: ${res.date}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Text(
                                        text = "الموضوع: ${res.title}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        color = TextPrimary
                                    )
                                    if (!res.reply.isNullOrBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = NavyDark.copy(alpha = 0.06f),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(8.dp),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(
                                                    Icons.Default.Info,
                                                    contentDescription = null,
                                                    tint = GoldDark,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                                Text(
                                                    text = "الإجراء المتخذ: ${res.reply}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = NavyDeep,
                                                    fontWeight = FontWeight.Medium
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = GoldContainer.copy(alpha = 0.4f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "لم يتم العثور على قيد مطابق للكود «$searchCode». يرجى التأكد من صحة الرمز المدخل والمحاولة مجدداً.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OnGoldContainer,
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // TOOL 2: Course & Consultation Fees Guide
        item {
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, CardBorder),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tr(isEnglish, "دليل البرامج التدريبية المعتمدة والرسوم", "Approved Training Programs & Fees"),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = NavyDeep
                        )
                    }

                    if (uiState.coursesList.isNotEmpty()) {
                        val activeCourse = uiState.coursesList.getOrNull(selectedCourseIndex) ?: uiState.coursesList[0]

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            uiState.coursesList.take(3).forEachIndexed { idx, course ->
                                FilterChip(
                                    selected = selectedCourseIndex == idx,
                                    onClick = { selectedCourseIndex = idx },
                                    label = {
                                        Text(
                                            text = course.title.take(18) + if (course.title.length > 18) "..." else "",
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = WhiteSurfaceVariant,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = activeCourse.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )
                                val formattedFee = com.example.ui.util.formatCourseFee(
                                    fees = activeCourse.fees,
                                    currency = activeCourse.currency,
                                    isEnglish = isEnglish
                                )
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "الرسوم المقررة: $formattedFee • المدة: ${activeCourse.hours} ساعة تدريبية",
                                        "Fee: $formattedFee • Duration: ${activeCourse.hours} training hours"
                                    ),
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = GoldDark
                                )
                                Text(
                                    text = tr(
                                        isEnglish,
                                        "الشهادة: شهادة تخرج رسمية معتمدة برقم قيد موثق من المركز",
                                        "Certificate: Official Center-verified graduation certificate with serial code"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )

                                Button(
                                    onClick = { viewModel.navigateToServiceSubView(4) },
                                    colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDark),
                                    shape = RoundedCornerShape(8.dp),
                                    modifier = Modifier.fillMaxWidth().height(48.dp).padding(top = 6.dp)
                                ) {
                                    Text(
                                        tr(isEnglish, "الانتقال لصفحة التسجيل بالدورة", "Proceed to Course Registration"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
