package org.example.mapping

import org.mapstruct.Mapper
import org.mapstruct.Mapping
import org.mapstruct.MappingTarget
import org.mapstruct.ValueMapping

@Mapper
interface CustomerMapper {
    @Mapping(target = "fullName", expression = "java(customer.getFirstName() + \" \" + customer.getLastName())")
    @Mapping(target = "city", source = "address.city")
    fun toDto(customer: Customer): CustomerDto

    @Mapping(target = "state", source = "status")
    fun toDto(order: Order): OrderDto

    fun toAddressDto(address: Address): AddressDto

    @ValueMapping(source = "OPEN", target = "ACTIVE")
    @ValueMapping(source = "SHIPPED", target = "DONE")
    @ValueMapping(source = "CANCELLED", target = "VOID")
    fun toState(status: OrderStatus): OrderState

    @Mapping(target = "orderCount", expression = "java(customer.getOrders().size())")
    @Mapping(target = "active", ignore = true)
    fun updateSummary(
        customer: Customer,
        @MappingTarget summary: CustomerSummary,
    )
}
