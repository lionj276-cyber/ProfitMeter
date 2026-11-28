package dev.abuhurairah.profitmeter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.abuhurairah.profitmeter.calc.CalcResult
import dev.abuhurairah.profitmeter.calc.RideCalculator
import dev.abuhurairah.profitmeter.parse.NumberParsing
import dev.abuhurairah.profitmeter.settings.SettingsRepository

/** Works without the screen reader. Also the quickest way to try your settings. */
@Composable
fun CalculatorScreen(repo: SettingsRepository) {
    val settings = remember { repo.load() }
    var fare by rememberSaveable { mutableStateOf("") }
    var pickup by rememberSaveable { mutableStateOf("") }
    var drop by rememberSaveable { mutableStateOf("") }

    val result = RideCalculator.calculate(
        NumberParsing.parseTyped(fare),
        NumberParsing.parseTyped(pickup),
        NumberParsing.parseTyped(drop),
        settings,
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Manual calculator", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

        SectionCard {
            NumberField("Fare", fare, { fare = it }, suffix = settings.currency)
            NumberField("Pickup distance", pickup, { pickup = it }, suffix = "km", hint = "Type 0 if there is no pickup leg.")
            NumberField("Drop distance", drop, { drop = it }, suffix = "km")
        }

        SectionCard {
            when (result) {
                is CalcResult.Ready -> {
                    val c = verdictColor(result.verdict)
                    Text(
                        signedMoney(result.profit, settings.currency),
                        fontSize = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = c,
                    )
                    Text(
                        String.format(java.util.Locale.US, "%.1f %s per km · %s", result.profitPerKm, settings.currency, verdictText(result.verdict)),
                        color = c,
                    )
                    LabelValue("Fare", money(result.fare, settings.currency))
                    if (settings.commissionPercent > 0.0) {
                        LabelValue("Fare after commission", money(result.fareAfterCommission, settings.currency))
                    }
                    LabelValue("Total distance", km(result.totalKm))
                    LabelValue("Fuel cost", money(result.fuelCost, settings.currency))
                    if (result.otherCost > 0.0) {
                        LabelValue("Other costs", money(result.otherCost, settings.currency))
                    }
                    Text(
                        "Estimate only. Traffic, detours, the empty ride back and costs not listed in Settings are not included.",
                        style = MaterialTheme.typography.bodySmall,
                        color = Brand.Muted,
                    )
                }
                is CalcResult.Incomplete -> {
                    Text("Profit not shown yet", style = MaterialTheme.typography.titleMedium, color = Brand.Gold)
                    result.problems.forEach { Text(problemText(it), color = Brand.Muted) }
                }
            }
        }
    }
}
