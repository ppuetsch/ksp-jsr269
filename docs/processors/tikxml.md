# Tikxml

[Tikxml](https://github.com/Tickaroo/tikxml) generates XML type adapters for annotated classes
([tikxml#160](https://github.com/Tickaroo/tikxml/issues/160)).

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    implementation("com.tickaroo.tikxml:core:0.8.13")
    implementation("com.tickaroo.tikxml:annotation:0.8.13")
    ksp("com.tickaroo.tikxml:processor:0.8.13")
}
```

!!! warning "Use 0.8.13"
    Tikxml 0.8.15, the newest release, cannot be resolved from Maven Central: its processor depends on
    `annotation:0.8.15`, which was only ever published to JCenter. This affects kapt in the same way.

## Example

```kotlin
@Xml(name = "library")
class Library {
    @Attribute
    var name: String? = null

    @Element
    var books: List<Book>? = null
}

@Xml(name = "author")
data class Author(
    @param:Attribute val id: Int,
    @param:PropertyElement val name: String?,
)
```

generates `Library$$TypeAdapter` and `Author$$TypeAdapter`.

## Notes

- Since Kotlin 2.2, an annotation on a constructor property lands on the parameter *and* on the field unless it names
  a target. Tikxml refuses annotated fields next to an annotated constructor, so classes created through their
  constructor need `@param:`. This happens under kapt as well.
- Classes with a no-argument constructor are filled through their setters.

## Links

- Integration test: [`integration-tests/tikxml`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/tikxml)
