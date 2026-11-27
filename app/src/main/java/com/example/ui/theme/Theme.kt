package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.TextFieldColors
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * Official MSH Institutional ColorScheme:
 * - Screen canvas: Deep Leadership Blue (#142C45) with Warm Ivory/White text on dark surfaces
 * - Elevated dark cards: Petroleum Blue (#1D4561) with Champagne Gold (#C6A66B) accents
 * - Light form/dialog surfaces: Warm Ivory (#FAF6F0 / #F4EEE6) & Sand Beige (#D8C9B8)
 *   paired strictly with Deep Slate-Charcoal (#1F2730) and Deep Leadership Blue (#142C45).
 */
private val MshLeadershipBlueColorScheme = lightColorScheme(
    primary = MshPetroleumBlue,
    onPrimary = PureWhite,
    primaryContainer = MshLeadershipBlue,
    onPrimaryContainer = MshChampagneGoldLight,

    secondary = MshChampagneGold,
    onSecondary = MshCharcoalText,
    secondaryContainer = GoldContainer,
    onSecondaryContainer = MshCharcoalText,

    tertiary = MshChampagneGoldDark,
    onTertiary = PureWhite,
    tertiaryContainer = MshLeadershipAnchor,
    onTertiaryContainer = MshChampagneGoldLight,

    background = MshLeadershipBlue,
    onBackground = MshIvory,

    surface = WhiteSurface,
    onSurface = MshCharcoalText,
    surfaceVariant = WhiteSurfaceVariant,
    onSurfaceVariant = TextMuted,

    outline = MshChampagneGold.copy(alpha = 0.8f),
    outlineVariant = MshSandBeige,

    error = UrgentRed,
    onError = PureWhite,
    errorContainer = UrgentRedContainer,
    onErrorContainer = UrgentRedText
)

/**
 * High-contrast TextField colors for forms inside Warm Ivory/Light cards:
 * Deep Slate-Charcoal text on Warm Ivory (#FAF6F0) with Deep Leadership Blue labels & Petroleum borders.
 */
@Composable
fun officialLightTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = MshCharcoalText,
    unfocusedTextColor = MshCharcoalText,
    disabledTextColor = TextMuted,
    errorTextColor = UrgentRedText,
    focusedContainerColor = WhiteSurface,
    unfocusedContainerColor = WhiteSurface,
    disabledContainerColor = WhiteSurfaceVariant,
    cursorColor = MshPetroleumBlue,
    focusedBorderColor = MshPetroleumBlue,
    unfocusedBorderColor = MshWarmGray.copy(alpha = 0.7f),
    disabledBorderColor = MshSandBeige,
    errorBorderColor = UrgentRed,
    focusedLabelColor = MshLeadershipBlue,
    unfocusedLabelColor = TextMuted,
    disabledLabelColor = TextMuted,
    focusedPlaceholderColor = MshWarmGray,
    unfocusedPlaceholderColor = MshWarmGray,
    focusedLeadingIconColor = MshPetroleumBlue,
    unfocusedLeadingIconColor = MshWarmGray,
    focusedTrailingIconColor = MshPetroleumBlue,
    unfocusedTrailingIconColor = MshWarmGray,
    focusedSupportingTextColor = MshLeadershipBlue,
    unfocusedSupportingTextColor = TextMuted
)

/**
 * High-contrast TextField colors for fields directly on Deep Leadership / Petroleum Blue (#142C45 / #1D4561):
 * Pure White / Warm Ivory input text, Petroleum container, Sand Beige placeholder, and Champagne Gold border.
 */
@Composable
fun officialDarkTextFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = PureWhite,
    unfocusedTextColor = MshIvory,
    disabledTextColor = MshSandBeige,
    errorTextColor = Color(0xFFFFB4AB),
    focusedContainerColor = MshPetroleumBlue,
    unfocusedContainerColor = MshLeadershipAnchor.copy(alpha = 0.85f),
    disabledContainerColor = MshLeadershipAnchor,
    cursorColor = MshChampagneGold,
    focusedBorderColor = MshChampagneGold,
    unfocusedBorderColor = MshChampagneGold.copy(alpha = 0.75f),
    disabledBorderColor = MshPetroleumElevated,
    errorBorderColor = Color(0xFFFFB4AB),
    focusedLabelColor = MshChampagneGoldLight,
    unfocusedLabelColor = MshSandBeige,
    disabledLabelColor = MshSandBeige.copy(alpha = 0.7f),
    focusedPlaceholderColor = MshSandBeige,
    unfocusedPlaceholderColor = MshSandBeige,
    focusedLeadingIconColor = MshChampagneGold,
    unfocusedLeadingIconColor = MshChampagneGoldLight,
    focusedTrailingIconColor = MshChampagneGold,
    unfocusedTrailingIconColor = MshSandBeige,
    focusedSupportingTextColor = MshChampagneGoldLight,
    unfocusedSupportingTextColor = MshSandBeige
)

@Composable
fun OfficialCommandCenterTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = MshLeadershipBlueColorScheme,
        typography = Typography,
        content = content
    )
}
