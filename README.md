# ksp-jsr269

[![CI](https://github.com/ppuetsch/ksp-jsr269/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/ppuetsch/ksp-jsr269/actions/workflows/ci.yml?query=branch%3Amain)
[![CodeQL](https://github.com/ppuetsch/ksp-jsr269/actions/workflows/codeql.yml/badge.svg?branch=main)](https://github.com/ppuetsch/ksp-jsr269/actions/workflows/codeql.yml?query=branch%3Amain)
[![Quality Gate](https://sonarcloud.io/api/project_badges/measure?project=ppuetsch_ksp-jsr269&metric=alert_status)](https://sonarcloud.io/summary/new_code?id=ppuetsch_ksp-jsr269)
[![Coverage](https://sonarcloud.io/api/project_badges/measure?project=ppuetsch_ksp-jsr269&metric=coverage)](https://sonarcloud.io/component_measures?id=ppuetsch_ksp-jsr269&metric=coverage)
[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/ppuetsch/ksp-jsr269/badge)](https://scorecard.dev/viewer/?uri=github.com/ppuetsch/ksp-jsr269)
[![Documentation](https://readthedocs.org/projects/ksp-jsr269/badge/?version=latest)](https://ksp-jsr269.readthedocs.io/)

[![Maven Central](https://img.shields.io/maven-central/v/io.github.ppuetsch/ksp-jsr269)](https://central.sonatype.com/artifact/io.github.ppuetsch/ksp-jsr269)
[![Release](https://img.shields.io/github/v/release/ppuetsch/ksp-jsr269?sort=semver)](https://github.com/ppuetsch/ksp-jsr269/releases/latest)
[![Java](https://img.shields.io/badge/Java-17%2B-orange?logo=openjdk)](https://openjdk.org/projects/jdk/17/)
[![KSP](https://img.shields.io/badge/KSP-2.3-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org/docs/ksp-overview.html)
[![License](https://img.shields.io/github/license/ppuetsch/ksp-jsr269)](LICENSE)

Runs Java annotation processors (JSR 269) on Kotlin sources through [KSP](https://kotlinlang.org/docs/ksp-overview.html),
without kapt.

kapt runs annotation processors by first generating Java stubs for all Kotlin sources and compiling them with `javac`.
KSP reads Kotlin directly and is usually much faster, but only processors written for KSP run under it. ksp-jsr269 is a
KSP processor that implements the JSR 269 API (`javax.annotation.processing` and `javax.lang.model`) on top of KSP, so
existing annotation processors run under KSP unchanged.

- No change to the annotation processors; their options are passed as usual
- Processors see Kotlin the way `javac` sees the class files the Kotlin compiler produces, as with kapt
- Round semantics as in `javac`: supported annotations, claiming, generated sources processed in the next round
- No runtime dependencies; Java 17 or newer, KSP2 from the release for Kotlin 2.2.0 on

Documentation for every release: **[ksp-jsr269.readthedocs.io](https://ksp-jsr269.readthedocs.io/)**.

## Usage

Add ksp-jsr269 and the annotation processors to the `ksp` configuration:

```kotlin
plugins {
    kotlin("jvm") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.16"
}

dependencies {
    ksp("io.github.ppuetsch:ksp-jsr269:0.2.1")
    ksp("org.hibernate.orm:hibernate-processor:8.0.0.CR3") // any JSR 269 annotation processor
}
```

Generated Java sources end up in `build/generated/ksp/main/java` and are compiled together with the Kotlin code.
[`examples/quarkus-panache-next`](examples/quarkus-panache-next) is a complete Quarkus project with Hibernate with
Panache ("Panache Next") in Kotlin, whose repositories Quarkus' processor generates through the bridge.
Processor options go into `ksp { arg("name", "value") }`, the counterpart of `javac -Aname=value`.

### Options

| Option | Meaning |
|---|---|
| `jsr269.processors` | Comma-separated class names of the processors to run. Without it, every processor registered on the KSP classpath runs. |
| `jsr269.allOpenAnnotations` | Comma-separated annotations the Kotlin allopen plugin is configured with (including presets such as `plugin.spring` or `plugin.jpa`). KSP sees classes as declared, but the plugin makes them open in the class file, which changes the signatures Kotlin generates (`List<? extends Book>` instead of `List<Book>`). |

For example, for JPA entities opened by the allopen plugin:

```kotlin
allOpen {
    annotations("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embeddable")
}

ksp {
    arg("jsr269.allOpenAnnotations", "jakarta.persistence.Entity,jakarta.persistence.MappedSuperclass,jakarta.persistence.Embeddable")
}
```

## Incremental processing

Processing is as incremental as each processor declares for Gradle in `META-INF/gradle/incremental.annotation.processors`,
and KSP then decides per generated file what has to be processed again after a change:

| Declared | Generated files depend on | After a change, processed again |
|---|---|---|
| `isolating` (Hibernate Processor, MapStruct) | the sources of their originating elements, plus what KSP traces from them, such as a superclass in another file | only the changed sources and those depending on them |
| `aggregating` | any source | the changed sources and the sources of all generated files |
| `dynamic` (Immutables) | as the processor's supported options say after initialization (`org.gradle.annotation.processing.isolating` or `...aggregating`) | |
| nothing | everything | all sources |

A generated file without an originating element in the sources makes every source processed again, as Gradle does a
full rebuild then.

## What processors see

- Properties are private fields with getters and setters; `@JvmField`, `lateinit` and `const` expose the field, and the
  naming rules for `isX` and `@JvmName` apply.
- Kotlin types are their Java counterparts: `Int` is `int` or `java.lang.Integer` depending on nullability and position,
  `List<T>` is `java.util.List<T>`, `IntArray` is `int[]`, `vararg` parameters are arrays, type aliases are expanded.
- Declaration-site variance becomes the wildcards Kotlin writes into class files.
- Annotations sit where Kotlin puts them (field, getter, setter parameter, ...), including Kotlin's `@NotNull`/`@Nullable`.
- Repeated annotations appear inside their container: `@Mapping(...) @Mapping(...)` is `@Mappings({...})`, as in `javac`.
- `getAnnotation(Class)` works, with `MirroredTypeException` for `Class` members as in `javac`.
- KDoc is the doc comment, `@Throws` declares checked exceptions, `fun interface`s are functional interfaces.
- Diagnostics are reported at the Kotlin declaration they refer to.

## Limitations

- KSP cannot read resources: `Filer.getResource` throws `FileNotFoundException`, so processors that read files such as
  `persistence.xml` from the source path do not see them. `Filer.createClassFile` is not supported either.
- Processors that use `javac` internals or the compiler tree API (`com.sun.source`, as Lombok does) cannot run.
- `suspend` functions and extension functions and properties are not shown to processors.
- The allopen plugin's annotations have to be repeated as `jsr269.allOpenAnnotations`.
- Annotation members have their default values from the usages of the annotation in the sources; for an annotation type
  that is used nowhere, they are read from the annotation class on the KSP classpath.
- Repeatable annotations declared in Kotlin (`kotlin.annotation.Repeatable`) are not put into their container.

Please report processors that fail or behave differently than under kapt as an issue.

## How it is tested

- For each of three annotation processors, `integration-tests/<processor>/with-ksp` and `.../with-kapt` compile the same
  Kotlin sources (`integration-tests/<processor>/fixtures`), once through ksp-jsr269 and once through kapt.
  `compareWithKapt` fails unless both generate byte-identical Java sources. Both variants then run the same tests
  against the generated code:
  - [Hibernate Processor](https://docs.hibernate.org/orm/current/introduction/html_single/#generator): JPA static
    metamodel, Jakarta Data repositories, `@HQL` and `@Find` methods, tested against an H2 database
  - [MapStruct](https://mapstruct.org/): a mapper with nested properties, collections, enum value mappings,
    constructor-filled data classes and an update method for a mutable target
  - [Immutables](https://immutables.github.io/): value classes from a Kotlin interface and an abstract class, with
    nullable, collection, default and derived attributes and a check method
- The unit tests run KSP in-process: the Java view of Kotlin declarations is checked against `javap` output of the
  Kotlin compiler, and a test processor checks round semantics, the element API, type relations and, with KSP's
  incremental mode, which sources are processed again after a change for each incremental category.

## Build

Building needs JDK 25; the library is compiled for Java 17 (bytecode and API), and `-PtestJavaVersion=17` runs the
unit tests on a Java 17 runtime, as one CI leg does.

```
./gradlew build                   # tests, integration tests, kapt comparison, Spotless, Error Prone, NullAway, coverage
./gradlew spotlessApply           # format Java (palantir-java-format), Kotlin and Gradle scripts (ktlint)
./gradlew pitest                  # mutation testing of descriptor parsing, round dispatch, options and incremental declarations
./gradlew javadoc                 # the documentation, in build/docs/javadoc
./gradlew cyclonedxDirectBom      # CycloneDX SBOM in build/reports/sbom
./gradlew dependencyCheckAnalyze  # OWASP dependency check; set NVD_API_KEY for a fast NVD download
./gradlew sonar                   # SonarCloud analysis; needs SONAR_TOKEN
python scripts/vulnerable_locks.py      # locked dependencies (incl. build tools) with known vulnerabilities (OSV)
python scripts/outdated_versions.py     # catalog entries and Gradle wrapper with a newer release
```

`build` fails on any of these:

- a failing unit or integration test, or a difference between the sources generated through KSP and through kapt
- a compiler warning (`-Xlint:all -Werror`), an Error Prone or NullAway finding, a Javadoc problem
- a formatting difference (Spotless)
- line coverage below 76 % or branch coverage below 57 % (JaCoCo, unit tests only)

CI runs this on Linux and Windows, with the unit tests on Java 17 and 25, plus PIT (mutation score at least 85 %), the
documentation, CodeQL, OpenSSF Scorecard, the OWASP dependency check and SonarCloud. Findings go to GitHub code scanning;
everything repeats weekly to catch newly published vulnerabilities. `main` only accepts pull requests with green checks.

Versions live in `gradle/libs.versions.toml`. Resolved versions are locked (`*.lockfile`) and every artifact is checked
against its SHA-256 in `gradle/verification-metadata.xml`. After changing a version, rewrite both:

```
./gradlew --write-locks --write-verification-metadata sha256 build javadocJar sourcesJar cyclonedxDirectBom pitest
./gradlew --write-verification-metadata sha256 --init-script no-nvd-update.init.gradle dependencyCheckAnalyze
```

Run both with an empty Gradle cache (`GRADLE_USER_HOME` pointing to a new directory): a populated cache hides metadata
files that CI downloads, and CI then fails verification. The dependency check reads POM files no other task needs; it
fails without its vulnerability database, but only after it has resolved them, so `no-nvd-update.init.gradle` skips the
slow database download:

```groovy
allprojects {
    pluginManager.withPlugin("org.owasp.dependencycheck") {
        dependencyCheck.autoUpdate = false
    }
}
```

Build plugins pull in libraries of their own. Where those carry known vulnerabilities, `build.gradle.kts` raises them to
a fixed version with the `floor-*` entries of the version catalog. Constraints cover the build script classpath; for
what Gradle resolves outside lockable configurations (the formatters Spotless loads) and for old versions whose
metadata Gradle would still fetch, component metadata rules (`RaiseDependencyToFloor`) rewrite the requirement itself.
OpenSSF Scorecard also scans `gradle/verification-metadata.xml`, so that file must not list a vulnerable version either;
`scripts/vulnerable_locks.py` checks both. None of this reaches the published artifact.

GitHub Actions are pinned to commit SHAs; Dependabot keeps them current.

### Releasing

Set `version` in `build.gradle.kts`, merge, then push a tag `v<version>`. The release workflow builds and tests, signs
the artifacts, uploads them to Maven Central and creates the GitHub release. Central stops after validation: press
**Publish** on [central.sonatype.com/publishing/deployments](https://central.sonatype.com/publishing/deployments),
because a version on Central can never be changed or removed.

### Verifying a release

Each release carries the jars, their PGP signatures, a CycloneDX SBOM and the public key `signing-key.asc`
(fingerprint `722B D94C 9020 23D6 9FB4 E3F3 241E B0F2 28BB B454`), plus a GitHub build provenance attestation:

```
gpg --import signing-key.asc
gpg --verify ksp-jsr269-0.2.1.jar.asc ksp-jsr269-0.2.1.jar
gh attestation verify ksp-jsr269-0.2.1.jar --repo ppuetsch/ksp-jsr269
```

## License

Apache License 2.0.
