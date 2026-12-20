# MapStruct

[MapStruct](https://mapstruct.org/) generates the implementations of mapper interfaces. There is no KSP version of
MapStruct ([mapstruct/mapstruct#2522](https://github.com/mapstruct/mapstruct/issues/2522)); with ksp-jsr269, its
processor runs under KSP as it is.

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    implementation("org.mapstruct:mapstruct:1.6.3")
    ksp("org.mapstruct:mapstruct-processor:1.6.3")
}

ksp {
    arg("mapstruct.defaultComponentModel", "spring") // MapStruct's options, as with kapt
}
```

## Example

```kotlin
@Mapper
interface CustomerMapper {
    @Mapping(target = "fullName", expression = "java(customer.getFirstName() + \" \" + customer.getLastName())")
    @Mapping(target = "city", source = "address.city")
    fun toDto(customer: Customer): CustomerDto

    @ValueMapping(source = "OPEN", target = "ACTIVE")
    fun toState(status: OrderStatus): OrderState

    fun updateSummary(customer: Customer, @MappingTarget summary: CustomerSummary)
}
```

generates `CustomerMapperImpl`, used through `Mappers.getMapper(CustomerMapper::class.java)` or the component model.

## Notes

- MapStruct sees Kotlin classes as Java beans: properties are getters and setters, and data classes are filled
  through their constructor, as under kapt.
- Repeated `@Mapping` annotations appear inside `@Mappings`, as `javac` shows them.
- Expressions (`expression = "java(…)"`) are Java code in the generated class; they call Kotlin properties through
  their getters, `customer.getFirstName()`.
- MapStruct is declared isolating, so after a change only the affected mappers are generated again.

## Links

- Integration test: [`integration-tests/mapstruct`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/mapstruct)
  (nested properties, collections, enum value mappings, constructor-filled data classes, an update method)
