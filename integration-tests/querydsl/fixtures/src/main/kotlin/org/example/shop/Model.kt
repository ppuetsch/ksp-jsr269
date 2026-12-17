package org.example.shop

import jakarta.persistence.ElementCollection
import jakarta.persistence.Embeddable
import jakarta.persistence.Embedded
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.ManyToOne
import jakarta.persistence.MappedSuperclass
import jakarta.persistence.OneToMany
import java.math.BigDecimal
import java.time.LocalDate

@MappedSuperclass
abstract class Identified(
    @Id var id: Long = 0,
)

@Embeddable
class Address(
    var street: String = "",
    var city: String = "",
)

enum class OrderStatus { OPEN, SHIPPED, CANCELLED }

@Entity
class Customer(
    var name: String = "",
    @Embedded var address: Address = Address(),
    @OneToMany(mappedBy = "customer") var orders: MutableList<PurchaseOrder> = mutableListOf(),
) : Identified()

@Entity
class PurchaseOrder(
    @ManyToOne var customer: Customer? = null,
    @Enumerated(EnumType.STRING) var status: OrderStatus = OrderStatus.OPEN,
    var total: BigDecimal = BigDecimal.ZERO,
    var placedOn: LocalDate? = null,
    @ElementCollection var tags: MutableSet<String> = mutableSetOf(),
) : Identified()
