package dev.abuhurairah.profitmeter.settings

import android.content.Context
import android.content.SharedPreferences
import dev.abuhurairah.profitmeter.calc.CostSettings

/** Stores your settings on the phone only (SharedPreferences). Nothing is sent anywhere. */
class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("profit_meter_settings", Context.MODE_PRIVATE)

    private fun SharedPreferences.getD(key: String, default: Double): Double =
        getString(key, null)?.toDoubleOrNull() ?: default

    fun load(): CostSettings {
        val d = CostSettings()
        return CostSettings(
            fuelPricePerLitre = prefs.getD("fuel_price", d.fuelPricePerLitre),
            kmPerLitre = prefs.getD("km_per_litre", d.kmPerLitre),
            extraCostPerKm = prefs.getD("extra_per_km", d.extraCostPerKm),
            fixedCostPerRide = prefs.getD("fixed_per_ride", d.fixedCostPerRide),
            commissionPercent = prefs.getD("commission", d.commissionPercent),
            goodProfitPerKm = prefs.getD("good_per_km", d.goodProfitPerKm),
            lowProfitPerKm = prefs.getD("low_per_km", d.lowProfitPerKm),
            currency = prefs.getString("currency", d.currency) ?: d.currency,
        )
    }

    fun save(s: CostSettings) {
        prefs.edit()
            .putString("fuel_price", s.fuelPricePerLitre.toString())
            .putString("km_per_litre", s.kmPerLitre.toString())
            .putString("extra_per_km", s.extraCostPerKm.toString())
            .putString("fixed_per_ride", s.fixedCostPerRide.toString())
            .putString("commission", s.commissionPercent.toString())
            .putString("good_per_km", s.goodProfitPerKm.toString())
            .putString("low_per_km", s.lowProfitPerKm.toString())
            .putString("currency", s.currency)
            .apply()
    }

    var overlayEnabled: Boolean
        get() = prefs.getBoolean("overlay_enabled", true)
        set(v) { prefs.edit().putBoolean("overlay_enabled", v).apply() }

    /** Overlay position in pixels; -1 means "use the default spot". */
    var overlayX: Int
        get() = prefs.getInt("overlay_x", -1)
        set(v) { prefs.edit().putInt("overlay_x", v).apply() }

    var overlayY: Int
        get() = prefs.getInt("overlay_y", -1)
        set(v) { prefs.edit().putInt("overlay_y", v).apply() }

    var overlayMinimized: Boolean
        get() = prefs.getBoolean("overlay_minimized", false)
        set(v) { prefs.edit().putBoolean("overlay_minimized", v).apply() }
}
