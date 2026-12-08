package org.example.mapping

import java.math.BigDecimal

enum class OrderStatus { OPEN, SHIPPED, CANCELLED }

data class Address(
    val street: String,
    val city: String,
)

data class Order(
    val number: String,
    val amount: BigDecimal,
    val status: OrderStatus,
)

data class Customer(
    val id: Long,
    val firstName: String,
    val lastName: String,
    val address: Address?,
    val orders: List<Order>,
    val tags: Set<String>,
)
