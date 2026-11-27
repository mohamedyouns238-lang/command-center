package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.AppDestination
import com.example.MainViewModel
import com.example.R
import com.example.UiState
import com.example.ui.components.OfficialTopBar
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusTag
import com.example.ui.theme.*
import com.example.ui.util.tr

@Composable
fun RadioEgyptNowScreen(
    uiState: UiState,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val isEnglish = uiState.isEnglish
    val radioConfig = uiState.radioStationConfig
    val radioEntity = uiState.officialEntities.find { it.id == "entity_radio_rnn" }
        ?: com.example.model.OfficialEntityCatalog.entities.first { it.id == "entity_radio_rnn" }

    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .testTag("radio_egypt_now_screen"),
        topBar = {
            OfficialTopBar(
                title = tr(isEnglish, "إذاعة راديو مصر الآن (RNN)", "Radio Egypt Now (RNN)"),
                subtitle = tr(isEnglish, "المنصة الإذاعية الرسمية لشبكة أخبار مصر الآن", "Official Radio Arm of Egypt Now News (ENN)"),
                showBackButton = true,
                onBackClick = { viewModel.navigateBack() },
                actions = {
                    if (uiState.isCurrentStaffOwner) {
                        IconButton(
                            onClick = { viewModel.navigateTo(AppDestination.ENTITY_ADMIN_CENTER) },
                            modifier = Modifier.testTag("btn_radio_owner_config")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = tr(isEnglish, "إعدادات الإذاعة", "Station Settings"),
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
            // 1. Official Radio RNN Hero Card with Uncropped Logo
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = PureWhite,
                            border = BorderStroke(1.5.dp, MshChampagneGold),
                            modifier = Modifier
                                .fillMaxWidth(0.75f)
                                .height(165.dp)
                                .testTag("img_radio_rnn_official_logo")
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.logo_entity_radio_rnn),
                                contentDescription = "الشعار الرسمي لإذاعة راديو مصر الآن RNN",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp)
                            )
                        }

                        Text(
                            text = if (isEnglish) "Radio Egypt Now (RNN)" else radioConfig.stationName,
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = if (isEnglish) "The Voice of National Awareness & Responsible Media" else radioConfig.tagline,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MshChampagneGoldLight,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )

                        // Honest Broadcast Status Card (ZERO fake stream URLs or dead-end play buttons)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MshPetroleumBlue,
                            border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.8f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("card_radio_broadcast_status")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (radioConfig.hasValidLiveStream) SuccessGreenText else MshChampagneGold
                                            )
                                    )
                                    Text(
                                        text = if (isEnglish && !radioConfig.hasValidLiveStream) {
                                            "Live Broadcast Operational Setup in Progress"
                                        } else {
                                            radioConfig.broadcastStatus
                                        },
                                        style = MaterialTheme.typography.titleSmall,
                                        color = PureWhite,
                                        fontWeight = FontWeight.Bold
                                    )
                                }

                                Text(
                                    text = if (isEnglish && !radioConfig.hasValidLiveStream) {
                                        "Technical preparations for the official live stream are currently underway. The verified player will be enabled once the official broadcast link is approved — zero simulated or placeholder audio streams."
                                    } else {
                                        radioConfig.officialNotice
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = OffWhiteText,
                                    lineHeight = 20.sp
                                )

                                if (radioConfig.hasValidLiveStream) {
                                    Button(
                                        onClick = {
                                            runCatching {
                                                context.startActivity(
                                                    Intent(Intent.ACTION_VIEW, Uri.parse(radioConfig.liveStreamUrl))
                                                )
                                            }.onFailure {
                                                Toast.makeText(context, tr(isEnglish, "تعذر فتح رابط البث المباشر", "Unable to open live stream"), Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MshChampagneGold,
                                            contentColor = MshLeadershipAnchor
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("btn_radio_open_live_stream")
                                    ) {
                                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(tr(isEnglish, "فتح رابط البث المباشر المعتمد", "Open Verified Live Stream"), fontWeight = FontWeight.ExtraBold)
                                    }
                                }
                            }
                        }

                        if (radioEntity.facebookUrl.startsWith("https://")) {
                            com.example.ui.components.EntityOfficialFacebookButton(
                                entityId = radioEntity.id,
                                facebookUrl = radioEntity.facebookUrl,
                                isEnglish = isEnglish
                            )
                        }
                    }
                }
            }

            // 2. Planned / Approved Broadcast Program Grid
            item {
                SectionHeader(
                    title = tr(isEnglish, "الخريطة البرامجية لإذاعة راديو مصر الآن", "Radio Egypt Now Program Schedule"),
                    subtitle = tr(isEnglish, "البرامج الحوارية والخدمية والتوعوية المعتمدة", "Approved talk, civic, and awareness programs")
                )
            }

            items(radioConfig.programs, key = { it.id }) { program ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PureWhite,
                    border = BorderStroke(1.dp, CardBorder),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("card_radio_program_${program.id}")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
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
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    tint = GoldDark,
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = program.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MshLeadershipBlue,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            StatusTag(
                                text = program.category,
                                color = MshLeadershipBlue,
                                backgroundColor = MshChampagneGold.copy(alpha = 0.25f)
                            )
                        }

                        Text(
                            text = "تقديم: ${program.host}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MshPetroleumBlue,
                            fontWeight = FontWeight.SemiBold
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Schedule,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = program.schedule,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }

                        Text(
                            text = program.description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MshCharcoalText,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            // 3. Citizen Participation & ENN Navigation
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = PureWhite,
                    border = BorderStroke(1.2.dp, MshChampagneGold.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = tr(isEnglish, "المشاركة الإذاعية والتواصل مع غرفة الأخبار", "Radio Participation & Newsroom Contact"),
                            style = MaterialTheme.typography.titleSmall,
                            color = MshLeadershipBlue,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = tr(
                                isEnglish,
                                "يمكن للمواطنين والخبراء اقتراح موضوعات للنقاش الإذاعي أو التنسيق لمداخلات مهنية عبر بوابة التواصل الرسمية.",
                                "Citizens and experts may suggest broadcast topics or coordinate professional interventions through the Official Contact portal."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            lineHeight = 20.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.navigateTo(AppDestination.PUBLIC_CONTACT) },
                                colors = ButtonDefaults.buttonColors(containerColor = MshLeadershipBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_radio_suggest_topic")
                            ) {
                                Text(tr(isEnglish, "اقترح موضوعاً", "Suggest Topic"), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = { viewModel.navigateToNewsCategory("ALL") },
                                border = BorderStroke(1.2.dp, MshLeadershipBlue),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("btn_radio_to_enn_news")
                            ) {
                                Text(tr(isEnglish, "أخبار ENN", "ENN News"), style = MaterialTheme.typography.labelMedium, color = MshLeadershipBlue, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
