# Limitations

Most of these come from KSP, which has no `javac` underneath.

## Processors that cannot run

- **`javac` internals and the compiler tree API.** Processors that use `com.sun.source` (`Trees`, `JavacTask`) or
  `com.sun.tools.javac` need `javac` itself. Lombok is the best-known of them; it only processes Java sources
  anyway.
- **Reading resources.** KSP cannot read resources: `Filer.getResource` throws `FileNotFoundException`, so processors
  that read files such as `persistence.xml` from the source path do not see them.
- **Class files.** `Filer.createClassFile` throws `FilerException`, as KSP only generates source files and resources.

## Differences in what processors see

- `suspend` functions and extension functions and properties are not shown to processors.
- The `equals`, `hashCode` and `toString` Kotlin generates for data and value classes, the fields that hold the
  delegates of delegated properties (`name$delegate`), and the accessors of private properties are not shown either.
- Repeatable annotations declared in Kotlin (`kotlin.annotation.Repeatable`) are not put into their container.
- Java annotation types from libraries do not keep `ElementType.MODULE` in their `@Target`, nor the order of the
  targets, as KSP shows them only in their Kotlin form.

## Output

- KSP has one output for files other than sources: resources a processor creates in `SOURCE_OUTPUT`, such as
  Hibernate's `entity/index`, end up next to those of `CLASS_OUTPUT`, and so on the classpath.

## Build

- Without the Gradle plugin, the allopen plugin's annotations have to be repeated as
  [`jsr269.allOpenAnnotations`](options.md#jsr269allopenannotations).
- ksp-jsr269 needs KSP2, from the KSP release for Kotlin 2.2.0 on.

Please report processors that fail or behave differently than under kapt as an
[issue](https://github.com/ppuetsch/ksp-jsr269/issues).
