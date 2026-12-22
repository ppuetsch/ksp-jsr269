package org.example.mapping

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.mapstruct.factory.Mappers
import java.math.BigDecimal

/**
 * Runs against the generated mapper, whichever tool generated it.
 */
class GeneratedMapperTest {
    private val mapper = Mappers.getMapper(CustomerMapper::class.java)

    private val customer =
        Customer(
            id = 7,
            firstName = "Ada",
            lastName = "Lovelace",
            address = Address("Main Street 1", "London"),
            orders =
                listOf(
                    Order("A-1", BigDecimal("12.50"), OrderStatus.SHIPPED),
                    Order("A-2", BigDecimal("3"), OrderStatus.OPEN),
                ),
            tags = setOf("vip"),
        )

    @Test
    fun mapsNestedPropertiesCollectionsAndEnums() {
        val expected =
            CustomerDto(
                id = 7,
                fullName = "Ada Lovelace",
                city = "London",
                orders = listOf(OrderDto("A-1", "12.50", OrderState.DONE), OrderDto("A-2", "3", OrderState.ACTIVE)),
                tags = setOf("vip"),
            )

        assertEquals(expected, mapper.toDto(customer))
    }

    @Test
    fun missingNestedSourceLeavesTheTargetEmpty() {
        assertNull(mapper.toDto(customer.copy(address = null)).city)
    }

    @Test
    fun createsATargetWithDefaultsForAllParameters() {
        assertEquals(AddressDto("Main Street 1", "London"), mapper.toAddressDto(Address("Main Street 1", "London")))
    }

    @Test
    fun updatesAMutableTargetThroughItsSetters() {
        val summary = CustomerSummary()

        mapper.updateSummary(customer, summary)

        assertEquals(7, summary.id)
        assertEquals("Lovelace", summary.lastName)
        assertEquals(2, summary.orderCount)
        assertFalse(summary.isActive)
    }
}
