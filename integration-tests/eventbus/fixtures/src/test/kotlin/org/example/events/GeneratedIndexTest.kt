package org.example.events

import org.greenrobot.eventbus.EventBus
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Delivers events through the subscriber index the processor generated, whichever tool ran it.
 */
class GeneratedIndexTest {
    private val index = OrderEventIndex()
    private val eventBus = EventBus.builder().addIndex(index).build()

    @Test
    fun describesEverySubscriberClassWithItsOwnMethods() {
        assertEquals(2, subscriberMethodCount(OrderLog::class.java))
        assertEquals(1, subscriberMethodCount(Audit::class.java))
        assertEquals(1, subscriberMethodCount(ShippingAudit::class.java))
    }

    @Test
    fun linksSubclassesToTheirSuperclass() {
        val shippingAudit = requireNotNull(index.getSubscriberInfo(ShippingAudit::class.java))
        assertTrue(shippingAudit.shouldCheckSuperclass())
    }

    @Test
    fun deliversEventsToSubscribersAndTheirSuperclasses() {
        val log = OrderLog()
        val audit = ShippingAudit()
        eventBus.register(log)
        eventBus.register(audit)
        eventBus.post(OrderPlaced("A-1"))
        eventBus.post(OrderShipped("A-1", "parcel service"))
        assertEquals(listOf("placed A-1", "shipped A-1 with parcel service"), log.entries)
        assertEquals(listOf("audit A-1", "audit shipment A-1"), audit.entries)
    }

    @Test
    fun deliversStickyEventsOnRegistration() {
        eventBus.postSticky(OrderPlaced("B-2"))
        val audit = Audit()
        eventBus.register(audit)
        assertEquals(listOf("audit B-2"), audit.entries)
    }

    private fun subscriberMethodCount(subscriber: Class<*>): Int =
        requireNotNull(index.getSubscriberInfo(subscriber)).subscriberMethods.size
}
