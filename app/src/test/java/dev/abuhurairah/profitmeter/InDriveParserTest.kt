package dev.abuhurairah.profitmeter

import dev.abuhurairah.profitmeter.parse.InDriveIds
import dev.abuhurairah.profitmeter.parse.InDriveParser
import dev.abuhurairah.profitmeter.parse.ScreenState
import dev.abuhurairah.profitmeter.parse.UiNode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Trees below mimic the structure of real inDrive dumps, with made-up values. */
class InDriveParserTest {

    private fun n(id: String?, text: String? = null, vararg kids: UiNode) = UiNode(id, text, kids.toList())

    private fun listItem(fare: String, dist: String) =
        n(InDriveIds.LIST_ITEM, null,
            n("item_order_container_info", null,
                n("info_container_price_per_km", null, n(InDriveIds.PICKUP_DISTANCE, dist)),
                n("info_container_price", null, n(InDriveIds.PRICE, fare))))

    private fun card(
        fare: String? = "PKR94", button: String? = "Accept for PKR94", dist: String? = "~1,5 km",
        from: String = "Street A", to: String = "Street B",
    ) = n("container", null,
        n(InDriveIds.CARD_INFO, null,
            n("info_container_description", null,
                n(InDriveIds.PICKUP_DISTANCE, dist),
                n(InDriveIds.PRICE, fare),
                n(InDriveIds.CARD_PICKUP_ADDRESS, from),
                n(InDriveIds.CARD_DESTINATION_ADDRESS, to))),
        n("driver_order_actions_stub_0_view", null,
            n(InDriveIds.CARD_ACCEPT_BUTTON, button)))

    @Test fun listView() {
        val s = InDriveParser.parse(n("root", null, listItem("PKR200", "~1,6 km"), listItem("PKR550", "~2,5 km")))
        s as ScreenState.RequestList
        assertEquals(2, s.requests.size)
        assertEquals(200.0, s.requests[0].fare!!, 1e-9)
        assertEquals(2.5, s.requests[1].pickupKm!!, 1e-9)
    }

    @Test fun cardView() {
        val s = InDriveParser.parse(card()) as ScreenState.RideCard
        assertEquals(94.0, s.fare!!, 1e-9)
        assertEquals(1.5, s.pickupKm!!, 1e-9)
        assertFalse(s.fareMismatch)
    }

    @Test fun cardWinsOverListWhenBothPresent() {
        val s = InDriveParser.parse(n("root", null, listItem("PKR200", "~1,6 km"), card()))
        assertTrue(s is ScreenState.RideCard)
    }

    @Test fun fareMismatchIsFlagged() {
        val s = InDriveParser.parse(card(fare = "PKR94", button = "Accept for PKR104")) as ScreenState.RideCard
        assertTrue(s.fareMismatch)
    }

    @Test fun missingFareLabelFallsBackToButton() {
        val s = InDriveParser.parse(card(fare = null)) as ScreenState.RideCard
        assertEquals(94.0, s.fare!!, 1e-9)
    }

    @Test fun unreadableValuesStayNull() {
        val s = InDriveParser.parse(card(fare = null, button = null, dist = null)) as ScreenState.RideCard
        assertNull(s.fare)
        assertNull(s.pickupKm)
    }

    @Test fun rideKeyChangesWithAddressesNotWithDistance() {
        val a = InDriveParser.parse(card(from = "X", to = "Y")) as ScreenState.RideCard
        val a2 = InDriveParser.parse(card(from = "X", to = "Y", dist = "~1,4 km")) as ScreenState.RideCard
        val b = InDriveParser.parse(card(from = "X", to = "Z")) as ScreenState.RideCard
        assertEquals(a.key, a2.key)
        assertNotEquals(a.key, b.key)
    }

    @Test fun unrelatedScreenIsUnknown() {
        assertTrue(InDriveParser.parse(n("root", null, n("something_else", "hello"))) is ScreenState.Unknown)
    }
}
