package com.example.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Article
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.CounselorBiography
import com.example.model.OfficialEntityCatalog
import com.example.ui.theme.*

/**
 * Builds the official personal biography share text card cleanly WITHOUT any ENN or invented link.
 */
fun buildOfficialBiographyShareText(
    biography: CounselorBiography,
    isEnglish: Boolean = false
): String {
    val fullTitle = biography.fullTitle.ifBlank {
        if (isEnglish) "Counselor Dr. Mohamed Saleh Hanafy" else "المستشار الدكتور محمد صالح حنفي"
    }
    val role = biography.officialRole.ifBlank {
        if (isEnglish) "Media & Administrative Consultant, Crisis Management & Strategic Communication Expert"
        else "مستشار إعلامي وإداري وخبير في إدارة الأزمات والاتصال الاستراتيجي"
    }
    val motto = biography.officialMotto.ifBlank {
        if (isEnglish) "Responsible Media, Conscious Leadership, Institutional Impact."
        else "إعلام مسؤول.. قيادة واعية.. وعمل مؤسسي يصنع أثراً."
    }
    val introLead = biography.briefBio
        .split("\n\n")
        .firstOrNull()
        ?.trim()
        .orEmpty()

    return if (isEnglish) {
        buildString {
            appendLine(fullTitle)
            appendLine(role)
            appendLine("«$motto»")
            if (introLead.isNotBlank()) {
                appendLine()
                appendLine(introLead)
            }
            appendLine()
            append("Official Command & Citizen Communication Center")
        }.trim()
    } else {
        buildString {
            appendLine(fullTitle)
            appendLine(role)
            appendLine("«$motto»")
            if (introLead.isNotBlank()) {
                appendLine()
                appendLine(introLead)
            }
            appendLine()
            append("مركز القيادة والتواصل لخدمة المواطنين")
        }.trim()
    }
}

/**
 * Classic Elite Hub: Smart Bento Grid card with flexible height (no Arabic text clipping)
 */
@Composable
fun BentoServiceCard(
    title: String,
    subtitle: String,
    badgeText: String,
    serviceCode: String,
    icon: ImageVector,
    isFeaturedDark: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val containerColor = if (isFeaturedDark) PetroleumDeep else PetroleumSurface
    val borderColor = if (isFeaturedDark) RoyalGold else RoyalGold.copy(alpha = 0.65f)

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = containerColor,
        border = BorderStroke(1.4.dp, borderColor),
        shadowElevation = if (isFeaturedDark) 6.dp else 3.dp,
        modifier = modifier
            .heightIn(min = 152.dp)
            .clickable { onClick() }
            .testTag("bento_card_${serviceCode.lowercase()}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = PetroleumDeep,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Surface(
                    color = PetroleumDark,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.8f))
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = PureWhite,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    lineHeight = 20.sp,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = OffWhiteText,
                    fontSize = 12.5.sp,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                    lineHeight = 18.sp
                )
            }
        }
    }
}

/**
 * Classic Elite Hub: Featured Wide Bento Tile
 */
@Composable
fun FeaturedWideBentoTile(
    title: String,
    subtitle: String,
    badgeText: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = PetroleumSurface,
        border = BorderStroke(1.6.dp, RoyalGold),
        shadowElevation = 6.dp,
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .testTag(testTag)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PetroleumDeep, PetroleumSurface)
                    )
                )
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = PetroleumDeep,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        color = RoyalGold.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.75f))
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGoldLight,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = OffWhiteText,
                        lineHeight = 19.sp
                    )
                }

                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = title,
                        tint = PetroleumDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/**
 * Smart Bento Grid for HomeScreen: 8 structured editorial & service cards + Citizen Request Tracking bar
 */
