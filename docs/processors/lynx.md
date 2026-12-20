# Lynx

[Lynx](https://lynxjs.org/)'s annotation processor generates the glue between a page and custom native elements
written for Android: property setters, method invokers and the registry of behaviors
([lynx#7236](https://github.com/lynx-family/lynx/issues/7236)).

## Setup

```kotlin title="build.gradle.kts"
plugins {
    id("com.android.library")
    id("com.google.devtools.ksp") version "2.3.16"
    id("io.github.ppuetsch.ksp-jsr269") version "0.5.0"
}

dependencies {
    compileOnly("org.lynxsdk.lynx:lynx:4.3.0")
    compileOnly("androidx.annotation:annotation:1.11.0") // for @Keep in the generated code
    ksp("org.lynxsdk.lynx:lynx-processor:4.3.0")
}
```

## Example

```kotlin
@LynxBehavior(tagName = ["x-rating-bar"])
class RatingBar(context: LynxContext) : LynxUI<View>(context) {
    override fun createView(context: Context): View = View(context)

    @LynxProp(name = "value", defaultFloat = 0f)
    fun setValue(value: Float) { /* … */ }

    @LynxUIMethod
    fun reset(params: ReadableMap, callback: Callback) { /* … */ }
}
```

generates `RatingBar$$PropsSetter`, `RatingBar$$MethodInvoker` and the registry `BehaviorGenerator`.

## Links

- Integration test: [`integration-tests/android`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/android)
- [Android](../guides/android.md)
