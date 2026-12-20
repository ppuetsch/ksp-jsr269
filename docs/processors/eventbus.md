# EventBus

[EventBus](https://github.com/greenrobot/EventBus)'s annotation processor generates a subscriber index, which lets
EventBus find `@Subscribe` methods without reflection ([EventBus#677](https://github.com/greenrobot/EventBus/issues/677)).

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    implementation("org.greenrobot:eventbus:3.3.1") // Android; eventbus-java on the JVM
    ksp("org.greenrobot:eventbus-annotation-processor:3.3.1")
}

ksp {
    arg("eventBusIndex", "com.example.MyEventBusIndex")
}
```

## Example

```kotlin
class OrderListener {
    @Subscribe(threadMode = ThreadMode.MAIN, priority = 1)
    fun onOrderPlaced(event: OrderPlaced) { /* … */ }
}

val eventBus = EventBus.builder().addIndex(MyEventBusIndex()).build()
```

## Notes

- EventBus writes the index entries in the order of a `HashMap` keyed by elements, which `javac` hashes by identity.
  The order of the lines in the index can therefore differ between builds, under kapt as under KSP; the content is
  the same.
- On Android, the thread modes `MAIN`, `MAIN_ORDERED` and `BACKGROUND` work as usual; see [Android](../guides/android.md).

## Links

- Integration test (JVM): [`integration-tests/eventbus`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/eventbus)
- Integration test (Android): [`integration-tests/android`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/android)
