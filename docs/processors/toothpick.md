# Toothpick

[Toothpick](https://github.com/stephanenicolas/toothpick) is a JSR 330 dependency injection library. Its annotation
processor generates factories and member injectors, so that Toothpick injects without reflection
([toothpick#424](https://github.com/stephanenicolas/toothpick/issues/424)).

## Setup

Requires ksp-jsr269 0.5.0 or newer.

```kotlin title="build.gradle.kts"
dependencies {
    implementation("com.github.stephanenicolas.toothpick:toothpick-runtime:3.1.0")
    ksp("com.github.stephanenicolas.toothpick:toothpick-compiler:3.1.0")
}
```

## Example

```kotlin
@Singleton
class Fuel @Inject constructor()

class Engine @Inject constructor(val fuel: Fuel)

class Car {
    @Inject lateinit var engine: Engine
}
```

generates `Fuel__Factory`, `Engine__Factory`, `Car__Factory` and `Car__MemberInjector`.

## Notes

- Toothpick checks that a scope annotation such as `@Singleton` is retained at runtime. KSP shows the meta-annotations
  of Java annotation types in their Kotlin form (`@kotlin.annotation.Retention`); from 0.5.0, ksp-jsr269 shows them as
  written in Java, so the check passes.
- `@Inject lateinit var` is a field to Toothpick, as under kapt.

## Links

- Integration test: [`integration-tests/toothpick`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/toothpick)
