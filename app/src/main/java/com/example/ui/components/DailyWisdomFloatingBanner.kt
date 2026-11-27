package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.DailyWisdom
import com.example.ui.theme.*
import com.example.ui.util.tr

/**
 * بطاقة «حكمة اليوم» المدمجة ضمن التمرير الطبيعي للشاشة الرئيسية (أسفل بطاقة التعريف والصورة الرسمية مباشرة)
 * تدعم الطي والتوسيع والإخفاء وإعادة الإظهار دون أن تعلو أو تحجب أي محتوى آخر.
 */
@Composable
fun DailyWisdomInlineCard(
    wisdom: DailyWisdom?,
    isExpanded: Boolean,
    isHidden: Boolean,
    onToggleExpand: () -> Unit,
    onHide: () -> Unit,
    onReopen: () -> Unit,
    onOpenWisdomScreen: () -> Unit,
    modifier: Modifier = Modifier,
    isChallengeCompleted: Boolean = false,
    isEnglish: Boolean = false
) {
    if (wisdom == null) return

    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        if (isHidden) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    onClick = onReopen,
                    color = RoyalNavyCard.copy(alpha = 0.88f),
                    contentColor = RoyalGoldLight,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.65f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier
                        .defaultMinSize(minHeight = 44.dp)
                        .testTag("btn_wisdom_banner_reopen")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = "إظهار حكمة اليوم",
                            tint = RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr(isEnglish, "إظهار بطاقة «حكمة اليوم»", "Show Daily Wisdom Card"),
                            style = MaterialTheme.typography.labelMedium,
                            color = RoyalGoldLight,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                TextButton(
                    onClick = onOpenWisdomScreen,
                    modifier = Modifier.testTag("btn_wisdom_banner_open_screen")
                ) {
                    Text(
                        text = tr(isEnglish, "فتح القسم ←", "Open Section →"),
                        style = MaterialTheme.typography.labelMedium,
                        color = RoyalGold,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RoyalNavyCard.copy(alpha = 0.90f),
                border = BorderStroke(1.3.dp, RoyalGold.copy(alpha = 0.85f)),
                shadowElevation = 5.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .testTag("wisdom_floating_card")
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    RoyalNavyDeep.copy(alpha = 0.95f),
                                    RoyalNavyCard.copy(alpha = 0.88f)
                                )
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Header row: Badge + Title + Collapse / Hide actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { onOpenWisdomScreen() }
                                .testTag("btn_wisdom_banner_open_screen")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(RoyalGold),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isChallengeCompleted) Icons.Default.CheckCircle else Icons.Default.AutoAwesome,
                                    contentDescription = "حكمة اليوم",
                                    tint = RoyalNavyDeep,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = tr(isEnglish, "حكمة اليوم", "Daily Wisdom"),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = RoyalGoldLight,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = wisdom.effectiveChallengeCategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = OffWhiteText.copy(alpha = 0.82f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = onToggleExpand,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("btn_wisdom_banner_collapse")
                            ) {
                                Icon(
                                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                    contentDescription = if (isExpanded) "طي بطاقة حكمة اليوم" else "توسيع بطاقة حكمة اليوم",
                                    tint = RoyalGold,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            IconButton(
                                onClick = onHide,
                                modifier = Modifier
                                    .size(40.dp)
                                    .testTag("btn_wisdom_banner_hide")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "إخفاء بطاقة حكمة اليوم",
                                    tint = OffWhiteText.copy(alpha = 0.82f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = isExpanded,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider(color = RoyalGold.copy(alpha = 0.28f))

                            Text(
                                text = "«${wisdom.text}»",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PureWhite,
                                fontWeight = FontWeight.Bold,
                                lineHeight = 23.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenWisdomScreen() }
                            )

                            Surface(
                                color = RoyalNavyDeep.copy(alpha = 0.65f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.8.dp, RoyalGold.copy(alpha = 0.35f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = tr(isEnglish, "رسالتك اليوم:", "Today's Message:"),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = RoyalGoldLight,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = wisdom.effectiveDailyMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = OffWhiteText,
                                        lineHeight = 21.sp,
                                        modifier = Modifier.testTag("wisdom_inline_daily_message")
                                    )
                                }
                            }

                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Icon(
                                        imageVector = if (isChallengeCompleted) Icons.Default.CheckCircle else Icons.Default.Flag,
                                        contentDescription = null,
                                        tint = if (isChallengeCompleted) SuccessGreen else RoyalGold,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(16.dp)
                                    )
                                    Text(
                                        text = if (isChallengeCompleted) {
                                            tr(isEnglish, "أنجزت تحدي اليوم بنجاح ✓", "Today's challenge completed ✓")
                                        } else {
                                            "${tr(isEnglish, "تحدي اليوم:", "Today's Challenge:")} ${wisdom.effectiveDailyChallenge}"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isChallengeCompleted) SuccessGreenContainer else RoyalGoldLight,
                                        lineHeight = 19.sp,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("wisdom_inline_daily_challenge")
                                    )
                                }

                                Surface(
                                    onClick = onOpenWisdomScreen,
                                    color = RoyalGold,
                                    contentColor = RoyalNavyDeep,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 44.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = tr(isEnglish, "استعراض الرسالة والتحدي اليومي", "Open Daily Message & Challenge"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = RoyalNavyDeep,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                            contentDescription = null,
                                            tint = RoyalNavyDeep,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (!isExpanded) {
                        Text(
                            text = "«${wisdom.text}»",
                            style = MaterialTheme.typography.bodySmall,
                            color = OffWhiteText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenWisdomScreen() }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Compatibility alias retained for existing component tests & references.
 */
@Composable
fun DailyWisdomFloatingBanner(
    wisdom: DailyWisdom?,
    isExpanded: Boolean,
    isHidden: Boolean,
    onToggleExpand: () -> Unit,
    onHide: () -> Unit,
    onReopen: () -> Unit,
    onOpenWisdomScreen: () -> Unit,
    modifier: Modifier = Modifier,
    isChallengeCompleted: Boolean = false,
    isEnglish: Boolean = false
) {
    DailyWisdomInlineCard(
        wisdom = wisdom,
        isExpanded = isExpanded,
        isHidden = isHidden,
        onToggleExpand = onToggleExpand,
        onHide = onHide,
        onReopen = onReopen,
        onOpenWisdomScreen = onOpenWisdomScreen,
        modifier = modifier,
        isChallengeCompleted = isChallengeCompleted,
        isEnglish = isEnglish
    )
}
