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
- No runtime dependencies; Java 17 or newer, KSP2 from the release for Kotlin 2.2.0 on

Documentation for every release: **[ksp-jsr269.readthedocs.io](https://ksp-jsr269.readthedocs.io/)**.

## Usage

Apply the Gradle plugin next to KSP, and add the annotation processors to the `ksp` configuration:

```kotlin
plugins {
    kotlin("jvm") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.4.0"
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
    ksp("io.github.ppuetsch:ksp-jsr269:0.4.0")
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
The Hibernate and QueryDSL examples configure the allopen plugin for JPA entities, which the Gradle plugin passes on.
Processors not in the list are welcome to be tried; please report those that fail as an issue.

### Options

| Option | Meaning |
|---|---|
| `jsr269.processors` | Comma-separated class names of the processors to run. Without it, every processor registered on the KSP classpath runs. |
| `jsr269.kotlinMetadata` | `false` leaves out the `kotlin.Metadata` annotation of Kotlin classes (see [What processors see](#what-processors-see)), for a processor that reads the serialized declarations in it and fails on empty ones. |
| `jsr269.allOpenAnnotations` | Comma-separated annotations the Kotlin allopen plugin is configured with (including presets such as `plugin.spring`). KSP sees classes as declared, but the plugin makes them open in the class file, which changes the signatures Kotlin generates (`List<? extends Book>` instead of `List<Book>`). The Gradle plugin sets it from the allopen configuration. |

For example, for JPA entities opened by the allopen plugin, in a build without the Gradle plugin:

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
- Java annotation types from libraries carry `@Retention`, `@Target` and `@Documented` as in Java, not in the Kotlin
  form KSP gives them (`@kotlin.annotation.Retention`), so a check such as Toothpick's for a runtime-retained scope
  annotation passes. Kotlin's view does not keep `ElementType.MODULE` nor the order of the targets.
- KDoc is the doc comment, `@Throws` declares checked exceptions, `fun interface`s are functional interfaces.
- Diagnostics are reported at the Kotlin declaration they refer to.
- Classes compiled from Kotlin carry `kotlin.Metadata`, as in kapt's stubs, so processors such as jooby's that tell
  Kotlin from Java by it generate Kotlin. It gives the kind and the metadata version; the serialized declarations
  (`d1`, `d2`) are empty.
- The option `kapt.kotlin.generated` names a directory: Kotlin sources a processor writes there are compiled and
  processed in the next round, as with kapt.

## Limitations

- KSP cannot read resources: `Filer.getResource` throws `FileNotFoundException`, so processors that read files such as
  `persistence.xml` from the source path do not see them. `Filer.createClassFile` is not supported either.
- KSP has one output for files other than sources: resources a processor creates in `SOURCE_OUTPUT`, such as
  Hibernate's `entity/index`, end up next to those of `CLASS_OUTPUT`, and so on the classpath.
- Processors that use `javac` internals or the compiler tree API (`com.sun.source`, as Lombok does) cannot run.
- `suspend` functions and extension functions and properties are not shown to processors.
- Without the Gradle plugin, the allopen plugin's annotations have to be repeated as `jsr269.allOpenAnnotations`.
- Annotation members have their default values from the usages of the annotation in the sources; for an annotation type
  that is used nowhere, they are read from the annotation class on the KSP classpath.
- Repeatable annotations declared in Kotlin (`kotlin.annotation.Repeatable`) are not put into their container.

Please report processors that fail or behave differently than under kapt as an issue.

## How it is tested

- For each of thirteen annotation processors, `integration-tests/<processor>/with-ksp` and `.../with-kapt` compile the same
  Kotlin sources (`integration-tests/<processor>/fixtures`), once through ksp-jsr269 and once through kapt.
  `compareWithKapt` fails unless both generate byte-identical Java and Kotlin sources and resources. Both variants then run the
  same tests against the generated code:
  - [Hibernate Processor](https://docs.hibernate.org/orm/current/introduction/html_single/#generator): JPA static
    metamodel, Jakarta Data repositories, `@HQL` and `@Find` methods, tested against an H2 database
  - [MapStruct](https://mapstruct.org/): a mapper with nested properties, collections, enum value mappings,
    constructor-filled data classes and an update method for a mutable target
  - [Immutables](https://immutables.github.io/): value classes from a Kotlin interface and an abstract class, with
    nullable, collection, default and derived attributes and a check method
  - [Spring Boot configuration processor](https://docs.spring.io/spring-boot/specification/configuration-metadata/annotation-processor.html):
    `spring-configuration-metadata.json` for setter- and constructor-bound `@ConfigurationProperties` with KDoc
    descriptions, nested groups, collections, enums and a deprecated property
  - [QueryDSL](https://github.com/OpenFeign/querydsl) (the maintained OpenFeign fork): query types for JPA entities with
    an embeddable, a mapped superclass, associations and an element collection, used to build predicates
  - [picocli](https://picocli.info/) (`picocli-codegen`): GraalVM native-image configuration for commands with
    options, parameters, an enum, a negatable option, a subcommand and the standard help mixin, and a run of the command
  - [AutoFactory](https://github.com/google/auto/tree/main/factory): factories with provided dependencies, a custom
    name, an implemented interface and one method per constructor
  - [EventBus](https://github.com/greenrobot/EventBus): the subscriber index for subscribers with thread mode,
    priority and sticky options and a subscriber subclass, delivering events through it. EventBus writes the index in
    the order of a `HashMap` keyed by elements, which javac hashes by identity, so for this one file only the lines,
    not their order, have to match
  - [jooby](https://jooby.io/) (`jooby-apt`): the route class of an MVC controller, which jooby generates as Kotlin
    for a Kotlin controller, with path, optional query and posted parameters, tested through jooby's `MockRouter`
  - [Toothpick](https://github.com/stephanenicolas/toothpick): factories for `@Inject` constructors, among them a
    `@Singleton`, and the member injector for a `lateinit` field and a method, injecting through a scope
  - [dsl-json](https://github.com/ngs-doo/dsl-json): converters for a data class created through its constructor, with
    a renamed attribute, a nested class, a list and an enum, and for a class filled through its setters, used without
    dsl-json's reflection fallback
  - [Tikxml](https://github.com/Tickaroo/tikxml): type adapters for classes filled through setters, with attributes,
    property elements and a list of child elements, and for a data class created through its annotated constructor
  - [Quarkus extension processor](https://quarkus.io/guides/writing-extensions): the lists of build steps and
    configuration roots in the deployment module of an extension written in Kotlin. Quarkus generates the
    configuration documentation only in Maven builds, under kapt as under KSP
- `integration-tests/android` does the same in an Android library built with the Android Gradle plugin 9 and its
  built-in Kotlin, where kapt needs the `com.android.legacy-kapt` plugin: [Lynx](https://lynxjs.org/) generates the
  property setter, method invoker and behavior registry of a custom element written in Kotlin, EventBus the
  subscriber index for subscribers with Android's thread modes, and [ARouter](https://github.com/alibaba/ARouter) the
  route groups of a screen and a service, the provider and interceptor registries and the injector of a screen's
  `@JvmField @Autowired` parameters. All are compared with kapt for the `debug` variant.
  It needs an Android SDK (`ANDROID_HOME`), and the compatibility workflow leaves it out, as the Android Gradle plugin
  requires a newer Kotlin Gradle plugin than the oldest Kotlin it tests.
- The Gradle plugin's tests apply it with the Kotlin, KSP and allopen plugins, and a functional test builds a Kotlin
  project with MapStruct that declares nothing but the processor.
- The unit tests run KSP in-process: the Java view of Kotlin declarations is checked against `javap` output of the
  Kotlin compiler, and a test processor checks round semantics, the element API, type relations and, with KSP's
  incremental mode, which sources are processed again after a change for each incremental category.
- Every week, the [compatibility workflow](.github/workflows/compatibility.yml) repeats the comparison with kapt for
  every Kotlin release since 2.2.0, combined with every KSP, Hibernate, MapStruct, Spring Boot, QueryDSL, picocli,
  AutoFactory, EventBus, jooby, Toothpick and dsl-json release of the last 18 months, and at least the newest release of
  each, along with the newest Quarkus release of each line and Tikxml 0.8.13 (about 6,100 builds). The result is [COMPATIBILITY.md](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md), and the
  "works with" badges above. Locally, one combination builds with, for example,
  `./gradlew --dependency-verification=off --write-locks -Pcompatibility.kotlin=2.2.10 -Pcompatibility.hibernate=7.1.0.Final :integration-tests:hibernate:with-ksp:compareWithKapt`
  (each `-Pcompatibility.<name>` replaces that version of `gradle/libs.versions.toml`; `ksp-gradle-plugin` is the KSP
  the integration tests run under).

## Performance

`scripts/benchmark.py` generates 300 entities with Jakarta Data repositories for Hibernate Processor and 300 mappers
for MapStruct, and builds each through kapt and through ksp-jsr269 (median of five builds in a warm Gradle daemon;
Intel Core Ultra 9 285H, Windows 11, JDK 25, Kotlin 2.5.0, KSP 2.3.16; both generate identical sources):

| | kapt | ksp-jsr269 |
|---|---|---|
| Hibernate Processor, whole build | 16.4 s | 15.0 s |
| MapStruct, whole build | 17.4 s | 13.7 s |
| Hibernate Processor, annotation processing only | 9.1 s | 11.1 s |
| MapStruct, annotation processing only | 12.9 s | 7.7 s |

The whole build is stub generation, annotation processing and Kotlin and Java compilation under kapt, and annotation
processing and compilation under KSP. The gain comes from leaving out kapt's stubs, not from faster processors: the
bridge builds the `javax.lang.model` view from KSP's symbols, and a processor that reads much of it, as Hibernate
Processor does, takes about as long as under kapt. Expect builds 10 to 30 % faster, not the speed of processors
written for KSP.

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

Set `version` in `build.gradle.kts`, merge, then push a tag `v<version>`. The release workflow builds and tests, signs
the artifacts, uploads them to Maven Central and creates the GitHub release. Central stops after validation: press
**Publish** on [central.sonatype.com/publishing/deployments](https://central.sonatype.com/publishing/deployments),
because a version on Central can never be changed or removed.

### Verifying a release

Each release carries the jars, their PGP signatures, a CycloneDX SBOM and the public key `signing-key.asc`
(fingerprint `722B D94C 9020 23D6 9FB4 E3F3 241E B0F2 28BB B454`), plus a GitHub build provenance attestation:

```
gpg --import signing-key.asc
gpg --verify ksp-jsr269-0.4.0.jar.asc ksp-jsr269-0.4.0.jar
gh attestation verify ksp-jsr269-0.4.0.jar --repo ppuetsch/ksp-jsr269
```

## License

Apache License 2.0.
