package dev.abuhurairah.profitmeter.parse

/** View ids used by the inDrive driver app (seen in a real screen dump, Nov 2026). They may change with app updates. */
object InDriveIds {
    const val PACKAGE = "sinet.startup.inDriver"

    const val LIST_ITEM = "item_order_container"
    const val PRICE = "info_textview_stage_price_view"
    const val PICKUP_DISTANCE = "order_info_stage_textview_distance"

    const val CARD_INFO = "order_info_container"
    const val CARD_PICKUP_ADDRESS = "info_textview_pickup"
    const val CARD_DESTINATION_ADDRESS = "info_textview_destination"
    const val CARD_ACCEPT_BUTTON = "order_button_accept_price_stage_0"

    /** Only these views have their TEXT read. Names, ratings and everything else are never read. */
    val TEXT_IDS: Set<String> = setOf(
        PRICE, PICKUP_DISTANCE, CARD_PICKUP_ADDRESS, CARD_DESTINATION_ADDRESS, CARD_ACCEPT_BUTTON,
    )
}

sealed interface ScreenState {
    /** Not a ride screen we understand. */
    data object Unknown : ScreenState

    /** The list of requests. It shows fare and pickup distance only, so no profit can be calculated. */
    data class RequestList(val requests: List<ListRequest>) : ScreenState

    /** One request opened. [key] identifies the ride without storing addresses. */
    data class RideCard(
        val key: String,
        val fare: Double?,
        val pickupKm: Double?,
        /** True when the fare label and the "Accept for ..." button disagree. */
        val fareMismatch: Boolean,
    ) : ScreenState
}

data class ListRequest(val fare: Double?, val pickupKm: Double?)

object InDriveParser {

    fun parse(root: UiNode): ScreenState {
        val accept = root.findFirst(InDriveIds.CARD_ACCEPT_BUTTON)
        val cardPickup = root.findFirst(InDriveIds.CARD_PICKUP_ADDRESS)
        if (accept != null || cardPickup != null) return parseCard(root, accept, cardPickup)

        val items = root.findAll(InDriveIds.LIST_ITEM)
        if (items.isNotEmpty()) {
            return ScreenState.RequestList(
                items.map { item ->
                    ListRequest(
                        fare = NumberParsing.parseAmount(item.findFirst(InDriveIds.PRICE)?.text),
                        pickupKm = NumberParsing.parseDistanceKm(item.findFirst(InDriveIds.PICKUP_DISTANCE)?.text),
                    )
                },
            )
        }
        return ScreenState.Unknown
    }

    private fun parseCard(root: UiNode, accept: UiNode?, cardPickup: UiNode?): ScreenState.RideCard {
        val scope = root.findFirst(InDriveIds.CARD_INFO) ?: root
        val labelFare = NumberParsing.parseAmount(scope.findFirst(InDriveIds.PRICE)?.text)
        val buttonFare = NumberParsing.parseAmount(accept?.text)
        val pickupKm = NumberParsing.parseDistanceKm(scope.findFirst(InDriveIds.PICKUP_DISTANCE)?.text)

        // Prefer the big fare label; fall back to the button. If both exist and differ, flag it.
        val fare = labelFare ?: buttonFare
        val mismatch = labelFare != null && buttonFare != null && labelFare != buttonFare

        val pickupAddr = cardPickup?.text.orEmpty()
        val destAddr = root.findFirst(InDriveIds.CARD_DESTINATION_ADDRESS)?.text.orEmpty()
        val key = if (pickupAddr.isNotEmpty() || destAddr.isNotEmpty()) {
            "a" + (pickupAddr + "\u0000" + destAddr).hashCode().toUInt().toString(16)
        } else {
            "f" + (fare?.toString() ?: "?") + "|p" + (pickupKm?.toString() ?: "?")
        }
        return ScreenState.RideCard(key, fare, pickupKm, mismatch)
    }
}
