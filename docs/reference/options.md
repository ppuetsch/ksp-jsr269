# Options

ksp-jsr269 reads these KSP options. Set them in `ksp { }`:

```kotlin
ksp {
    arg("jsr269.processors", "org.mapstruct.ap.MappingProcessor")
}
```

All other options are passed to the processors, which read them with `ProcessingEnvironment.getOptions()`, as
`javac -Aname=value` would.

## `jsr269.processors`

Comma-separated class names of the processors to run. Without it, every processor registered in
`META-INF/services/javax.annotation.processing.Processor` on the KSP classpath runs, as with `javac`.

## `jsr269.kotlinMetadata`

`false` leaves out the `kotlin.Metadata` annotation that ksp-jsr269 gives classes compiled from Kotlin. The annotation
has the kind and the metadata version, but empty serialized declarations (`d1`, `d2`), as KSP has no compiler to
serialize them. Processors such as jooby's tell Kotlin from Java by it; a processor that parses the declarations fails
on the empty ones, and needs the option.

Default: `true`.

## `jsr269.allOpenAnnotations`

Comma-separated annotations the Kotlin allopen plugin is configured with, including those of presets such as
`plugin.spring`.

KSP shows classes as declared in the source, but the allopen plugin makes them open in the class file. Kotlin writes
different signatures for open classes: a property of type `List<Book>` is `List<? extends Book>` in Java when `Book`
is open. To show processors the signatures they see under kapt, ksp-jsr269 needs to know which classes the plugin
opens.

The [Gradle plugin](../guides/getting-started.md#with-the-gradle-plugin) sets the option from the allopen
configuration. Without it:

```kotlin
allOpen {
    annotations("jakarta.persistence.Entity", "jakarta.persistence.MappedSuperclass", "jakarta.persistence.Embeddable")
}

ksp {
    arg("jsr269.allOpenAnnotations", "jakarta.persistence.Entity,jakarta.persistence.MappedSuperclass,jakarta.persistence.Embeddable")
}
```

## `kapt.kotlin.generated`

Not an option of ksp-jsr269's own, but one it provides to processors, as kapt does: the directory where processors
that generate Kotlin, such as jooby's, write their sources. ksp-jsr269 points it to a directory of its own and hands
every file written there to KSP after each round, which compiles them and processes them in the next round. A build
that sets the option itself keeps its directory.
