package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.UiState
import com.example.model.AuditLogEntry
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

@Composable
fun BackupManagementScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showRestoreSafeguardDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            OfficialTopBar(
                title = "النسخ الاحتياطي والأمان الإداري",
                subtitle = "تأمين وحفظ السجلات، وسجل التدقيق والرقابة",
                showBackButton = true,
                onBackClick = { viewModel.navigateTo(AppDestination.ADMIN_DASHBOARD) }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(WhiteBackground),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Backup Actions Hero
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = NavyDeep,
                    border = BorderStroke(1.2.dp, GoldPrimary),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(imageVector = Icons.Default.Security, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                            Text(
                                text = "حماية البيانات والنسخ الاحتياطي الفوري",
                                style = MaterialTheme.typography.titleMedium,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = "يتم تأمين كافة البيانات السحابية في Firestore مع إمكانية تصدير نسخة مشفرة وموثقة لجميع طلبات المواطنين والقرارات وسجلات الإدارة.",
                            style = MaterialTheme.typography.bodySmall,
                            color = WhiteSurface.copy(alpha = 0.9f),
                            lineHeight = 20.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.exportFullDatabaseBackupJson(context) },
                                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.weight(1f).testTag("btn_export_backup_summary")
                            ) {
                                Icon(imageVector = Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("تصدير لقطة بيانات كاملة (JSON + SHA-256)", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelMedium)
                            }

                            OutlinedButton(
                                onClick = { showRestoreSafeguardDialog = true },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldLight),
                                modifier = Modifier.testTag("btn_restore_safeguard")
                            ) {
                                Icon(imageVector = Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("استعادة موثقة")
                            }
                        }
                    }
                }
            }

            // Data Protection Safeguards Card
            item {
                SectionHeader(
                    title = "ضوابط وسياسات الأمان المعتمدة",
                    subtitle = "معايير الحفاظ على سرية السجلات والخصوصية"
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SecurityPolicyRow(
                            icon = Icons.Default.Lock,
                            title = "التشفير أثناء النقل والتخزين",
                            description = "تعتمد المنظومة معايير تشفير AES-256 وTLS 1.3 لضمان سرية مراسلات واستغاثات المواطنين."
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                        SecurityPolicyRow(
                            icon = Icons.Default.VerifiedUser,
                            title = "قواعد أمان الوصول (Zero-Trust Security Rules)",
                            description = "حصر قراءة وتعديل البيانات الإدارية على الحسابات المسجلة رسمياً في staff_roles/{uid} والنشطة مع فرض TOTP MFA."
                        )
                        HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                        SecurityPolicyRow(
                            icon = Icons.Default.History,
                            title = "سجل التدقيق والرقابة (Audit Trail)",
                            description = "تسجيل غير قابل للتعديل لكافة الإجراءات والقرارات وتعديلات الصلاحيات التي يتخذها المشرفون."
                        )
                    }
                }
            }

            // Audit Logs Section
            item {
                SectionHeader(
                    title = "سجل التدقيق الإداري والعمليات الحديثة",
                    subtitle = "توثيق العمليات الصادرة من أعضاء الإدارة"
                )
            }

            if (uiState.auditLogs.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurfaceVariant,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(imageVector = Icons.Default.CheckCircleOutline, contentDescription = null, tint = SuccessGreenText, modifier = Modifier.size(32.dp))
                            Text(text = "النظام مؤمّن ومستقر بالكامل", style = MaterialTheme.typography.titleSmall, color = NavyDeep, fontWeight = FontWeight.Bold)
                            Text(text = "لا توجد انتهاكات أو عمليات تعديل غير مصرح بها.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                        }
                    }
                }
            } else {
                items(uiState.auditLogs) { log ->
                    AuditLogItemCard(log = log)
                }
            }
        }
    }

    if (showRestoreSafeguardDialog) {
        RealRestoreBackupDialog(
            isRestoring = uiState.isRestoringBackup,
            onDismiss = { showRestoreSafeguardDialog = false },
            onConfirm = { jsonText ->
                viewModel.restoreDatabaseFromBackupJson(jsonText)
                showRestoreSafeguardDialog = false
            }
        )
    }
}

@Composable
fun RealRestoreBackupDialog(
    isRestoring: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var jsonInput by remember { mutableStateOf("") }
    var confirmationWord by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(imageVector = Icons.Default.RestorePage, contentDescription = null, tint = GoldDark)
                Text(
                    text = "استعادة لقطة احتياطية كاملة (JSON)",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "الصق محتوى ملف النسخة الاحتياطية JSON للتحقق من سلامة البصمة (SHA-256) وإعادة إدراج المستندات في Firestore:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = jsonInput,
                    onValueChange = { jsonInput = it },
                    label = { Text("محتوى النسخة الاحتياطية JSON") },
                    placeholder = { Text("{\"metadata\": ... , \"collections\": ...}") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    maxLines = 6
                )

                Text(
                    text = "للتأكيد، يرجى كتابة «استعادة» في الحقل التالي:",
                    style = MaterialTheme.typography.labelSmall,
                    color = UrgentRedText,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = confirmationWord,
                    onValueChange = { confirmationWord = it },
                    label = { Text("اكتب: استعادة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (isRestoring) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = GoldPrimary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("جاري استعادة المستندات والتحقق من البصمة...", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(jsonInput.trim()) },
                enabled = !isRestoring && jsonInput.isNotBlank() && confirmationWord.trim() == "استعادة",
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
            ) {
                Text("بدء الاستعادة")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isRestoring) {
                Text("إلغاء", color = TextMuted)
            }
        }
    )
}

@Composable
fun SecurityPolicyRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, description: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = GoldDark, modifier = Modifier.size(20.dp).padding(top = 2.dp))
        Column {
            Text(text = title, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = TextSecondary, lineHeight = 18.sp)
        }
    }
}

@Composable
fun AuditLogItemCard(log: AuditLogEntry) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = log.actionType, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                if (log.reason.isNotBlank()) {
                    Text(text = log.reason, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Text(text = log.timestamp, style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            StatusTag(
                text = log.resultStatus,
                color = if (log.resultStatus == "SUCCESS") SuccessGreenText else UrgentRedText,
                backgroundColor = if (log.resultStatus == "SUCCESS") SuccessGreenContainer else UrgentRedContainer
            )
        }
    }
}
