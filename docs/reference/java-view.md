# What processors see

Processors written for `javac` expect Java declarations. ksp-jsr269 shows them Kotlin declarations the way `javac`
sees the class files the Kotlin compiler produces, which is also what they see under kapt.

## Declarations

- **Properties** are private fields with getters and setters. `@JvmField`, `lateinit` and `const` expose the field;
  the naming rules for `isX` properties and `@JvmName` apply.
  The setter has its own visibility (`protected set`), and the field of a `lateinit` property has that of the setter.
- **Default arguments** give the additional methods and constructors of `@JvmOverloads`, and the constructor without
  parameters of a class whose primary constructor has only parameters with defaults.
- **Companion objects** are nested classes with a static field named after them (`Companion`). Their properties are
  static fields of the class around them, and `@JvmStatic` functions are static methods there, too.
- **Objects** have a private constructor and a static field `INSTANCE`.
- **`internal`** declarations are public, functions with the name Kotlin gives them in the class file.
- **Interfaces** have default methods for functions and property accessors with a body.
- **Sealed classes** are abstract.
- **`fun interface`s** are functional interfaces.
- **KDoc** is the doc comment (`Elements.getDocComment`).
- **`@Throws`** declares checked exceptions.
- `suspend` functions and extension functions and properties are not shown; see
  [Limitations](limitations.md).

## Types

- Kotlin types are their Java counterparts: `Int` is `int` or `java.lang.Integer` depending on nullability and
  position, `List<T>` is `java.util.List<T>`, `IntArray` is `int[]`, `vararg` parameters are arrays.
- Type aliases are expanded.
- Declaration-site variance becomes the wildcards Kotlin writes into class files: `List<Book>` is
  `List<? extends Book>` when `Book` is open. See [`jsr269.allOpenAnnotations`](options.md#jsr269allopenannotations).
- Modifiers are those of the class file: Kotlin classes are final unless `open`, accessors of a `@Volatile` property
  are final methods and the field is volatile.

## Annotations

- Annotations sit where Kotlin puts them: on the field, the getter, the setter or its parameter, following Kotlin's
  rules and use-site targets (`@get:`, `@field:`, `@param:`).
- Kotlin's `@NotNull` and `@Nullable` (`org.jetbrains.annotations`) are added as in the class file.
- Repeated annotations appear inside their container annotation, as in `javac`: `@Mapping(…) @Mapping(…)` is
  `@Mappings({…})`.
- `getAnnotation(Class)` works, with `MirroredTypeException` for `Class` members, as in `javac`.
- Java annotation types from libraries carry `@Retention`, `@Target` and `@Documented` as written in Java, not in the
  Kotlin form KSP gives them. Kotlin's view does not keep `ElementType.MODULE` nor the order of the targets.
- Annotation members have their default values from the usages of the annotation in the sources; for an annotation type
  used nowhere, and with KSP releases before 2.3.2 for library annotations, they are read from the annotation class on
  the KSP classpath.

## `kotlin.Metadata`

Classes compiled from Kotlin carry `kotlin.Metadata`, as kapt's stubs do, so that processors that tell Kotlin from
Java by it, such as jooby's, generate Kotlin. It has the kind and the metadata version; the serialized declarations
(`d1`, `d2`) are empty. The option [`jsr269.kotlinMetadata`](options.md#jsr269kotlinmetadata) leaves it out.

## Rounds

Rounds follow `javac`:

- each processor gets the annotation types it supports that no earlier processor claimed;
- sources generated in a round are processed in the next one;
- the final round has `processingOver()` true, and processors may still generate files in it;
- `errorRaised()` is true once a processor has reported an error.

## Diagnostics

Messages reported through `Messager` are reported through KSP at the Kotlin declaration they refer to, so errors point
to the Kotlin file and line.
