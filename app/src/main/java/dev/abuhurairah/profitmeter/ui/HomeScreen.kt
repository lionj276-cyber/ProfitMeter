package dev.abuhurairah.profitmeter.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import dev.abuhurairah.profitmeter.settings.SettingsRepository

@Composable
fun HomeScreen(repo: SettingsRepository, resumeTick: Int) {
    val context = LocalContext.current
    // Re-checked every time you come back to the app (resumeTick changes in MainActivity.onResume).
    val serviceOn = remember(resumeTick) { AccessibilityStatus.isEnabled(context) }
    var overlayOn by remember { mutableStateOf(repo.overlayEnabled) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        BrandHeader()

        SectionCard {
            Text(
                if (serviceOn) "Screen reader is on" else "Screen reader is off",
                style = MaterialTheme.typography.titleMedium,
                color = if (serviceOn) Brand.Mint else Brand.Gold,
            )
            if (serviceOn) {
                Text("Open a ride request in inDrive. The profit panel appears on top of it.")
            } else {
                Text("Profit Meter needs Android's Accessibility permission to read the fare and pickup distance on inDrive. Turn it on once:")
                Text("1. Tap \"Open accessibility settings\", find Profit Meter under installed or downloaded apps, and tap it. Android will say the setting is restricted.", color = Brand.Muted)
                Text("2. Tap \"Open app info\", then the ⋮ menu at the top right, then \"Allow restricted settings\". Android asks for this for apps installed outside the Play Store.", color = Brand.Muted)
                Text("3. Go back to accessibility settings and switch Profit Meter on.", color = Brand.Muted)
                Button(onClick = { AccessibilityStatus.openAccessibilitySettings(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Open accessibility settings")
                }
                OutlinedButton(onClick = { AccessibilityStatus.openAppInfo(context) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Open app info")
                }
            }
        }

        SectionCard {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("Show profit panel in inDrive", style = MaterialTheme.typography.titleMedium)
                    Text("Turn off to pause it without removing the permission.", color = Brand.Muted, style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = overlayOn, onCheckedChange = { overlayOn = it; repo.overlayEnabled = it })
            }
        }

        SectionCard {
            Text("How to use it", style = MaterialTheme.typography.titleMedium)
            Text("Open a request in inDrive. The panel reads the fare and the pickup distance by itself.", color = Brand.Muted)
            Text("Type the drop distance on the panel's number pad. Tap Fare or Pickup if one is ever read wrongly.", color = Brand.Muted)
            Text("Drag the panel by its title bar. Tap ▾ to shrink it, ✕ to hide it for this ride.", color = Brand.Muted)
            Text("The panel never taps, accepts or rejects anything. You stay in charge of every ride.", color = Brand.Muted)
        }

        SectionCard {
            Text("Keep it running on your Xiaomi", style = MaterialTheme.typography.titleMedium)
            Text("Xiaomi's battery manager can stop background services. Open app info, then:", color = Brand.Muted)
            Text("• Battery saver → No restrictions", color = Brand.Muted)
            Text("• Turn on Autostart", color = Brand.Muted)
            Text("• In the recent-apps screen, lock Profit Meter (pull the card down or tap the lock icon)", color = Brand.Muted)
            OutlinedButton(onClick = { AccessibilityStatus.openAppInfo(context) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open app info")
            }
        }

        Text(
            "Everything stays on your phone. This app has no internet permission. Profit figures are estimates, not guaranteed earnings.",
            style = MaterialTheme.typography.bodySmall,
            color = Brand.Muted,
        )
        Text(
            "Developed by Abu Hurairah",
            style = MaterialTheme.typography.labelLarge,
            color = Brand.Gold,
        )
    }
}
