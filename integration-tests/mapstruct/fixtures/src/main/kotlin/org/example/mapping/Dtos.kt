package org.example.mapping

enum class OrderState { ACTIVE, DONE, VOID }

/**
 * Immutable targets: MapStruct fills them through their constructor.
 */
data class OrderDto(
    val number: String,
    val amount: String,
    val state: OrderState,
)

data class CustomerDto(
    val id: Long,
    val fullName: String,
    val city: String?,
    val orders: List<OrderDto>,
    val tags: Set<String>,
)

/**
 * With defaults for all parameters, Kotlin adds a constructor without parameters. MapStruct prefers it and then calls
 * the setters.
 */
data class AddressDto(
    var street: String = "",
    var city: String = "",
)

/**
 * A mutable target: MapStruct fills it through its setters, as a Java bean.
 */
class CustomerSummary {
    var id: Long = 0
    var lastName: String? = null
    var orderCount: Int = 0
    var isActive: Boolean = false
}
