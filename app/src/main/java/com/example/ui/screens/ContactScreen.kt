package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppDestination
import com.example.MainViewModel
import com.example.model.ContactChannel
import com.example.ui.components.PlatformBrandBadge
import com.example.ui.components.PrototypeBadge
import com.example.ui.components.SectionHeader
import com.example.ui.theme.*
import com.example.ui.util.ltrIsolate
import com.example.ui.util.rememberQrBitmap
import com.example.ui.util.tr

@Composable
fun ContactScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isEnglish = uiState.isEnglish
    var qrDialogChannel by remember { mutableStateOf<ContactChannel?>(null) }
    var refCodeInput by remember { mutableStateOf("") }
    var phoneHintInput by remember { mutableStateOf("") }
    var senderName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }

    val context = androidx.compose.ui.platform.LocalContext.current

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .background(WhiteBackground),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Office Overview Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyDark,
                border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.6f)),
                shadowElevation = 3.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(GoldPrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AccountBalance,
                            contentDescription = null,
                            tint = GoldPrimary,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = tr(
                            isEnglish,
                            "مركز القيادة والتواصل لخدمة المواطنين",
                            "Leadership & Citizen Communication Center"
                        ),
                        style = MaterialTheme.typography.titleLarge,
                        color = WhiteSurface,
                        fontWeight = FontWeight.Bold
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = tr(
                            isEnglish,
                            "مكتب المستشار د. محمد صالح حنفي - قنوات التواصل المباشرة والتنسيق وخدمة المواطنين.",
                            "Office of Counselor Dr. Mohamed Saleh Hanafy — Direct official channels for communication, coordination, and citizen services."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextOnDarkSecondary,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    PrototypeBadge(text = tr(isEnglish, "قنوات الاتصال المعتمدة", "Approved Contact Channels"))
                }
            }
        }

        val visibleChannels = uiState.contactChannels
            .filter { it.isVisible && it.isApprovedPublicChannel() }
            .sortedBy { it.displayOrder }

        val ennChannels = visibleChannels.ifEmpty {
            com.example.model.DefaultContactData.approvedContactChannels
        }

        // Official In-App Institutional Communication Notice
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.8f)),
                shadowElevation = 2.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_official_in_app_contact_notice")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = MshLeadershipBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tr(
                                isEnglish,
                                "التواصل المؤسسي الرسمي المعتمد",
                                "Approved Institutional Communication"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MshLeadershipBlue
                        )
                    }
                    Text(
                        text = tr(
                            isEnglish,
                            "لضمان سرعة الفرز والمتابعة الموثّقة برقم قيد رسمي، يُرجى استخدام نموذج المراسلة المباشر أدناه أو بوابة الخدمات الرسمية بالمنصة، كما يمكنكم متابعة القنوات الرسمية لشبكة أخبار مصر الآن (ENN).",
                            "To ensure timely review and documented follow-up with an official reference number, please use the direct correspondence form below or the Services Portal, and follow the verified Egypt Now News (ENN) channels."
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                }
            }
        }

        val personalSocialChannels = uiState.personalSocialChannels
            .filter { it.isVisible && it.isApprovedPersonalSocialChannel() }
            .sortedBy { it.displayOrder }
            .ifEmpty { com.example.model.DefaultContactData.approvedPersonalSocialChannels }

        // Dedicated Section: Official Personal Social Media Accounts (Separated from ENN & Entity Pages — Zero Personal Phone/Email)
        if (personalSocialChannels.isNotEmpty()) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("section_personal_official_socials"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    SectionHeader(
                        title = tr(
                            isEnglish,
                            "الحسابات الرسمية الشخصية للمستشار د. محمد صالح حنفي",
                            "Official Personal Accounts — Counselor Dr. Mohamed Saleh Hanafy"
                        ),
                        subtitle = tr(
                            isEnglish,
                            "المنصات الرقمية الرسمية المعتمدة — مفصولة عن شبكة ENN والكيانات (دون عرض أرقام هاتف أو بريد شخصي)",
                            "Verified personal social profiles — separate from ENN & entities (no personal phone or email displayed)"
                        )
                    )

                    personalSocialChannels.forEach { socialChan ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = WhiteSurface,
                            border = BorderStroke(1.1.dp, MshChampagneGold.copy(alpha = 0.7f)),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { launchUrl(context, socialChan.value) }
                                .testTag("personal_social_${socialChan.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                com.example.ui.components.PlatformBrandBadge(
                                    channelType = socialChan.channelType,
                                    sizeDp = 42
                                )
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = socialChan.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NavyDeep,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        Surface(
                                            color = MshIvory,
                                            shape = RoundedCornerShape(6.dp),
                                            border = BorderStroke(0.8.dp, MshChampagneGold)
                                        ) {
                                            Text(
                                                text = socialChan.badgeText.ifBlank { "حساب رسمي" },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = NavyDeep,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    if (socialChan.notes.isNotBlank()) {
                                        Text(
                                            text = socialChan.notes,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            lineHeight = 18.sp
                                        )
                                    }
                                }
                                Icon(
                                    imageVector = Icons.Default.OpenInNew,
                                    contentDescription = socialChan.title,
                                    tint = GoldDark,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Approved Accounts & Website of Egypt Now News Network (ENN) ONLY
        if (ennChannels.isNotEmpty()) {
            item {
                SectionHeader(
                    title = tr(
                        isEnglish,
                        "صفحات ومواقع شبكة أخبار مصر الآن ENN",
                        "Egypt Now News Network (ENN) Channels"
                    ),
                    subtitle = tr(
                        isEnglish,
                        "البوابة الإخبارية والمنصات الرسمية للشبكة",
                        "Official news portal and digital platforms"
                    )
                )

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ennChannels.forEach { ennChan ->
                        val tag = when {
                            ennChan.channelType == "WEBSITE" || ennChan.id == "enn_website" || ennChan.id == "web_enn" -> "link_egypt_now_news"
                            ennChan.channelType == "SOCIAL_FACEBOOK" || ennChan.id == "enn_facebook" -> "link_social_facebook"
                            ennChan.channelType == "SOCIAL_TWITTER" || ennChan.id == "enn_twitter" -> "link_social_twitter"
                            ennChan.channelType == "SOCIAL_INSTAGRAM" || ennChan.id == "enn_instagram" -> "link_social_instagram"
                            ennChan.channelType == "SOCIAL_LINKEDIN" || ennChan.id == "enn_linkedin" -> "link_social_linkedin"
                            else -> "link_enn_${ennChan.id}"
                        }
                        ExternalLinkItem(
                            channelType = ennChan.channelType,
                            title = ennChan.title,
                            subtitle = ennChan.notes,
                            url = ennChan.value,
                            isEnglish = isEnglish,
                            testTagId = tag,
                            onOpen = { launchUrl(context, ennChan.value) }
                        )
                    }
                }
            }
        }

        // Request Tracking Card
        item {
            SectionHeader(
                title = tr(isEnglish, "متابعة حالة الطلبات والمعاملات", "Track Request Status"),
                subtitle = tr(isEnglish, "الاستعلام الآمن بالرقم المرجعي المعتمد", "Secure lookup by official reference number")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.2.dp, GoldPrimary.copy(alpha = 0.7f)),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = tr(
                            isEnglish,
                            "أدخل الرقم المرجعي للطلب ورقم الهاتف المسجل للاطلاع على الحالة المحدثة والخطوة التالية:",
                            "Enter your request reference code and registered phone digits to check status and next steps:"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = refCodeInput,
                            onValueChange = { refCodeInput = it },
                            label = {
                                Text(
                                    tr(
                                        isEnglish,
                                        "الرقم المرجعي (مثل ${ltrIsolate("CONS-1234")}) *",
                                        "Reference Code (e.g. CONS-1234) *"
                                    )
                                )
                            },
                            colors = officialLightTextFieldColors(),
                            modifier = Modifier.weight(1.3f).testTag("input_track_ref_code"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = phoneHintInput,
                            onValueChange = { phoneHintInput = it },
                            label = { Text(tr(isEnglish, "آخر 4 أرقام من الهاتف *", "Last 4 Phone Digits *")) },
                            colors = officialLightTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("input_track_phone"),
                            singleLine = true
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = { viewModel.trackRequestByReference(refCodeInput, phoneHintInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("btn_track_request"),
                        enabled = !uiState.isTrackingRequest && refCodeInput.isNotBlank() && phoneHintInput.isNotBlank()
                    ) {
                        if (uiState.isTrackingRequest) {
                            CircularProgressIndicator(color = WhiteSurface, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(isEnglish, "استعلام عن حالة الطلب", "Check Request Status"), fontWeight = FontWeight.Bold)
                        }
                    }

                    uiState.trackingErrorMessage?.let { err ->
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = UrgentRedText,
                            modifier = Modifier.padding(horizontal = 4.dp)
                        )
                    }

                    uiState.trackedRequestResult?.let { result ->
                        Spacer(modifier = Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = WhiteSurfaceVariant,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = result.category,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = NavyDeep,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Surface(
                                        color = BlueInfoContainer,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = result.status,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = BlueInfoText,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))

                                Text(
                                    text = "المرجع: ${ltrIsolate(result.referenceCode)} • مقدم الطلب: ${result.clientOrAuthorName} • التاريخ: ${result.submissionDate}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )

                                Spacer(modifier = Modifier.height(8.dp))

                                Surface(
                                    color = WhiteSurface,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, GoldPrimary.copy(alpha = 0.4f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = "الخطوة التالية المعتمدة:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = GoldDark,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = result.nextStep,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextPrimary
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(8.dp))

                                TextButton(
                                    onClick = { viewModel.dismissTrackingResult() },
                                    modifier = Modifier.align(Alignment.End)
                                ) {
                                    Text("إخفاء النتيجة", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Official General Inquiry Form
        item {
            SectionHeader(
                title = tr(isEnglish, "نموذج المراسلة الرسمية والاستفسار العام", "Official Inquiry & Correspondence Form"),
                subtitle = tr(isEnglish, "إرسال خطاب أو استفسار مباشر لأمانة المركز", "Send a direct message to the Center's Secretariat")
            )

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = WhiteSurface,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = senderName,
                        onValueChange = { senderName = it },
                        label = { Text(tr(isEnglish, "الاسم الكامل / الصفة الاعتبارية *", "Full Name / Organization *")) },
                        colors = officialLightTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("input_inquiry_name"),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(tr(isEnglish, "رقم الهاتف للتواصل *", "Phone Number *")) },
                            colors = officialLightTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("input_inquiry_phone"),
                            singleLine = true
                        )

                        OutlinedTextField(
                            value = email,
                            onValueChange = { email = it },
                            label = { Text(tr(isEnglish, "البريد الإلكتروني", "Email Address")) },
                            colors = officialLightTextFieldColors(),
                            modifier = Modifier.weight(1f).testTag("input_inquiry_email"),
                            singleLine = true
                        )
                    }

                    OutlinedTextField(
                        value = subject,
                        onValueChange = { subject = it },
                        label = { Text(tr(isEnglish, "موضوع الاستفسار أو المراسلة *", "Subject *")) },
                        colors = officialLightTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().testTag("input_inquiry_subject"),
                        singleLine = true
                    )

                    OutlinedTextField(
                        value = message,
                        onValueChange = { message = it },
                        label = { Text(tr(isEnglish, "نص الرسالة أو الاستفسار بالتفصيل *", "Message Details *")) },
                        placeholder = { Text(tr(isEnglish, "اكتب تفاصيل الاستفسار أو المراسلة هنا...", "Write your inquiry details here...")) },
                        colors = officialLightTextFieldColors(),
                        modifier = Modifier.fillMaxWidth().height(120.dp).testTag("input_inquiry_message"),
                        maxLines = 5
                    )

                    Button(
                        onClick = {
                            viewModel.submitGeneralInquiry(
                                senderName = senderName,
                                phone = phone,
                                email = email,
                                subject = subject,
                                message = message,
                                onSuccess = {
                                    senderName = ""
                                    phone = ""
                                    email = ""
                                    subject = ""
                                    message = ""
                                }
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_submit_general_inquiry"),
                        enabled = !uiState.isSubmittingService
                    ) {
                        if (uiState.isSubmittingService) {
                            CircularProgressIndicator(color = WhiteSurface, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(imageVector = Icons.Default.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr(isEnglish, "إرسال الاستفسار وتوثيقه", "Submit Official Inquiry"), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Action Cards
        item {
            SectionHeader(
                title = tr(isEnglish, "إجراءات التواصل السريع", "Quick Contact Actions"),
                subtitle = tr(isEnglish, "تقديم طلب موعد أو التماس مباشر", "Book a consultation or submit a citizen appeal")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        viewModel.setActiveServiceTab(0)
                        viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = NavyDeep),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_contact_book_consultation")
                ) {
                    Text(tr(isEnglish, "طلب جلسة استشارية", "Book Consultation"), style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = {
                        viewModel.setActiveServiceTab(4)
                        viewModel.navigateTo(AppDestination.PUBLIC_SERVICES)
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_contact_file_complaint"),
                    border = BorderStroke(1.5.dp, NavyDeep)
                ) {
                    Text(tr(isEnglish, "تقديم شكوى مواطن", "File Complaint"), style = MaterialTheme.typography.labelMedium, color = NavyDeep)
                }
            }
        }
    }

    qrDialogChannel?.let { channel ->
        WhatsAppQrDialog(
            channel = channel,
            onDismiss = { qrDialogChannel = null },
            onOpenWhatsApp = { launchWhatsAppUrl(context, channel.resolvedWhatsAppUrl) },
            onCopyLink = {
                try {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    val clip = ClipData.newPlainText("WhatsApp Link", channel.resolvedWhatsAppUrl)
                    clipboard.setPrimaryClip(clip)
                    Toast.makeText(context, "تم نسخ رابط واتساب المعتمد بنجاح", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, "تعذر نسخ الرابط", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

@Composable
fun OfficialContactItem(
    icon: ImageVector,
    label: String,
    value: String,
    note: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(GoldPrimary.copy(alpha = 0.15f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = GoldDark,
                modifier = Modifier.size(22.dp)
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = TextMuted
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = NavyDeep,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = note,
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }

        if (onAction != null && actionLabel != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = WhiteSurface
                ),
                shape = RoundedCornerShape(8.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = actionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

private fun launchDial(context: Context, phone: String) {
    try {
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر فتح تطبيق الهاتف لإجراء الاتصال", Toast.LENGTH_SHORT).show()
    }
}

private fun launchWhatsApp(context: Context, cleanPhone: String) {
    launchWhatsAppUrl(context, "https://wa.me/$cleanPhone")
}

private fun launchWhatsAppUrl(context: Context, url: String) {
    if (url.isBlank()) {
        Toast.makeText(context, "رابط واتساب غير متوفر", Toast.LENGTH_SHORT).show()
        return
    }
    try {
        // Direct launch into WhatsApp application if installed
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            setPackage("com.whatsapp")
        }
        context.startActivity(intent)
    } catch (e1: Exception) {
        try {
            // Fallback to WhatsApp Business if installed
            val businessIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage("com.whatsapp.w4b")
            }
            context.startActivity(businessIntent)
        } catch (e2: Exception) {
            // General system fallback (browsers, system intent chooser)
            launchUrl(context, url)
        }
    }
}

private fun launchEmail(context: Context, emailAddress: String) {
    try {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$emailAddress")
            putExtra(Intent.EXTRA_SUBJECT, "تواصل رسمي - مركز القيادة وخدمة المواطنين")
        }
        context.startActivity(intent)
    } catch (e: Exception) {
        Toast.makeText(context, "تعذر فتح تطبيق البريد الإلكتروني", Toast.LENGTH_SHORT).show()
    }
}

private fun launchUrl(context: Context, url: String) {
    try {
        val uri = Uri.parse(url)
        val intent = Intent(Intent.ACTION_VIEW, uri)
        context.startActivity(intent)
    } catch (e: Exception) {
        try {
            val encoded = Uri.encode(url, ":/@?=&%#-_")
            val fallbackIntent = Intent(Intent.ACTION_VIEW, Uri.parse(encoded))
            context.startActivity(fallbackIntent)
        } catch (e2: Exception) {
            Toast.makeText(context, "تعذر فتح الرابط المطلوب", Toast.LENGTH_SHORT).show()
        }
    }
}

@Composable
fun PhoneContactCard(
    channel: ContactChannel,
    cleanNumber: String,
    whatsappButtonTitle: String,
    onCall: () -> Unit,
    onWhatsApp: () -> Unit,
    onShowQr: () -> Unit
) {
    val isFirst = channel.id == "phone_primary"
    val waColor = Color(0xFF25D366)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, if (isFirst) GoldPrimary.copy(alpha = 0.8f) else CardBorder),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("card_phone_${channel.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: Icon, Titles, Badges
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(if (isFirst) GoldPrimary.copy(alpha = 0.2f) else NavyDark.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = if (isFirst) GoldDark else NavyDeep,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = channel.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = NavyDeep,
                                fontWeight = FontWeight.Bold
                            )
                            Surface(
                                color = if (isFirst) GoldContainer else NavyDark.copy(alpha = 0.08f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = channel.badgeText.ifBlank { "مصر +20" },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isFirst) OnGoldContainer else NavyDeep,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(2.dp))

                        Text(
                            text = channel.value,
                            style = MaterialTheme.typography.titleLarge,
                            color = NavyDark,
                            fontWeight = FontWeight.ExtraBold
                        )

                        Text(
                            text = if (channel.notes.isNotBlank()) channel.notes else "متاح للاتصال الهاتفي والمراسلة الفورية عبر واتساب",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            HorizontalDivider(color = CardBorder.copy(alpha = 0.7f))

            // Action Buttons
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                // Primary WhatsApp messaging button with custom title
                Button(
                    onClick = onWhatsApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = waColor,
                        contentColor = WhiteSurface
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                        .testTag(if (isFirst) "btn_whatsapp_primary" else "btn_whatsapp_secondary")
                ) {
                    Icon(
                        imageVector = Icons.Default.Chat,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = WhiteSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = whatsappButtonTitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Sub-row: Direct Phone Call + QR Code
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onCall,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = NavyDeep,
                            contentColor = WhiteSurface
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(42.dp)
                            .testTag("btn_call_$cleanNumber")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = GoldPrimary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "اتصال هاتفي",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    OutlinedButton(
                        onClick = onShowQr,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.2.dp, GoldDark),
                        modifier = Modifier
                            .weight(1f)
                            .height(42.dp)
                            .testTag("btn_qr_$cleanNumber")
                    ) {
                        Icon(
                            imageVector = Icons.Default.QrCode2,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = GoldDark
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "رمز QR",
                            style = MaterialTheme.typography.labelMedium,
                            color = GoldDark,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun WhatsAppQrDialog(
    channel: ContactChannel,
    onDismiss: () -> Unit,
    onOpenWhatsApp: () -> Unit,
    onCopyLink: () -> Unit
) {
    val qrBitmap = rememberQrBitmap(channel.resolvedWhatsAppUrl, 512)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF25D366).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCode2,
                        contentDescription = null,
                        tint = Color(0xFF1EBE5D),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = "رمز QR المعتمد للمراسلة عبر واتساب",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = NavyDeep
                    )
                    Text(
                        text = "${channel.title} • ${channel.value}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(2.dp, Color(0xFF25D366).copy(alpha = 0.7f)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .size(240.dp)
                        .padding(4.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        if (qrBitmap != null) {
                            Image(
                                bitmap = qrBitmap,
                                contentDescription = "رمز QR الخاص بحساب واتساب",
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(12.dp)
                                    .testTag("img_qr_code")
                            )
                        } else {
                            CircularProgressIndicator(
                                color = GoldPrimary,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Surface(
                    color = NavyDark.copy(alpha = 0.06f),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = channel.resolvedWhatsAppUrl,
                        style = MaterialTheme.typography.labelSmall,
                        color = NavyDeep,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("text_qr_url"),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "وجّه كاميرا الهاتف أو تطبيق واتساب نحو الرمز لبدء المحادثة الفورية مباشرة.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onOpenWhatsApp,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF25D366),
                    contentColor = WhiteSurface
                ),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("btn_qr_open_whatsapp")
            ) {
                Icon(imageVector = Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("فتح في واتساب", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = onCopyLink,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, CardBorder),
                    modifier = Modifier.testTag("btn_qr_copy_link")
                ) {
                    Icon(imageVector = Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp), tint = NavyDeep)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("نسخ الرابط", style = MaterialTheme.typography.labelSmall, color = NavyDeep)
                }

                TextButton(onClick = onDismiss) {
                    Text("إغلاق", color = TextSecondary)
                }
            }
        }
    )
}

@Composable
fun PhoneContactItem(
    label: String,
    phoneNumber: String,
    cleanNumber: String,
    badgeText: String = "جمهورية مصر العربية (+20)",
    onCall: () -> Unit,
    onWhatsApp: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(GoldPrimary.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = null,
                        tint = GoldDark,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                    Text(
                        text = phoneNumber,
                        style = MaterialTheme.typography.titleMedium,
                        color = NavyDeep,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(
                    onClick = onCall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = NavyDeep,
                        contentColor = WhiteSurface
                    ),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_call_$cleanNumber")
                ) {
                    Icon(imageVector = Icons.Default.Phone, contentDescription = null, modifier = Modifier.size(14.dp), tint = GoldPrimary)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("اتصال", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onWhatsApp,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.2.dp, GoldDark),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("btn_whatsapp_$cleanNumber")
                ) {
                    Icon(imageVector = Icons.Default.Chat, contentDescription = null, modifier = Modifier.size(14.dp), tint = GoldDark)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("واتساب", style = MaterialTheme.typography.labelSmall, color = GoldDark, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun ExternalLinkItem(
    channelType: String,
    title: String,
    subtitle: String = "",
    url: String,
    isEnglish: Boolean = false,
    testTagId: String,
    onOpen: () -> Unit
) {
    val lowerUrl = url.lowercase()
    val lowerTag = testTagId.lowercase()
    val resolvedType = when {
        channelType.isNotBlank() -> channelType.trim().uppercase()
        lowerUrl.contains("facebook.com") || lowerTag.contains("facebook") -> "SOCIAL_FACEBOOK"
        lowerUrl.contains("linkedin.com") || lowerTag.contains("linkedin") -> "SOCIAL_LINKEDIN"
        lowerUrl.contains("instagram.com") || lowerTag.contains("instagram") -> "SOCIAL_INSTAGRAM"
        lowerUrl.contains("twitter.com") || lowerUrl.contains("x.com") || lowerTag.contains("twitter") -> "SOCIAL_TWITTER"
        lowerUrl.contains("youtube.com") || lowerTag.contains("youtube") -> "SOCIAL_YOUTUBE"
        lowerUrl.contains("tiktok.com") || lowerTag.contains("tiktok") -> "SOCIAL_TIKTOK"
        else -> "WEBSITE"
    }

    val platformLabel = when (resolvedType) {
        "SOCIAL_FACEBOOK" -> tr(isEnglish, "الصفحة الرسمية على فيسبوك", "Official Facebook Page")
        "SOCIAL_LINKEDIN" -> tr(isEnglish, "الملف المؤسسي على لينكد إن", "Official LinkedIn Page")
        "SOCIAL_INSTAGRAM" -> tr(isEnglish, "الحساب الرسمي على إنستغرام", "Official Instagram Account")
        "SOCIAL_TWITTER", "SOCIAL_X" -> tr(isEnglish, "منصة إكس (X)", "Official X Account")
        "SOCIAL_YOUTUBE" -> tr(isEnglish, "القناة الرسمية على يوتيوب", "Official YouTube Channel")
        "SOCIAL_TIKTOK" -> tr(isEnglish, "الحساب الرسمي على تيك توك", "Official TikTok Account")
        else -> tr(isEnglish, "البوابة الإلكترونية الرسمية", "Official Web Portal")
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = WhiteSurface,
        border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.7f)),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag(testTagId)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PlatformBrandBadge(
                channelType = resolvedType,
                sizeDp = 46
            )

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = NavyDeep,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    lineHeight = 20.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle.ifBlank { platformLabel },
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldDark,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = NavyDeep,
                    contentColor = PureWhite
                ),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier
                    .defaultMinSize(minWidth = 74.dp, minHeight = 48.dp)
            ) {
                Text(
                    text = tr(isEnglish, "زيارة", "Visit"),
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}
