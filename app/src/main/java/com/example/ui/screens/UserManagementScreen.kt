package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import com.example.model.AuditLogEntry
import com.example.model.BannedUser
import com.example.model.StaffRole
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

fun LazyListScope.userManagementSection(
    uiState: UiState,
    viewModel: MainViewModel,
    onOpenAddStaff: () -> Unit,
    onOpenAddBan: () -> Unit,
    onOpenRemoveStaff: (Pair<String, String>) -> Unit,
    onOpenUnban: (String) -> Unit
) {
    // 1. Architecture Separation Explanation Card
    item {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = NavyDark,
            border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.8f)),
            shadowElevation = 3.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.AdminPanelSettings, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(24.dp))
                    Text(
                        text = "منظومة إدارة الكوادر، المستخدمين، وضوابط الحظر",
                        style = MaterialTheme.typography.titleMedium,
                        color = WhiteSurface,
                        fontWeight = FontWeight.Bold
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "فصل الإجراءات الإدارية المعتمدة وفق قواعد الأمان:",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldLight,
                    fontWeight = FontWeight.SemiBold
                )

                Spacer(modifier = Modifier.height(6.dp))

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ArchitectureTierItem(
                        number = "١",
                        title = "إلغاء الدور الإداري (Staff Role)",
                        description = "سحب الرتبة الإدارية من Firestore مع الاحتفاظ التام بكافة السجلات والقرارات السابقة."
                    )
                    ArchitectureTierItem(
                        number = "٢",
                        title = "إيقاف تفعيل حساب الطاقم (Deactivation)",
                        description = "تجميد فوري لصلاحيات الوصول إلى مجموعات الإدارة المحمية في قواعد Firestore."
                    )
                    ArchitectureTierItem(
                        number = "٣",
                        title = "حظر طالب الخدمة (Ban System)",
                        description = "تقييد إرسال المعاملات الجديدة (مؤقت أو دائم) في مجموعة banned_users موثقاً بالسبب والوقت."
                    )
                    ArchitectureTierItem(
                        number = "٤",
                        title = "حسابات Firebase Authentication",
                        description = "تعطيل أو حذف حساب المصادقة الأساسي يتطلب Admin SDK أو Cloud Functions خلفية لحماية المفاتيح السرية."
                    )
                }
            }
        }
    }

    // 2. Staff Management Header
    item {
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "طاقم العمل والكوادر الإدارية",
                subtitle = "إدارة الأدوار الرسمية والتحكم في تفعيل الصلاحيات (${uiState.staffRoles.size})"
            )

            Button(
                onClick = onOpenAddStaff,
                colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_add_staff_management")
            ) {
                Icon(imageVector = Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("إضافة موظف", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (uiState.staffRoles.isEmpty()) {
        item {
            EmptyStateCard(message = "لا يوجد أعضاء طاقم مسجلين حالياً.")
        }
    } else {
        items(uiState.staffRoles) { role ->
            val isCurrentOwner = role.isOwner || role.id == "CNafwbZtPpNLNpIbHeYQcLgvKp83"
            val isSelf = role.id == (uiState.currentFirebaseUser?.uid ?: "")

            StaffManagementAdminCard(
                role = role,
                isProtected = isCurrentOwner || isSelf,
                onToggleActive = { viewModel.toggleStaffRoleActive(role.id) },
                onRemoveRole = { onOpenRemoveStaff(role.id to role.displayRoleArabic) }
            )
        }
    }

    // 3. Ban Management Section Header
    item {
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionHeader(
                title = "سجل حظر طالبي الخدمة والجهات",
                subtitle = "تقييد المستخدمين المخالفين والقرارات الصادرة (${uiState.bannedUsers.size})"
            )

            Button(
                onClick = onOpenAddBan,
                colors = ButtonDefaults.buttonColors(containerColor = UrgentRed, contentColor = WhiteSurface),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_open_add_ban_dialog")
            ) {
                Icon(imageVector = Icons.Default.Block, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("تسجيل قرار حظر", fontWeight = FontWeight.Bold, style = MaterialTheme.typography.labelSmall)
            }
        }
    }

    if (uiState.bannedUsers.isEmpty()) {
        item {
            EmptyStateCard(message = "لا توجد قرارات حظر مسجلة حالياً.")
        }
    } else {
        items(uiState.bannedUsers) { ban ->
            BannedUserAdminCard(
                ban = ban,
                onUnban = { onOpenUnban(ban.id) }
            )
        }
    }
}

fun LazyListScope.auditLogsSection(
    uiState: UiState
) {
    item {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = WhiteSurface,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(imageVector = Icons.Default.HistoryEdu, contentDescription = null, tint = NavyDeep, modifier = Modifier.size(28.dp))
                Column {
                    Text(
                        text = "سجل التدقيق الإداري والعمليات المحمية",
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "سجلات موثقة غير قابلة للتعديل أو الحذف، لحماية نزاهة الإجراءات الرسمية (${uiState.auditLogs.size} عملية)",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }
        }
    }

    if (uiState.auditLogs.isEmpty()) {
        item {
            EmptyStateCard(message = "لا توجد عمليات مسجلة في سجل التدقيق حالياً.")
        }
    } else {
        items(uiState.auditLogs) { entry ->
            AuditLogAdminCard(entry = entry)
        }
    }
}

@Composable
fun ArchitectureTierItem(
    number: String,
    title: String,
    description: String
) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = CircleShape,
            color = GoldPrimary.copy(alpha = 0.25f),
            modifier = Modifier.size(20.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(text = number, style = MaterialTheme.typography.labelSmall, color = GoldLight, fontWeight = FontWeight.Bold)
            }
        }
        Column {
            Text(text = title, style = MaterialTheme.typography.labelMedium, color = WhiteSurface, fontWeight = FontWeight.Bold)
            Text(text = description, style = MaterialTheme.typography.bodySmall, color = TextOnDarkSecondary, lineHeight = 16.sp)
        }
    }
}

