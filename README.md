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
[![License](https://img.shields.io/github/license/ppuetsch/ksp-jsr269)](LICENSE)

[![works with Kotlin](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fkotlin.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with KSP](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fksp.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with Hibernate](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fhibernate.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with MapStruct](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fmapstruct.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with Spring Boot](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fspring-boot.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with QueryDSL](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fquerydsl.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with picocli](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fpicocli.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with AutoFactory](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fauto-factory.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with EventBus](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Feventbus.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with jooby](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fjooby.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with Toothpick](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Ftoothpick.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with dsl-json](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fdsl-json.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with Tikxml](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Ftikxml.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)
[![works with Quarkus extensions](https://img.shields.io/endpoint?url=https%3A%2F%2Fraw.githubusercontent.com%2Fppuetsch%2Fksp-jsr269%2Fcompatibility-report%2Fquarkus-extension.json)](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)

Runs Java annotation processors (JSR 269) on Kotlin sources through [KSP](https://kotlinlang.org/docs/ksp-overview.html),
without kapt.

kapt runs annotation processors by first generating Java stubs for all Kotlin sources and compiling them with `javac`.
KSP reads Kotlin directly, without stubs, but only processors written for KSP run under it. ksp-jsr269 is a
KSP processor that implements the JSR 269 API (`javax.annotation.processing` and `javax.lang.model`) on top of KSP, so
existing annotation processors run under KSP unchanged.

- No change to the annotation processors; their options are passed as usual
- Processors see Kotlin the way `javac` sees the class files the Kotlin compiler produces, as with kapt
- Round semantics as in `javac`: supported annotations, claiming, generated sources processed in the next round
- Java 17 or newer, KSP2 from the release for Kotlin 2.2.0 on; one tiny runtime dependency (`org.jetbrains:annotations`)

**Documentation: [ksp-jsr269.readthedocs.io](https://ksp-jsr269.readthedocs.io/)**, with a
[migration guide from kapt](https://ksp-jsr269.readthedocs.io/en/latest/guides/migrating-from-kapt/), a page for each
tested processor and [troubleshooting](https://ksp-jsr269.readthedocs.io/en/latest/guides/troubleshooting/).

## Usage

Apply the Gradle plugin next to KSP, and add the annotation processors to the `ksp` configuration:

```kotlin
plugins {
    kotlin("jvm") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.6.0"
}

dependencies {
    ksp("org.hibernate.orm:hibernate-processor:8.0.0.CR3") // any JSR 269 annotation processor
}
```

The plugin adds ksp-jsr269 of its own version wherever KSP has processors to run, and passes the annotations of the
Kotlin allopen plugin, the presets of `plugin.spring` included, on to it (`jsr269.allOpenAnnotations`, below). It
resolves from the Gradle Plugin Portal like any other plugin.

Without the plugin, ksp-jsr269 goes into the `ksp` configuration next to the processors:

```kotlin
dependencies {
    ksp("io.github.ppuetsch:ksp-jsr269:0.6.0")
    ksp("org.hibernate.orm:hibernate-processor:8.0.0.CR3")
}
```

Generated Java sources end up in `build/generated/ksp/main/java` and are compiled together with the Kotlin code.
[`examples/quarkus-panache-next`](examples/quarkus-panache-next) is a complete Quarkus project with Hibernate with
Panache ("Panache Next") in Kotlin, whose repositories Quarkus' processor generates through the bridge.
Processor options go into `ksp { arg("name", "value") }`, the counterpart of `javac -Aname=value`.

### Tested processors

Each of these runs in the integration tests, where ksp-jsr269 has to generate exactly what kapt generates; with the
Gradle plugin applied, the line in the middle is all a build needs. The example is a complete Gradle project:
`with-ksp/build.gradle.kts` is the build, `fixtures` the Kotlin sources and the tests of the generated code, and
`with-kapt` the same project with kapt, for comparison.

| Processor | Dependency | Example |
|---|---|---|
| [Hibernate Processor](https://docs.hibernate.org/orm/current/introduction/html_single/#generator) (JPA metamodel, Jakarta Data) | `ksp("org.hibernate.orm:hibernate-processor:8.0.0.CR3")` | [hibernate](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/hibernate) |
| [MapStruct](https://mapstruct.org/) | `ksp("org.mapstruct:mapstruct-processor:1.6.3")` | [mapstruct](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/mapstruct) |
| [Immutables](https://immutables.github.io/) | `ksp("org.immutables:value:2.12.3")` | [immutables](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/immutables) |
| [Spring Boot configuration processor](https://docs.spring.io/spring-boot/specification/configuration-metadata/annotation-processor.html) | `ksp("org.springframework.boot:spring-boot-configuration-processor:4.2.1")` | [spring-boot](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/spring-boot) |
| [QueryDSL](https://github.com/OpenFeign/querydsl) (OpenFeign fork), JPA | `ksp("io.github.openfeign.querydsl:querydsl-apt:7.8:jpa")` and `ksp("jakarta.persistence:jakarta.persistence-api:3.2.0")` | [querydsl](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/querydsl) |
| [picocli](https://picocli.info/) native-image configuration | `ksp("info.picocli:picocli-codegen:4.7.7")` | [picocli](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/picocli) |
| [AutoFactory](https://github.com/google/auto/tree/main/factory) | `ksp("com.google.auto.factory:auto-factory:1.1.0")` | [auto-factory](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/auto-factory) |
| [EventBus](https://github.com/greenrobot/EventBus) subscriber index | `ksp("org.greenrobot:eventbus-annotation-processor:3.3.1")` and `ksp { arg("eventBusIndex", "com.example.MyEventBusIndex") }` | [eventbus](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/eventbus) |
| [jooby](https://jooby.io/) MVC routes, generated as Kotlin (from ksp-jsr269 0.4.0) | `ksp("io.jooby:jooby-apt:4.6.0")` | [jooby](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/jooby) |
| [Toothpick](https://github.com/stephanenicolas/toothpick) factories and member injectors (from ksp-jsr269 0.5.0) | `ksp("com.github.stephanenicolas.toothpick:toothpick-compiler:3.1.0")` | [toothpick](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/toothpick) |
| [dsl-json](https://github.com/ngs-doo/dsl-json) converters | `ksp("com.dslplatform:dsl-json:2.1.0")` | [dsl-json](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/dsl-json) |
| [Tikxml](https://github.com/Tickaroo/tikxml) type adapters | `ksp("com.tickaroo.tikxml:processor:0.8.13")` (0.8.15 cannot be resolved from Maven Central) | [tikxml](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/tikxml) |
| [Quarkus extension processor](https://quarkus.io/guides/writing-extensions) (build steps and configuration roots of an extension written in Kotlin) | `ksp("io.quarkus:quarkus-extension-processor:4.0.2")` | [quarkus-extension](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/quarkus-extension) |
| [Lynx](https://lynxjs.org/) custom elements (Android) | `ksp("org.lynxsdk.lynx:lynx-processor:4.3.0")` | [android](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/android) |
| [ARouter](https://github.com/alibaba/ARouter) routes, services, interceptors and `@Autowired` fields (Android; from ksp-jsr269 0.5.0) | `ksp("com.alibaba:arouter-compiler:1.5.2")` and `ksp { arg("AROUTER_MODULE_NAME", project.name) }` | [android](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/android) |

Versions are those of the integration tests; the "works with" badges show which others are tested.
The documentation has [a page for each processor](https://ksp-jsr269.readthedocs.io/en/latest/processors/), with its
setup and what to watch out for.
The Hibernate and QueryDSL examples configure the allopen plugin for JPA entities, which the Gradle plugin passes on.
Processors not in the list are welcome to be tried; please report those that fail as an issue.

### Options and more

ksp-jsr269 reads a few options of its own (`jsr269.processors`, `jsr269.kotlinMetadata`, `jsr269.allOpenAnnotations`);
everything else goes to the processors. The documentation covers

- [Options](https://ksp-jsr269.readthedocs.io/en/latest/reference/options/)
- [What processors see](https://ksp-jsr269.readthedocs.io/en/latest/reference/java-view/): the Java view of Kotlin
  declarations, as under kapt
- [Incremental processing](https://ksp-jsr269.readthedocs.io/en/latest/reference/incremental/)
- [Limitations](https://ksp-jsr269.readthedocs.io/en/latest/reference/limitations/): processors that use `javac`
  internals, such as Lombok, cannot run, and KSP cannot read resources
- [Android](https://ksp-jsr269.readthedocs.io/en/latest/guides/android/)
- [Compatibility](https://ksp-jsr269.readthedocs.io/en/latest/project/compatibility/): every Kotlin release since
  2.2.0 with the KSP and processor releases of the last 18 months, compared with kapt every week
  ([COMPATIBILITY.md](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md))
- [Performance](https://ksp-jsr269.readthedocs.io/en/latest/project/performance/): whole builds 10 to 30 % faster than
  with kapt
- [How it works](https://ksp-jsr269.readthedocs.io/en/latest/reference/how-it-works/) and
  [testing another processor](https://ksp-jsr269.readthedocs.io/en/latest/project/testing-a-processor/)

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
python scripts/benchmark.py             # build times of kapt and ksp-jsr269 on generated sources
```

`build` fails on any of these:

- a failing unit or integration test, or a difference between the sources generated through KSP and through kapt
- a compiler warning (`-Xlint:all -Werror`), an Error Prone or NullAway finding, a Javadoc problem
- a formatting difference (Spotless)
- line coverage below 89 % or branch coverage below 74 % (JaCoCo, unit tests only)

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

Set `version` in `build.gradle.kts` and the previous version in the setup snippets of the README and
`docs/` (not in the notes on which release a fix came with) and in `examples/quarkus-panache-next/build.gradle.kts`, merge, then push a tag `v<version>`. The release workflow builds and tests, signs
the artifacts, uploads them to Maven Central and creates the GitHub release. Central stops after validation: press
**Publish** on [central.sonatype.com/publishing/deployments](https://central.sonatype.com/publishing/deployments),
because a version on Central can never be changed or removed.

### Verifying a release

Each release carries the jars, their PGP signatures, a CycloneDX SBOM and the public key `signing-key.asc`
(fingerprint `722B D94C 9020 23D6 9FB4 E3F3 241E B0F2 28BB B454`), plus a GitHub build provenance attestation:

```
gpg --import signing-key.asc
gpg --verify ksp-jsr269-0.6.0.jar.asc ksp-jsr269-0.6.0.jar
gh attestation verify ksp-jsr269-0.6.0.jar --repo ppuetsch/ksp-jsr269
```

## License

Apache License 2.0.
