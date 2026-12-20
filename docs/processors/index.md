# Tested processors

Each of these processors runs in ksp-jsr269's integration tests: the same Kotlin sources are compiled once through
ksp-jsr269 and once through kapt, the generated files have to be byte-identical, and tests then run against the
generated code of both. The weekly [compatibility run](../project/compatibility.md) repeats the comparison for the
releases of the last 18 months.

| Processor | Dependency | Tested since |
|---|---|---|
| [Hibernate Processor](hibernate.md) | `org.hibernate.orm:hibernate-processor` | 0.2.0 |
| [MapStruct](mapstruct.md) | `org.mapstruct:mapstruct-processor` | 0.2.0 |
| [Immutables](immutables.md) | `org.immutables:value` | 0.2.0 |
| [Spring Boot configuration processor](spring-boot.md) | `org.springframework.boot:spring-boot-configuration-processor` | 0.3.0 |
| [QueryDSL](querydsl.md) | `io.github.openfeign.querydsl:querydsl-apt:…:jpa` | 0.3.0 |
| [picocli](picocli.md) | `info.picocli:picocli-codegen` | 0.4.0 |
| [AutoFactory](auto-factory.md) | `com.google.auto.factory:auto-factory` | 0.4.0 (with KSP before 2.3.2: 0.5.0) |
| [EventBus](eventbus.md) | `org.greenrobot:eventbus-annotation-processor` | 0.4.0 |
| [jooby](jooby.md) | `io.jooby:jooby-apt` | 0.4.0 (needs it) |
| [Toothpick](toothpick.md) | `com.github.stephanenicolas.toothpick:toothpick-compiler` | 0.5.0 (needs it) |
| [dsl-json](dsl-json.md) | `com.dslplatform:dsl-json` | 0.5.0 (runs with 0.4.0) |
| [Tikxml](tikxml.md) | `com.tickaroo.tikxml:processor` | 0.5.0 (runs with 0.4.0) |
| [Quarkus extension processor](quarkus-extension.md) | `io.quarkus:quarkus-extension-processor` | 0.5.0 (runs with 0.4.0) |
| [Lynx](lynx.md) (Android) | `org.lynxsdk.lynx:lynx-processor` | 0.4.0 |
| [ARouter](arouter.md) (Android) | `com.alibaba:arouter-compiler` | 0.5.0 (needs it) |

"Tested since" is the first ksp-jsr269 release whose tests include the processor. "Needs it" marks processors
that fail with earlier releases; "runs with" an earlier release that was checked by hand.

## Other processors

Processors not in the list are welcome to be tried: most JSR 269 processors only use the public API and run unchanged.
Those that do not run are

- processors that use `javac` internals or the compiler tree API (`com.sun.source`, `com.sun.tools.javac`), such as
  Lombok;
- processors that read files from the source path (for example `persistence.xml`) or create class files;

see [Limitations](../reference/limitations.md). Please report a processor that fails or generates something else
than under kapt as an [issue](https://github.com/ppuetsch/ksp-jsr269/issues), and see
[Testing another processor](../project/testing-a-processor.md) to add one to the tests.