@Composable
fun BentoGridHomeHub(
    onOpenBiography: () -> Unit = {},
    onOpenMediaCenter: () -> Unit,
    onOpenStatements: () -> Unit = onOpenMediaCenter,
    onOpenInitiatives: () -> Unit,
    onNavigateToService: (serviceIndex: Int) -> Unit,
    onOpenOpinionArticles: () -> Unit = { onNavigateToService(3) },
    onNavigateToTools: () -> Unit,
    onNavigateToContact: () -> Unit,
    isEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Row 1: Biography | Media Center
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoServiceCard(
                title = if (isEnglish) "Biography" else "السيرة المهنية",
                subtitle = if (isEnglish) "Qualifications, appointments & leadership vision" else "المؤهلات والمناصب والرؤية القيادية",
                badgeText = if (isEnglish) "7 Pillars" else "7 محاور",
                serviceCode = "BIOGRAPHY",
                icon = Icons.Default.Badge,
                isFeaturedDark = true,
                modifier = Modifier.weight(1f),
                onClick = onOpenBiography
            )
            BentoServiceCard(
                title = if (isEnglish) "Media Center" else "المركز الإعلامي",
                subtitle = if (isEnglish) "ENN news coverage & press archive" else "أخبار وتغطيات شبكة مصر الآن ENN",
                badgeText = if (isEnglish) "Media" else "إعلام",
                serviceCode = "MEDIA_CENTER",
                icon = Icons.Default.Newspaper,
                isFeaturedDark = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenMediaCenter
            )
        }

        // Row 2: Official Statements | 12 Official Entities Directory
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoServiceCard(
                title = if (isEnglish) "Official Statements" else "التصريحات والبيانات",
                subtitle = if (isEnglish) "Official positions & verified press releases" else "المواقف الرسمية والبيانات الصحفية",
                badgeText = if (isEnglish) "Press" else "بيانات",
                serviceCode = "STATEMENTS",
                icon = Icons.Default.Campaign,
                isFeaturedDark = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenStatements
            )
            BentoServiceCard(
                title = if (isEnglish) "Official Entities" else "دليل الكيانات الرسمية",
                subtitle = if (isEnglish) "All 12 initiatives, campaigns & platforms" else "منظومة الكيانات والمبادرات المعتمدة",
                badgeText = if (isEnglish) "12 Entities" else "12 كياناً",
                serviceCode = "NATIONAL_INITIATIVES",
                icon = Icons.Default.AccountBalance,
                isFeaturedDark = true,
                modifier = Modifier.weight(1f),
                onClick = onOpenInitiatives
            )
        }

        // Row 3: Consultations & Services | Citizen Complaints
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoServiceCard(
                title = if (isEnglish) "Consultations" else "الخدمات والاستشارات",
                subtitle = if (isEnglish) "Crisis management, media strategy & training" else "إدارة الأزمات والاتصال والتدريب",
                badgeText = if (isEnglish) "Advisory" else "استشارة",
                serviceCode = "MEDIA_CONSULTING",
                icon = Icons.Default.Psychology,
                isFeaturedDark = true,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateToService(0) }
            )
            BentoServiceCard(
                title = if (isEnglish) "Citizen Support" else "شكاوى واستغاثات",
                subtitle = if (isEnglish) "Tracked citizen appeals with reference code" else "تسجيل واستغاثة المواطنين برقم قيد",
                badgeText = if (isEnglish) "Priority" else "أولوية",
                serviceCode = "CITIZEN_COMPLAINTS",
                icon = Icons.Default.SupportAgent,
                isFeaturedDark = false,
                modifier = Modifier.weight(1f),
                onClick = { onNavigateToService(5) }
            )
        }

        // Row 4: Opinion Articles | Official Contact Channels
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BentoServiceCard(
                title = if (isEnglish) "Opinion & Insights" else "المقالات والآراء",
                subtitle = if (isEnglish) "Analytical articles on media & leadership" else "الرؤى التحليلية ومقالات الفكر والإعلام",
                badgeText = if (isEnglish) "Opinion" else "رأي",
                serviceCode = "OPINION_ARTICLES",
                icon = Icons.AutoMirrored.Filled.Article,
                isFeaturedDark = false,
                modifier = Modifier.weight(1f),
                onClick = onOpenOpinionArticles
            )
            BentoServiceCard(
                title = if (isEnglish) "Contact Channels" else "قنوات التواصل",
                subtitle = if (isEnglish) "Official messaging & verified social platforms" else "المراسلات والمنصات الرسمية المعتمدة",
                badgeText = if (isEnglish) "Connect" else "اتصال",
                serviceCode = "CONTACT_CHANNELS",
                icon = Icons.Default.ConnectWithoutContact,
                isFeaturedDark = true,
                modifier = Modifier.weight(1f),
                onClick = onNavigateToContact
            )
        }

        // Wide Utility Bar: Citizen Request Tracking & Tools
        FeaturedWideBentoTile(
            title = if (isEnglish) "Request Tracking & Citizen Tools" else "تتبع الطلبات والخدمات السريعة",
            subtitle = if (isEnglish)
                "Track complaints, consultations, and submissions by official reference code"
            else
                "الاستعلام الفوري برقم القيد عن الشكاوى والاستشارات وطلبات النشر",
            badgeText = if (isEnglish) "Live Tracking" else "متابعة فورية",
            icon = Icons.Default.TrackChanges,
            testTag = "bento_card_track_requests",
            onClick = onNavigateToTools
        )
    }
}

