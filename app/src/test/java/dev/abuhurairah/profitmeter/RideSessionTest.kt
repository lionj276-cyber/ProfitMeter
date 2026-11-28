package dev.abuhurairah.profitmeter

import dev.abuhurairah.profitmeter.overlay.KeypadBuffer
import dev.abuhurairah.profitmeter.parse.ScreenState
import dev.abuhurairah.profitmeter.session.Field
import dev.abuhurairah.profitmeter.session.RideSession
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RideSessionTest {
    private fun card(key: String, fare: Double? = 100.0, pickup: Double? = 2.0) =
        ScreenState.RideCard(key, fare, pickup, false)

    @Test fun newRideStartsClean() {
        val s = RideSession()
        assertTrue(s.onCard(card("a"), 0))
        s.setValue(Field.DROP, 8.2)
        s.setValue(Field.FARE, 150.0)
        assertTrue(s.onCard(card("b"), 100)) // different ride
        assertNull(s.dropKm)
        assertEquals(100.0, s.fare!!, 1e-9)
        assertFalse(s.fareIsOverridden)
    }

    @Test fun sameRideKeepsTypedDrop() {
        val s = RideSession()
        s.onCard(card("a"), 0)
        s.setValue(Field.DROP, 8.2)
        assertFalse(s.onCard(card("a", pickup = 1.9), 100))
        assertEquals(8.2, s.dropKm!!, 1e-9)
        assertEquals(1.9, s.pickupKm!!, 1e-9) // live pickup updates
    }

    @Test fun correctionIsDroppedWhenAppReadingChanges() {
        val s = RideSession()
        s.onCard(card("a", fare = 100.0), 0)
        s.setValue(Field.FARE, 120.0)
        assertEquals(120.0, s.fare!!, 1e-9)
        s.onCard(card("a", fare = 100.0), 50) // unchanged -> correction stays
        assertEquals(120.0, s.fare!!, 1e-9)
        s.onCard(card("a", fare = 110.0), 100) // passenger changed the fare
        assertEquals(110.0, s.fare!!, 1e-9)
    }

    @Test fun clearedAfterGracePeriod() {
        val s = RideSession(graceMs = 800)
        s.onCard(card("a"), 1000)
        s.setValue(Field.DROP, 5.0)
        assertFalse(s.onNoCard(1500)) // within grace: keep (screen may be mid-transition)
        assertTrue(s.hasRide)
        assertTrue(s.onNoCard(1900))   // gone for 900 ms: clear
        assertFalse(s.hasRide)
        assertNull(s.dropKm)
        assertNull(s.fare)
    }

    @Test fun keypadBuffer() {
        val k = KeypadBuffer()
        k.press('8'); k.press('.'); k.press('2'); k.press('.')
        assertEquals("8.2", k.text)
        k.backspace(); k.backspace()
        assertEquals("8", k.text)
        k.clear(); k.press('.')
        assertEquals("0.", k.text)
        repeat(10) { k.press('9') }
        assertEquals(6, k.text.length)
    }
}
