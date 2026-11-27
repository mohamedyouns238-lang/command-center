package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.model.BiographySubSection
import com.example.model.CounselorBiography
import com.example.model.InstitutionalPillar
import com.example.model.WelcomeMessageContent
import com.example.ui.theme.*

/**
 * Card displayed in Admin Office Management Tab 4 ("السيرة ومحتوى الأقسام")
 * allowing the Owner to manage the Welcome Message & Institutional Approach.
 */
@Composable
fun WelcomeMessageAdminCard(
    welcomeMessage: WelcomeMessageContent,
    canEdit: Boolean,
    onEdit: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, GoldPrimary),
        shadowElevation = 2.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Campaign,
                        contentDescription = null,
                        tint = GoldDark,
                        modifier = Modifier.size(24.dp)
                    )
                    Column {
                        Text(
                            text = welcomeMessage.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusTag(
                                text = welcomeMessage.badgeText,
                                color = NavyDeep,
                                backgroundColor = WhiteSurfaceVariant
                            )
                            StatusTag(
                                text = if (welcomeMessage.isVisible) "ظاهرة بالرئيسية" else "مخفية",
                                color = if (welcomeMessage.isVisible) SuccessGreenText else UrgentRedText,
                                backgroundColor = if (welcomeMessage.isVisible) SuccessGreenContainer else UrgentRedContainer
                            )
                        }
                    }
                }

                if (canEdit) {
                    Button(
                        onClick = onEdit,
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.testTag("btn_edit_welcome_message")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = GoldPrimary
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("تعديل الرسالة والنهج", style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            HorizontalDivider(color = GoldPrimary.copy(alpha = 0.3f))

            Text(
                text = welcomeMessage.mainBody,
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary,
                lineHeight = 20.sp,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            // Pillars count & summary
            val visiblePillarsCount = welcomeMessage.pillars.count { it.isVisible }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "ركائز النهج المؤسسي: $visiblePillarsCount من ${welcomeMessage.pillars.size} مفعلة",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    fontWeight = FontWeight.SemiBold
                )

                if (welcomeMessage.imageUrl.isNotBlank() && welcomeMessage.isImageVisible) {
                    Text(
                        text = "• صورة مرفقة معتمدة",
                        style = MaterialTheme.typography.labelSmall,
                        color = SuccessGreenText
                    )
                }
            }
        }
    }
}

/**
 * Full dynamic editor for Counselor Biography
 */
