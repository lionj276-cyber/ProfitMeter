package dev.abuhurairah.profitmeter

import dev.abuhurairah.profitmeter.calc.CalcResult
import dev.abuhurairah.profitmeter.calc.CostSettings
import dev.abuhurairah.profitmeter.calc.Problem
import dev.abuhurairah.profitmeter.calc.RideCalculator
import dev.abuhurairah.profitmeter.calc.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RideCalculatorTest {
    private val defaults = CostSettings() // Rs 300/L, 50 km/L => Rs 6/km

    private fun ready(r: CalcResult) = r as CalcResult.Ready
    private fun problems(r: CalcResult) = (r as CalcResult.Incomplete).problems

    @Test fun defaultFuelCostIsSixPerKm() {
        assertEquals(6.0, defaults.fuelCostPerKm, 1e-9)
    }

    @Test fun ordinaryRide() {
        val r = ready(RideCalculator.calculate(138.0, 3.2, 8.2, defaults))
        assertEquals(11.4, r.totalKm, 1e-9)
        assertEquals(68.4, r.fuelCost, 1e-9)
        assertEquals(69.6, r.profit, 1e-9)
        assertEquals(69.6 / 11.4, r.profitPerKm, 1e-9)
        assertEquals(Verdict.LOW_MARGIN, r.verdict) // 6.1/km: above 5, below 15
    }

    @Test fun goodRideIsProfitable() {
        val r = ready(RideCalculator.calculate(400.0, 1.0, 9.0, defaults)) // 340 profit / 10 km
        assertEquals(340.0, r.profit, 1e-9)
        assertEquals(Verdict.PROFITABLE, r.verdict)
    }

    @Test fun negativeProfit() {
        val r = ready(RideCalculator.calculate(50.0, 5.0, 5.0, defaults))
        assertEquals(-10.0, r.profit, 1e-9)
        assertEquals(Verdict.UNPROFITABLE, r.verdict)
    }

    @Test fun extraAndFixedCostsAndCommission() {
        val s = defaults.copy(extraCostPerKm = 2.0, fixedCostPerRide = 10.0, commissionPercent = 10.0)
        val r = ready(RideCalculator.calculate(200.0, 0.0, 10.0, s))
        assertEquals(180.0, r.fareAfterCommission, 1e-9)
        assertEquals(60.0, r.fuelCost, 1e-9)
        assertEquals(20.0, r.extraCost, 1e-9)
        assertEquals(10.0, r.fixedCost, 1e-9)
        assertEquals(90.0, r.profit, 1e-9)
        assertEquals(30.0, r.otherCost, 1e-9)
    }

    @Test fun zeroPickupIsAllowed() {
        ready(RideCalculator.calculate(100.0, 0.0, 5.0, defaults))
    }

    @Test fun zeroDropIsRejected() {
        assertEquals(listOf(Problem.DROP_MISSING), problems(RideCalculator.calculate(100.0, 1.0, 0.0, defaults)))
    }

    @Test fun missingInputsNeverProduceProfit() {
        assertEquals(
            listOf(Problem.FARE_MISSING, Problem.PICKUP_MISSING, Problem.DROP_MISSING),
            problems(RideCalculator.calculate(null, null, null, defaults)),
        )
        assertTrue(RideCalculator.calculate(100.0, null, 5.0, defaults) is CalcResult.Incomplete)
    }

    @Test fun badNumbersAreRejected() {
        assertTrue(RideCalculator.calculate(Double.NaN, 1.0, 5.0, defaults) is CalcResult.Incomplete)
        assertTrue(RideCalculator.calculate(100.0, -1.0, 5.0, defaults) is CalcResult.Incomplete)
        assertTrue(RideCalculator.calculate(0.0, 1.0, 5.0, defaults) is CalcResult.Incomplete)
        assertTrue(RideCalculator.calculate(100.0, 1.0, Double.POSITIVE_INFINITY, defaults) is CalcResult.Incomplete)
    }

    @Test fun invalidSettingsAreReported() {
        val bad = defaults.copy(kmPerLitre = 0.0)
        assertEquals(listOf(Problem.SETTINGS_INVALID), problems(RideCalculator.calculate(100.0, 1.0, 5.0, bad)))
    }

    @Test fun decimalDistances() {
        val r = ready(RideCalculator.calculate(100.0, 0.55, 2.45, defaults))
        assertEquals(3.0, r.totalKm, 1e-9)
        assertEquals(82.0, r.profit, 1e-9)
    }
}
