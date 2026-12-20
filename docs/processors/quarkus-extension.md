# Quarkus extension processor

Quarkus extensions are written in two modules, a runtime and a deployment module. `quarkus-extension-processor`
generates the lists of build steps and configuration roots, among other things, that Quarkus reads when it builds an
application. With ksp-jsr269, an extension can be written in Kotlin without kapt
([quarkus#43553](https://github.com/quarkusio/quarkus/issues/43553)).

## Setup

```kotlin title="deployment/build.gradle.kts"
dependencies {
    implementation("io.quarkus:quarkus-core-deployment:4.0.2")
    ksp("io.quarkus:quarkus-extension-processor:4.0.2")
}
```

## Example

```kotlin
class GreetingProcessor {
    @BuildStep
    fun feature(): FeatureBuildItem = FeatureBuildItem("greeting")
}

/**
 * Greeting extension.
 */
@ConfigMapping(prefix = "quarkus.greeting")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
interface GreetingBuildTimeConfig {
    /**
     * The greeting the extension logs at build time.
     */
    @WithDefault("Hello")
    fun message(): String
}
```

generates `META-INF/quarkus-build-steps.list` and `META-INF/quarkus-config-roots.list`.

## Notes

- The processor generates the configuration documentation only when it finds the extension's coordinates in a
  `pom.xml`. In a Gradle build it disables that with a warning, under kapt as under KSP.
- For applications, Quarkus' own processors, such as the one for Hibernate with Panache, run in the same way; see
  [`examples/quarkus-panache-next`](https://github.com/ppuetsch/ksp-jsr269/tree/main/examples/quarkus-panache-next).

## Links

- Integration test: [`integration-tests/quarkus-extension`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/quarkus-extension)
