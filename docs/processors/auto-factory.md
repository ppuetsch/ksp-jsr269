# AutoFactory

[AutoFactory](https://github.com/google/auto/tree/main/factory) generates JSR 330 factories for classes whose
constructors mix injected dependencies with values the caller passes
([google/auto#982](https://github.com/google/auto/issues/982)).

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    compileOnly("com.google.auto.factory:auto-factory:1.1.0")
    implementation("javax.inject:javax.inject:1")
    ksp("com.google.auto.factory:auto-factory:1.1.0")
}
```

!!! note "KSP before 2.3.2"
    KSP releases before 2.3.2 leave out the default values of library annotations. With them, AutoFactory needs
    ksp-jsr269 0.5.0 or newer, which reads the defaults of `org.jetbrains.annotations` itself.

## Example

```kotlin
@AutoFactory
class Car(
    @Provided private val engine: Engine,
    val color: String,
)

@AutoFactory(className = "BicycleWorkshop", implementing = [BicycleMaker::class])
class Bicycle(val gears: Int)
```

generates `CarFactory`, with an `@Inject` constructor taking `Provider<Engine>` and a method `create(color: String)`,
and `BicycleWorkshop`, which implements `BicycleMaker`.

## Links

- Integration test: [`integration-tests/auto-factory`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/auto-factory)
  (provided dependencies, a custom name, an implemented interface, one method per constructor)
