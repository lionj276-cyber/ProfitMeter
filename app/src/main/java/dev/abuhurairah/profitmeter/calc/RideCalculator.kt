package dev.abuhurairah.profitmeter.calc

/** How a ride compares with the thresholds the user configured. */
enum class Verdict { PROFITABLE, LOW_MARGIN, UNPROFITABLE }

/** What is missing or wrong when no profit can be shown. */
enum class Problem { FARE_MISSING, PICKUP_MISSING, DROP_MISSING, SETTINGS_INVALID }

sealed interface CalcResult {
    /** Every input was present and valid. Numbers are estimates, not guaranteed profit. */
    data class Ready(
        val fare: Double,
        val fareAfterCommission: Double,
        val pickupKm: Double,
        val dropKm: Double,
        val totalKm: Double,
        val fuelCost: Double,
        val extraCost: Double,
        val fixedCost: Double,
        val profit: Double,
        val profitPerKm: Double,
        val verdict: Verdict,
    ) : CalcResult {
        /** Fuel + extra + fixed. */
        val totalCost: Double get() = fuelCost + extraCost + fixedCost
        val otherCost: Double get() = extraCost + fixedCost
    }

    /** At least one input is missing or invalid, so NO profit figure is produced. */
    data class Incomplete(val problems: List<Problem>) : CalcResult
}

object RideCalculator {

    /**
     * total km        = pickup + drop
     * fuel cost       = total km * (price per litre / km per litre)
     * extra cost      = total km * extra cost per km
     * fare kept       = fare * (1 - commission%)
     * profit          = fare kept - fuel - extra - fixed cost per ride
     *
     * Returns [CalcResult.Incomplete] instead of guessing when anything is missing.
     */
    fun calculate(fare: Double?, pickupKm: Double?, dropKm: Double?, settings: CostSettings): CalcResult {
        val problems = mutableListOf<Problem>()
        if (!settings.isValid) problems += Problem.SETTINGS_INVALID
        if (fare == null || !fare.isFinite() || fare <= 0.0) problems += Problem.FARE_MISSING
        if (pickupKm == null || !pickupKm.isFinite() || pickupKm < 0.0) problems += Problem.PICKUP_MISSING
        if (dropKm == null || !dropKm.isFinite() || dropKm <= 0.0) problems += Problem.DROP_MISSING
        if (problems.isNotEmpty()) return CalcResult.Incomplete(problems)

        // Smart-cast helpers: the checks above guarantee non-null.
        val f = fare!!
        val p = pickupKm!!
        val d = dropKm!!

        val totalKm = p + d
        val fareKept = f * (1.0 - settings.commissionPercent / 100.0)
        val fuel = totalKm * settings.fuelCostPerKm
        val extra = totalKm * settings.extraCostPerKm
        val fixed = settings.fixedCostPerRide
        val profit = fareKept - fuel - extra - fixed
        val perKm = profit / totalKm // totalKm > 0 because drop > 0

        val verdict = when {
            perKm >= settings.goodProfitPerKm -> Verdict.PROFITABLE
            perKm >= settings.lowProfitPerKm -> Verdict.LOW_MARGIN
            else -> Verdict.UNPROFITABLE
        }
        return CalcResult.Ready(f, fareKept, p, d, totalKm, fuel, extra, fixed, profit, perKm, verdict)
    }
}
