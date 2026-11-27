package com.example.ui.screens

import android.content.Intent
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.ui.components.BIOGRAPHY_PILLARS_TOTAL
import com.example.ui.components.PersonalOfficialSocialAccountsCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.biographyPillarItems
import com.example.ui.components.buildOfficialBiographyShareText
import com.example.ui.theme.*
import com.example.ui.util.tr

@Composable
fun AboutUsScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val biography = uiState.officialBiography
    val isEnglish = uiState.isEnglish
    val listState = rememberLazyListState()
    var expandedPillars by remember { mutableStateOf(setOf(1)) }
    val allExpanded = expandedPillars.size >= BIOGRAPHY_PILLARS_TOTAL

    LazyColumn(
        state = listState,
        modifier = modifier
            .fillMaxSize()
            .background(PetroleumDark)
            .testTag("screen_about_us"),
        contentPadding = PaddingValues(top = 16.dp, bottom = 84.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Official Identity & Unobstructed Circular Framed Portrait Card
        item(key = "about_hero_card") {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = RoyalNavyDeep,
                border = BorderStroke(1.6.dp, RoyalGold),
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .testTag("about_us_hero_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(RoyalNavyDeep, RoyalNavyCard, RoyalNavyDeep)
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Top Institutional Badge + Center Emblem (completely outside portrait area)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .border(1.5.dp, RoyalGold, RoundedCornerShape(12.dp))
                                .background(RoyalNavyDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.msh_official_logo),
                                contentDescription = tr(
                                    isEnglish,
                                    "الشعار الرسمي MSH لمركز القيادة والتواصل",
                                    "MSH Official Emblem"
                                ),
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Fit
                            )
                        }

                        Surface(
                            color = RoyalGold,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = tr(
                                    isEnglish,
                                    "السيرة المهنية • من نحن",
                                    "Official Biography • About"
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = RoyalNavyDeep,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Prominent Circular Portrait Frame (zero text overlay)
                    Box(
                        modifier = Modifier
                            .size(220.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(RoyalGold, RoyalGoldLight, RoyalGoldDark, RoyalGold)
                                )
                            )
                            .padding(4.dp)
                            .clip(CircleShape)
                            .background(RoyalNavyDeep)
                            .padding(4.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, RoyalGoldLight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        if (biography.isPhotoVisible && biography.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = biography.photoUrl,
                                contentDescription = tr(
                                    isEnglish,
                                    "الصورة الشخصية للمستشار الدكتور محمد صالح حنفي",
                                    "Official portrait of Counselor Dr. Mohamed Saleh Hanafy"
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .testTag("img_about_bio_portrait"),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                        } else {
                            Image(
                                painter = painterResource(id = R.drawable.img_hanafy_bio_portrait),
                                contentDescription = tr(
                                    isEnglish,
                                    "الصورة الشخصية للمستشار الدكتور محمد صالح حنفي",
                                    "Official portrait of Counselor Dr. Mohamed Saleh Hanafy"
                                ),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                                    .testTag("img_about_bio_portrait"),
                                contentScale = ContentScale.Crop,
                                alignment = Alignment.TopCenter
                            )
                        }
                    }

                    // Identity & Role Area
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isEnglish) {
                                "Counselor Dr. Mohamed Saleh Hanafy"
                            } else {
                                biography.fullTitle.ifBlank { "المستشار الدكتور محمد صالح حنفي" }
                            },
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = if (isEnglish) {
                                "Chairman of Egypt Now News Network (ENN) • Founder of the Egypt Media Union (Under Establishment) • Media & Institutional Leadership Advisor"
                            } else {
                                biography.officialRole
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = RoyalGoldLight,
                            lineHeight = 21.sp,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Official Motto Banner
                    Surface(
                        color = RoyalNavyDeep.copy(alpha = 0.9f),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.1.dp, RoyalGold.copy(alpha = 0.65f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(22.dp)
                                    .background(RoyalGold, RoundedCornerShape(2.dp))
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = if (isEnglish) {
                                    "“Responsible Media.. Conscious Leadership.. Institutional Impact.”"
                                } else {
                                    "«${biography.officialMotto.ifBlank { "إعلام مسؤول.. قيادة واعية.. وعمل مؤسسي يصنع أثراً." }}»"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalGoldLight,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        // 1.5 Verified Institutional Impact Strip
        item(key = "about_verified_impact_strip") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                com.example.ui.components.VerifiedInstitutionalImpactStrip(
                    entitiesCount = uiState.officialEntities.count { it.isVisible }.coerceAtLeast(12),
                    isEnglish = isEnglish
                )
            }
        }

        // 2. Section Header for the 7 Consolidated Leadership Pillars + Expand/Collapse All Toggle
        item(key = "about_pillars_header") {
            SectionHeader(
                title = tr(
                    isEnglish,
                    "المحاور السبعة للسيرة المهنية",
                    "7 Pillars of Official Biography"
                ),
                subtitle = tr(
                    isEnglish,
                    "تنظيم متكامل يفتح بسلاسة في موضعه دون قفز أثناء القراءة",
                    "Organized in-place sections — expand smoothly without scroll jumps"
                ),
                actionText = if (allExpanded) {
                    tr(isEnglish, "طي الكل", "Collapse All")
                } else {
                    tr(isEnglish, "فتح الكل", "Expand All")
                },
                onActionClick = {
                    expandedPillars = if (allExpanded) emptySet() else (1..BIOGRAPHY_PILLARS_TOTAL).toSet()
                },
                titleColor = PureWhite,
                subtitleColor = RoyalGoldLight,
                actionColor = RoyalGold
            )
        }

        // 3. Individual LazyColumn Pillar Items (multi-expand = zero vertical jump when tapping any card)
        biographyPillarItems(
            biography = biography,
            expandedPillars = expandedPillars,
            onTogglePillar = { idx ->
                expandedPillars = if (idx in expandedPillars) {
                    expandedPillars - idx
                } else {
                    expandedPillars + idx
                }
            },
            onNavigateToServices = { viewModel.navigateTo(AppDestination.PUBLIC_SERVICES) },
            onNavigateToInitiatives = { viewModel.navigateTo(AppDestination.NATIONAL_INITIATIVES) },
            isEnglish = isEnglish
        )

        // 4. Dedicated Official Personal Social Accounts Section (6 Verified Platforms — Separated from ENN & Entities)
        item(key = "about_personal_socials") {
            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                PersonalOfficialSocialAccountsCard(
                    channels = uiState.personalSocialChannels,
                    darkSurface = true,
                    sectionTag = "about_personal_social_accounts",
                    isEnglish = isEnglish
                )
            }
        }

        // 5. Action Buttons (Clean Official Personal Share Card & Services Portal)
        item(key = "about_action_buttons") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = {
                        try {
                            val shareText = buildOfficialBiographyShareText(biography, isEnglish)
                            val sendIntent = Intent().apply {
                                action = Intent.ACTION_SEND
                                putExtra(Intent.EXTRA_TEXT, shareText)
                                type = "text/plain"
                            }
                            context.startActivity(
                                Intent.createChooser(
                                    sendIntent,
                                    tr(isEnglish, "مشاركة بطاقة التعريف الرسمية", "Share Official Profile Card")
                                )
                            )
                        } catch (_: Exception) {
                            Toast.makeText(
                                context,
                                tr(isEnglish, "تعذر مشاركة البطاقة", "Unable to share card"),
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = PetroleumDeep
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_about_share_card")
                ) {
                    Icon(imageVector = Icons.Default.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(isEnglish, "مشاركة البطاقة", "Share Card"),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                OutlinedButton(
                    onClick = { viewModel.navigateTo(AppDestination.PUBLIC_SERVICES) },
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = RoyalGoldLight
                    ),
                    border = BorderStroke(1.3.dp, RoyalGold),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("btn_about_to_services")
                ) {
                    Icon(
                        imageVector = Icons.Default.DesignServices,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = RoyalGold
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = tr(isEnglish, "بوابة الخدمات", "Services Portal"),
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
