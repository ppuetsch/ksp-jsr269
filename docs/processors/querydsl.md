# QueryDSL

[QueryDSL](https://github.com/OpenFeign/querydsl) generates query types (`QCustomer`) for type-safe queries. The
maintained fork by OpenFeign has a KSP code generator of its own (`querydsl-ksp-codegen`); ksp-jsr269 runs the JPA
annotation processor of `querydsl-apt` instead, which generates exactly what it generates under kapt.

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    implementation("io.github.openfeign.querydsl:querydsl-core:7.8")
    compileOnly("jakarta.persistence:jakarta.persistence-api:3.2.0")
    // the classifier selects the processor for JPA entities
    ksp("io.github.openfeign.querydsl:querydsl-apt:7.8:jpa")
    ksp("jakarta.persistence:jakarta.persistence-api:3.2.0")
}
```

The JPA processor loads the JPA annotation classes itself, so `jakarta.persistence-api` goes into `ksp` as well.

## Example

```kotlin
@Entity
class Customer(
    var name: String = "",
    @Embedded var address: Address = Address(),
    @OneToMany(mappedBy = "customer") var orders: MutableList<PurchaseOrder> = mutableListOf(),
) : Identified()
```

generates `QCustomer`, `QAddress`, `QIdentified`, used as `QCustomer.customer.address.city.eq("Berlin")`.

## Notes

- With allopen for entities, as with Hibernate, the Gradle plugin passes the annotations on.
- QueryDSL 5 (`com.querydsl`) still reads `javax.persistence` and is not tested.

## Links

- Integration test: [`integration-tests/querydsl`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/querydsl)
  (embeddable, mapped superclass, associations, element collection)
