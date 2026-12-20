# How it works

ksp-jsr269 is a KSP processor. KSP finds it through `java.util.ServiceLoader`, like any other, and it in turn runs the
JSR 269 processors on the KSP classpath, presenting KSP's symbols to them through the `javax.annotation.processing` and
`javax.lang.model` APIs.

```text
KSP2, one round ──▶ ksp-jsr269: javax.lang.model view of the round's symbols
                        │
                        ▼
                   JSR 269 processors ──▶ Filer ────▶ KSP CodeGenerator ──▶ new files, processed next round
                                      └─▶ Messager ─▶ KSPLogger
```

## Finding the processors

`Jsr269SymbolProcessorProvider` is registered as a KSP `SymbolProcessorProvider`. It loads the processors listed in
`META-INF/services/javax.annotation.processing.Processor` of the jars on the KSP processor classpath, the way `javac`
does on its processor path, and keeps those named in [`jsr269.processors`](options.md#jsr269processors) if the option
is set. It initializes each with a `ProcessingEnvironment` whose options are KSP's options.

## Rounds

Each KSP round is one annotation processing round. The root elements are the classes declared in the source files that
are new in the round: all sources in the first round, the generated ones after that. Processors get the annotation
types they support that no earlier processor claimed, as in `javac`. When KSP has no new files left, the bridge runs
a final round with `processingOver()` true.

## The Java view

`KspModel` translates KSP declarations into `TypeElement`, `ExecutableElement`, `VariableElement` and the types of
`javax.lang.model.type`, and caches them per round. The goal is the view `javac` would have of the class files the
Kotlin compiler produces:

- properties become fields and accessors (`MemberCollector`), with the JVM names Kotlin gives them;
- Kotlin types become Java types. Whether an `Int` is `int` or `java.lang.Integer` depends on nullability, generics,
  overriding and the origin of the declaration; KSP's `Resolver.mapToJvmSignature()` has the final word, and
  `JvmDescriptors` reads it;
- declaration-site variance becomes the wildcards Kotlin writes into signatures, taking into account which classes the
  allopen plugin opens;
- annotations are placed on the field, getter, setter or parameter as the Kotlin compiler places them, with Kotlin's
  nullability annotations added.

The unit tests check this view against `javap` output of classes the Kotlin compiler compiled from the same sources.

## Generated files

Each processor gets a `Filer` of its own, which creates files through KSP's `CodeGenerator`. Every file is registered
with the sources of its originating elements, according to the processor's incremental category from
`META-INF/gradle/incremental.annotation.processors`; see [Incremental processing](incremental.md). Generated Java and
Kotlin sources are processed in the next round, and compiled with the module's sources afterwards.

## Diagnostics

`Messager` reports through KSP's logger, at the KSP symbol behind the element a processor names. An error makes the
KSP task fail, as it makes `javac` fail.

## KSP versions

ksp-jsr269 is compiled against the newest KSP API but runs on every KSP2 release since the one for Kotlin 2.2.0.
Newer KSP API is used only after a check that the running KSP offers it (`KspApiLevel`), so that the bridge does not
fail with `NoSuchMethodError` on an older KSP. The weekly [compatibility run](../project/compatibility.md) builds every
KSP release of the last 18 months.

## API documentation

The Javadoc of the classes is in the [API reference](../api/index.html). Builds do not call these classes; they are
documented for contributors.
