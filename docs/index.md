# ksp-jsr269

**Run Java annotation processors (JSR 269) on Kotlin sources through [KSP](https://kotlinlang.org/docs/ksp-overview.html), without kapt.**

kapt runs annotation processors by first generating Java stubs for all Kotlin sources and compiling them with `javac`.
KSP reads Kotlin directly and is faster, but only processors written for KSP's own API run under it, and many
processors exist only for JSR 269: MapStruct, Hibernate's metamodel generator, Immutables, Spring Boot's configuration
processor and many more.

ksp-jsr269 is a KSP processor that implements the JSR 269 API (`javax.annotation.processing` and `javax.lang.model`)
on top of KSP. Existing annotation processors run under KSP **unchanged**, and a project that already uses KSP can drop
kapt altogether.

```kotlin
plugins {
    kotlin("jvm") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.5.0"
}

dependencies {
    ksp("org.mapstruct:mapstruct-processor:1.6.3") // any JSR 269 annotation processor
}
```

## What you get

- **No change to the processors.** They are loaded from the KSP classpath as `javac` would load them, and their
  options are passed as before, with `ksp { arg("name", "value") }`.
- **The view kapt gives.** Processors see Kotlin declarations the way `javac` sees the class files the Kotlin compiler
  produces: properties as fields with getters and setters, Kotlin types as their Java counterparts, annotations where
  Kotlin puts them. See [What processors see](reference/java-view.md).
- **Rounds as in `javac`.** Supported annotations, claiming, generated sources processed in the next round, a final round
  with `processingOver()`.
- **Incremental builds.** Processors declared isolating for Gradle process only what changed. See
  [Incremental processing](reference/incremental.md).
- **Tested against kapt.** Every [tested processor](processors/index.md) has to generate byte-identical files under
  KSP and under kapt, and a weekly [compatibility run](project/compatibility.md) repeats that for every Kotlin release
  since 2.2.0 and the releases of KSP and the processors of the last 18 months.

## Requirements

| Requirement | Version |
|---|---|
| Java | 17 or newer, for the build that runs KSP |
| Kotlin | 2.2.0 or newer |
| KSP | KSP2: the release for Kotlin 2.2.0 (`2.2.0-2.0.2`) or newer, including the 2.3 line |
| Gradle plugin | from ksp-jsr269 0.3.0; optional |

## Where to go next

<div class="grid cards" markdown>

- [**Getting started**](guides/getting-started.md): set up a Gradle build, pass options, find the generated sources.
- [**Migrating from kapt**](guides/migrating-from-kapt.md): replace kapt step by step and check that nothing changed.
- [**Processors**](processors/index.md): setup and notes for each tested processor.
- [**Troubleshooting**](guides/troubleshooting.md): processors that do not run, error messages and what they mean.

</div>

ksp-jsr269 is open source under the Apache License 2.0. Processors that fail or behave differently than under kapt are
welcome as [issues](https://github.com/ppuetsch/ksp-jsr269/issues).
