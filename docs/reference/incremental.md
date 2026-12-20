# Incremental processing

KSP processes incrementally: after a change, it processes only the sources whose generated files may change. How far
that goes depends on what the processors declare. ksp-jsr269 reads the declaration Gradle uses for incremental annotation
processing, `META-INF/gradle/incremental.annotation.processors`, and registers each generated file with KSP
accordingly.

| Declared | Generated files depend on | After a change, processed again |
|---|---|---|
| `isolating` (Hibernate Processor, MapStruct) | the sources of their originating elements, plus what KSP traces from them, such as a superclass in another file | only the changed sources and those depending on them |
| `aggregating` | any source | the changed sources and the sources of all generated files |
| `dynamic` (Immutables) | as the processor's supported options say after initialization (`org.gradle.annotation.processing.isolating` or `…aggregating`) | |
| nothing | everything | all sources |

A generated file without an originating element in the sources makes every source processed again, as Gradle does a
full rebuild then. So does a file a processor writes past the `Filer`, such as a Kotlin source in
[`kapt.kotlin.generated`](options.md#kaptkotlingenerated), because nothing tells which sources it came from.

## When a file is not regenerated

If a change does not regenerate a file that should change, a `./gradlew clean` or `--rerun-tasks` tells whether the
problem is incremental. If it is, please report it as an [issue](https://github.com/ppuetsch/ksp-jsr269/issues), with
the processor and the change.
