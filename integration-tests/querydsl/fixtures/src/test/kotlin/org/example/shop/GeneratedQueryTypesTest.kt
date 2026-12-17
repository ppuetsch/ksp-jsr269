package org.example.shop

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import java.math.BigDecimal

/**
 * Builds queries from the generated query types, whichever tool generated them.
 */
class GeneratedQueryTypesTest {
    private val customer = QCustomer.customer
    private val order = QPurchaseOrder.purchaseOrder

    @Test
    fun pathsFollowEmbeddablesAndInheritedAttributes() {
        assertEquals("customer.address.city", customer.address.city.toString())
        assertEquals("purchaseOrder.id", order.id.toString())
    }

    @Test
    fun predicatesCombineTypedPaths() {
        val shippedAndLarge = order.status.eq(OrderStatus.SHIPPED).and(order.total.gt(BigDecimal.TEN))

        assertEquals("purchaseOrder.status = SHIPPED && purchaseOrder.total > 10", shippedAndLarge.toString())
    }

    @Test
    fun associationsAndCollectionsAreNavigable() {
        assertEquals("purchaseOrder.customer.name", order.customer.name.toString())
        assertEquals(
            "any(customer.orders).status",
            customer.orders
                .any()
                .status
                .toString(),
        )
        assertEquals("urgent in purchaseOrder.tags", order.tags.contains("urgent").toString())
    }
}
