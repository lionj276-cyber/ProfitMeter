package dev.abuhurairah.profitmeter.ui

import androidx.compose.ui.graphics.Color
import dev.abuhurairah.profitmeter.calc.Problem
import dev.abuhurairah.profitmeter.calc.Verdict
import java.util.Locale
import kotlin.math.abs

fun money(v: Double, currency: String): String = String.format(Locale.US, "%s %,.0f", currency, v)

fun signedMoney(v: Double, currency: String): String =
    (if (v < 0) "-" else "") + String.format(Locale.US, "%s %,.0f", currency, abs(v))

fun km(v: Double): String = String.format(Locale.US, "%.1f km", v)

fun plain(v: Double): String = if (v % 1.0 == 0.0) v.toLong().toString() else v.toString()

fun verdictColor(v: Verdict): Color = when (v) {
    Verdict.PROFITABLE -> Brand.Mint
    Verdict.LOW_MARGIN -> Brand.Gold
    Verdict.UNPROFITABLE -> Brand.Vermilion
}

fun verdictText(v: Verdict): String = when (v) {
    Verdict.PROFITABLE -> "Profitable"
    Verdict.LOW_MARGIN -> "Low margin"
    Verdict.UNPROFITABLE -> "Unprofitable"
}

fun problemText(p: Problem): String = when (p) {
    Problem.FARE_MISSING -> "Enter the fare."
    Problem.PICKUP_MISSING -> "Enter the pickup distance (type 0 if there is none)."
    Problem.DROP_MISSING -> "Enter the drop distance."
    Problem.SETTINGS_INVALID -> "Your settings are not valid. Check the Settings tab."
}
