package org.example.factories

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/**
 * Creates objects through the factories AutoFactory generated, whichever tool ran it.
 */
class GeneratedFactoriesTest {
    private val clock = Clock.fixed(Instant.parse("2026-12-18T10:00:00Z"), ZoneOffset.UTC)

    @Test
    fun passesProvidedDependencies() {
        val factory = CarFactory { Engine(150) }
        assertEquals("red car with 150 hp", factory.create("red").describe())
    }

    @Test
    fun implementsTheRequestedInterface() {
        val maker: BicycleMaker = BicycleWorkshop()
        assertEquals(21, maker.create(21).gears)
    }

    @Test
    fun offersOneMethodPerConstructor() {
        val factory = TicketFactory { clock }
        val seated = factory.create("12A", listOf("lounge"))
        val standing = factory.create()
        assertEquals("12A", seated.seat)
        assertEquals(listOf("lounge"), seated.extras)
        assertNull(standing.seat)
        assertEquals(clock.instant(), standing.issuedAt)
    }
}
