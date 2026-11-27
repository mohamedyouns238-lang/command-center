package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.model.MediaUnionConstants
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.ltrIsolate
import com.example.ui.util.tr

@Composable
fun MediaUnionMembershipScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val isEnglish = uiState.isEnglish
    val mediaUnionEntity = uiState.officialEntities.find { it.id == "entity_media_union" }
        ?: com.example.model.OfficialEntityCatalog.entities.first { it.id == "entity_media_union" }
    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var governorate by remember { mutableStateOf("") }
    var selectedSpecialty by remember { mutableStateOf(MediaUnionConstants.mediaSpecialties.first()) }
    var organization by remember { mutableStateOf("") }
    var yearsOfExperience by remember { mutableStateOf("") }
    var portfolioUrl by remember { mutableStateOf("") }
    var selectedMembershipType by remember { mutableStateOf(MediaUnionConstants.membershipTypes.first()) }
    var notes by remember { mutableStateOf("") }
    var trackRefInput by remember { mutableStateOf("") }

    val trackedApp = remember(trackRefInput, uiState.mediaUnionApplications) {
        val clean = trackRefInput.trim()
        if (clean.length < 4) null
        else uiState.mediaUnionApplications.find { it.referenceCode.equals(clean, ignoreCase = true) }
    }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("media_union_portal_screen"),
        topBar = {
            OfficialTopBar(
                title = tr(isEnglish, "اتحاد إعلاميين مصر", "Egyptian Media Union"),
                subtitle = tr(isEnglish, "تحت التأسيس • بوابة طلبات العضوية والتأهيل", "Under Founding • Membership & Training Portal"),
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    if (uiState.isCurrentStaffOwner) {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER) },
                            modifier = Modifier.testTag("btn_media_union_owner_review")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = tr(isEnglish, "مراجعة طلبات العضوية", "Review Membership Applications"),
                                tint = MshChampagneGold
                            )
                        }
                    }
                }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .background(MshIvory),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 84.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Official Union Hero with Uncropped Logo
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MshLeadershipBlue,
                    border = BorderStroke(1.5.dp, MshChampagneGold),
                    shadowElevation = 6.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhite,
                            border = BorderStroke(1.5.dp, MshChampagneGold),
                            modifier = Modifier
                                .fillMaxWidth(0.72f)
                                .height(185.dp)
                                .testTag("img_media_union_official_logo")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_entity_media_union),
                                contentDescription = "الشعار الرسمي لاتحاد إعلاميين مصر تحت التأسيس",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                        }

                        Surface(
                            color = MshChampagneGold,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = tr(isEnglish, "كيان مهني إعلامي • تحت التأسيس", "Professional Media Entity • Under Founding"),
                                style = MaterialTheme.typography.labelSmall,
                                color = MshLeadershipAnchor,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = tr(isEnglish, "اتحاد إعلاميين مصر (تحت التأسيس)", "Egyptian Media Union (Under Founding)"),
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = tr(
                                isEnglish,
                                "مظلة مهنية تجمع الصحفيين والإعلاميين وصنّاع المحتوى الملتزمين بميثاق الشرف الإعلامي لتطوير الأداء المهني، التدريب التخصصي، والتكافل النقابي.",
                                "A professional umbrella uniting journalists, broadcasters, and content creators committed to the Media Code of Ethics for training and institutional collaboration."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = OffWhiteText,
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )

                        if (mediaUnionEntity.facebookUrl.startsWith("https://")) {
                            com.example.ui.components.EntityOfficialFacebookButton(
                                entityId = mediaUnionEntity.id,
                                facebookUrl = mediaUnionEntity.facebookUrl,
                                isEnglish = isEnglish
                            )
                        }
                    }
                }
            }

            // 2. Membership Application Form
            item {
                SectionHeader(
                    title = tr(isEnglish, "نموذج طلب العضوية التأسيسية", "Founding Membership Application"),
                    subtitle = tr(isEnglish, "تقديم طلب القيد والانضمام ومراجعته عبر لجنة القيد", "Submit your application for Enrollment Committee review")
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.7f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text(tr(isEnglish, "الاسم الكامل (كما بالبطاقة) *", "Full Legal Name *")) },
                            colors = officialLightTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_union_full_name")
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text(tr(isEnglish, "رقم الهاتف *", "Phone Number *")) },
                                colors = officialLightTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_union_phone")
                            )
                            OutlinedTextField(
                                value = governorate,
                                onValueChange = { governorate = it },
                                label = { Text(tr(isEnglish, "المحافظة *", "Governorate *")) },
                                colors = officialLightTextFieldColors(),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("input_union_governorate")
                            )
                        }

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(tr(isEnglish, "البريد الإلكتروني المهني", "Professional Email")) },
                            colors = officialLightTextFieldColors(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_union_email")
                        )

                        Text(
                            text = tr(isEnglish, "فئة العضوية المطلوبة:", "Requested Membership Category:"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MshLeadershipBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MediaUnionConstants.membershipTypes.forEach { tier ->
                                FilterChip(
                                    selected = selectedMembershipType == tier,
                                    onClick = { selectedMembershipType = tier },
                                    label = { Text(tier, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("chip_union_tier_$tier")
                                )
                            }
                        }

                        Text(
                            text = "التخصص الإعلامي الرئيسي:",
                            style = MaterialTheme.typography.labelMedium,
                            color = MshLeadershipBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MediaUnionConstants.mediaSpecialties.forEach { spec ->
                                FilterChip(
                                    selected = selectedSpecialty == spec,
                                    onClick = { selectedSpecialty = spec },
                                    label = { Text(spec, style = MaterialTheme.typography.labelSmall) }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = organization,
                                onValueChange = { organization = it },
                                label = { Text("جهة العمل / المنصة") },
                                colors = officialLightTextFieldColors(),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1.4f)
                                    .testTag("input_union_org")
                            )
                            OutlinedTextField(
                                value = yearsOfExperience,
                                onValueChange = { yearsOfExperience = it },
                                label = { Text("سنوات الخبرة") },
                                colors = officialLightTextFieldColors(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .testTag("input_union_exp")
                            )
                        }

                        OutlinedTextField(
                            value = portfolioUrl,
                            onValueChange = { portfolioUrl = it },
                            label = { Text("رابط نماذج الأعمال أو الملف الصحفي (اختياري)") },
                            placeholder = { Text("https://...") },
                            colors = officialLightTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_union_portfolio")
                        )

                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("نبذة مهنية أو ملاحظات للجنة القيد") },
                            colors = officialLightTextFieldColors(),
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(88.dp)
                                .testTag("input_union_notes")
                        )

                        Button(
                            onClick = {
                                viewModel.submitMediaUnionApplication(
                                    fullName = fullName,
                                    phone = phone,
                                    email = email,
                                    governorate = governorate,
                                    mediaSpecialty = selectedSpecialty,
                                    organizationOrPlatform = organization,
                                    yearsOfExperience = yearsOfExperience,
                                    portfolioUrl = portfolioUrl,
                                    membershipType = selectedMembershipType,
                                    notes = notes,
                                    onSuccess = { refCode ->
                                        trackRefInput = refCode
                                        fullName = ""
                                        phone = ""
                                        email = ""
                                        governorate = ""
                                        organization = ""
                                        yearsOfExperience = ""
                                        portfolioUrl = ""
                                        notes = ""
                                    }
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MshLeadershipBlue,
                                contentColor = PureWhite
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("btn_submit_media_union_application")
                        ) {
                            Icon(Icons.Default.HowToReg, contentDescription = null, tint = MshChampagneGold, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(tr(isEnglish, "تقديم طلب العضوية وإصدار رقم قيد", "Submit Application & Generate Reference"), fontWeight = FontWeight.ExtraBold)
                        }
                    }
                }
            }

            // 3. Application Status Tracker
            item {
                SectionHeader(
                    title = tr(isEnglish, "متابعة حالة طلب العضوية", "Track Membership Application"),
                    subtitle = tr(
                        isEnglish,
                        "الاستعلام بالرقم المرجعي الصادر عند التقديم (مثل ${ltrIsolate("EMU-2026-XXXX")})",
                        "Look up status using your reference code (e.g., EMU-2026-XXXX)"
                    )
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = trackRefInput,
                            onValueChange = { trackRefInput = it },
                            label = { Text(tr(isEnglish, "أدخل الرقم المرجعي للطلب", "Enter Application Reference Code")) },
                            placeholder = { Text(ltrIsolate("EMU-2026-0000")) },
                            colors = officialLightTextFieldColors(),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("input_union_track_ref")
                        )

                        if (trackedApp != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MshIvory,
                                border = BorderStroke(1.dp, MshChampagneGold),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_union_tracked_result")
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
                                            text = trackedApp.fullName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MshLeadershipBlue,
                                            fontWeight = FontWeight.Bold
                                        )
                                        StatusTag(
                                            text = trackedApp.status,
                                            color = MshLeadershipBlue,
                                            backgroundColor = MshChampagneGold.copy(alpha = 0.28f)
                                        )
                                    }
                                    Text(
                                        text = "المرجع: ${ltrIsolate(trackedApp.referenceCode)} • ${trackedApp.membershipType} • ${trackedApp.mediaSpecialty}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                    if (trackedApp.reviewerNotes.isNotBlank()) {
                                        Text(
                                            text = "ملاحظة لجنة القيد: ${trackedApp.reviewerNotes}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MshCharcoalText
                                        )
                                    }
                                }
                            }
                        } else if (trackRefInput.trim().length >= 4) {
                            Text(
                                text = "لم يتم العثور على طلب محفوظ بهذا الرقم المرجعي على هذا الجهاز.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}
