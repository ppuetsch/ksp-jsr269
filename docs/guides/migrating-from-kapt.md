# Migrating from kapt

Moving a module from kapt to KSP with ksp-jsr269 takes a few lines in the build script. The processors stay the same,
so the generated code stays the same too: ksp-jsr269's own tests require byte-identical output for every
[tested processor](../processors/index.md).

!!! tip "Prefer a native KSP processor where there is one"
    Some libraries ship a processor written for KSP: Dagger and Hilt, Room, Moshi, Glide, Micronaut, among others.
    Those are faster than any JSR 269 processor under KSP; use them. ksp-jsr269 is for the processors that exist only
    for JSR 269.

## 1. Replace the plugins

```kotlin title="build.gradle.kts" hl_lines="3 4 5"
plugins {
    kotlin("jvm") version "2.5.0"
    // kotlin("kapt") version "2.5.0"   — remove
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.5.0"
}
```

On Android with AGP 9, remove `com.android.legacy-kapt`; see [Android](android.md).

## 2. Move the processors

| kapt | KSP |
|---|---|
| `kapt("…")` | `ksp("…")` |
| `kaptTest("…")` | `kspTest("…")` |
| `kaptAndroidTest("…")` | `kspAndroidTest("…")` |
| `kapt { arguments { arg("name", "value") } }` | `ksp { arg("name", "value") }` |

```kotlin title="before"
dependencies {
    implementation("org.mapstruct:mapstruct:1.6.3")
    kapt("org.mapstruct:mapstruct-processor:1.6.3")
}

kapt {
    arguments {
        arg("mapstruct.defaultComponentModel", "spring")
    }
}
```

```kotlin title="after"
dependencies {
    implementation("org.mapstruct:mapstruct:1.6.3")
    ksp("org.mapstruct:mapstruct-processor:1.6.3")
}

ksp {
    arg("mapstruct.defaultComponentModel", "spring")
}
```

## 3. kapt settings without a counterpart

| kapt setting | Under KSP |
|---|---|
| `correctErrorTypes` | Not needed. Declarations that refer to types not generated yet appear as error types in the first round, as with `javac`, and processors that wait for them get them in a later round. |
| `useBuildCache`, `includeCompileClasspath`, `keepJavacAnnotationProcessors` | Not applicable: KSP tasks are cacheable, and processors come only from the KSP classpath. |
| `kapt.kotlin.generated` option | Supported: Kotlin sources a processor writes to that directory are compiled and processed in the next round. |
| `javacOptions { }` | Not applicable: no `javac` runs during processing. |

## 4. Update paths to generated sources

kapt generates Java into `build/generated/source/kapt/main` and Kotlin into `build/generated/source/kaptKotlin/main`;
KSP generates into `build/generated/ksp/main/java`, `…/kotlin` and `…/resources`. Builds rarely refer to these paths, but check for

- source sets that add the kapt directory by hand: remove them, the KSP plugin registers its directories itself;
- JaCoCo, Sonar or Detekt excludes for generated code;
- IDE settings or scripts that copy generated files.

## 5. Check that nothing changed

Build once with kapt and keep the generated sources, then build with KSP and compare:

```bash
./gradlew clean compileKotlin          # still with kapt
cp -r build/generated/source/kapt/main /tmp/kapt-generated
# … switch to KSP as above …
./gradlew clean compileKotlin
diff -r /tmp/kapt-generated build/generated/ksp/main/java
```

Differences other than in a generated timestamp or comment are worth an
[issue](https://github.com/ppuetsch/ksp-jsr269/issues), with the processor and a small source that shows them.

## 6. Remove kapt

When no module uses kapt any more, remove the plugin from the version catalog or `pluginManagement` too, and the
`kapt.*` entries from `gradle.properties` (`kapt.use.worker.api`, `kapt.incremental.apt`,
`kapt.include.compile.classpath` and so on).

## Migrating step by step

kapt and KSP can run side by side in one module while you move processors one at a time; just do not put the same
processor into both. Processors that cannot run under KSP, such as Lombok, which uses `javac`'s internal compiler API,
stay with kapt; see [Limitations](../reference/limitations.md).

## What to expect

- **Build time:** builds get faster mainly because kapt's stub generation goes away; processors themselves take about
  as long as under kapt. Expect whole builds 10 to 30 % faster; see [Performance](../project/performance.md).
- **Allopen:** the plugin passes the allopen annotations on, so that classes opened by `plugin.spring` or for JPA
  entities have the same signatures as under kapt. Without the plugin, set
  [`jsr269.allOpenAnnotations`](../reference/options.md#jsr269allopenannotations).
