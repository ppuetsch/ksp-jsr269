# Hibernate Processor

[Hibernate Processor](https://docs.hibernate.org/orm/current/introduction/html_single/#generator) generates the JPA
static metamodel (`Book_`), the implementations of Jakarta Data repositories, and type-checked `@HQL` and `@Find`
methods.

## Setup

```kotlin title="build.gradle.kts"
plugins {
    kotlin("jvm") version "2.5.0"
    kotlin("plugin.allopen") version "2.5.0"
    kotlin("plugin.jpa") version "2.5.0"
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.6.0"
}

dependencies {
    implementation("org.hibernate.orm:hibernate-core:8.0.0.CR3")
    implementation("jakarta.data:jakarta.data-api:1.1.0-M4")
    ksp("org.hibernate.orm:hibernate-processor:8.0.0.CR3")
}

allOpen {
    annotations("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embeddable")
}
```

Hibernate needs entities it can proxy and instantiate, so JPA entities in Kotlin are usually opened with the allopen
plugin and get a no-argument constructor from `plugin.jpa`. The
Gradle plugin passes the allopen annotations on, so that the metamodel has the signatures kapt generates for open
classes, whose collections Kotlin writes with wildcards; without the Gradle plugin, repeat them as
[`jsr269.allOpenAnnotations`](../reference/options.md#jsr269allopenannotations).

## Example

```kotlin
@Entity
class Book(
    @EmbeddedId var isbn: Isbn = Isbn(),
    var title: String = "",
    var pages: Int = 0,
)

@Repository
interface Library : CrudRepository<Book, Isbn> {
    @Find
    fun byGenre(genre: Genre): List<Book>

    @Query("where title like :pattern order by title")
    fun search(pattern: String): List<Book>
}
```

generates `Book_`, with `Book_.title`, `Book_.pages` and so on, and `Library_`, the repository implementation.

## Notes

- Hibernate Processor writes `META-INF/hibernate/entity/index` and similar files to `SOURCE_OUTPUT`. KSP has one
  output for files other than sources, so they end up on the classpath, next to the other resources.
- KSP cannot read resources: settings that Hibernate Processor reads from `persistence.xml` on the source path are not
  seen. See [Limitations](../reference/limitations.md).
- [`examples/quarkus-panache-next`](https://github.com/ppuetsch/ksp-jsr269/tree/main/examples/quarkus-panache-next)
  is a complete Quarkus application with Hibernate with Panache ("Panache Next") in Kotlin.

## Links

- Integration test: [`integration-tests/hibernate`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/hibernate)
  (metamodel, Jakarta Data repositories, `@HQL` and `@Find`, tested against H2)
