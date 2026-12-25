# Android

ksp-jsr269 works in Android modules like in any other Kotlin module. With the Android Gradle plugin 9, Kotlin is built
into AGP, and kapt needs the separate `com.android.legacy-kapt` plugin; KSP and ksp-jsr269 replace it.

```kotlin title="build.gradle.kts"
plugins {
    id("com.android.library") // or com.android.application
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.6.0"
}

dependencies {
    ksp("org.greenrobot:eventbus-annotation-processor:3.3.1")
    implementation("org.greenrobot:eventbus:3.3.1")
}

ksp {
    arg("eventBusIndex", "com.example.MyEventBusIndex")
}
```

The Gradle plugin adds ksp-jsr269 to the processor classpath of every variant (`kspDebug`, `kspRelease`, and the test
variants), so `ksp("…")` is all each processor needs.

## Tested on Android

The integration tests build an Android library with AGP 9 and its built-in Kotlin, once with KSP and once with
`legacy-kapt`, and compare the generated files of the `debug` variant:

| Processor | What it generates there | Page |
|---|---|---|
| Lynx | property setters, method invokers and the behavior registry of a custom element | [Lynx](../processors/lynx.md) |
| EventBus | the subscriber index, with Android's thread modes | [EventBus](../processors/eventbus.md) |
| ARouter | route groups, provider and interceptor registries, the injector of `@Autowired` fields | [ARouter](../processors/arouter.md) |

The project is
[`integration-tests/android`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/android).

## Annotations on fields

On Android, KSP reports `@JvmField`, `@Volatile` and `@Transient` of a property on its backing field rather than on
the property itself. From 0.5.0, ksp-jsr269 looks in both places, so that processors see a `@JvmField` property as a
public field, as they do under kapt. ARouter, which refuses private `@Autowired` fields, needs 0.5.0 for that reason.

## Processors that need classes at compile time

Some processors look up classes of their runtime library while processing. ARouter's compiler, for example, looks up
the support library's `Fragment`. Such classes must be on the module's compile classpath, as under kapt; usually the
runtime library brings them as a dependency.
