package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * УслугиБГ palette.
 * Deep navy carries trust and primary actions, teal marks "Търся" requests and secondary
 * accents, orange is reserved for highlights (badges, promos, "new"), green for success.
 * Neutrals are warm so the app reads like paper rather than a cold dashboard.
 * Every text pairing below was checked for WCAG AA (≥ 4.5:1).
 */

// Navy — primary
val Navy900 = Color(0xFF0B1F3A)
val Navy800 = Color(0xFF102A4C)
val Navy700 = Color(0xFF15325E)
val Navy600 = Color(0xFF1E4479)
val Navy500 = Color(0xFF2F5C99)
val Navy300 = Color(0xFF8DA9D3)
val Navy200 = Color(0xFFB9CBE6)
val Navy100 = Color(0xFFDCE6F4)
val Navy50 = Color(0xFFEEF3FA)

// Teal — secondary / requests
val Teal900 = Color(0xFF06504F)
val Teal800 = Color(0xFF075B5A)
val Teal700 = Color(0xFF0E7C7B)
val Teal500 = Color(0xFF14A39E)
val Teal200 = Color(0xFFA6DDD9)
val Teal100 = Color(0xFFD3F0EE)
val Teal50 = Color(0xFFEAF7F6)

// Orange — highlights
val Orange900 = Color(0xFF7A3305)
val Orange700 = Color(0xFFB5520F)
val Orange500 = Color(0xFFF07F2B)
val Orange300 = Color(0xFFF8B57E)
val Orange100 = Color(0xFFFFE6D2)
val Orange50 = Color(0xFFFFF3EA)

// Warm neutrals
val Paper = Color(0xFFFAF8F5)
val CardWhite = Color(0xFFFFFFFF)
val Sand50 = Color(0xFFF6F4F0)
val Sand100 = Color(0xFFF0EEEA)
val Sand200 = Color(0xFFE9E6E1)
val Sand300 = Color(0xFFE2DFD9)
val Sand400 = Color(0xFFD6D2CB)
val Stone = Color(0xFFEEF0F3)
val Charcoal = Color(0xFF1D2430)
val Graphite = Color(0xFF3A4252)
val Slate = Color(0xFF5A6170)
val Mist = Color(0xFF8A909C)
val Hairline = Color(0xFFE4E1DB)

// Semantic
val Success700 = Color(0xFF12733A)
val Success500 = Color(0xFF22A355)
val Success100 = Color(0xFFDCF3E3)
val Warning700 = Color(0xFFA15C07)
val Warning100 = Color(0xFFFCEFD2)
val Danger700 = Color(0xFFB3261E)
val Danger900 = Color(0xFF5C1510)
val Danger100 = Color(0xFFFBE3E1)
val Star = Color(0xFFF2A516)
val HeartRed = Color(0xFFD93A34)
val Rose = Color(0xFFE5867A)

// Kept for components that refer to these names.
val RatingGold = Star
val SuccessGreen = Success700
val ErrorRed = Danger700
