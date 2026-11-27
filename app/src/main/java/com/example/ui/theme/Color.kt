package com.example.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// =========================================================================
// Official MSH Brand Palette (Deep Leadership Blue, Petroleum Blue,
// Warm Ivory & Champagne Gold)
// =========================================================================
val MshLeadershipBlue = Color(0xFF142C45)      // Deep Leadership Blue (#142C45) — primary dark canvas & headers
val MshPetroleumBlue = Color(0xFF1D4561)       // Petroleum Blue (#1D4561) — elevated cards, interactive dark surfaces
val MshLeadershipAnchor = Color(0xFF0D1F33)    // Deepest Leadership Anchor (#0D1F33) — TopBar, BottomBar, Drawer, Splash
val MshPetroleumElevated = Color(0xFF28597A)   // Elevated Petroleum Blue (#28597A) — active outlines, subtle highlights

val MshChampagneGold = Color(0xFFC6A66B)       // Champagne Gold (#C6A66B) — primary gold accent, icons, borders
val MshChampagneGoldDark = Color(0xFF9E7D42)   // Burnished Champagne Gold — high contrast on light ivory surfaces
val MshChampagneGoldLight = Color(0xFFEAD9B7)  // Light Champagne Gold — high contrast on deep leadership blue

val MshSandBeige = Color(0xFFD8C9B8)           // Warm Sand Beige — secondary cards, warm borders, dividers
val MshIvory = Color(0xFFF4EEE6)               // Warm Ivory (#F4EEE6) — light background, reading surfaces, soft text on dark
val MshIvoryElevated = Color(0xFFFAF6F0)       // Elevated Warm Ivory — form cards, dialogs, light containers
val MshWarmGray = Color(0xFF7B736C)            // Warm Gray — muted labels & hints
val MshCharcoalText = Color(0xFF1F2730)        // Deep Slate-Charcoal — primary readable dark text on ivory/light surfaces

// Reusable MSH Surface Gradients for Multi-Layered Visual Hierarchy
val MshHeroGradient = Brush.verticalGradient(
    colors = listOf(MshLeadershipAnchor, MshLeadershipBlue, MshPetroleumBlue)
)
val MshSectionDarkGradient = Brush.linearGradient(
    colors = listOf(MshLeadershipBlue, MshPetroleumBlue)
)
val MshGoldShimmerGradient = Brush.horizontalGradient(
    colors = listOf(MshChampagneGoldDark, MshChampagneGold, MshChampagneGoldLight)
)
val MshIvorySandGradient = Brush.verticalGradient(
    colors = listOf(MshIvoryElevated, MshIvory)
)

// =========================================================================
// Semantic Compatibility Tokens Mapped Cleanly to the Leadership Blue Palette
// =========================================================================
val PetroleumDeep = MshLeadershipAnchor        // TopBar, BottomBar backdrop, Drawer, Hero header
val PetroleumDark = MshLeadershipBlue          // Primary dark screen background (#142C45)
val PetroleumSurface = MshPetroleumBlue        // Elevated cards, Bento tiles & secondary dark surfaces (#1D4561)
val PetroleumMedium = MshPetroleumElevated     // Medium dividers, borders & active outlines

val RoyalNavyDeep = PetroleumDeep
val RoyalNavyBg = PetroleumDark
val RoyalNavyCard = PetroleumSurface
val RoyalNavyMedium = PetroleumMedium

val NavyDeep = MshLeadershipBlue               // #142C45 Deep Leadership Blue
val NavyDark = MshLeadershipAnchor             // #0D1F33 Deepest Anchor Blue
val NavyMedium = MshPetroleumElevated          // #28597A Elevated Petroleum Blue
val NavySurface = MshPetroleumBlue             // #1D4561 Petroleum Blue

// Legacy token aliases preserved for source compatibility across all screens (mapped strictly to Blue/Petroleum)
val MshRoyalBurgundy = MshPetroleumBlue
val MshDeepBurgundy = MshLeadershipBlue
val MshBurgundyAnchor = MshLeadershipAnchor
val MshBurgundyElevated = MshPetroleumElevated

val BurgundyDeep = MshLeadershipAnchor
val BurgundyMedium = MshPetroleumBlue
val BurgundyLight = MshPetroleumElevated

// Champagne Gold Accents (#C6A66B)
val RoyalGold = MshChampagneGold               // Prominent accents, active icons & gold borders
val RoyalGoldDark = MshChampagneGoldDark       // Burnished gold for light-surface buttons/radio accents
val RoyalGoldLight = MshChampagneGoldLight     // High-contrast light champagne gold on dark blue
val GoldContainer = Color(0xFFEDE2CE)          // Warm Sand-Gold container (high contrast with dark text)
val OnGoldContainer = MshCharcoalText          // High-contrast dark text on warm gold container

val GoldPrimary = RoyalGold
val GoldDark = RoyalGoldDark
val GoldLight = RoyalGoldLight

// High-Contrast Crisp White & Ivory Tokens (for dark blue/petroleum backgrounds)
val PureWhite = Color(0xFFFFFFFF)              // Crisp white text on dark leadership blue surfaces
val OffWhiteText = MshIvory                    // Warm Ivory (#F4EEE6) body text with high legibility on dark surfaces
val IvoryWhite = MshIvory
val PlaceholderGrey = MshSandBeige             // High-visibility warm sand-beige hint on dark fields
val SoftGoldMuted = MshSandBeige
val InputBlackText = MshCharcoalText           // High-contrast input text on light fields

// Urgent & Accent Semantic Colors
val CrimsonRed = RoyalGold
val CrimsonRedDark = RoyalGoldDark
val CrimsonRedLight = RoyalGoldLight

// Light Surface Tokens (Warm Ivory & Sand Beige form cards, dialogs & tables)
val WhiteBackground = MshIvory                 // #F4EEE6 Warm Ivory screen/section background
val WhiteSurface = MshIvoryElevated            // #FAF6F0 Warm Ivory card/dialog surface
val WhiteSurfaceVariant = Color(0xFFEBE1D5)    // Soft Sand-Ivory variant (#D8C9B8 tint)
val CardBorder = MshSandBeige                  // #D8C9B8 Sand Beige subtle border

// Text Colors on Light / Ivory / Sand Surfaces (Strict Contrast Rule: NEVER white text on light)
val TextPrimary = MshCharcoalText              // High-contrast primary text on light surfaces
val TextSecondary = MshLeadershipBlue          // #142C45 Deep Leadership Blue secondary emphasis
val TextMuted = Color(0xFF5D6670)              // Readable muted slate-gray passing WCAG AA on Ivory/Sand
val TextOnDark = PureWhite
val TextOnDarkSecondary = MshIvory

// Semantic State Colors
val UrgentRed = Color(0xFFB71C1C)
val UrgentRedContainer = Color(0xFFFDE8E8)
val UrgentRedText = Color(0xFF8E1B1B)

val SuccessGreen = Color(0xFF1B7A43)
val SuccessGreenContainer = Color(0xFFE2F5E9)
val SuccessGreenText = Color(0xFF145A32)

val AmberPending = Color(0xFFB4690E)
val AmberPendingContainer = Color(0xFFFCF0D8)
val AmberPendingText = Color(0xFF7D4708)

val BlueInfo = Color(0xFF1D4561)
val BlueInfoContainer = Color(0xFFE2EDF5)
val BlueInfoText = Color(0xFF142C45)
