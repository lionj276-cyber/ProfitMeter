package dev.abuhurairah.profitmeter.service

import android.accessibilityservice.AccessibilityService
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import dev.abuhurairah.profitmeter.calc.RideCalculator
import dev.abuhurairah.profitmeter.overlay.RideOverlay
import dev.abuhurairah.profitmeter.parse.InDriveIds
import dev.abuhurairah.profitmeter.parse.InDriveParser
import dev.abuhurairah.profitmeter.parse.ScreenState
import dev.abuhurairah.profitmeter.session.Field
import dev.abuhurairah.profitmeter.session.RideSession
import dev.abuhurairah.profitmeter.settings.SettingsRepository

/**
 * Watches ONLY for the inDrive driver app. Other apps' events are used for one thing:
 * noticing that you left inDrive, so the panel can disappear. Their content is never read.
 *
 * This service only READS the screen and SHOWS a panel. It never taps, swipes, accepts or rejects anything.
 */
class ProfitAccessibilityService : AccessibilityService(), RideOverlay.Host {

    private companion object {
        const val TAG = "ProfitMeter"
        const val SCAN_DELAY_MS = 250L
        const val GRACE_RECHECK_MS = 300L
        /** Window changes from these never mean "you left inDrive". */
        val IGNORED_PACKAGES = setOf("com.android.systemui")
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var repo: SettingsRepository
    private var overlay: RideOverlay? = null
    private val session = RideSession()

    private var scanPending = false
    private var hiddenByUser = false

    private val scanRunnable = Runnable { scan() }

    override fun onServiceConnected() {
        super.onServiceConnected()
        repo = SettingsRepository(this)
        overlay = RideOverlay(this, this, repo.overlayX, repo.overlayY, repo.overlayMinimized)
        Log.i(TAG, "Service connected")
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val e = event ?: return
        val pkg = e.packageName?.toString() ?: return
        when {
            pkg == InDriveIds.PACKAGE -> scheduleScan(SCAN_DELAY_MS)
            pkg == packageName || pkg in IGNORED_PACKAGES -> Unit
            e.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED -> leaveInDriver()
        }
    }

    override fun onInterrupt() {
        overlay?.hide()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        overlay?.hide()
        super.onDestroy()
    }

    // ---- scanning ----------------------------------------------------------------------------

    private fun scheduleScan(delayMs: Long) {
        if (scanPending) return
        scanPending = true
        handler.postDelayed(scanRunnable, delayMs)
    }

    private fun scan() {
        scanPending = false
        if (!repo.overlayEnabled) {
            overlay?.hide()
            return
        }
        val root = rootInActiveWindow
        val state: ScreenState =
            if (root != null && root.packageName?.toString() == InDriveIds.PACKAGE) {
                InDriveParser.parse(AccessibilityTreeReader.read(root))
            } else {
                ScreenState.Unknown
            }
        val now = SystemClock.elapsedRealtime()
        when (state) {
            is ScreenState.RideCard -> onCard(state, now)
            is ScreenState.RequestList -> onNoCard(now, showIdle = true)
            is ScreenState.Unknown -> onNoCard(now, showIdle = false)
        }
    }

    private fun onCard(card: ScreenState.RideCard, now: Long) {
        val isNew = session.onCard(card, now)
        if (isNew) {
            hiddenByUser = false
            overlay?.resetInput()
        }
        Log.d(TAG, "card read: new=$isNew fare=${card.fare != null} pickup=${card.pickupKm != null}")
        renderRide()
    }

    private fun onNoCard(now: Long, showIdle: Boolean) {
        if (session.hasRide) {
            if (session.onNoCard(now)) {
                overlay?.resetInput()
            } else {
                // The card may just be mid-transition. Look again shortly instead of clearing.
                scheduleScan(GRACE_RECHECK_MS)
                return
            }
        }
        if (showIdle && !hiddenByUser) {
            overlay?.render(RideOverlay.Model(RideOverlay.Mode.IDLE))
            overlay?.show()
        } else {
            overlay?.hide()
        }
    }

    private fun renderRide() {
        if (hiddenByUser || !repo.overlayEnabled) return
        val settings = repo.load()
        val result = RideCalculator.calculate(session.fare, session.pickupKm, session.dropKm, settings)
        overlay?.render(
            RideOverlay.Model(
                mode = RideOverlay.Mode.RIDE,
                currency = settings.currency,
                fare = session.fare,
                pickupKm = session.pickupKm,
                dropKm = session.dropKm,
                fareOverridden = session.fareIsOverridden,
                pickupOverridden = session.pickupIsOverridden,
                fareMismatch = session.fareMismatch,
                result = result,
            ),
        )
        overlay?.show()
    }

    private fun leaveInDriver() {
        handler.removeCallbacks(scanRunnable)
        scanPending = false
        session.clear()
        hiddenByUser = false
        overlay?.resetInput()
        overlay?.hide()
    }

    // ---- RideOverlay.Host --------------------------------------------------------------------

    override fun onValueTyped(field: Field, value: Double?) {
        session.setValue(field, value)
        renderRide()
    }

    override fun onHideForThisRide() {
        hiddenByUser = true
        overlay?.hide()
    }

    override fun onMinimizedChanged(minimized: Boolean) {
        repo.overlayMinimized = minimized
    }

    override fun onMoved(x: Int, y: Int) {
        repo.overlayX = x
        repo.overlayY = y
    }
}
