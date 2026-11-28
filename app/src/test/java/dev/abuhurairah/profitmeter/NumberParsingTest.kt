package dev.abuhurairah.profitmeter

import dev.abuhurairah.profitmeter.parse.NumberParsing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberParsingTest {
    @Test fun amounts() {
        assertEquals(94.0, NumberParsing.parseAmount("PKR94")!!, 1e-9)
        assertEquals(138.0, NumberParsing.parseAmount("Accept for PKR138")!!, 1e-9)
        assertEquals(1200.0, NumberParsing.parseAmount("PKR1,200")!!, 1e-9)
        assertEquals(1200.0, NumberParsing.parseAmount("PKR 1 200")!!, 1e-9)
        assertEquals(1200.5, NumberParsing.parseAmount("PKR1,200.50")!!, 1e-9)
        assertEquals(1234567.0, NumberParsing.parseAmount("1,234,567")!!, 1e-9)
    }

    @Test fun amountsThatCannotBeRead() {
        assertNull(NumberParsing.parseAmount(null))
        assertNull(NumberParsing.parseAmount(""))
        assertNull(NumberParsing.parseAmount("Offer your fare"))
    }

    @Test fun distances() {
        assertEquals(1.6, NumberParsing.parseDistanceKm("~1,6 km")!!, 1e-9)
        assertEquals(3.2, NumberParsing.parseDistanceKm("~3.2 km")!!, 1e-9)
        assertEquals(8.2, NumberParsing.parseDistanceKm("8,2 km")!!, 1e-9)
        assertEquals(0.85, NumberParsing.parseDistanceKm("850 m")!!, 1e-9)
        assertEquals(12.0, NumberParsing.parseDistanceKm("~12 km")!!, 1e-9)
    }

    @Test fun minutesAreNotDistances() {
        assertNull(NumberParsing.parseDistanceKm("15 min"))
        assertNull(NumberParsing.parseDistanceKm("1\u00A0min."))
        assertNull(NumberParsing.parseDistanceKm("33\u00A0sec."))
        assertNull(NumberParsing.parseDistanceKm(null))
    }

    @Test fun typedValues() {
        assertEquals(8.2, NumberParsing.parseTyped("8.2")!!, 1e-9)
        assertEquals(8.2, NumberParsing.parseTyped("8,2")!!, 1e-9)
        assertEquals(0.0, NumberParsing.parseTyped("0.")!!, 1e-9)
        assertNull(NumberParsing.parseTyped(""))
        assertNull(NumberParsing.parseTyped("."))
        assertNull(NumberParsing.parseTyped("abc"))
    }
}