const val BIOGRAPHY_PILLARS_TOTAL = 7

/**
 * Classic Elite Hub: Smooth Animated Accordion Card on Dark Petroleum & Royal Gold
 */
@Composable
fun BiographyAccordionCard(
    sectionNumber: Int,
    title: String,
    icon: ImageVector,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    totalPillars: Int = BIOGRAPHY_PILLARS_TOTAL,
    isEnglish: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isExpanded) PetroleumDeep else PetroleumSurface,
        border = BorderStroke(1.3.dp, if (isExpanded) RoyalGold else RoyalGold.copy(alpha = 0.4f)),
        shadowElevation = if (isExpanded) 5.dp else 2.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag("bio_accordion_card_$sectionNumber")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggle() }
                    .padding(horizontal = 14.dp, vertical = 13.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (isExpanded) RoyalGold else PetroleumDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = if (isExpanded) PetroleumDeep else RoyalGold,
                            modifier = Modifier.size(21.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = PureWhite,
                            lineHeight = 20.sp
                        )
                        Text(
                            text = if (isEnglish)
                                "Pillar $sectionNumber of $totalPillars • Official Biography"
                            else
                                "المحور $sectionNumber من $totalPillars • السيرة المعتمدة",
                            style = MaterialTheme.typography.labelSmall,
                            color = RoyalGoldLight
                        )
                    }
                }

                IconButton(
                    onClick = onToggle,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (isExpanded) {
                            if (isEnglish) "Collapse pillar" else "طي المحور"
                        } else {
                            if (isEnglish) "Expand pillar" else "توسيع المحور"
                        },
                        tint = RoyalGold
                    )
                }
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
                ) {
                    HorizontalDivider(
                        color = RoyalGold.copy(alpha = 0.35f),
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    content()
                }
            }
        }
    }
}

/**
 * Renders the 7 consolidated Leadership Biography Pillars directly as individual LazyColumn items
 * using multi-expand state (`Set<Int>`) so tapping any card NEVER collapses an upper card or jumps scroll.
 */
