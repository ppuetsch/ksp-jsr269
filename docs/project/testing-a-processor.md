# Testing another processor

The quickest way to try a processor is in your own build: add it to `ksp` next to ksp-jsr269 and compare the output
with kapt's, as described in [Migrating from kapt](../guides/migrating-from-kapt.md#5-check-that-nothing-changed). If
it fails or differs, an [issue](https://github.com/ppuetsch/ksp-jsr269/issues) with the processor, its version and a
small Kotlin source is the most helpful report.

To add a processor to ksp-jsr269's own tests, so that every change and the weekly compatibility run check it, add an
integration test suite.

## Structure of a suite

```text
integration-tests/<suite>/
├── fixtures/
│   └── src/
│       ├── main/kotlin/…   Kotlin sources that use the processor's annotations
│       └── test/kotlin/…   tests of the generated code
├── with-ksp/
│   ├── build.gradle.kts    ksp(project(":")) and ksp(<processor>)
│   └── gradle.lockfile
└── with-kapt/
    ├── build.gradle.kts    kapt(<processor>)
    └── gradle.lockfile
```

Both variants compile the same fixtures. `compareWithKapt`, applied to every `with-ksp` project, fails unless both
generate byte-identical Java and Kotlin sources and resources; then both run the same tests.

## Steps

1. **Version catalog.** Add the processor's version and libraries to `gradle/libs.versions.toml`. The version key
   should be the suite's name, so that the compatibility run can replace it with `-Pcompatibility.<suite>=…`.
2. **Build files.** Copy `with-ksp/build.gradle.kts` and `with-kapt/build.gradle.kts` of a similar suite, such as
   `toothpick`, and replace the processor and its runtime library.

    ```kotlin title="integration-tests/<suite>/with-ksp/build.gradle.kts"
    plugins {
        alias(libs.plugins.kotlin.jvm)
        alias(libs.plugins.ksp)
    }

    dependencies {
        ksp(project(":"))
        ksp(libs.toothpick.compiler)
        implementation(libs.toothpick.runtime)
        testImplementation(platform(libs.junit.bom))
        testImplementation(libs.junit.jupiter)
        testRuntimeOnly(libs.junit.platform.launcher)
    }

    apply(from = rootDir.resolve("gradle/compare-with-kapt.gradle.kts"))
    ```

3. **Register the suite** in the list in `settings.gradle.kts` and in `integrationTestSuites` in `build.gradle.kts`,
   with the processor options both variants pass.
4. **Fixtures.** Write Kotlin sources the way the processor's users write them, covering its main features, and tests
   that use the generated code. Keep them small: they document how the processor is used with ksp-jsr269.
5. **Build** with new lockfiles:

    ```bash
    ./gradlew --write-locks --dependency-verification=off \
        :integration-tests:<suite>:with-ksp:compareWithKapt \
        :integration-tests:<suite>:with-ksp:test :integration-tests:<suite>:with-kapt:test
    ```

    Restore `settings-gradle.lockfile` and `buildscript-gradle.lockfile` afterwards; only the suite's lockfiles
    should change.
6. **Verification metadata.** Regenerate `gradle/verification-metadata.xml` with an empty Gradle home, as the
   repository's README describes under "Build", and check that `python scripts/vulnerable_locks.py` reports nothing.
   Raise vulnerable transitive dependencies of the processor with the `floor-*` entries of the version catalog.
7. **Compatibility run.** Add the suite to `SUITES` and a `ProcessorAxis` to `PROCESSOR_AXES` in
   `scripts/compatibility_matrix.py`, and a `Processor` to `scripts/compatibility_report.py`.
8. **Documentation.** Add a page under `docs/processors/`, a row to the table in `docs/processors/index.md` and the
   README, and a badge.

## When the output differs from kapt

A difference is a bug in ksp-jsr269 unless kapt itself is not deterministic. EventBus, for example, writes its index
in the order of a `HashMap` keyed by elements; for such a file, `compareWithKapt.filesInUndefinedLineOrder` compares
only the lines, not their order:

```kotlin
extra["compareWithKapt.filesInUndefinedLineOrder"] = setOf("org/example/events/OrderEventIndex.java")
```

To find the cause of a difference, a small diagnostic processor that prints what it sees of an element under KSP and
under kapt usually shows it quickly. After rebuilding ksp-jsr269, run `./gradlew --stop`: KSP keeps the processor
class loader of a Gradle daemon between builds.
