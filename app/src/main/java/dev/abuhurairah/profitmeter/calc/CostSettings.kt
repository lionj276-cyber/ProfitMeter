package dev.abuhurairah.profitmeter.calc

/**
 * Everything the user can configure about costs and what counts as a "good" ride.
 * Defaults: bike doing 50 km per litre, petrol at Rs 300 per litre => Rs 6 per km.
 *
 * The profit thresholds are PLACEHOLDERS. Set your own in Settings.
 */
data class CostSettings(
    val fuelPricePerLitre: Double = 300.0,
    val kmPerLitre: Double = 50.0,
    val extraCostPerKm: Double = 0.0,
    val fixedCostPerRide: Double = 0.0,
    /** Platform commission in percent. Leave at 0 if the fare you see is already what you keep. */
    val commissionPercent: Double = 0.0,
    /** Profit per km at or above this is shown as "profitable". */
    val goodProfitPerKm: Double = 15.0,
    /** Profit per km at or above this (but below the good level) is "low margin". */
    val lowProfitPerKm: Double = 5.0,
    val currency: String = "PKR",
) {
    /** Fuel cost for one kilometre. NaN when the settings are unusable. */
    val fuelCostPerKm: Double
        get() = if (kmPerLitre > 0.0 && fuelPricePerLitre >= 0.0) fuelPricePerLitre / kmPerLitre else Double.NaN

    val isValid: Boolean
        get() = fuelCostPerKm.isFinite() &&
            extraCostPerKm >= 0.0 && extraCostPerKm.isFinite() &&
            fixedCostPerRide >= 0.0 && fixedCostPerRide.isFinite() &&
            commissionPercent in 0.0..100.0 &&
            lowProfitPerKm >= 0.0 && goodProfitPerKm >= lowProfitPerKm
}
