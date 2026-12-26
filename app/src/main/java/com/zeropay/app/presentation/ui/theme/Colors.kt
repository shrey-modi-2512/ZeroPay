package com.zeropay.app.presentation.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * NeoPOP palette. CRED's signature design language: black canvas, sharp
 * surfaces, high-contrast text, lime accent reserved for primary action.
 *
 * Use [Accent] sparingly — only for the single primary CTA on a screen.
 * Secondary actions use white-on-black outlined buttons.
 */
object NeoPopColors {
    // Surface
    val Black = Color(0xFF121114)
    val Surface = Color(0xFF211D21)
    val SurfaceHigh = Color(0xFF2D262C)
    val SurfaceHigher = Color(0xFF402E36)

    // Borders
    val Border = Color(0xFF4D373D)
    val BorderStrong = Color(0xFF7A505A)

    // Text
    val TextPrimary = Color(0xFFFFFFFF)
    val TextSecondary = Color(0xFFDCCCD0)
    val TextMuted = Color(0xFFB497A2)

    // Accent (NeoPOP signature lime)
    val Accent = Color(0xFFFF9288)
    val AccentDim = Color(0xFFE34550)
    val AccentDeep = Color(0xFF86192D)

    // Status
    val Danger = Color(0xFFFF4D4D)
    val DangerDim = Color(0xFFB23636)
    val DangerDeep = Color(0xFF6B1F1F)

    val Success = Color(0xFF00D26A)
    val SuccessDim = Color(0xFF008C47)
    val SuccessDeep = Color(0xFF00532B)

    val Warn = Color(0xFFFFB020)
    val WarnDim = Color(0xFFB37000)

    val Overlay = Color(0xCC000000)
}
