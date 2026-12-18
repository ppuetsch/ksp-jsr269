package org.example.events

import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

data class OrderPlaced(
    val orderNumber: String,
)

data class OrderShipped(
    val orderNumber: String,
    val carrier: String,
)

/** Subscribers with the options of @Subscribe. */
class OrderLog {
    val entries = mutableListOf<String>()

    @Subscribe
    fun onOrderPlaced(event: OrderPlaced) {
        entries += "placed ${event.orderNumber}"
    }

    @Subscribe(threadMode = ThreadMode.POSTING, priority = 1)
    fun onOrderShipped(event: OrderShipped) {
        entries += "shipped ${event.orderNumber} with ${event.carrier}"
    }
}

/** A subscriber class whose subclass adds subscriber methods, which the index records for both. */
open class Audit {
    val entries = mutableListOf<String>()

    @Subscribe(sticky = true)
    fun onAnyOrder(event: OrderPlaced) {
        entries += "audit ${event.orderNumber}"
    }
}

class ShippingAudit : Audit() {
    @Subscribe
    fun onShipment(event: OrderShipped) {
        entries += "audit shipment ${event.orderNumber}"
    }
}
