package com.buildose.android.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.buildose.android.R

val RedHatDisplayFontFamily = FontFamily(
  Font(R.font.red_hat_display_semibold, FontWeight.SemiBold),
  Font(R.font.red_hat_display_bold, FontWeight.Bold),
)

val CommissionerFontFamily = FontFamily(
  Font(R.font.commissioner_regular, FontWeight.Normal),
  Font(R.font.commissioner_medium, FontWeight.Medium),
  Font(R.font.commissioner_semibold, FontWeight.SemiBold),
  Font(R.font.commissioner_semibold, FontWeight.Bold),
)

val Typography = Typography(
  displaySmall = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 28.sp,
    lineHeight = 34.sp,
    letterSpacing = (-0.5).sp,
    fontFeatureSettings = "tnum",
  ),
  headlineLarge = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 24.sp,
    lineHeight = 30.sp,
    letterSpacing = (-0.4).sp,
    fontFeatureSettings = "tnum",
  ),
  headlineMedium = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 20.sp,
    lineHeight = 26.sp,
    letterSpacing = (-0.3).sp,
    fontFeatureSettings = "tnum",
  ),
  headlineSmall = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.Bold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.2).sp,
    fontFeatureSettings = "tnum",
  ),
  titleLarge = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 18.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.2).sp,
    fontFeatureSettings = "tnum",
  ),
  titleMedium = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 16.sp,
    lineHeight = 22.sp,
    letterSpacing = (-0.1).sp,
    fontFeatureSettings = "tnum",
  ),
  titleSmall = TextStyle(
    fontFamily = RedHatDisplayFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
  ),
  bodyLarge = TextStyle(
    fontFamily = CommissionerFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 16.sp,
    lineHeight = 24.sp,
    letterSpacing = 0.sp,
  ),
  bodyMedium = TextStyle(
    fontFamily = CommissionerFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.sp,
    fontFeatureSettings = "tnum",
  ),
  bodySmall = TextStyle(
    fontFamily = CommissionerFontFamily,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp,
    fontFeatureSettings = "tnum",
  ),
  labelLarge = TextStyle(
    fontFamily = CommissionerFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 14.sp,
    lineHeight = 20.sp,
    letterSpacing = 0.1.sp,
    fontFeatureSettings = "tnum",
  ),
  labelMedium = TextStyle(
    fontFamily = CommissionerFontFamily,
    fontWeight = FontWeight.SemiBold,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.2.sp,
    fontFeatureSettings = "tnum",
  ),
  labelSmall = TextStyle(
    fontFamily = CommissionerFontFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    letterSpacing = 0.1.sp,
    fontFeatureSettings = "tnum",
  ),
)
