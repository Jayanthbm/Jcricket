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
