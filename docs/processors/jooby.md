# jooby

[jooby](https://jooby.io/)'s annotation processor (`jooby-apt`) generates the route class of an MVC controller. For a
Kotlin controller, it generates Kotlin. jooby recommends kapt for Kotlin projects; with ksp-jsr269, `jooby-apt` runs
under KSP ([jooby#3124](https://github.com/jooby-project/jooby/issues/3124)).

## Setup

Requires ksp-jsr269 0.4.0 or newer.

```kotlin title="build.gradle.kts"
dependencies {
    implementation("io.jooby:jooby:4.6.0")
    ksp("io.jooby:jooby-apt:4.6.0")
}
```

## Example

```kotlin
@Path("/movies")
class MovieController {
    @GET("/{index}")
    fun byIndex(@PathParam index: Int): String = titles[index]
}
```

generates `MovieController_.kt` in `build/generated/ksp/main/kotlin`, registered with `mvc(MovieController_())`.

## Notes

- jooby tells Kotlin from Java classes by their `kotlin.Metadata` annotation. ksp-jsr269 gives classes compiled from
  Kotlin a `kotlin.Metadata` with the kind and the metadata version, as kapt's stubs have; see
  [What processors see](../reference/java-view.md).
- jooby writes Kotlin sources to the directory in the option `kapt.kotlin.generated`. ksp-jsr269 sets it and passes
  the Kotlin sources to KSP, which compiles them and processes them in the next round.

## Links

- Integration test: [`integration-tests/jooby`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/jooby)
  (path, optional query and posted parameters, tested through jooby's `MockRouter`)