fun LazyListScope.biographyPillarItems(
    biography: CounselorBiography,
    expandedPillars: Set<Int>,
    onTogglePillar: (Int) -> Unit,
    onNavigateToServices: () -> Unit,
    onNavigateToInitiatives: () -> Unit,
    isEnglish: Boolean = false
) {
    // Pillar 1: Professional Identity & Leadership Journey
    item(key = "bio_pillar_1") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 1,
                title = if (isEnglish) "Professional Identity & Leadership Journey" else "التعريف المهني والمسيرة القيادية",
                icon = Icons.Default.Badge,
                isExpanded = 1 in expandedPillars,
                onToggle = { onTogglePillar(1) },
                isEnglish = isEnglish
            ) {
                Text(
                    text = if (isEnglish) {
                        "An Egyptian media, advisory, and institutional leader holding an MBA, a Master's degree in Modern & Contemporary Digital Media, and an Honorary Doctorate in Media accredited by the United Nations. He serves as a media and administrative consultant and an expert in crisis management and strategic communication.\n\nHe brings broad institutional leadership experience in media management, strategic planning, and corporate communication, having founded and led several media and community initiatives.\n\nHe chairs Egypt Now News Network (ENN) and Radio Egypt Now (RNN), focusing on responsible public awareness, youth empowerment, civic participation, and citizen service, alongside specialized training and qualification of journalists and media professionals."
                    } else {
                        biography.briefBio
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = OffWhiteText,
                    lineHeight = 25.sp
                )
            }
        }
    }

    // Pillar 2: Academic Qualifications & Postgraduate Studies
    item(key = "bio_pillar_2") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 2,
                title = if (isEnglish) "Academic Qualifications & Postgraduate Studies" else "المؤهلات العلمية والدراسات العليا",
                icon = Icons.Default.School,
                isExpanded = 2 in expandedPillars,
                onToggle = { onTogglePillar(2) },
                isEnglish = isEnglish
            ) {
                val degrees = if (isEnglish) {
                    listOf(
                        "Master of Business Administration (MBA).",
                        "Master's Degree in Modern and Contemporary Digital Media.",
                        "Honorary Doctorate in Media accredited by the United Nations."
                    )
                } else {
                    biography.academicDegrees
                }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    degrees.forEachIndexed { idx, degree ->
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${idx + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = PetroleumDeep,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = degree,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.SemiBold,
                                lineHeight = 23.sp,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }

    // Pillar 3: Official Appointments & Institutional Leadership Roles
    item(key = "bio_pillar_3") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 3,
                title = if (isEnglish) "Appointments & Institutional Leadership" else "المناصب والمسؤوليات والقيادة المؤسسية",
                icon = Icons.Default.Verified,
                isExpanded = 3 in expandedPillars,
                onToggle = { onTogglePillar(3) },
                isEnglish = isEnglish
            ) {
                val appointments = if (isEnglish) {
                    listOf(
                        "Chairman of Egypt Now News Network (ENN).",
                        "Chairman of Radio Egypt Now (RNN).",
                        "Former Media Affairs Advisor for the 2018 Presidential Election Support Campaign for President Abdel Fattah El-Sisi.",
                        "Media and Administrative Consultant for television channels, newspapers, news portals, and institutions.",
                        "University Media Lecturer and Professor in Egyptian universities.",
                        "Chairman of the Egyptian Leaders Party (Under Founding).",
                        "Chairman of Future Leaders Coalition 2030 – Future of Egypt List.",
                        "Chairman of the National Campaign Against Administrative and Financial Corruption in Egypt.",
                        "Founder and former Chairman of the Egyptian International Union for Combating Extremism and Terrorism (2017).",
                        "Former General Coordinator of the Media Committee at the General Syndicate of Culture Sector Workers nationwide."
                    )
                } else {
                    biography.officialAppointments
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    appointments.forEach { appt ->
                        Text(
                            text = "• $appt",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText,
                            lineHeight = 24.sp
                        )
                    }
                }
            }
        }
    }

    // Pillar 4: Media & Administrative Consulting & Crisis Management
    item(key = "bio_pillar_4") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 4,
                title = if (isEnglish) "Media Consulting & Crisis Management" else "منظومة الاستشارات الإعلامية وإدارة الأزمات",
                icon = Icons.Default.Psychology,
                isExpanded = 4 in expandedPillars,
                onToggle = { onTogglePillar(4) },
                isEnglish = isEnglish
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isEnglish)
                            "Institutional advisory services are structured across four strategic tracks:"
                        else
                            "تنتظم الخدمات الاستشارية للمؤسسات والهيئات في أربعة محاور استراتيجية:",
                        style = MaterialTheme.typography.bodySmall,
                        color = RoyalGoldLight
                    )
                    val axes = if (isEnglish) {
                        listOf(
                            "1. Media Planning & Strategic Communication.",
                            "2. Crisis Management & Institutional Reputation Building.",
                            "3. Founding & Developing Media Platforms.",
                            "4. Digital Media & Modern Strategic Marketing."
                        )
                    } else {
                        listOf(
                            "1. التخطيط الإعلامي والاتصال الاستراتيجي.",
                            "2. إدارة الأزمات وبناء الصورة الذهنية.",
                            "3. تأسيس وتطوير المنصات الإعلامية.",
                            "4. الإعلام الرقمي والتسويق الحديث."
                        )
                    }
                    axes.forEach { axis ->
                        Text(
                            text = axis,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = PureWhite
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Button(
                        onClick = onNavigateToServices,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = PetroleumDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("btn_accordion_to_services")
                    ) {
                        Icon(imageVector = Icons.Default.RecordVoiceOver, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "Request Media & Advisory Consultation" else "طلب استشارة إعلامية وإدارية",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    // Pillar 5: Journalism, Broadcast Production & Media Leadership Training (Consolidated from old Sections 6, 7, 8)
    item(key = "bio_pillar_5") {
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 5,
                title = if (isEnglish) "Journalism, Broadcast & Media Leadership Tracks" else "المسارات الصحفية والإذاعية والقيادة الإعلامية",
                icon = Icons.Default.Mic,
                isExpanded = 5 in expandedPillars,
                onToggle = { onTogglePillar(5) },
                isEnglish = isEnglish
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    PillarSubGroup(
                        heading = if (isEnglish) "Editorial & Journalism Craft" else "الفنون الصحفية والتحريرية",
                        bullets = if (isEnglish) listOf(
                            "Professional journalist and media practitioner preparation.",
                            "News editing, reporting, and investigative feature writing.",
                            "Field press coverage and multimedia story production.",
                            "Digital journalism, news portal founding, and content management."
                        ) else listOf(
                            "إعداد الصحفي والإعلامي المحترف.",
                            "التحرير الصحفي وصياغة الأخبار والتقارير والتحقيقات.",
                            "التغطية الصحفية الميدانية وإعداد المواد الإعلامية.",
                            "الصحافة الإلكترونية وتأسيس وإدارة المواقع الإخبارية والمنصات الرقمية الحديثة."
                        )
                    )
                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.28f))
                    PillarSubGroup(
                        heading = if (isEnglish) "Broadcast Presentation & Production" else "التقديم الإذاعي والإنتاج الإعلامي",
                        bullets = if (isEnglish) listOf(
                            "Radio and television presentation and vocal delivery techniques.",
                            "Preparing and hosting live and recorded broadcast programs.",
                            "Practical hands-on studio training and audience engagement.",
                            "Audio/video editing and integrated media production."
                        ) else listOf(
                            "فنون التقديم والإلقاء الإذاعي والتلفزيوني.",
                            "إعداد وتقديم البرامج الإذاعية المباشرة والمسجلة.",
                            "التدريب العملي داخل الاستوديوهات الصوتية الاحترافية ومهارات الأداء الصوتي.",
                            "المونتاج الصوتي والمرئي والإنتاج الإعلامي المتكامل."
                        )
                    )
                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.28f))
                    PillarSubGroup(
                        heading = if (isEnglish) "Media Leadership & Corporate Communication" else "القيادة الإعلامية والاتصال المؤسسي",
                        bullets = if (isEnglish) listOf(
                            "Press ethics, professional charter, and national responsibility.",
                            "Strategic corporate communication and countering rumors.",
                            "Awareness campaigns, newsroom leadership, and editorial team management."
                        ) else listOf(
                            "أخلاقيات المهنة وميثاق الشرف الصحفي والإعلامي والمسؤولية الوطنية للكلمة.",
                            "الاتصال المؤسسي وإدارة الأزمات الإعلامية والتعامل مع الشائعات.",
                            "الحملات الإعلامية التوعوية وإدارة غرف الأخبار وفرق التحرير والإنتاج."
                        )
                    )
                    Button(
                        onClick = onNavigateToServices,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = PetroleumDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("btn_accordion_to_training")
                    ) {
                        Icon(imageVector = Icons.Default.School, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "Explore Training Programs & Courses" else "استعراض الدورات والمسارات التدريبية",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }

    // Pillar 6: Media Ecosystem & 12 Official Entities (Consolidated from old Sections 9, 10, 11, 12)
    item(key = "bio_pillar_6") {
        val context = LocalContext.current
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 6,
                title = if (isEnglish) "Media Platforms & 12 Official Entities" else "المنظومة الإعلامية والكيانات الرسمية (12 كياناً)",
                icon = Icons.Default.AccountBalance,
                isExpanded = 6 in expandedPillars,
                onToggle = { onTogglePillar(6) },
                isEnglish = isEnglish
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isEnglish) "Egypt Now News Network (ENN) & Radio Egypt Now (RNN)" else "شبكة أخبار مصر الآن ENN وإذاعة راديو مصر الآن",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (isEnglish)
                            "An integrated digital media ecosystem covering Egyptian, Arab, and international affairs through verified reporting, analytical coverage, digital broadcasting, fact-checking projects, and youth media training."
                        else
                            "منظومة إعلامية متكاملة تجمع بين شبكة أخبار مصر الآن ENN وإذاعة راديو مصر الآن والمشروعات الرقمية المتخصصة في إنتاج المحتوى التوعوي والتحليل الإعلامي وتدقيق المعلومات وتأهيل الكوادر الصحفية الشابة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhiteText,
                        lineHeight = 24.sp
                    )
                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.28f))
                    Text(
                        text = if (isEnglish) "The 12 Approved Official Entities:" else "الكيانات والمبادرات الرسمية الاثنا عشر المعتمدة:",
                        style = MaterialTheme.typography.titleSmall,
                        color = RoyalGoldLight,
                        fontWeight = FontWeight.Bold
                    )
                    OfficialEntityCatalog.entities.forEach { entity ->
                        Text(
                            text = "• ${entity.name}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = OffWhiteText,
                            lineHeight = 22.sp
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onNavigateToInitiatives,
                        colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = PetroleumDeep),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("btn_accordion_to_initiatives")
                    ) {
                        Icon(imageVector = Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "Explore All 12 Official Entities" else "استعراض الكيانات الاثني عشر والانضمام",
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://egyptnownews.com/")))
                            } catch (_: Exception) {
                                Toast.makeText(
                                    context,
                                    if (isEnglish) "Unable to open website" else "تعذر فتح الموقع",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        border = BorderStroke(1.2.dp, RoyalGold),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = RoyalGoldLight),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 46.dp)
                            .testTag("btn_open_enn_portal")
                    ) {
                        Icon(imageVector = Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isEnglish) "Visit ENN Portal: egyptnownews.com" else "زيارة موقع شبكة ENN: egyptnownews.com",
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }

    // Pillar 7: Vision, Mission, Governance Values & Personal Statement (Consolidated from old Sections 13, 14, 15)
    item(key = "bio_pillar_7") {
        val context = LocalContext.current
        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
            BiographyAccordionCard(
                sectionNumber = 7,
                title = if (isEnglish) "Vision, Mission, Values & Personal Statement" else "الرؤية والرسالة والقيم الحاكمة والكلمة الشخصية",
                icon = Icons.Default.Flag,
                isExpanded = 7 in expandedPillars,
                onToggle = { onTogglePillar(7) },
                isEnglish = isEnglish
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = if (isEnglish) "Professional Vision:" else "الرؤية المهنية:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGoldLight
                    )
                    Text(
                        text = if (isEnglish)
                            "Building an integrated institutional model for media, strategic advisory, and citizen service grounded in professional precision, organizational transparency, and measurable community impact."
                        else
                            "بناء نموذج مؤسسي متكامل للعمل الإعلامي والاستشاري وخدمة المواطنين، يستند إلى الدقة المهنية والشفافية التنظيمية، ويحقق أثراً مجتمعياً قابلاً للقياس في تطوير الاتصال المؤسسي، ورفع الوعي العام، وتمكين الكوادر الشابة.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhiteText,
                        lineHeight = 25.sp
                    )
                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.35f))
                    Text(
                        text = if (isEnglish) "Institutional Mission:" else "الرسالة المؤسسية:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGoldLight
                    )
                    Text(
                        text = if (isEnglish)
                            "Providing realistic, experience-backed media and strategic consultations, operating structured and accountable citizen service channels, and coordinating community and training initiatives that foster positive civic engagement."
                        else
                            "تقديم استشارات إعلامية واستراتيجية مبنية على التحليل الواقعي والخبرة العملية، وإدارة قنوات منظّمة لاستقبال طلبات وشكاوى المواطنين ومتابعتها بمسؤولية، وتنسيق المبادرات المجتمعية والتدريبية الهادفة إلى دعم الاستقرار المهني وتعزيز المشاركة الإيجابية في المجتمع.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhiteText,
                        lineHeight = 25.sp
                    )
                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.35f))
                    Text(
                        text = if (isEnglish) "Core Governance Values:" else "القيم الحاكمة المؤسسية:",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = RoyalGoldLight
                    )
                    Text(
                        text = if (isEnglish)
                            "Responsibility & Credibility • Human Dignity • Institutional Discipline • Transparency & Clarity • Moderation & Awareness • Social Solidarity • Sustained Action & Results."
                        else
                            "المسؤولية والمصداقية • احترام الإنسان وكرامته • العمل المؤسسي والانضباط • الشفافية والوضوح • الاعتدال والوعي • التكافل وخدمة المجتمع • والالتزام بالنتائج والعمل المستمر.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = OffWhiteText,
                        lineHeight = 24.sp
                    )
                    HorizontalDivider(color = RoyalGold.copy(alpha = 0.35f))
                    Surface(
                        color = PetroleumSurface,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.2.dp, RoyalGold),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = if (isEnglish) "Personal Statement" else "الكلمة الشخصية",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (isEnglish) {
                                    "I believe a person's true worth is not measured by titles or offices, but by the positive impact they leave in the lives of others.\n\nMedia is a responsibility before it is a profession, leadership is a duty before it is a status, and serving citizens is a continuous commitment renewed through action. Our goal is for every effort to hold meaning, every initiative to create impact, and every citizen to find a genuine voice for positive change."
                                } else {
                                    biography.personalStatement
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                lineHeight = 25.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isEnglish) "Counselor Dr. Mohamed Saleh Hanafy" else "المستشار الدكتور محمد صالح حنفي",
                                style = MaterialTheme.typography.labelMedium,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.End)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillarSubGroup(
    heading: String,
    bullets: List<String>
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = heading,
            style = MaterialTheme.typography.titleSmall,
            color = RoyalGoldLight,
            fontWeight = FontWeight.Bold
        )
        bullets.forEach { bullet ->
            Text(
                text = "• $bullet",
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText,
                lineHeight = 23.sp
            )
        }
    }
}

