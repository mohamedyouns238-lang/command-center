package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppDestination
import com.example.MainViewModel
import com.example.ui.theme.*
import com.example.ui.util.tr

@Composable
fun PrivacyPolicyScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isEnglish = uiState.isEnglish

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(WhiteBackground)
            .testTag("screen_privacy_policy"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Document Header
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = NavyDeep,
                border = BorderStroke(1.3.dp, GoldPrimary),
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = NavySurface,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Security,
                                    contentDescription = null,
                                    tint = GoldPrimary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr(
                                    isEnglish,
                                    "سياسة الخصوصية وحماية البيانات",
                                    "Privacy Policy & Data Protection"
                                ),
                                style = MaterialTheme.typography.titleLarge,
                                color = WhiteSurface,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = tr(
                                    isEnglish,
                                    "مركز القيادة والتواصل لخدمة المواطنين • المستشار د. محمد صالح حنفي",
                                    "Leadership & Citizen Communication Center • Counselor Dr. Mohamed Saleh Hanafy"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = GoldLight,
                                lineHeight = 18.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = tr(
                            isEnglish,
                            "تاريخ آخر تحديث: نوفمبر 2026 • تسري هذه السياسة على جميع الخدمات والنماذج والمراسلات المقدمة عبر المنصة الرسمية للتطبيق.",
                            "Last updated: November 2026 • This policy governs all services, forms, and correspondence submitted through this official platform."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextOnDarkSecondary,
                        lineHeight = 21.sp
                    )
                }
            }
        }

        // Section 1: Data Controller
        item {
            PolicySectionCard(
                icon = Icons.Default.AccountBalance,
                title = tr(
                    isEnglish,
                    "1. الجهة المسؤولة عن المنصة والبيانات",
                    "1. Platform & Data Controller"
                ),
                content = tr(
                    isEnglish,
                    "يتولى «مركز القيادة والتواصل لخدمة المواطنين — المكتب الرسمي للمستشار الدكتور محمد صالح حنفي» في جمهورية مصر العربية إدارة هذه المنصة الرقمية والإشراف على حماية خصوصية المواطنين والمتعاملين والكوادر الإعلامية وفق الضوابط المهنية والأخلاقية المعتمدة.",
                    "The Leadership & Citizen Communication Center — Official Office of Counselor Dr. Mohamed Saleh Hanafy in the Arab Republic of Egypt operates this digital platform and oversees the privacy protection of citizens, applicants, and media professionals in accordance with approved professional and ethical standards."
                )
            )
        }

        // Section 2: Actually Collected Data
        item {
            PolicySectionCard(
                icon = Icons.Default.FactCheck,
                title = tr(
                    isEnglish,
                    "2. البيانات التي يقدمها المستخدم عبر التطبيق",
                    "2. Data Voluntarily Provided by Users"
                ),
                content = tr(
                    isEnglish,
                    "لا يطلب التطبيق أية بيانات شخصية لتصفح الأخبار أو السيرة المهنية أو استعراض الكيانات الرسمية. ويقتصر جمع البيانات على ما يختار المستخدم إدخاله طواعية عند استخدام إحدى الخدمات التالية:\n" +
                        "• نماذج الاستشارات الإعلامية والإدارية والإعلانات وطلبات النشر والمقالات: الاسم، الصفة أو الجهة، وسيلة التواصل، وتفاصيل الطلب.\n" +
                        "• شكاوى ونداءات المواطنين: اسم المواطن، المحافظة، وسيلة المتابعة، وموضوع الشكوى أو الالتماس.\n" +
                        "• طلبات الانضمام والتطوع والعضوية في الكيانات الرسمية الاثني عشر (ومن بينها اتحاد إعلاميين مصر تحت التأسيس): بيانات المتقدم ومجال المشاركة أو التخصص.\n" +
                        "• الدخول الإداري للكوادر المصرح لها فقط: بيانات التحقق الرسمية للتحقق من الهوية والصلاحية الإدارية.",
                    "No personal data is required to browse news, read the official biography, or explore the 12 official entities. Data collection is strictly limited to information you voluntarily submit when using one of the following services:\n" +
                        "• Media/executive consultation, advertising, news publishing, and article submission forms: name, role or organization, contact details, and request summary.\n" +
                        "• Citizen complaints & appeals: citizen name, governorate, follow-up contact method, and complaint details.\n" +
                        "• Membership & volunteer applications across the 12 official entities (including the Egypt Media Union — Under Establishment): applicant details and participation track.\n" +
                        "• Authorized staff sign-in only: official verification credentials strictly for identity and role authorization."
                )
            )
        }

        // Section 3: Purpose of Use
        item {
            PolicySectionCard(
                icon = Icons.Default.TrackChanges,
                title = tr(
                    isEnglish,
                    "3. أغراض استخدام البيانات",
                    "3. Purposes of Data Use"
                ),
                content = tr(
                    isEnglish,
                    "تُستخدم البيانات المقدمة حصرياً للأغراض الخدمية والمؤسسية المباشرة التالية:\n" +
                        "• دراسة طلبات الاستشارات والخدمات الإعلامية والتنسيق مع مقدميها.\n" +
                        "• فحص شكاوى ونداءات المواطنين ومتابعتها عبر رقم قيد مرجعي منظّم.\n" +
                        "• مراجعة طلبات العضوية والتطوع والانضمام للكيانات والمبادرات الرسمية.\n" +
                        "• الرد على الاستفسارات العامة الواردة عبر بوابة التواصل الرسمية.\n" +
                        "ولا يتم بيع أو تأجير أو مشاركة البيانات الشخصية للمستخدمين مع أي أطراف تجارية أو إعلانية.",
                    "Submitted data is used exclusively for the following direct service and institutional purposes:\n" +
                        "• Reviewing media/advisory service requests and coordinating with applicants.\n" +
                        "• Reviewing citizen complaints and appeals and tracking them via an organized reference number.\n" +
                        "• Evaluating membership and volunteer applications for the official entities and initiatives.\n" +
                        "• Responding to general inquiries sent through the official communication gateway.\n" +
                        "Personal user data is never sold, rented, or shared with commercial or advertising third parties."
                )
            )
        }

        // Section 4: Protection & Confidentiality of Citizen Complaints
        item {
            PolicySectionCard(
                icon = Icons.Default.AdminPanelSettings,
                title = tr(
                    isEnglish,
                    "4. سرية البيانات وحماية شكاوى المواطنين",
                    "4. Confidentiality & Citizen Complaint Protection"
                ),
                content = tr(
                    isEnglish,
                    "تُحفظ البيانات والطلبات ضمن منظومة محمية بصلاحيات وصول مقيدة ومصنّفة حسب الدور الوظيفي؛ حيث تُعامل شكاوى المواطنين ووسائل تواصلهم بسرية تامة ولا يطلع عليها سوى المالك المعتمد للمنصة والمسؤولين المكلّفين مباشرة بالمتابعة.",
                    "All submitted records are safeguarded within role-restricted administrative workflows. Citizen complaints and their contact details are treated with strict confidentiality and accessed only by the authorized platform owner and directly assigned case officers."
                )
            )
        }

        // Section 5: User Rights (Access, Correction, Deletion)
        item {
            PolicySectionCard(
                icon = Icons.Default.RuleFolder,
                title = tr(
                    isEnglish,
                    "5. حقوق المستخدم والاحتفاظ بالبيانات",
                    "5. User Rights & Data Retention"
                ),
                content = tr(
                    isEnglish,
                    "نحتفظ بسجلات الطلبات والمعاملات للمدة اللازمة لإنجاز الخدمة وأرشفة المتابعة الرسمية. ويحق لكل مواطن أو متقدم في أي وقت طلب:\n" +
                        "• الاطلاع على البيانات التي قدمها في طلبه.\n" +
                        "• تصحيح أو تحديث أي بيانات غير دقيقة.\n" +
                        "• حذف بياناته أو إلغاء طلبه نهائياً، مع إخطاره بإتمام الإجراء عبر قنوات التواصل المعتمدة.",
                    "We retain request and correspondence records only for the duration needed to complete the service and maintain official follow-up documentation. Every citizen or applicant has the right at any time to request:\n" +
                        "• Access to the data submitted in their request.\n" +
                        "• Correction or updating of inaccurate details.\n" +
                        "• Permanent deletion of their data or cancellation of their request, with confirmation through official channels."
                )
            )
        }

        // Section 6: Official In-App Contact Channels for Privacy Requests
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MshIvory,
                border = BorderStroke(1.2.dp, MshChampagneGold),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("card_privacy_official_contact")
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.ContactMail,
                            contentDescription = null,
                            tint = MshLeadershipBlue,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = tr(
                                isEnglish,
                                "6. قنوات التواصل الرسمية لطلبات الخصوصية",
                                "6. Official Channels for Privacy Requests"
                            ),
                            style = MaterialTheme.typography.titleSmall,
                            color = MshLeadershipBlue,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Text(
                        text = tr(
                            isEnglish,
                            "لتقديم أي استفسار يتعلق بخصوصية بياناتك أو لطلب تصحيحها أو حذفها، يرجى التواصل مباشرة عبر نموذج المراسلة الرسمي المعتمد داخل التطبيق في صفحة «قنوات الاتصال المعتمدة».",
                            "To submit any privacy inquiry or request correction or deletion of your data, please contact us directly via the official correspondence form on the Approved Contact Channels page inside the app."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MshCharcoalText,
                        lineHeight = 21.sp
                    )
                    Button(
                        onClick = { viewModel.navigateTo(AppDestination.PUBLIC_CONTACT) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MshChampagneGold,
                            contentColor = MshLeadershipAnchor
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("btn_privacy_open_contact")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ConnectWithoutContact,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = tr(
                                isEnglish,
                                "الانتقال إلى قنوات التواصل الرسمية",
                                "Go to Official Contact Channels"
                            ),
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }

        // Back button
        item {
            Button(
                onClick = { viewModel.navigateBack() },
                colors = ButtonDefaults.buttonColors(containerColor = NavyDeep, contentColor = WhiteSurface),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("btn_privacy_back")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = null,
                    tint = GoldPrimary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = tr(isEnglish, "العودة إلى الشاشة السابقة", "Back to Previous Screen"),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PolicySectionCard(
    icon: ImageVector,
    title: String,
    content: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = WhiteSurface,
        border = BorderStroke(1.dp, CardBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = NavyDark,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = NavyDeep,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                lineHeight = 23.sp
            )
        }
    }
}
