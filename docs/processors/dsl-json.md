# dsl-json

[dsl-json](https://github.com/ngs-doo/dsl-json) generates JSON converters for classes annotated with `@CompiledJson`,
so that serialization runs without reflection ([dsl-json#282](https://github.com/ngs-doo/dsl-json/issues/282)).

## Setup

The processor is in the main artifact, so the same dependency goes into `implementation` and `ksp`:

```kotlin title="build.gradle.kts"
dependencies {
    implementation("com.dslplatform:dsl-json:2.1.0")
    ksp("com.dslplatform:dsl-json:2.1.0")
}
```

## Example

```kotlin
@CompiledJson
data class Movie(
    val title: String,
    val year: Int,
    val director: Person,
    val genres: List<String>,
)

@CompiledJson
data class Person(
    val name: String,
    @JsonAttribute(name = "born") val birthYear: Int,
)
```

generates `_Movie_DslJsonConverter` and `_Person_DslJsonConverter`, which `DslJson<Any>(Settings.basicSetup())` finds
by their names.

## Notes

- Data classes are created through their constructor, mutable classes are filled through their setters.
- `Settings.basicSetup()` has no reflection fallback, so it fails for classes without a generated converter: a quick
  way to check that the converters are used.

## Links

- Integration test: [`integration-tests/dsl-json`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/dsl-json)