/**
 * Compatibility wrapper rendering the 7 consolidated biography pillars inside a Column
 * with multi-expand support (no upper card collapsing / no scroll jump).
 */
@Composable
fun BiographyAccordionSections(
    biography: CounselorBiography,
    onNavigateToServices: () -> Unit,
    onNavigateToInitiatives: () -> Unit,
    isEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    var expandedPillars by remember { mutableStateOf(setOf(1)) }
    val toggle: (Int) -> Unit = { idx ->
        expandedPillars = if (idx in expandedPillars) expandedPillars - idx else expandedPillars + idx
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        BiographyAccordionCard(
            sectionNumber = 1,
            title = if (isEnglish) "Professional Identity & Leadership Journey" else "التعريف المهني والمسيرة القيادية",
            icon = Icons.Default.Badge,
            isExpanded = 1 in expandedPillars,
            onToggle = { toggle(1) },
            isEnglish = isEnglish
        ) {
            Text(
                text = biography.briefBio,
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText,
                lineHeight = 25.sp
            )
        }
        BiographyAccordionCard(
            sectionNumber = 2,
            title = if (isEnglish) "Academic Qualifications & Postgraduate Studies" else "المؤهلات العلمية والدراسات العليا",
            icon = Icons.Default.School,
            isExpanded = 2 in expandedPillars,
            onToggle = { toggle(2) },
            isEnglish = isEnglish
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                biography.academicDegrees.forEachIndexed { idx, degree ->
                    Text(
                        text = "${idx + 1}. $degree",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PureWhite,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
        BiographyAccordionCard(
            sectionNumber = 3,
            title = if (isEnglish) "Appointments & Institutional Leadership" else "المناصب والمسؤوليات والقيادة المؤسسية",
            icon = Icons.Default.Verified,
            isExpanded = 3 in expandedPillars,
            onToggle = { toggle(3) },
            isEnglish = isEnglish
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                biography.officialAppointments.forEach { appt ->
                    Text(text = "• $appt", style = MaterialTheme.typography.bodyMedium, color = OffWhiteText)
                }
            }
        }
        BiographyAccordionCard(
            sectionNumber = 4,
            title = if (isEnglish) "Media Consulting & Crisis Management" else "منظومة الاستشارات الإعلامية وإدارة الأزمات",
            icon = Icons.Default.Psychology,
            isExpanded = 4 in expandedPillars,
            onToggle = { toggle(4) },
            isEnglish = isEnglish
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                biography.strategicPillars.forEachIndexed { idx, pillar ->
                    Text(text = "${idx + 1}. $pillar", style = MaterialTheme.typography.bodyMedium, color = PureWhite)
                }
                Button(
                    onClick = onNavigateToServices,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = PetroleumDeep),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Request Consultation" else "طلب استشارة إعلامية وإدارية", fontWeight = FontWeight.Bold)
                }
            }
        }
        BiographyAccordionCard(
            sectionNumber = 5,
            title = if (isEnglish) "Journalism, Broadcast & Media Leadership Tracks" else "المسارات الصحفية والإذاعية والقيادة الإعلامية",
            icon = Icons.Default.Mic,
            isExpanded = 5 in expandedPillars,
            onToggle = { toggle(5) },
            isEnglish = isEnglish
        ) {
            Text(
                text = "إعداد الصحفي والإعلامي المحترف • فنون التقديم والإنتاج الإذاعي والتلفزيوني • أخلاقيات المهنة والاتصال المؤسسي وإدارة الأزمات وغرف الأخبار.",
                style = MaterialTheme.typography.bodyMedium,
                color = OffWhiteText,
                lineHeight = 24.sp
            )
        }
        BiographyAccordionCard(
            sectionNumber = 6,
            title = if (isEnglish) "Media Platforms & 12 Official Entities" else "المنظومة الإعلامية والكيانات الرسمية (12 كياناً)",
            icon = Icons.Default.AccountBalance,
            isExpanded = 6 in expandedPillars,
            onToggle = { toggle(6) },
            isEnglish = isEnglish
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OfficialEntityCatalog.entities.forEach { entity ->
                    Text(text = "• ${entity.name}", style = MaterialTheme.typography.bodyMedium, color = OffWhiteText)
                }
                Button(
                    onClick = onNavigateToInitiatives,
                    colors = ButtonDefaults.buttonColors(containerColor = RoyalGold, contentColor = PetroleumDeep),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(if (isEnglish) "Explore All 12 Entities" else "استعراض الكيانات الاثني عشر", fontWeight = FontWeight.Bold)
                }
            }
        }
        BiographyAccordionCard(
            sectionNumber = 7,
            title = if (isEnglish) "Vision, Mission, Values & Personal Statement" else "الرؤية والرسالة والقيم الحاكمة والكلمة الشخصية",
            icon = Icons.Default.Flag,
            isExpanded = 7 in expandedPillars,
            onToggle = { toggle(7) },
            isEnglish = isEnglish
        ) {
            Text(
                text = biography.personalStatement,
                style = MaterialTheme.typography.bodyMedium,
                color = PureWhite,
                lineHeight = 25.sp
            )
        }
    }
}
