package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.MainViewModel
import com.example.UiState
import com.example.model.CrmContact
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*

@Composable
fun CrmDirectoryScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("الكل") }
    var contactToEdit by remember { mutableStateOf<CrmContact?>(null) }
    var showAddEditDialog by remember { mutableStateOf(false) }

    val categories = listOf("الكل", "إعلاميون وصحفيون", "مؤسسات وهيئات", "عملاء استشارات", "متدربون وخريجون", "شخصيات عامة")

    val filteredContacts = remember(uiState.crmContacts, searchQuery, selectedCategory) {
        uiState.crmContacts.filter { contact ->
            val matchesCategory = if (selectedCategory == "الكل") true else contact.category == selectedCategory
            val matchesSearch = if (searchQuery.isBlank()) true else {
                contact.fullName.contains(searchQuery, ignoreCase = true) ||
                    contact.organization.contains(searchQuery, ignoreCase = true) ||
                    contact.phone.contains(searchQuery, ignoreCase = true) ||
                    contact.notes.contains(searchQuery, ignoreCase = true)
            }
            matchesCategory && matchesSearch
        }
    }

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
                                text = "دليل العلاقات والمتعاملين CRM",
                                style = MaterialTheme.typography.titleMedium,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = "إدارة جهات الاتصال والشخصيات والمؤسسات الاستراتيجية",
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Button(
                        onClick = {
                            contactToEdit = null
                            showAddEditDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = GoldPrimary, contentColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("btn_add_crm_contact")
                    ) {
                        Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("إضافة جهة", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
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
            // Search and Category Filter
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WhiteSurface,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("بحث بالاسم أو الجهة أو رقم الهاتف...") },
                            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = NavyDeep) },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(onClick = { searchQuery = "" }) {
                                        Icon(Icons.Default.Close, contentDescription = "مسح", tint = TextMuted)
                                    }
                                }
                            },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Categories Horizontal Scroll
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categories.take(3).forEach { category ->
                                val isSelected = selectedCategory == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = WhiteSurface
                                    )
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categories.drop(3).forEach { category ->
                                val isSelected = selectedCategory == category
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategory = category },
                                    label = { Text(category, style = MaterialTheme.typography.labelSmall) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = NavyDeep,
                                        selectedLabelColor = WhiteSurface
                                    )
                                )
                            }
                        }
                    }
                }
            }

            // Results count
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "سجل الاتصالات المسجلة (${filteredContacts.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "تصنيف VIP والمؤسسات",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldDark,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (filteredContacts.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.ContactPhone, contentDescription = null, tint = TextMuted, modifier = Modifier.size(48.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("لا توجد جهات اتصال مطابقة للبحث", style = MaterialTheme.typography.titleSmall, color = TextMuted)
                        }
                    }
                }
            } else {
                items(filteredContacts, key = { it.id }) { contact ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = WhiteSurface,
                        border = BorderStroke(1.dp, if (contact.isVip) GoldPrimary.copy(alpha = 0.8f) else CardBorder),
                        shadowElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = contact.fullName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                    if (contact.isVip) {
                                        StatusTag(
                                            text = "VIP استراتيجي",
                                            color = GoldDark,
                                            backgroundColor = GoldContainer
                                        )
                                    }
                                }
                                StatusTag(
                                    text = contact.category,
                                    color = NavyDeep,
                                    backgroundColor = WhiteBackground
                                )
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "الجهة / الصفة: ${contact.organization.ifBlank { "جهة مستقلة" }}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )

                            if (contact.phone.isNotBlank()) {
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = "الهاتف: ${contact.phone}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyDark,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            if (contact.email.isNotBlank()) {
                                Text(
                                    text = "البريد: ${contact.email}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }

                            if (contact.notes.isNotBlank()) {
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "ملاحظات إدارية: ${contact.notes}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Contact Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    if (contact.phone.isNotBlank()) {
                                        FilledTonalButton(
                                            onClick = {
                                                val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}"))
                                                context.startActivity(intent)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = NavyMedium, contentColor = GoldLight)
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("اتصال", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }

                                        FilledTonalButton(
                                            onClick = {
                                                val cleanNumber = contact.phone.replace("+", "").replace(" ", "").replace("-", "")
                                                val url = "https://wa.me/$cleanNumber"
                                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                                context.startActivity(intent)
                                            },
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = SuccessGreenContainer, contentColor = SuccessGreenText)
                                        ) {
                                            Icon(Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("واتساب", style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = {
                                            contactToEdit = contact
                                            showAddEditDialog = true
                                        },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.Edit, contentDescription = "تعديل", tint = GoldDark, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { viewModel.deleteCrmContact(contact.id) },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Default.DeleteOutline, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEditDialog) {
        AddEditCrmContactDialog(
            contact = contactToEdit,
            onDismiss = {
                showAddEditDialog = false
                contactToEdit = null
            },
            onSave = { updatedContact ->
                viewModel.saveCrmContact(updatedContact)
                showAddEditDialog = false
                contactToEdit = null
            }
        )
    }
}

@Composable
fun AddEditCrmContactDialog(
    contact: CrmContact?,
    onDismiss: () -> Unit,
    onSave: (CrmContact) -> Unit
) {
    var name by remember { mutableStateOf(contact?.fullName ?: "") }
    var organization by remember { mutableStateOf(contact?.organization ?: "") }
    var category by remember { mutableStateOf(contact?.category ?: "إعلاميون وصحفيون") }
    var phone by remember { mutableStateOf(contact?.phone ?: "") }
    var email by remember { mutableStateOf(contact?.email ?: "") }
    var notes by remember { mutableStateOf(contact?.notes ?: "") }
    var isVip by remember { mutableStateOf(contact?.isVip ?: false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val categories = listOf("إعلاميون وصحفيون", "مؤسسات وهيئات", "عملاء استشارات", "متدربون وخريجون", "شخصيات عامة")

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.dp, GoldPrimary),
            modifier = Modifier.fillMaxWidth().padding(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = if (contact == null) "إضافة جهة اتصال / شخصية جديدة" else "تعديل بيانات جهة الاتصال",
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("الاسم الكامل / الصفة *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = organization,
                    onValueChange = { organization = it },
                    label = { Text("المؤسسة / الجريدة / الهيئة") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Category Selector
                Text("التصنيف:", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.take(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    categories.drop(3).forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("الهاتف *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("البريد") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("ملاحظات وتفاصيل التنسيق") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(checked = isVip, onCheckedChange = { isVip = it })
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("تصنيف جهة الاتصال كـ VIP استراتيجي", style = MaterialTheme.typography.bodyMedium, color = NavyDeep, fontWeight = FontWeight.Bold)
                }

                if (errorMessage != null) {
                    Text(errorMessage!!, color = UrgentRedText, style = MaterialTheme.typography.bodySmall)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            if (name.isBlank() || phone.isBlank()) {
                                errorMessage = "يرجى إدخال الاسم ورقم الهاتف على الأقل."
                            } else {
                                onSave(
                                    CrmContact(
                                        id = contact?.id ?: "crm_${System.currentTimeMillis()}",
                                        fullName = name.trim(),
                                        organization = organization.trim(),
                                        category = category,
                                        phone = phone.trim(),
                                        email = email.trim(),
                                        notes = notes.trim(),
                                        isVip = isVip,
                                        lastContactDate = contact?.lastContactDate ?: "2026-11-07"
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep)
                    ) {
                        Text("حفظ جهة الاتصال", color = WhiteSurface)
                    }
                }
            }
        }
    }
}
