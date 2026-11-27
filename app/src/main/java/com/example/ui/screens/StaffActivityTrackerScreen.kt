package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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

@Composable
fun StaffActivityTrackerScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    // Operational Alerts
    val urgentComplaints = uiState.submittedComplaints.filter { it.isUrgent && !it.status.contains("مغلقة") }
    val overdueTasks = uiState.tasksList.filter { !it.isCompleted && (it.status == "متأخرة" || it.deadline.contains("أمس")) }
    val stalledProjects = uiState.projectsList.filter { it.status == "متأخرة" }

    Scaffold(
        topBar = {
            Surface(
                color = NavyDeep,
                shadowElevation = 4.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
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
                                text = "مراقبة النشاط ونظام الإنذار المبكر",
                                style = MaterialTheme.typography.titleMedium,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "متابعة نشاط الطاقم ونبض الاتصال والإنذار بالتعطل",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Button(
                        onClick = { viewModel.recordStaffHeartbeat("تسجيل نبض النشاط وتأكيد الجلسة") },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_send_heartbeat")
                    ) {
                        Icon(Icons.Default.MonitorHeart, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تسجيل نبض النشاط", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(WhiteBackground),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Early Warning Alert Banner
            if (urgentComplaints.isNotEmpty() || overdueTasks.isNotEmpty() || stalledProjects.isNotEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = UrgentRedContainer,
                        border = BorderStroke(1.2.dp, UrgentRed.copy(alpha = 0.6f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.WarningAmber, contentDescription = null, tint = UrgentRedText)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("تنبيهات الإنذار المبكر والتدخل الإداري العاجل", style = MaterialTheme.typography.titleMedium, color = UrgentRedText, fontWeight = FontWeight.Bold)
                            }
                            if (urgentComplaints.isNotEmpty()) {
                                Text("• يوجد ${urgentComplaints.size} شكوى إنسانية عاجلة تتطلب اتخاذ قرار سريع اليوم.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (overdueTasks.isNotEmpty()) {
                                Text("• يوجد ${overdueTasks.size} مهام إدارية متأخرة تجاوزت موعد الاستحقاق.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            if (stalledProjects.isNotEmpty()) {
                                Text("• يوجد ${stalledProjects.size} مبادرات وطنية تواجه تباطؤاً في نسب الإنجاز.", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                        }
                    }
                }
            }

            // Heartbeat Summary Metrics
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val activeNowCount = uiState.staffActivityLogs.count { it.status == "نشط" || it.status == "نشط الآن" }
                    val inactiveCount = uiState.staffActivityLogs.count { it.status.contains("غير") || it.status.contains("مجمد") }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("طاقم العمل", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                            Text("${uiState.staffActivityLogs.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SuccessGreenContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, SuccessGreenText.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("نشط الآن", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText)
                            Text("$activeNowCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SuccessGreenText)
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = UrgentRedContainer.copy(alpha = 0.5f),
                        border = BorderStroke(1.dp, UrgentRed.copy(alpha = 0.3f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("غير نشط / مجمد", style = MaterialTheme.typography.labelSmall, color = UrgentRedText)
                            Text("$inactiveCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = UrgentRedText)
                        }
                    }
                }
            }

            // Staff Activity Logs
            item {
                SectionHeader(
                    title = "سجل نبض النشاط وأجهزة المشرفين (Heartbeat Logs)",
                    subtitle = "تتبع نشاط الحسابات والأجهزة والأمان الإداري"
                )
            }

            items(uiState.staffActivityLogs, key = { it.uid }) { log ->
                val isOnline = log.status == "نشط" || log.status == "نشط الآن"
                val isWarning = log.status.contains("غير") || log.status.contains("مجمد")

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, if (isWarning) UrgentRed.copy(alpha = 0.4f) else CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .background(
                                            if (isOnline) SuccessGreenText else if (isWarning) UrgentRedText else AmberPendingText,
                                            CircleShape
                                        )
                                )
                                Text(log.holderName, style = MaterialTheme.typography.titleMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                            }
                            StatusTag(
                                text = log.status,
                                color = if (isOnline) SuccessGreenText else if (isWarning) UrgentRedText else AmberPendingText,
                                backgroundColor = if (isOnline) SuccessGreenContainer else if (isWarning) UrgentRedContainer else AmberPendingContainer
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Text("البريد: ${log.email} • الدور: ${log.role}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)

                        Spacer(modifier = Modifier.height(2.dp))

                        Text("آخر نشاط: ${log.lastActiveAt}", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.SemiBold)

                        Text("الإدارة: ${log.department} • آخر إجراء: ${log.lastAction.ifBlank { "تصفح ومتابعة إدارية" }}", style = MaterialTheme.typography.bodySmall, color = TextMuted)

                        if (isWarning) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = UrgentRedContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.SecurityUpdateWarning, contentDescription = null, tint = UrgentRedText, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("تنبيه أمان: الحساب غير نشط، سيتم تجميد الصلاحيات تلقائياً بعد 30 يوماً لحماية البيانات.", style = MaterialTheme.typography.labelSmall, color = UrgentRedText)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
