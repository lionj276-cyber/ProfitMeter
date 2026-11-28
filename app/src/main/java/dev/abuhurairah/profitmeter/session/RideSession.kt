package dev.abuhurairah.profitmeter.session

import dev.abuhurairah.profitmeter.parse.ScreenState

enum class Field { FARE, PICKUP, DROP }

/**
 * Remembers the ride currently open on screen plus anything you typed for it.
 *
 * Rules (so stale numbers are never shown as current):
 *  - A different ride key => everything you typed is thrown away.
 *  - If the app's own fare / pickup reading changes, your correction for that field is dropped.
 *  - If no ride card is seen for [graceMs], the whole session is cleared.
 *
 * Pure Kotlin, no Android classes, so it can be unit-tested.
 */
class RideSession(private val graceMs: Long = 800L) {

    private var key: String? = null
    private var lastSeenAt: Long = 0L

    var autoFare: Double? = null; private set
    var autoPickupKm: Double? = null; private set
    var fareMismatch: Boolean = false; private set

    private var fareOverride: Double? = null
    private var pickupOverride: Double? = null
    var dropKm: Double? = null; private set

    val hasRide: Boolean get() = key != null
    val fare: Double? get() = fareOverride ?: autoFare
    val pickupKm: Double? get() = pickupOverride ?: autoPickupKm
    val fareIsOverridden: Boolean get() = fareOverride != null
    val pickupIsOverridden: Boolean get() = pickupOverride != null

    /** Call when a ride card was read. Returns true if this is a different ride than before. */
    fun onCard(card: ScreenState.RideCard, now: Long): Boolean {
        val isNew = card.key != key
        if (isNew) {
            key = card.key
            fareOverride = null
            pickupOverride = null
            dropKm = null
        } else {
            if (card.fare != autoFare) fareOverride = null
            if (card.pickupKm != autoPickupKm) pickupOverride = null
        }
        autoFare = card.fare
        autoPickupKm = card.pickupKm
        fareMismatch = card.fareMismatch
        lastSeenAt = now
        return isNew
    }

    /**
     * Call when the screen is not a ride card. Returns true if the ride was just cleared
     * (i.e. the card has been gone longer than the grace period).
     */
    fun onNoCard(now: Long): Boolean {
        if (key == null) return false
        if (now - lastSeenAt < graceMs) return false
        clear()
        return true
    }

    fun clear() {
        key = null
        autoFare = null
        autoPickupKm = null
        fareMismatch = false
        fareOverride = null
        pickupOverride = null
        dropKm = null
    }

    /** value == null removes your typed value for that field. */
    fun setValue(field: Field, value: Double?) {
        when (field) {
            Field.FARE -> fareOverride = value
            Field.PICKUP -> pickupOverride = value
            Field.DROP -> dropKm = value
        }
    }
}
