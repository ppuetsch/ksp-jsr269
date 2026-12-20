# Getting started

## With the Gradle plugin

Apply the plugin next to KSP and put the annotation processors into the `ksp` configuration:

```kotlin title="build.gradle.kts"
plugins {
    kotlin("jvm") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.5.0"
}

dependencies {
    implementation("org.mapstruct:mapstruct:1.6.3")
    ksp("org.mapstruct:mapstruct-processor:1.6.3")
}
```

The plugin resolves from the Gradle Plugin Portal like any other plugin. Once KSP is applied, it

- adds ksp-jsr269 of its own version to every KSP processor classpath that has processors on it (`ksp`, `kspTest`,
  and on Android `kspDebug`, `kspRelease` and so on). A classpath without processors stays empty, and a ksp-jsr269
  that the build declares itself, possibly in another version, is kept;
- passes the annotations the Kotlin allopen plugin opens classes for, the presets of `plugin.spring` and the other
  presets included, on to ksp-jsr269 as the option
  [`jsr269.allOpenAnnotations`](../reference/options.md#jsr269allopenannotations).

Without the KSP plugin, it does nothing.

## Without the plugin

ksp-jsr269 is a KSP processor like any other, so it can go into the `ksp` configuration next to the processors:

```kotlin title="build.gradle.kts"
dependencies {
    ksp("io.github.ppuetsch:ksp-jsr269:0.5.0")
    ksp("org.mapstruct:mapstruct-processor:1.6.3")
}
```

If the build uses the allopen plugin, for JPA entities or Spring beans for example, repeat its annotations as
[`jsr269.allOpenAnnotations`](../reference/options.md#jsr269allopenannotations).

## Processors for test sources

Processors for the test sources go into `kspTest`, as they went into `kaptTest`:

```kotlin
dependencies {
    kspTest("com.google.auto.factory:auto-factory:1.1.0")
}
```

## Processor options

Options a processor reads with `processingEnv.getOptions()`, passed to `javac` as `-Aname=value` and to kapt in
`kapt { arguments { } }`, go into KSP's options:

```kotlin
ksp {
    arg("mapstruct.defaultComponentModel", "spring")
    arg("eventBusIndex", "com.example.MyEventBusIndex")
}
```

ksp-jsr269 reads a few options of its own, all starting with `jsr269.`; see [Options](../reference/options.md).

## Generated files

KSP writes the generated files below `build/generated/ksp/<source set>/`:

| Directory | Content |
|---|---|
| `java/` | Java sources the processors generate |
| `kotlin/` | Kotlin sources, from processors such as jooby's that generate Kotlin |
| `resources/` | Resources, such as `META-INF/spring-configuration-metadata.json` |

The KSP plugin adds these directories to the source set: the generated Java and Kotlin sources are compiled together
with your code, and the resources end up in the jar. Kotlin code can refer to generated classes, such as a MapStruct
`CustomerMapperImpl` or a JPA metamodel `Book_`, as KSP runs before the Kotlin compiler.

## Multi-module builds

Apply the plugins in every module that runs processors. A convention plugin or the `subprojects` block can apply them
everywhere: in a module without processors, the plugin adds nothing.

## Choosing the processors to run

By default, every processor registered in `META-INF/services/javax.annotation.processing.Processor` on the KSP
classpath runs, as with `javac`. A processor artifact sometimes registers several processors; to run only some of them,
name them:

```kotlin
ksp {
    arg("jsr269.processors", "org.hibernate.processor.HibernateProcessor")
}
```

## A complete example

[`examples/quarkus-panache-next`](https://github.com/ppuetsch/ksp-jsr269/tree/main/examples/quarkus-panache-next) is a
complete Quarkus application in Kotlin with Hibernate with Panache ("Panache Next"), whose repositories Quarkus'
processor generates through ksp-jsr269. Each [tested processor](../processors/index.md) also has a small Gradle project
in the repository's `integration-tests` directory.
