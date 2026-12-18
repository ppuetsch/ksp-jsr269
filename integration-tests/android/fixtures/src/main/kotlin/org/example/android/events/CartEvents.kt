package org.example.android.events

import org.greenrobot.eventbus.Subscribe
import org.greenrobot.eventbus.ThreadMode

data class ItemAdded(
    val sku: String,
)

data class CartCleared(
    val reason: String,
)

/** Subscribers with Android's thread modes. */
class CartBadge {
    var count = 0

    @Subscribe(threadMode = ThreadMode.MAIN)
    fun onItemAdded(event: ItemAdded) {
        count++
    }

    @Subscribe(threadMode = ThreadMode.MAIN_ORDERED, sticky = true)
    fun onCartCleared(event: CartCleared) {
        count = 0
    }
}

class CartSync {
    val pending = mutableListOf<String>()

    @Subscribe(threadMode = ThreadMode.BACKGROUND, priority = 2)
    fun onItemAdded(event: ItemAdded) {
        pending += event.sku
    }
}
