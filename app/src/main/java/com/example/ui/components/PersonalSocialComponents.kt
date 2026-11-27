package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ContactChannel
import com.example.model.DefaultContactData
import com.example.ui.theme.*

/**
 * Distinct recognizable platform badge rendered strictly within the approved
 * Deep Leadership Blue, Petroleum Blue, Warm Ivory, and Champagne Gold palette.
 */
@Composable
fun PlatformBrandBadge(
    channelType: String,
    sizeDp: Int = 40,
    modifier: Modifier = Modifier
) {
    val type = channelType.trim().uppercase()
    Surface(
        shape = RoundedCornerShape(11.dp),
        color = MshLeadershipBlue,
        border = BorderStroke(1.2.dp, MshChampagneGold),
        modifier = modifier.size(sizeDp.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            when (type) {
                "SOCIAL_FACEBOOK" -> Text(
                    text = "f",
                    color = MshChampagneGoldLight,
                    fontSize = (sizeDp * 0.54f).sp,
                    fontWeight = FontWeight.Black
                )
                "SOCIAL_TIKTOK" -> Icon(
                    imageVector = Icons.Default.MusicNote,
                    contentDescription = "TikTok",
                    tint = MshChampagneGoldLight,
                    modifier = Modifier.size((sizeDp * 0.54f).dp)
                )
                "SOCIAL_YOUTUBE" -> Box(
                    modifier = Modifier
                        .size((sizeDp * 0.62f).dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(MshChampagneGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = "YouTube",
                        tint = MshLeadershipAnchor,
                        modifier = Modifier.size((sizeDp * 0.44f).dp)
                    )
                }
                "SOCIAL_INSTAGRAM" -> Icon(
                    imageVector = Icons.Default.PhotoCamera,
                    contentDescription = "Instagram",
                    tint = MshChampagneGoldLight,
                    modifier = Modifier.size((sizeDp * 0.52f).dp)
                )
                "SOCIAL_LINKEDIN" -> Text(
                    text = "in",
                    color = MshChampagneGoldLight,
                    fontSize = (sizeDp * 0.44f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                "SOCIAL_TWITTER", "SOCIAL_X" -> Text(
                    text = "𝕏",
                    color = MshChampagneGoldLight,
                    fontSize = (sizeDp * 0.50f).sp,
                    fontWeight = FontWeight.ExtraBold
                )
                else -> Icon(
                    imageVector = Icons.Default.Public,
                    contentDescription = null,
                    tint = MshChampagneGoldLight,
                    modifier = Modifier.size((sizeDp * 0.52f).dp)
                )
            }
        }
    }
}

fun platformDisplayName(channel: ContactChannel, isEnglish: Boolean): String {
    return when (channel.channelType.trim().uppercase()) {
        "SOCIAL_FACEBOOK" -> if (isEnglish) "Facebook" else "فيسبوك"
        "SOCIAL_TIKTOK" -> if (isEnglish) "TikTok" else "تيك توك"
        "SOCIAL_YOUTUBE" -> if (isEnglish) "YouTube" else "يوتيوب"
        "SOCIAL_INSTAGRAM" -> if (isEnglish) "Instagram" else "إنستغرام"
        "SOCIAL_LINKEDIN" -> if (isEnglish) "LinkedIn" else "لينكد إن"
        "SOCIAL_TWITTER", "SOCIAL_X" -> if (isEnglish) "X" else "منصة X"
        else -> channel.badgeText.ifBlank { channel.title }
    }
}

fun launchOfficialExternalUrl(context: Context, url: String, isEnglish: Boolean = false) {
    val cleanUrl = url.trim()
    if (!cleanUrl.startsWith("https://") && !cleanUrl.startsWith("http://")) return
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(cleanUrl)))
    } catch (_: Exception) {
        try {
            val encoded = Uri.encode(cleanUrl, ":/@?=&%#-_")
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(encoded)))
        } catch (_: Exception) {
            Toast.makeText(
                context,
                if (isEnglish) "Unable to open official link" else "تعذر فتح الرابط الرسمي",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}

/**
 * Unified accessible button linking each of the 12 official entities directly to its verified
 * official Facebook page without exposing raw URL strings.
 */
@Composable
fun EntityOfficialFacebookButton(
    entityId: String,
    facebookUrl: String,
    isEnglish: Boolean = false,
    modifier: Modifier = Modifier
) {
    val cleanUrl = facebookUrl.trim()
    if (!cleanUrl.startsWith("https://")) return
    val context = LocalContext.current
    Button(
        onClick = { launchOfficialExternalUrl(context, cleanUrl, isEnglish) },
        colors = ButtonDefaults.buttonColors(
            containerColor = MshLeadershipBlue,
            contentColor = PureWhite
        ),
        border = BorderStroke(1.2.dp, MshChampagneGold),
        shape = RoundedCornerShape(12.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("btn_entity_facebook_$entityId")
    ) {
        PlatformBrandBadge(
            channelType = "SOCIAL_FACEBOOK",
            sizeDp = 26
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (isEnglish) "Visit Official Facebook Page" else "زيارة الصفحة الرسمية على فيسبوك",
            style = MaterialTheme.typography.titleSmall,
            color = PureWhite,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
            contentDescription = if (isEnglish) "Open Facebook page" else "فتح صفحة فيسبوك الرسمية",
            tint = MshChampagneGold,
            modifier = Modifier.size(18.dp)
        )
    }
}

/**
 * Clean, distinct showcase of the 6 verified personal social accounts of
 * Counselor Dr. Mohamed Saleh Hanafy — strictly separated from ENN & entity pages,
 * exposing zero personal phone numbers or personal email addresses.
 */
@Composable
fun PersonalOfficialSocialAccountsCard(
    channels: List<ContactChannel>,
    isEnglish: Boolean = false,
    darkSurface: Boolean = true,
    modifier: Modifier = Modifier,
    sectionTag: String = "personal_social_accounts_section"
) {
    val context = LocalContext.current
    val verifiedChannels = channels
        .filter { it.isVisible && it.isApprovedPersonalSocialChannel() }
        .sortedBy { it.displayOrder }
        .ifEmpty { DefaultContactData.approvedPersonalSocialChannels }

    val cardBg = if (darkSurface) RoyalNavyDeep else PureWhite
    val tileBg = if (darkSurface) RoyalNavyCard else MshIvory
    val titleColor = if (darkSurface) PureWhite else MshLeadershipBlue
    val subtitleColor = if (darkSurface) RoyalGoldLight else TextSecondary
    val borderColor = if (darkSurface) RoyalGold.copy(alpha = 0.85f) else MshChampagneGold.copy(alpha = 0.85f)

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = cardBg,
        border = BorderStroke(1.3.dp, borderColor),
        shadowElevation = 4.dp,
        modifier = modifier
            .fillMaxWidth()
            .testTag(sectionTag)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(RoyalGold),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = RoyalNavyDeep,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEnglish) "Official Personal Social Accounts" else "الحسابات الرسمية الشخصية المعتمدة",
                        style = MaterialTheme.typography.titleSmall,
                        color = titleColor,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = if (isEnglish)
                            "Counselor Dr. Mohamed Saleh Hanafy • Independent from ENN & entities"
                        else
                            "المستشار الدكتور محمد صالح حنفي • مفصولة عن شبكة ENN والكيانات",
                        style = MaterialTheme.typography.labelSmall,
                        color = subtitleColor,
                        lineHeight = 17.sp
                    )
                }
            }

            // 2-column balanced grid (3 rows x 2 platforms = 6 verified platforms)
            verifiedChannels.chunked(2).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowItems.forEach { channel ->
                        Surface(
                            shape = RoundedCornerShape(13.dp),
                            color = tileBg,
                            border = BorderStroke(1.dp, MshChampagneGold.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 56.dp)
                                .clickable { launchOfficialExternalUrl(context, channel.value, isEnglish) }
                                .testTag("social_tile_${channel.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(9.dp)
                            ) {
                                PlatformBrandBadge(channelType = channel.channelType, sizeDp = 36)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = platformDisplayName(channel, isEnglish),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = titleColor,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (isEnglish) "Official" else "حساب موثّق",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = subtitleColor,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                    contentDescription = platformDisplayName(channel, isEnglish),
                                    tint = MshChampagneGold,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                    if (rowItems.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
