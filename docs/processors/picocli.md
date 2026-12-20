# picocli

`picocli-codegen` generates the GraalVM native-image configuration (`reflect-config.json`, `resource-config.json`,
`proxy-config.json`) for [picocli](https://picocli.info/) commands, so that a command-line tool written in Kotlin can be
compiled to a native executable ([picocli#1564](https://github.com/remkop/picocli/issues/1564)).

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    implementation("info.picocli:picocli:4.7.7")
    ksp("info.picocli:picocli-codegen:4.7.7")
}

ksp {
    arg("project", "${project.group}/${project.name}") // optional: the directory below META-INF/native-image
}
```

## Example

```kotlin
@Command(name = "greet", mixinStandardHelpOptions = true, subcommands = [Farewell::class])
class Greet : Callable<Int> {
    @Option(names = ["-c", "--count"], description = ["How often to greet each person."])
    var count: Int = 1

    @Parameters(paramLabel = "NAME", arity = "1..*")
    var names: List<String> = emptyList()

    override fun call(): Int = 0
}
```

generates `META-INF/native-image/picocli-generated/reflect-config.json` and the other files, which GraalVM's
`native-image` picks up from the classpath.

## Notes

- Options on Kotlin properties are fields to picocli, as under kapt; the reflection configuration lists them.

## Links

- Integration test: [`integration-tests/picocli`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/picocli)
  (options, parameters, an enum, a negatable option, a subcommand, the standard help mixin)
