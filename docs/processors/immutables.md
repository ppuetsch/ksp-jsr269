# Immutables

[Immutables](https://immutables.github.io/) generates immutable implementations, builders and `with` methods for
abstract value types.

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    compileOnly("org.immutables:value-annotations:2.12.3")
    ksp("org.immutables:value:2.12.3")
}
```

## Example

```kotlin
@Value.Immutable
interface Author {
    val name: String
    val email: String?
}

@Value.Immutable
abstract class Book {
    abstract val title: String
    abstract val authors: List<Author>

    @Value.Default
    open fun edition(): Int = 1

    @Value.Check
    protected fun check() {
        require(title.isNotBlank()) { "a book needs a title" }
    }
}
```

generates `ImmutableAuthor` and `ImmutableBook`:
`ImmutableAuthor.builder().name("Ada").build()`, `ImmutableBook.copyOf(book).withEdition(2)`.

## Notes

- Kotlin properties are getters (`getName()`); Immutables drops the `get` prefix, so the builder has `name(…)`.
- Nullable properties (`String?`) carry Kotlin's `@Nullable`, so Immutables generates nullable attributes without a
  null check, as under kapt.
- Immutables declares itself `dynamic` for incremental processing; see
  [Incremental processing](../reference/incremental.md). It also reads the defaults of `@Value.Style` without any usage
  of it, which ksp-jsr269 takes from the annotation class.

## Links

- Integration test: [`integration-tests/immutables`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/immutables)
