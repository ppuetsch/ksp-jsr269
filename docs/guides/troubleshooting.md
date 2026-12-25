# Troubleshooting

## No files are generated

Check in this order:

1. **Is ksp-jsr269 on the KSP classpath?** With the Gradle plugin, it is added once KSP is applied. Without it,
   `ksp("io.github.ppuetsch:ksp-jsr269:0.6.0")` must be declared in every module, next to the processors.
   `./gradlew :app:dependencies --configuration kspKotlinProcessorClasspath` lists what KSP loads.
2. **Is the processor in `ksp`, not in `implementation` or `annotationProcessor`?** Only the `ksp` configurations
   (`kspTest`, `kspDebug`, …) reach KSP.
3. **Is the processor registered?** ksp-jsr269 loads the processors listed in
   `META-INF/services/javax.annotation.processing.Processor` of the jars on the KSP classpath, as `javac` does. A
   processor registered only through a Gradle-specific mechanism is not found.
4. **Does `jsr269.processors` leave it out?** If the option is set, only the named processors run.
5. **Do the sources use the processor's annotations?** A processor runs only for the annotation types it supports.
6. **Are the files in another directory than expected?** KSP writes to `build/generated/ksp/<source set>/`, not to
   kapt's `build/generated/source/kapt`.

## Error messages

Processors report errors through KSP. They appear as `e: [ksp] …`, with the Kotlin file and line of the declaration
they refer to.

`Unset annotation value without default should never happen: org.jetbrains.annotations.NotNull.value()`
:   KSP releases before 2.3.2 leave out the default values of library annotations, and ksp-jsr269 before 0.5.0 could
    not read them for `org.jetbrains.annotations`. AutoFactory runs into this. Update ksp-jsr269 to 0.5.0, or KSP to
    2.3.2 or newer.

`inject fields CAN NOT BE 'private'` (ARouter), or another processor that sees a `@JvmField` property as private
:   On Android, KSP reports `@JvmField` on the backing field. Update ksp-jsr269 to 0.5.0; see
    [Android](android.md#annotations-on-fields).

A scope annotation such as `@Singleton` "is not retained at runtime" (Toothpick)
:   KSP shows the meta-annotations of Java annotation types in their Kotlin form. From 0.5.0, ksp-jsr269 shows
    `@Retention`, `@Target` and `@Documented` as written in Java. Update to 0.5.0.

`ksp-jsr269 cannot read the allopen configuration of this Kotlin version`
:   The Gradle plugin reads the allopen plugin's settings through Kotlin-internal properties, which this Kotlin
    version renamed. The build still runs; set
    [`jsr269.allOpenAnnotations`](../reference/options.md#jsr269allopenannotations) by hand and report the Kotlin
    version as an issue.

`This KSP version cannot take argument providers`
:   The KSP release is too old for the Gradle plugin. Update KSP, or use ksp-jsr269 without the plugin.

A processor fails while reading `kotlin.Metadata`
:   ksp-jsr269 gives classes compiled from Kotlin a `kotlin.Metadata` annotation with empty serialized declarations,
    as kapt's stubs have, so that processors that tell Kotlin from Java by it generate Kotlin. A processor that parses
    the declarations fails on it; set `ksp { arg("jsr269.kotlinMetadata", "false") }`.

## The generated code differs from kapt's

Signatures with `List<? extends Book>` under kapt but `List<Book>` under KSP, or the other way round
:   Kotlin writes wildcards into the signatures of open classes, and the allopen plugin makes classes open that are
    declared final. KSP sees the declaration as written; ksp-jsr269 needs the allopen annotations to see what the
    compiler produces. The Gradle plugin passes them on; without it, set
    [`jsr269.allOpenAnnotations`](../reference/options.md#jsr269allopenannotations).

A processor that reads a file from the source path, such as `persistence.xml`, behaves as if it were missing
:   KSP cannot read resources; see [Limitations](../reference/limitations.md).

Since Kotlin 2.2, a processor complains about annotations on both a field and a constructor parameter
:   Kotlin 2.2 changed where an annotation on a constructor property lands: unless it names a target, it now goes to
    the parameter *and* the field. This happens under kapt as well. Name the target, for example `@param:Attribute`
    ([Tikxml](../processors/tikxml.md)).

Anything else that differs from kapt is a bug; please report it as an
[issue](https://github.com/ppuetsch/ksp-jsr269/issues) with the processor, its version and a small source that shows
the difference.

## Incremental builds

If a change in one file does not regenerate a file that depends on it, check how the processor declares itself in
`META-INF/gradle/incremental.annotation.processors`; see [Incremental processing](../reference/incremental.md). A
`./gradlew clean` or `--rerun-tasks` shows whether the problem is incremental at all.

## Building ksp-jsr269 itself

KSP keeps the processor class loader of a Gradle daemon between builds. After rebuilding ksp-jsr269 for a composite
build or an `includeBuild`, run `./gradlew --stop`, or KSP keeps running the previous build of it.
