# Compatibility

## What is tested

Every pull request builds the integration tests with the versions in `gradle/libs.versions.toml`: the newest Kotlin,
KSP and processor releases.

Every week, the [compatibility workflow](https://github.com/ppuetsch/ksp-jsr269/blob/main/.github/workflows/compatibility.yml)
repeats the comparison with kapt for

- every Kotlin release since 2.2.0,
- combined with every KSP release of the last 18 months that accepts that Kotlin,
- and with every release of the last 18 months of Hibernate Processor, MapStruct, Spring Boot, QueryDSL, picocli,
  AutoFactory, EventBus, jooby, Toothpick and dsl-json, at least the newest release of each, the newest Quarkus release
  of each release line, and Tikxml 0.8.13,

about 6,100 builds. A build passes when the KSP variant generates exactly the files the kapt variant generates, and both
compile. A build whose downloads Maven Central refuses counts as not tested, not as failed.

## Results

The result is published as
**[COMPATIBILITY.md](https://github.com/ppuetsch/ksp-jsr269/blob/compatibility-report/COMPATIBILITY.md)**, with one
table per processor and Kotlin version, and as the badges below.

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

The Android suite is not part of the weekly run: the Android Gradle plugin needs a newer Kotlin Gradle plugin than the
oldest Kotlin it tests. Its pull request build uses the versions of the version catalog.

## Building one combination locally

Each `-Pcompatibility.<name>` replaces that version of `gradle/libs.versions.toml`; `ksp-gradle-plugin` is the KSP
the integration tests run under:

```bash
./gradlew --dependency-verification=off --write-locks \
    -Pcompatibility.kotlin=2.2.10 -Pcompatibility.hibernate=7.1.0.Final \
    :integration-tests:hibernate:with-ksp:compareWithKapt
```

Lockfiles and dependency verification cover only the catalog's versions, hence the two flags; discard the changed
lockfiles afterwards.