@Composable
fun EditBiographyDialog(
    biography: CounselorBiography,
    onDismiss: () -> Unit,
    onSave: (CounselorBiography) -> Unit
) {
    var fullTitle by remember { mutableStateOf(biography.fullTitle) }
    var officialRole by remember { mutableStateOf(biography.officialRole) }
    var briefBio by remember { mutableStateOf(biography.briefBio) }
    var officialMotto by remember { mutableStateOf(biography.officialMotto) }
    var photoUrl by remember { mutableStateOf(biography.photoUrl) }

    var isPhotoVisible by remember { mutableStateOf(biography.isPhotoVisible) }
    var isMottoVisible by remember { mutableStateOf(biography.isMottoVisible) }
    var isDegreesVisible by remember { mutableStateOf(biography.isDegreesVisible) }
    var isAppointmentsVisible by remember { mutableStateOf(biography.isAppointmentsVisible) }
    var isPillarsVisible by remember { mutableStateOf(biography.isPillarsVisible) }

    val degreesList = remember { mutableStateListOf<String>().apply { addAll(biography.academicDegrees) } }
    var newDegreeText by remember { mutableStateOf("") }

    val appointmentsList = remember { mutableStateListOf<String>().apply { addAll(biography.officialAppointments) } }
    var newAppointmentText by remember { mutableStateOf("") }

    val pillarsList = remember { mutableStateListOf<String>().apply { addAll(biography.strategicPillars) } }
    var newPillarText by remember { mutableStateOf("") }

    val customSectionsList = remember {
        mutableStateListOf<BiographySubSection>().apply { addAll(biography.customSections) }
    }
    var newSectionTitle by remember { mutableStateOf("") }
    var newSectionContent by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            photoUrl = uri.toString()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBox,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "إدارة السيرة الذاتية الرسمية",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep
                            )
                            Text(
                                text = "إضافة وتعديل وحذف النصوص والفقرات والصور في Firestore",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_close_edit_bio_dialog")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Content Form (Scrollable)
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section 1: Basic Identity
                    item {
                        Text(
                            text = "١. البيانات الأساسية والمنصب الرسمي",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NavyDeep
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = fullTitle,
                            onValueChange = { fullTitle = it },
                            label = { Text("الاسم واللقب بالكامل") },
                            modifier = Modifier.fillMaxWidth().testTag("input_bio_full_title"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = officialRole,
                            onValueChange = { officialRole = it },
                            label = { Text("الصفة والمنصب الرسمي المعتمد") },
                            modifier = Modifier.fillMaxWidth().testTag("input_bio_role"),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = briefBio,
                            onValueChange = { briefBio = it },
                            label = { Text("النبذة التعريفية والرؤية والنهج المهني") },
                            modifier = Modifier.fillMaxWidth().testTag("input_bio_brief"),
                            minLines = 3,
                            maxLines = 6
                        )
                    }

                    // Section 2: Official Photo & Visibility
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "٢. الصورة الرسمية",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isPhotoVisible) "ظاهرة" else "مخفية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isPhotoVisible) SuccessGreenText else UrgentRedText
                                        )
                                        Switch(
                                            checked = isPhotoVisible,
                                            onCheckedChange = { isPhotoVisible = it }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = photoUrl,
                                        onValueChange = { photoUrl = it },
                                        label = { Text("رابط الصورة أو مسارها") },
                                        placeholder = { Text("أدخل رابطاً أو اختر من الهاتف") },
                                        modifier = Modifier.weight(1f).testTag("input_bio_photo_url"),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("btn_bio_pick_photo")
                                    ) {
                                        Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اختيار صورة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                if (photoUrl.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = photoUrl,
                                            contentDescription = "معاينة الصورة",
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            text = "تم تعيين الصورة الرسمية بنجاح",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreenText
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        TextButton(onClick = { photoUrl = "" }) {
                                            Text("إزالة الصورة", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section 3: Official Motto & Vision
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "٣. الشعار الرسمي / الرؤية والرسالة",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isMottoVisible) "ظاهر" else "مخفي",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isMottoVisible) SuccessGreenText else UrgentRedText
                                        )
                                        Switch(
                                            checked = isMottoVisible,
                                            onCheckedChange = { isMottoVisible = it }
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = officialMotto,
                                    onValueChange = { officialMotto = it },
                                    label = { Text("نص الشعار أو الرؤية الرسمية") },
                                    modifier = Modifier.fillMaxWidth().testTag("input_bio_motto"),
                                    maxLines = 2
                                )
                            }
                        }
                    }

                    // Section 4: Academic Degrees Manager
                    item {
                        SectionListManager(
                            sectionTitle = "٤. المؤهلات والدرجات الأكاديمية",
                            items = degreesList,
                            isVisible = isDegreesVisible,
                            onToggleVisibility = { isDegreesVisible = it },
                            newText = newDegreeText,
                            onNewTextChange = { newDegreeText = it },
                            onAddItem = {
                                if (newDegreeText.isNotBlank()) {
                                    degreesList.add(newDegreeText.trim())
                                    newDegreeText = ""
                                }
                            },
                            onDeleteItem = { index -> degreesList.removeAt(index) },
                            placeholder = "مثال: ماجستير الإعلام الرقمي الحديث والمعاصر"
                        )
                    }

                    // Section 5: Official Appointments Manager
                    item {
                        SectionListManager(
                            sectionTitle = "٥. المناصب والمسؤوليات الرسمية",
                            items = appointmentsList,
                            isVisible = isAppointmentsVisible,
                            onToggleVisibility = { isAppointmentsVisible = it },
                            newText = newAppointmentText,
                            onNewTextChange = { newAppointmentText = it },
                            onAddItem = {
                                if (newAppointmentText.isNotBlank()) {
                                    appointmentsList.add(newAppointmentText.trim())
                                    newAppointmentText = ""
                                }
                            },
                            onDeleteItem = { index -> appointmentsList.removeAt(index) },
                            placeholder = "مثال: رئيس مجلس إدارة مؤسسة..."
                        )
                    }

                    // Section 6: Strategic Pillars Manager
                    item {
                        SectionListManager(
                            sectionTitle = "٦. الركائز والمبادرات المجتمعية",
                            items = pillarsList,
                            isVisible = isPillarsVisible,
                            onToggleVisibility = { isPillarsVisible = it },
                            newText = newPillarText,
                            onNewTextChange = { newPillarText = it },
                            onAddItem = {
                                if (newPillarText.isNotBlank()) {
                                    pillarsList.add(newPillarText.trim())
                                    newPillarText = ""
                                }
                            },
                            onDeleteItem = { index -> pillarsList.removeAt(index) },
                            placeholder = "مثال: إطلاق المبادرات الوطنية..."
                        )
                    }

                    // Section 7: Custom Sub-Sections Manager
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "٧. الأقسام والفقرات الإضافية المخصصة (${customSectionsList.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )

                                customSectionsList.forEachIndexed { index, subSec ->
                                    Surface(
                                        color = WhiteSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, CardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = subSec.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NavyDeep,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            customSectionsList[index] = subSec.copy(isVisible = !subSec.isVisible)
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (subSec.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                            contentDescription = null,
                                                            tint = if (subSec.isVisible) SuccessGreenText else TextMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { customSectionsList.removeAt(index) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = subSec.content,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }

                                // Add new custom subsection form
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(WhiteSurface, RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "إضافة قسم جديد في السيرة الذاتية:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    OutlinedTextField(
                                        value = newSectionTitle,
                                        onValueChange = { newSectionTitle = it },
                                        label = { Text("عنوان القسم الجديد") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = newSectionContent,
                                        onValueChange = { newSectionContent = it },
                                        label = { Text("محتوى الفقرة أو القسم") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2,
                                        maxLines = 4
                                    )
                                    Button(
                                        onClick = {
                                            if (newSectionTitle.isNotBlank() && newSectionContent.isNotBlank()) {
                                                customSectionsList.add(
                                                    BiographySubSection(
                                                        id = "sec_${System.currentTimeMillis()}",
                                                        title = newSectionTitle.trim(),
                                                        content = newSectionContent.trim(),
                                                        isVisible = true,
                                                        sortOrder = customSectionsList.size + 1
                                                    )
                                                )
                                                newSectionTitle = ""
                                                newSectionContent = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        modifier = Modifier.align(Alignment.End),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إضافة القسم", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Dialog Action Buttons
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
                            val updated = biography.copy(
                                fullTitle = fullTitle.trim(),
                                officialRole = officialRole.trim(),
                                briefBio = briefBio.trim(),
                                officialMotto = officialMotto.trim(),
                                photoUrl = photoUrl.trim(),
                                isPhotoVisible = isPhotoVisible,
                                isMottoVisible = isMottoVisible,
                                isDegreesVisible = isDegreesVisible,
                                isAppointmentsVisible = isAppointmentsVisible,
                                isPillarsVisible = isPillarsVisible,
                                academicDegrees = degreesList.toList(),
                                officialAppointments = appointmentsList.toList(),
                                strategicPillars = pillarsList.toList(),
                                customSections = customSectionsList.toList(),
                                updatedAt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                            )
                            onSave(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_save_biography_firestore")
                    ) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ السيرة في السحابة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Reusable helper for managing list of string items (degrees, appointments, pillars) with visibility toggle
 */
@Composable
private fun SectionListManager(
    sectionTitle: String,
    items: MutableList<String>,
    isVisible: Boolean,
    onToggleVisibility: (Boolean) -> Unit,
    newText: String,
    onNewTextChange: (String) -> Unit,
    onAddItem: () -> Unit,
    onDeleteItem: (Int) -> Unit,
    placeholder: String
) {
    Surface(
        color = WhiteSurfaceVariant,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$sectionTitle (${items.size})",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = NavyDeep
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (isVisible) "ظاهرة" else "مخفية",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isVisible) SuccessGreenText else UrgentRedText
                    )
                    Switch(
                        checked = isVisible,
                        onCheckedChange = onToggleVisibility
                    )
                }
            }

            // Existing items
            items.forEachIndexed { index, item ->
                Surface(
                    color = WhiteSurface,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "• $item",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { onDeleteItem(index) },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "حذف العنصر",
                                tint = UrgentRedText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Quick add row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = newText,
                    onValueChange = onNewTextChange,
                    placeholder = { Text(placeholder, style = MaterialTheme.typography.bodySmall) },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = onAddItem,
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("إضافة", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/**
 * Full dynamic editor for Welcome Message & Institutional Approach
 */
@Composable
fun EditWelcomeMessageDialog(
    welcomeMessage: WelcomeMessageContent,
    onDismiss: () -> Unit,
    onSave: (WelcomeMessageContent) -> Unit
) {
    var title by remember { mutableStateOf(welcomeMessage.title) }
    var badgeText by remember { mutableStateOf(welcomeMessage.badgeText) }
    var mainBody by remember { mutableStateOf(welcomeMessage.mainBody) }
    var imageUrl by remember { mutableStateOf(welcomeMessage.imageUrl) }
    var isVisible by remember { mutableStateOf(welcomeMessage.isVisible) }
    var isImageVisible by remember { mutableStateOf(welcomeMessage.isImageVisible) }

    val pillarsList = remember {
        mutableStateListOf<InstitutionalPillar>().apply { addAll(welcomeMessage.pillars) }
    }
    var newPillarTitle by remember { mutableStateOf("") }
    var newPillarDesc by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Campaign,
                            contentDescription = null,
                            tint = GoldDark,
                            modifier = Modifier.size(24.dp)
                        )
                        Column {
                            Text(
                                text = "إدارة رسالة الترحيب والنهج المؤسسي",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep
                            )
                            Text(
                                text = "تحكم ديناميكي في نص الرسالة والصورة والركائز المؤسسية",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("btn_close_edit_welcome_dialog")
                    ) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Scrollable Form
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Section 1: Main Visibility Toggle
                    item {
                        Surface(
                            color = if (isVisible) SuccessGreenContainer.copy(alpha = 0.4f) else UrgentRedContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, if (isVisible) SuccessGreenText.copy(alpha = 0.5f) else UrgentRedText.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "حالة إظهار بطاقة الترحيب والنهج بالصفحة الرئيسية",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    Text(
                                        text = if (isVisible) "الرسالة تظهر لجميع الزوار والمواطنين" else "الرسالة مخفية مؤقتاً عن واجهة التطبيق الرئيسية",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isVisible) SuccessGreenText else UrgentRedText
                                    )
                                }
                                Switch(
                                    checked = isVisible,
                                    onCheckedChange = { isVisible = it },
                                    modifier = Modifier.testTag("switch_welcome_visibility")
                                )
                            }
                        }
                    }

                    // Section 2: Title, Badge, and Body
                    item {
                        Text(
                            text = "نصوص الرسالة الأساسية",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = NavyDeep
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = title,
                                onValueChange = { title = it },
                                label = { Text("عنوان الرسالة") },
                                modifier = Modifier.weight(2f).testTag("input_welcome_title"),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = badgeText,
                                onValueChange = { badgeText = it },
                                label = { Text("الشارة / التصنيف") },
                                modifier = Modifier.weight(1f).testTag("input_welcome_badge"),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = mainBody,
                            onValueChange = { mainBody = it },
                            label = { Text("نص الرسالة والنهج المؤسسي الترحيبي") },
                            modifier = Modifier.fillMaxWidth().testTag("input_welcome_body"),
                            minLines = 3,
                            maxLines = 6
                        )
                    }

                    // Section 3: Welcome Image & PhotoPicker
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "الصورة المصاحبة لرسالة الترحيب",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (isImageVisible) "ظاهرة" else "مخفية",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isImageVisible) SuccessGreenText else UrgentRedText
                                        )
                                        Switch(
                                            checked = isImageVisible,
                                            onCheckedChange = { isImageVisible = it }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = imageUrl,
                                        onValueChange = { imageUrl = it },
                                        label = { Text("رابط الصورة المرفقة") },
                                        placeholder = { Text("أدخل رابطاً أو اختر من الهاتف") },
                                        modifier = Modifier.weight(1f).testTag("input_welcome_image_url"),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.testTag("btn_welcome_pick_image")
                                    ) {
                                        Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اختيار صورة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                if (imageUrl.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = imageUrl,
                                            contentDescription = "معاينة صورة الرسالة",
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(
                                            text = "تم تعيين الصورة المصاحبة للرسالة",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SuccessGreenText
                                        )
                                        Spacer(modifier = Modifier.weight(1f))
                                        TextButton(onClick = { imageUrl = "" }) {
                                            Text("إزالة", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Section 4: Institutional Pillars List
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "ركائز النهج المؤسسي المعتمدة (${pillarsList.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = NavyDeep
                                )

                                pillarsList.forEachIndexed { index, pillar ->
                                    Surface(
                                        color = WhiteSurface,
                                        shape = RoundedCornerShape(8.dp),
                                        border = BorderStroke(1.dp, CardBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = pillar.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = NavyDeep,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    IconButton(
                                                        onClick = {
                                                            pillarsList[index] = pillar.copy(isVisible = !pillar.isVisible)
                                                        },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(
                                                            imageVector = if (pillar.isVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                                            contentDescription = null,
                                                            tint = if (pillar.isVisible) SuccessGreenText else TextMuted,
                                                            modifier = Modifier.size(18.dp)
                                                        )
                                                    }
                                                    IconButton(
                                                        onClick = { pillarsList.removeAt(index) },
                                                        modifier = Modifier.size(32.dp)
                                                    ) {
                                                        Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                            Text(
                                                text = pillar.description,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                lineHeight = 18.sp
                                            )
                                        }
                                    }
                                }

                                // Add new pillar form
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(WhiteSurface, RoundedCornerShape(8.dp))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = "إضافة ركيزة جديدة للنهج المؤسسي:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = NavyDeep
                                    )
                                    OutlinedTextField(
                                        value = newPillarTitle,
                                        onValueChange = { newPillarTitle = it },
                                        label = { Text("عنوان الركيزة") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true
                                    )
                                    OutlinedTextField(
                                        value = newPillarDesc,
                                        onValueChange = { newPillarDesc = it },
                                        label = { Text("شرح وتفاصيل الركيزة") },
                                        modifier = Modifier.fillMaxWidth(),
                                        minLines = 2,
                                        maxLines = 3
                                    )
                                    Button(
                                        onClick = {
                                            if (newPillarTitle.isNotBlank() && newPillarDesc.isNotBlank()) {
                                                pillarsList.add(
                                                    InstitutionalPillar(
                                                        id = "pil_${System.currentTimeMillis()}",
                                                        title = newPillarTitle.trim(),
                                                        description = newPillarDesc.trim(),
                                                        isVisible = true,
                                                        sortOrder = pillarsList.size + 1
                                                    )
                                                )
                                                newPillarTitle = ""
                                                newPillarDesc = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        modifier = Modifier.align(Alignment.End),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إضافة الركيزة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Dialog Action Buttons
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
                            val updated = welcomeMessage.copy(
                                title = title.trim(),
                                badgeText = badgeText.trim(),
                                mainBody = mainBody.trim(),
                                imageUrl = imageUrl.trim(),
                                isVisible = isVisible,
                                isImageVisible = isImageVisible,
                                pillars = pillarsList.toList(),
                                updatedAt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                            )
                            onSave(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.testTag("btn_save_welcome_firestore")
                    ) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ النهج في السحابة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Rich Full CMS Editor for each of the 6 Official Departments
 */
@Composable
fun EditDepartmentProfileDialog(
    department: com.example.model.DepartmentProfile,
    onDismiss: () -> Unit,
    onSave: (com.example.model.DepartmentProfile) -> Unit
) {
    var name by remember { mutableStateOf(department.name) }
    var headerTitle by remember { mutableStateOf(department.headerTitle) }
    var supervisorTitle by remember { mutableStateOf(department.supervisorTitle) }
    var supervisorName by remember { mutableStateOf(department.supervisorName) }
    var summary by remember { mutableStateOf(department.summary) }
    var detailedDescription by remember { mutableStateOf(department.detailedDescription) }
    var contactPhone by remember { mutableStateOf(department.contactPhone) }
    var contactEmail by remember { mutableStateOf(department.contactEmail) }
    var imageUrl by remember { mutableStateOf(department.imageUrl) }
    var notes by remember { mutableStateOf(department.notes) }
    var isActive by remember { mutableStateOf(department.isActive) }

    val servicesList = remember { mutableStateListOf<String>().apply { addAll(department.officialServices) } }
    var newServiceText by remember { mutableStateOf("") }

    val objectivesList = remember { mutableStateListOf<String>().apply { addAll(department.objectives) } }
    var newObjectiveText by remember { mutableStateOf("") }

    val externalLinksList = remember { mutableStateListOf<String>().apply { addAll(department.externalLinks) } }
    var newLinkText by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.Apartment, contentDescription = null, tint = GoldDark, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                text = "إدارة محتوى القسم: ${department.name}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep
                            )
                            Text(
                                text = "تعديل الوصف والخدمات والمشرف والصور والروابط في Firestore",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }

                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Form
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Status Toggle
                    item {
                        Surface(
                            color = if (isActive) SuccessGreenContainer.copy(alpha = 0.4f) else UrgentRedContainer.copy(alpha = 0.4f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isActive) SuccessGreenText.copy(alpha = 0.5f) else UrgentRedText.copy(alpha = 0.5f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isActive) "حالة القسم: مفعّل وظاهر للجمهور" else "حالة القسم: معطل ومخفي مؤقتاً",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isActive) SuccessGreenText else UrgentRedText
                                )
                                Switch(checked = isActive, onCheckedChange = { isActive = it })
                            }
                        }
                    }

                    // Basic Information
                    item {
                        Text(text = "١. البيانات الأساسية والإشراف", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("اسم القسم المعتمد *") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = headerTitle,
                            onValueChange = { headerTitle = it },
                            label = { Text("العنوان التعريفي للقسم (اختياري)") },
                            placeholder = { Text("مثال: منظومة الدعم الإعلامي والإداري") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = supervisorTitle,
                                onValueChange = { supervisorTitle = it },
                                label = { Text("صفة الإشراف") },
                                placeholder = { Text("مثال: المشرف العام") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = supervisorName,
                                onValueChange = { supervisorName = it },
                                label = { Text("اسم المسؤول") },
                                placeholder = { Text("مثال: المستشار د. محمد صالح") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    // Descriptions
                    item {
                        Text(text = "٢. الأوصاف والمهام والاختصاصات", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = summary,
                            onValueChange = { summary = it },
                            label = { Text("النبذة والملخص التنفيذي للقسم") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = detailedDescription,
                            onValueChange = { detailedDescription = it },
                            label = { Text("الوصف التفصيلي والآلية المتبعة") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 6
                        )
                    }

                    // Image Attachment
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = "٣. الصورة والغلاف التعريفي للقسم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = imageUrl,
                                        onValueChange = { imageUrl = it },
                                        label = { Text("رابط الصورة المرفقة") },
                                        placeholder = { Text("أدخل رابطاً أو اختر من الهاتف") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اختيار صورة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                if (imageUrl.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = imageUrl,
                                            contentDescription = "معاينة صورة القسم",
                                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(text = "تم تعيين غلاف القسم بنجاح", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText)
                                        Spacer(modifier = Modifier.weight(1f))
                                        TextButton(onClick = { imageUrl = "" }) {
                                            Text("إزالة", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Services List
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = "٤. قائمة الخدمات المعتمدة للقسم (${servicesList.size})", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                                servicesList.forEachIndexed { index, srv ->
                                    Surface(color = WhiteSurface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = "• $srv", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { servicesList.removeAt(index) }, modifier = Modifier.size(28.dp)) {
                                                Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newServiceText,
                                        onValueChange = { newServiceText = it },
                                        placeholder = { Text("أدخل خدمة جديدة للقسم...", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            if (newServiceText.isNotBlank()) {
                                                servicesList.add(newServiceText.trim())
                                                newServiceText = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إضافة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }

                    // Contact & Links
                    item {
                        Text(text = "٥. التواصل والروابط المباشرة للقسم", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = contactPhone,
                                onValueChange = { contactPhone = it },
                                label = { Text("هاتف / واتساب القسم") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = contactEmail,
                                onValueChange = { contactEmail = it },
                                label = { Text("بريد القسم") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("تعليمات وشروط خاصة بالقسم") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Actions
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val updated = department.copy(
                                name = name.trim(),
                                headerTitle = headerTitle.trim(),
                                supervisorTitle = supervisorTitle.trim(),
                                supervisorName = supervisorName.trim(),
                                summary = summary.trim(),
                                detailedDescription = detailedDescription.trim(),
                                contactPhone = contactPhone.trim(),
                                contactEmail = contactEmail.trim(),
                                imageUrl = imageUrl.trim(),
                                notes = notes.trim(),
                                isActive = isActive,
                                officialServices = servicesList.toList(),
                                objectives = objectivesList.toList(),
                                externalLinks = externalLinksList.toList(),
                                servicesCountText = "${servicesList.size} خدمات معتمدة",
                                updatedAt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                            )
                            onSave(updated)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ بيانات القسم في السحابة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * Rich Full CMS Editor for Courses (إدارة الدورات التدريبية المعتمدة)
 */
@Composable
fun AddEditCourseDialog(
    course: com.example.model.CourseItem?,
    onDismiss: () -> Unit,
    onSave: (com.example.model.CourseItem) -> Unit
) {
    var title by remember { mutableStateOf(course?.title ?: "") }
    var instructor by remember { mutableStateOf(course?.instructor ?: "المستشار د. محمد صالح حنفي") }
    var category by remember { mutableStateOf(course?.category ?: "تدريب إداري وإعلامي") }
    var level by remember { mutableStateOf(course?.level ?: "متقدم") }
    var hoursStr by remember { mutableStateOf((course?.hours ?: 24).toString()) }
    var sessionsStr by remember { mutableStateOf((course?.sessionsCount ?: 8).toString()) }
    var feesStr by remember { mutableStateOf((course?.fees ?: 1500.0).toString()) }
    var currency by remember { mutableStateOf(course?.currency ?: "EGP") }
    var startDate by remember { mutableStateOf(course?.startDate ?: "الأسبوع القادم") }
    var endDate by remember { mutableStateOf(course?.endDate ?: "") }
    var enrollmentStatus by remember { mutableStateOf(course?.enrollmentStatus ?: "متاح للتسجيل") }
    var description by remember { mutableStateOf(course?.description ?: "") }
    var imageUrl by remember { mutableStateOf(course?.imageUrl ?: "") }
    var enrollmentConditions by remember { mutableStateOf(course?.enrollmentConditions ?: "") }
    var certificateType by remember { mutableStateOf(course?.certificateType ?: "شهادة معتمدة من مركز القيادة والتواصل") }
    var isArchived by remember { mutableStateOf(course?.isArchived ?: false) }

    val syllabusList = remember { mutableStateListOf<String>().apply { if (course != null) addAll(course.syllabus) } }
    var newTopicText by remember { mutableStateOf("") }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            imageUrl = uri.toString()
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WhiteSurface,
            border = BorderStroke(1.5.dp, GoldPrimary),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.92f)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(imageVector = Icons.Default.School, contentDescription = null, tint = GoldDark, modifier = Modifier.size(24.dp))
                        Column {
                            Text(
                                text = if (course == null) "إضافة دورة تدريبية جديدة" else "تعديل الدورة: ${course.title}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = NavyDeep
                            )
                            Text(
                                text = "التحكم في الرسوم والمحاور والشهادات وحالة التسجيل في Firestore",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(imageVector = Icons.Default.Close, contentDescription = "إغلاق", tint = TextMuted)
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Form
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Status row
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(text = "حالة التسجيل في الدورة:", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = NavyDeep)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    listOf("متاح للتسجيل", "اكتمل العدد", "مؤجل", "مخفي").forEach { statusOpt ->
                                        FilterChip(
                                            selected = enrollmentStatus == statusOpt,
                                            onClick = { enrollmentStatus = statusOpt },
                                            label = { Text(statusOpt, style = MaterialTheme.typography.labelSmall) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Title & Instructor
                    item {
                        Text(text = "١. عنوان الدورة والمحاضر", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("عنوان الدورة التدريبية *") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = instructor,
                                onValueChange = { instructor = it },
                                label = { Text("المحاضر / المدرب") },
                                modifier = Modifier.weight(1.3f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = category,
                                onValueChange = { category = it },
                                label = { Text("التصنيف") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    // Fees, Hours, and Level
                    item {
                        Text(text = "٢. الرسوم وعدد الساعات والمستوى", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = feesStr,
                                onValueChange = { feesStr = it },
                                label = { Text("الرسوم") },
                                modifier = Modifier.weight(1.2f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = currency,
                                onValueChange = { currency = it },
                                label = { Text("العملة") },
                                modifier = Modifier.weight(0.8f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = hoursStr,
                                onValueChange = { hoursStr = it },
                                label = { Text("الساعات") },
                                modifier = Modifier.weight(0.8f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = level,
                                onValueChange = { level = it },
                                label = { Text("المستوى") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }

                    // Dates & Conditions
                    item {
                        Text(text = "٣. المواعيد وشروط الالتحاق", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = startDate,
                                onValueChange = { startDate = it },
                                label = { Text("تاريخ البدء") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = endDate,
                                onValueChange = { endDate = it },
                                label = { Text("تاريخ الانتهاء") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = enrollmentConditions,
                            onValueChange = { enrollmentConditions = it },
                            label = { Text("شروط الالتحاق وطريقة التسجيل") },
                            placeholder = { Text("مثال: مؤهل عالي أو كادر إعلامي وصحفي...") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 3
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = certificateType,
                            onValueChange = { certificateType = it },
                            label = { Text("نوع الشهادة المعتمدة الممنوحة") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }

                    // Course Image
                    item {
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = "٤. الصورة الرئيسية للدورة", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedTextField(
                                        value = imageUrl,
                                        onValueChange = { imageUrl = it },
                                        label = { Text("رابط صورة الدورة") },
                                        placeholder = { Text("أدخل رابطاً أو اختر من الهاتف") },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.PhotoCamera, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("اختيار صورة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }

                                if (imageUrl.isNotBlank()) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        AsyncImage(
                                            model = imageUrl,
                                            contentDescription = "معاينة صورة الدورة",
                                            modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)),
                                            contentScale = ContentScale.Crop
                                        )
                                        Text(text = "تم تعيين غلاف الدورة بنجاح", style = MaterialTheme.typography.labelSmall, color = SuccessGreenText)
                                        Spacer(modifier = Modifier.weight(1f))
                                        TextButton(onClick = { imageUrl = "" }) {
                                            Text("إزالة", color = UrgentRedText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Description & Syllabus
                    item {
                        Text(text = "٥. الوصف والمحاور التدريبية", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = NavyDeep)
                        Spacer(modifier = Modifier.height(6.dp))
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("وصف وأهداف الدورة التدريبية") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            maxLines = 4
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Surface(
                            color = WhiteSurfaceVariant,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = "محاور المنهج التدريبي (${syllabusList.size})", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = NavyDeep)
                                syllabusList.forEachIndexed { index, topic ->
                                    Surface(color = WhiteSurface, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(text = "${index + 1}. $topic", style = MaterialTheme.typography.bodySmall, color = TextPrimary, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { syllabusList.removeAt(index) }, modifier = Modifier.size(28.dp)) {
                                                Icon(imageVector = Icons.Default.Delete, contentDescription = "حذف", tint = UrgentRedText, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedTextField(
                                        value = newTopicText,
                                        onValueChange = { newTopicText = it },
                                        placeholder = { Text("أدخل محوراً تدريبياً جديداً...", style = MaterialTheme.typography.bodySmall) },
                                        modifier = Modifier.weight(1f),
                                        singleLine = true
                                    )
                                    Button(
                                        onClick = {
                                            if (newTopicText.isNotBlank()) {
                                                syllabusList.add(newTopicText.trim())
                                                newTopicText = ""
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(imageVector = Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("إضافة", style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp), color = CardBorder)

                // Actions
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onDismiss) {
                        Text("إلغاء", color = TextMuted)
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            val updated = (course ?: com.example.model.CourseItem()).copy(
                                id = course?.id ?: "course-${System.currentTimeMillis()}",
                                title = title.trim(),
                                instructor = instructor.trim(),
                                category = category.trim(),
                                level = level.trim(),
                                hours = hoursStr.toIntOrNull() ?: 24,
                                sessionsCount = sessionsStr.toIntOrNull() ?: 8,
                                fees = feesStr.toDoubleOrNull() ?: 1500.0,
                                currency = currency.trim(),
                                startDate = startDate.trim(),
                                endDate = endDate.trim(),
                                enrollmentStatus = enrollmentStatus.trim(),
                                description = description.trim(),
                                imageUrl = imageUrl.trim(),
                                enrollmentConditions = enrollmentConditions.trim(),
                                certificateType = certificateType.trim(),
                                syllabus = syllabusList.toList(),
                                isArchived = isArchived,
                                isVisible = enrollmentStatus != "مخفي",
                                updatedAt = java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
                            )
                            onSave(updated)
                        },
                        enabled = title.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Icon(imageVector = Icons.Default.CloudUpload, contentDescription = null, tint = GoldPrimary, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("حفظ الدورة في السحابة", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

