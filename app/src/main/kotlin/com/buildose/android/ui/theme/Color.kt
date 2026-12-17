package com.buildose.android.ui.theme

import androidx.compose.ui.graphics.Color

// Buildose Design System — Architectural Stone & Terracotta Orange (Stitch Design Tokens)

// Brand & Architectural Palette
val BuildoseTerracotta = Color(0xFFF26323)       // terracotta-orange
val BuildoseSignalOrange = Color(0xFFAB3505)     // light-primary
val BuildoseSignalOrangeHover = Color(0xFFF26323)
val BuildoseAccentDecorative = BuildoseTerracotta
val BuildoseAccentSoft = Color(0xFFFFDBD0)       // light-primary-container
val BuildoseAccentText = Color(0xFF390B00)       // light-on-primary-container

val BuildosePaper = Color(0xFFFAF9F7)            // warm architectural alabaster
val BuildoseSurfaceLow = Color(0xFFF4F2EE)       // light-surface-container-low
val BuildoseStone = Color(0xFFECEAE4)            // architectural-stone / light-surface-container
val BuildoseSurfaceHigh = Color(0xFFE4E0D8)      // light-surface-container-high
val BuildoseSurfaceMuted = BuildoseSurfaceLow
val BuildoseHair = Color(0xFFDDD8D0)             // daylight-resilient hairline outline-variant
val BuildoseBorderControl = Color(0xFF7D7874)    // light-outline
val BuildoseCharcoal = Color(0xFF141416)         // deep-charcoal / light-on-surface
val BuildoseBandSurface = Color(0xFF1A1A1E)
val BuildoseObsidian = Color(0xFF0E0E11)
val BuildoseInk2 = Color(0xFF524D49)             // light-secondary
val BuildoseMute = Color(0xFF56524F)             // light-on-surface-variant (high contrast)
val BuildoseBandInk = Color(0xFFF4F4F5)
val BuildoseBandMute = Color(0xFFA1A1AA)
val BuildoseBlueprintTeal = Color(0xFF0F766E)    // technical spec accent (light)
val BuildoseBlueprintTealDark = Color(0xFF5EEAD4)

// Light Color Scheme
val primaryLight = BuildoseSignalOrange
val onPrimaryLight = Color(0xFFFFFFFF)
val primaryContainerLight = BuildoseAccentSoft
val onPrimaryContainerLight = BuildoseAccentText
val secondaryLight = BuildoseInk2
val onSecondaryLight = Color(0xFFFFFFFF)
val secondaryContainerLight = BuildoseStone
val onSecondaryContainerLight = BuildoseCharcoal
val tertiaryLight = Color(0xFF0F766E)
val onTertiaryLight = Color(0xFFFFFFFF)
val tertiaryContainerLight = Color(0xFFCCFBF1)
val onTertiaryContainerLight = Color(0xFF0F766E)
val errorLight = Color(0xFFBA1A1A)               // light-error
val onErrorLight = Color(0xFFFFFFFF)
val errorContainerLight = Color(0xFFFEE2E2)
val onErrorContainerLight = Color(0xFF991B1B)
val backgroundLight = BuildosePaper
val onBackgroundLight = BuildoseCharcoal
val surfaceLight = BuildosePaper
val onSurfaceLight = BuildoseCharcoal
val surfaceVariantLight = BuildoseStone
val onSurfaceVariantLight = BuildoseMute
val outlineLight = BuildoseBorderControl
val outlineVariantLight = BuildoseHair
val scrimLight = Color(0xFF000000)
val inverseSurfaceLight = BuildoseCharcoal
val inverseOnSurfaceLight = BuildoseBandInk
val inversePrimaryLight = BuildoseTerracotta
val surfaceDimLight = BuildoseStone
val surfaceBrightLight = Color(0xFFFFFFFF)
val surfaceContainerLowestLight = Color(0xFFFFFFFF)
val surfaceContainerLowLight = BuildoseSurfaceLow
val surfaceContainerLight = BuildoseStone
val surfaceContainerHighLight = BuildoseSurfaceHigh
val surfaceContainerHighestLight = BuildoseHair

// Dark Color Scheme — Matte Charcoal & Terracotta Orange
val primaryDark = BuildoseTerracotta
val onPrimaryDark = Color(0xFF2B0B00)
val primaryContainerDark = Color(0xFF5B1D05)
val onPrimaryContainerDark = Color(0xFFFFDBD0)
val secondaryDark = Color(0xFFD4D4D8)
val onSecondaryDark = BuildoseBandSurface
val secondaryContainerDark = Color(0xFF27272A)
val onSecondaryContainerDark = BuildoseBandInk
val tertiaryDark = Color(0xFF5EEAD4)
val onTertiaryDark = Color(0xFF042F2E)
val tertiaryContainerDark = Color(0xFF115E59)
val onTertiaryContainerDark = Color(0xFFCCFBF1)
val errorDark = Color(0xFFF87171)
val onErrorDark = Color(0xFF450A0A)
val errorContainerDark = Color(0xFF7F1D1D)
val onErrorContainerDark = Color(0xFFFEE2E2)
val backgroundDark = BuildoseCharcoal
val onBackgroundDark = BuildoseBandInk
val surfaceDark = BuildoseCharcoal
val onSurfaceDark = BuildoseBandInk
val surfaceVariantDark = Color(0xFF27272A)
val onSurfaceVariantDark = BuildoseBandMute
val outlineDark = Color(0xFF52525B)
val outlineVariantDark = Color(0xFF34343B)
val scrimDark = Color(0xFF000000)
val inverseSurfaceDark = BuildosePaper
val inverseOnSurfaceDark = BuildoseCharcoal
val inversePrimaryDark = BuildoseSignalOrange
val surfaceDimDark = BuildoseObsidian
val surfaceBrightDark = Color(0xFF27272A)
val surfaceContainerLowestDark = Color(0xFF1C1C20)
val surfaceContainerLowDark = BuildoseBandSurface
val surfaceContainerDark = Color(0xFF222227)
val surfaceContainerHighDark = Color(0xFF2A2A30)
val surfaceContainerHighestDark = Color(0xFF323238)

// Semantic Feedback Tokens (WCAG AA+ verified)
val statusApproved = Color(0xFF1B6E22)
val statusPending = Color(0xFFB45309)
val statusDispatched = Color(0xFF1D4ED8)

val statusSuccessContainerLight = Color(0xFFE8F5E9)
val statusOnSuccessContainerLight = Color(0xFF1B5E20)
val statusSuccessContainerDark = Color(0xFF144329)
val statusOnSuccessContainerDark = Color(0xFF86EFAC)

val statusWarningContainerLight = Color(0xFFFEF3C7)
val statusOnWarningContainerLight = Color(0xFF92400E)
val statusWarningContainerDark = Color(0xFF422006)
val statusOnWarningContainerDark = Color(0xFFFDE047)

val statusInfoContainerLight = Color(0xFFEFF6FF)
val statusOnInfoContainerLight = Color(0xFF1E40AF)
val statusInfoContainerDark = Color(0xFF0C4A6E)
val statusOnInfoContainerDark = Color(0xFFBAE6FD)
