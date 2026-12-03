package com.jayanth.jcricket.ui.theme

import androidx.compose.ui.graphics.Color

// ---------------------------------------------------------------------------------------------
// Night Stadium — the 2.0 palette. Dark-first, built around one signal colour (lime = active/live),
// one alarm colour (coral = wicket/live dot) and one outcome colour (green = winner).
// See design/v2-mockup.html for the direction.
// ---------------------------------------------------------------------------------------------

val NightCanvas = Color(0xFF070C16)
val NightSurface = Color(0xFF0F1725)
val NightSurfaceRaised = Color(0xFF151F31)

/** 13% slate — the only border colour in the app. */
val NightHairline = Color(0x2194A3B8)

val NightTextPrimary = Color(0xFFF3F6FC)
val NightTextSecondary = Color(0xFF9AA8BE)
val NightTextTertiary = Color(0xFF66748C)

/** Active / live / selected. */
val NightSignal = Color(0xFFC9FA4B)

/** Wicket, live dot, destructive. */
val NightLive = Color(0xFFFF4D6D)

/** Winner, completion. */
val NightWon = Color(0xFF3DDC97)

val NightFormatT20 = Color(0xFFFFB020)
val NightFormatOdi = Color(0xFF4CC9F0)
val NightFormatTest = Color(0xFFB69CFF)

/** Hairline at a slightly stronger alpha, for the one border that must read on a gradient. */
val NightHairlineStrong = Color(0x3394A3B8)

// ---------------------------------------------------------------------------------------------
// v1 aliases. Screens still on v1 keep building until Phase 3–7 replace them; nothing new should
// reference these. They are deleted in Phase 7.
// ---------------------------------------------------------------------------------------------

@Deprecated("v1 palette — use NightCanvas", ReplaceWith("NightCanvas"))
val BgDark: Color = NightCanvas

@Deprecated("v1 palette — use NightSurface", ReplaceWith("NightSurface"))
val CardBgDark: Color = NightSurface

@Deprecated("v1 palette — use NightHairline", ReplaceWith("NightHairline"))
val BorderDark: Color = NightHairline

@Deprecated("v1 palette — use NightTextPrimary", ReplaceWith("NightTextPrimary"))
val TextPrimaryDark: Color = NightTextPrimary

@Deprecated("v1 palette — use NightTextSecondary", ReplaceWith("NightTextSecondary"))
val TextSecondaryDark: Color = NightTextSecondary

@Deprecated("v1 palette — use NightLive", ReplaceWith("NightLive"))
val LiveColor: Color = NightLive

@Deprecated("v1 palette — use NightSignal", ReplaceWith("NightSignal"))
val UpcomingColor: Color = NightSignal

@Deprecated("v1 palette — use NightWon", ReplaceWith("NightWon"))
val ResultColor: Color = NightWon

@Deprecated("v1 palette — use NightFormatTest", ReplaceWith("NightFormatTest"))
val FormatTestColor: Color = NightFormatTest

@Deprecated("v1 palette — use NightFormatOdi", ReplaceWith("NightFormatOdi"))
val FormatOdiColor: Color = NightFormatOdi

@Deprecated("v1 palette — use NightFormatT20", ReplaceWith("NightFormatT20"))
val FormatT20Color: Color = NightFormatT20

@Deprecated("v1 palette — use NightLive", ReplaceWith("NightLive"))
val EventWicketColor: Color = NightLive

@Deprecated("v1 palette — use NightFormatOdi", ReplaceWith("NightFormatOdi"))
val EventFourColor: Color = NightFormatOdi

@Deprecated("v1 palette — use NightFormatTest", ReplaceWith("NightFormatTest"))
val EventSixColor: Color = NightFormatTest

@Deprecated("v1 palette — use NightFormatT20", ReplaceWith("NightFormatT20"))
val EventExtraColor: Color = NightFormatT20

// Compose template leftovers, kept only so nothing dangles.
val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)
val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)
