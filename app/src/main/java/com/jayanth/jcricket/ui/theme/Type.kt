package com.jayanth.jcricket.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Numbers are the product: every score, over and run rate uses tabular monospace so digits do not
 * jitter between polls ("16.4" -> "16.5" must not shift the row).
 */
private val ScoreFont = FontFamily.Monospace
private const val Tabular = "tnum"

/** The hero score. */
val ScoreDisplay = TextStyle(
    fontFamily = ScoreFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 46.sp,
    lineHeight = 48.sp,
    letterSpacing = (-1).sp,
    fontFeatureSettings = Tabular,
)

/** Score inside a card or a table header. */
val ScoreCard = TextStyle(
    fontFamily = ScoreFont,
    fontWeight = FontWeight.SemiBold,
    fontSize = 21.sp,
    lineHeight = 24.sp,
    letterSpacing = (-0.2).sp,
    fontFeatureSettings = Tabular,
)

/** A number inside a rail or a table cell. */
val ScoreNumeral = TextStyle(
    fontFamily = ScoreFont,
    fontWeight = FontWeight.Medium,
    fontSize = 14.sp,
    lineHeight = 18.sp,
    fontFeatureSettings = Tabular,
)

/** The smallest number, used in pills and per-ball chips. */
val ScoreNumeralSmall = TextStyle(
    fontFamily = ScoreFont,
    fontWeight = FontWeight.Medium,
    fontSize = 11.sp,
    lineHeight = 14.sp,
    fontFeatureSettings = Tabular,
)

/** Uppercase-ish label above a number. Letter-spaced, never bold. */
val OverlineLabel = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
    lineHeight = 12.sp,
    letterSpacing = 1.2.sp,
)

val CardTitle = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.SemiBold,
    fontSize = 15.sp,
    lineHeight = 20.sp,
    letterSpacing = (-0.1).sp,
)

val BodyMuted = TextStyle(
    fontFamily = FontFamily.Default,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 17.sp,
)

val Typography = Typography(
    displayLarge = ScoreDisplay,
    headlineMedium = ScoreCard,
    titleMedium = CardTitle,
    bodyMedium = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = BodyMuted,
    labelSmall = OverlineLabel,
)
