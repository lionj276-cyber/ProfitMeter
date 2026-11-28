package dev.abuhurairah.profitmeter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.abuhurairah.profitmeter.calc.CostSettings
import dev.abuhurairah.profitmeter.parse.NumberParsing
import dev.abuhurairah.profitmeter.settings.SettingsRepository

@Composable
fun SettingsScreen(repo: SettingsRepository) {
    var s by remember { mutableStateOf(repo.load()) }

    // Text typed in each box. Kept separately so half-typed values like "6." do not get rewritten.
    var fuelPrice by remember { mutableStateOf(plain(s.fuelPricePerLitre)) }
    var kmPerLitre by remember { mutableStateOf(plain(s.kmPerLitre)) }
    var extra by remember { mutableStateOf(plain(s.extraCostPerKm)) }
    var fixed by remember { mutableStateOf(plain(s.fixedCostPerRide)) }
    var commission by remember { mutableStateOf(plain(s.commissionPercent)) }
    var good by remember { mutableStateOf(plain(s.goodProfitPerKm)) }
    var low by remember { mutableStateOf(plain(s.lowProfitPerKm)) }

    fun update(change: (CostSettings, Double) -> CostSettings, text: String) {
        val v = NumberParsing.parseTyped(text) ?: return
        val next = change(s, v)
        s = next
        if (next.isValid) repo.save(next)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SectionCard {
            Text("Fuel", style = MaterialTheme.typography.titleMedium)
            NumberField("Petrol price per litre", fuelPrice, { fuelPrice = it; update({ c, v -> c.copy(fuelPricePerLitre = v) }, it) }, suffix = s.currency)
            NumberField(
                "Bike average", kmPerLitre, { kmPerLitre = it; update({ c, v -> c.copy(kmPerLitre = v) }, it) },
                suffix = "km per litre",
                error = if (s.kmPerLitre <= 0.0) "Must be more than 0." else null,
            )
            val perKm = s.fuelCostPerKm
            Text(
                if (perKm.isFinite()) String.format(java.util.Locale.US, "Fuel costs you %s %.2f per km.", s.currency, perKm)
                else "Fuel cost per km cannot be worked out yet.",
                color = Brand.Gold,
            )
        }

        SectionCard {
            Text("Other costs (optional)", style = MaterialTheme.typography.titleMedium)
            NumberField(
                "Extra cost per km", extra, { extra = it; update({ c, v -> c.copy(extraCostPerKm = v) }, it) },
                suffix = s.currency, hint = "Oil, tyres, chain, servicing spread over each km.",
            )
            NumberField(
                "Fixed cost per ride", fixed, { fixed = it; update({ c, v -> c.copy(fixedCostPerRide = v) }, it) },
                suffix = s.currency,
            )
            NumberField(
                "Platform commission", commission, { commission = it; update({ c, v -> c.copy(commissionPercent = v) }, it) },
                suffix = "%",
                hint = "Leave at 0 if the fare you see is already what you keep.",
                error = if (s.commissionPercent > 100.0) "Cannot be more than 100." else null,
            )
        }

        SectionCard {
            Text("What counts as a good ride", style = MaterialTheme.typography.titleMedium)
            Text(
                "Judged by profit per km. These are starter numbers. Change them to match what you need.",
                color = Brand.Muted,
            )
            NumberField("Profitable at or above", good, { good = it; update({ c, v -> c.copy(goodProfitPerKm = v) }, it) }, suffix = "${s.currency}/km")
            NumberField(
                "Low margin at or above", low, { low = it; update({ c, v -> c.copy(lowProfitPerKm = v) }, it) },
                suffix = "${s.currency}/km",
                hint = "Below this a ride shows as unprofitable.",
                error = if (s.goodProfitPerKm < s.lowProfitPerKm) "Must not be higher than the profitable level." else null,
            )
        }

        SectionCard {
            Text("Currency", style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(
                value = s.currency,
                onValueChange = { v ->
                    val next = s.copy(currency = v.take(5).uppercase())
                    s = next
                    if (next.isValid && next.currency.isNotBlank()) repo.save(next)
                },
                label = { Text("Currency code") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        if (!s.isValid) {
            Text(
                "These settings are not saved yet because one value is not valid. The last valid settings are still in use.",
                color = Brand.Vermilion,
            )
        }
    }
}