@Composable
fun StaffManagementAdminCard(
    role: StaffRole,
    isProtected: Boolean,
    onToggleActive: () -> Unit,
    onRemoveRole: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = role.holderName.ifBlank { "موظف معتمد" },
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = if (role.isActive) GoldContainer else UrgentRedContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (role.isActive) "حساب مفعل" else "موقف مؤقتاً",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (role.isActive) OnGoldContainer else UrgentRedText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "${role.displayRoleArabic} • ${role.department}",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            Text(
                text = "UID: ${role.id}",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )

            if (!isProtected) {
                Spacer(modifier = Modifier.height(10.dp))
                HorizontalDivider(color = CardBorder.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onToggleActive,
                        modifier = Modifier.testTag("btn_toggle_active_${role.id}")
                    ) {
                        Text(
                            text = if (role.isActive) "إيقاف التفعيل" else "إعادة التفعيل",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (role.isActive) AmberPendingText else SuccessGreenText,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    TextButton(
                        onClick = onRemoveRole,
                        modifier = Modifier.testTag("btn_remove_staff_${role.id}")
                    ) {
                        Text(
                            text = "إلغاء الدور الإداري",
                            style = MaterialTheme.typography.labelSmall,
                            color = UrgentRedText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            } else if (role.isOwner) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "حساب المالك المعتمد محمي بالكامل ولا يمكن تعطيله أو إزالته",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDark,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun BannedUserAdminCard(
    ban: BannedUser,
    onUnban: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, if (ban.isActive) UrgentRed.copy(alpha = 0.6f) else CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = ban.targetName.ifBlank { ban.targetIdentifier },
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                Surface(
                    color = if (ban.isActive) UrgentRedContainer else SuccessGreenContainer,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = if (ban.isActive) "حظر نشط (${if (ban.isPermanent) "دائم" else ban.bannedUntil})" else "تم رفع الحظر",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (ban.isActive) UrgentRedText else SuccessGreenText,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "المعرف المحظور: ${ban.targetIdentifier} (${if (ban.targetType == "AUTHENTICATED_UID") "حساب UID موثق" else "معرف اتصال عام"})",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            Text(
                text = "نطاق الحظر: ${when (ban.scope) {
                    "ALL_SERVICES" -> "كافة الخدمات العامة ونماذج التواصل"
                    "CONSULTATIONS" -> "طلبات الاستشارات الإعلامية فقط"
                    "COMPLAINTS" -> "شكاوى واستغاثات المواطنين فقط"
                    else -> ban.scope
                }}",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "سبب الحظر الإداري: ${ban.reason}",
                style = MaterialTheme.typography.bodySmall,
                color = UrgentRedText,
                fontWeight = FontWeight.Medium
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "التاريخ: ${ban.createdAt}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )

                if (ban.isActive) {
                    OutlinedButton(
                        onClick = onUnban,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessGreenText),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)
                    ) {
                        Text("رفع الحظر وتسجيل السبب", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                    }
                } else if (ban.unbanReason.isNotBlank()) {
                    Text(
                        text = "سبب الرفع: ${ban.unbanReason} (${ban.unbannedAt})",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }
    }
}

@Composable
fun AuditLogAdminCard(
    entry: AuditLogEntry
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = when {
                        entry.actionType.contains("BANNED") || entry.actionType.contains("DELETED") -> UrgentRedContainer
                        entry.actionType.contains("REMOVED") || entry.actionType.contains("ARCHIVED") -> AmberPendingContainer
                        else -> BlueInfoContainer
                    },
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = entry.actionType,
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            entry.actionType.contains("BANNED") || entry.actionType.contains("DELETED") -> UrgentRedText
                            entry.actionType.contains("REMOVED") || entry.actionType.contains("ARCHIVED") -> AmberPendingText
                            else -> BlueInfoText
                        },
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }

                Text(
                    text = entry.timestamp,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "المنفذ: ${entry.executorRole} (${entry.executorUid}) • المستهدف: [${entry.targetCollection}] ${entry.targetId}",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )

            if (entry.reason.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "السبب والبيان: ${entry.reason}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
            }
        }
    }
}

@Composable
fun AddBanDialog(
    isSubmitting: Boolean,
    errorMessage: String?,
    onDismiss: () -> Unit,
    onConfirm: (targetIdentifier: String, targetType: String, targetName: String, reason: String, scope: String, isPermanent: Boolean, durationDays: Int) -> Unit
) {
    var identifier by remember { mutableStateOf("") }
    var targetType by remember { mutableStateOf("AUTHENTICATED_UID") }
    var targetName by remember { mutableStateOf("") }
    var reason by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf("ALL_SERVICES") }
    var isPermanent by remember { mutableStateOf(true) }
    var durationDays by remember { mutableStateOf("30") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(imageVector = Icons.Default.Block, contentDescription = null, tint = UrgentRed)
                Text(
                    text = "تسجيل قرار حظر مستخدم أو جهة",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "سيتم فرض هذا الحظر في السحابة وتوثيقه في سجل التدقيق الإداري:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )

                OutlinedTextField(
                    value = identifier,
                    onValueChange = { identifier = it },
                    label = { Text("المعرف الرقمي (UID أو رقم مرجعي) *") },
                    placeholder = { Text("e.g. Firebase UID أو معرف المعاملة") },
                    modifier = Modifier.fillMaxWidth().testTag("input_ban_identifier"),
                    singleLine = true,
                    enabled = !isSubmitting
                )

                OutlinedTextField(
                    value = targetName,
                    onValueChange = { targetName = it },
                    label = { Text("اسم المستخدم أو الجهة للتمييز") },
                    modifier = Modifier.fillMaxWidth().testTag("input_ban_name"),
                    singleLine = true,
                    enabled = !isSubmitting
                )

                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب قرار الحظر الإداري *") },
                    placeholder = { Text("تكرار البلاغات الكيدية / مخالفة الضوابط...") },
                    modifier = Modifier.fillMaxWidth().testTag("input_ban_reason"),
                    maxLines = 3,
                    enabled = !isSubmitting
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("حظر دائم:", style = MaterialTheme.typography.bodySmall)
                    Switch(
                        checked = isPermanent,
                        onCheckedChange = { isPermanent = it },
                        enabled = !isSubmitting
                    )
                }

                if (!isPermanent) {
                    OutlinedTextField(
                        value = durationDays,
                        onValueChange = { durationDays = it },
                        label = { Text("مدة الحظر بالأيام") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        enabled = !isSubmitting
                    )
                }

                if (errorMessage != null) {
                    Text(text = errorMessage, color = UrgentRedText, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        identifier.trim(),
                        targetType,
                        targetName.trim(),
                        reason.trim(),
                        scope,
                        isPermanent,
                        durationDays.toIntOrNull() ?: 30
                    )
                },
                enabled = !isSubmitting && identifier.isNotBlank() && reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = UrgentRed),
                modifier = Modifier.testTag("btn_confirm_add_ban")
            ) {
                Text("إصدار قرار الحظر", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun UnbanDialog(
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "رفع قرار الحظر الإداري",
                style = MaterialTheme.typography.titleLarge,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "يرجى تدوين سبب ومبرر رفع الحظر ليتم حفظه في سجل التدقيق الإداري:",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("سبب رفع الحظر *") },
                    placeholder = { Text("مثال: انتهاء فترة العقوبة الإدارية / التماس مقبول") },
                    modifier = Modifier.fillMaxWidth().testTag("input_unban_reason"),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (reason.isNotBlank()) onConfirm(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SuccessGreenText),
                modifier = Modifier.testTag("btn_confirm_unban")
            ) {
                Text("تأكيد رفع الحظر", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}

@Composable
fun RemoveStaffConfirmDialog(
    targetRoleTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (reason: String) -> Unit
) {
    var reason by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "تأكيد إلغاء الدور الإداري للموظف",
                style = MaterialTheme.typography.titleLarge,
                color = UrgentRedText,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "أنت على وشك إلغاء الدور الإداري ($targetRoleTitle).\n• سيتم سحب الصلاحيات الإدارية فوراً.\n• سيتم الاحتفاظ التام بكافة السجلات والقرارات والمهام السابقة للموظف لحماية التوثيق.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextPrimary
                )
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("السبب الإداري لإلغاء الدور *") },
                    placeholder = { Text("مثال: انتهاء التكليف / إعادة هيكلة القسم") },
                    modifier = Modifier.fillMaxWidth().testTag("input_remove_staff_reason"),
                    maxLines = 3
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (reason.isNotBlank()) onConfirm(reason) },
                enabled = reason.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = UrgentRed),
                modifier = Modifier.testTag("btn_confirm_remove_staff")
            ) {
                Text("تأكيد إلغاء الدور", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("إلغاء")
            }
        }
    )
}
