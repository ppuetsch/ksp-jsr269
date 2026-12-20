# Spring Boot configuration processor

The [Spring Boot configuration processor](https://docs.spring.io/spring-boot/specification/configuration-metadata/annotation-processor.html)
writes `META-INF/spring-configuration-metadata.json` for `@ConfigurationProperties` classes, which IDEs use to complete
and document properties in `application.properties` and `application.yml`. Under kapt, Kotlin projects get it only
with kapt ([spring-boot#28046](https://github.com/spring-projects/spring-boot/issues/28046)).

## Setup

```kotlin title="build.gradle.kts"
dependencies {
    implementation("org.springframework.boot:spring-boot")
    ksp("org.springframework.boot:spring-boot-configuration-processor:4.2.1")
}
```

With `plugin.spring`, the Gradle plugin passes its allopen presets on.

## Example

```kotlin
/**
 * Settings of the shop, bound through setters.
 */
@ConfigurationProperties("shop")
class ShopProperties {
    /**
     * Name shown in the title of every page.
     */
    var name: String = "Example Shop"

    @get:DeprecatedConfigurationProperty(replacement = "shop.name", reason = "The title is now the shop name.")
    @Deprecated("use name")
    var title: String? = null
}

/**
 * Connection to the warehouse service, bound through the constructor.
 *
 * @param url base address of the warehouse API
 * @param maxConnections requests in flight at most
 */
@ConfigurationProperties("warehouse")
data class WarehouseProperties(val url: URI, val maxConnections: Int = 8)
```

## Notes

- KDoc is the doc comment, so the property descriptions come from it: the KDoc of a property for setter binding, and
  the `@param` tags of the class for constructor binding.
- The processor takes default values from field initializers in the Java source code. Neither KSP nor kapt's stubs keep
  Kotlin initializers, so the metadata has no defaults from them, under KSP as under kapt.
- Annotations meant for the getter, such as `@DeprecatedConfigurationProperty`, need the `@get:` target.

## Links

- Integration test: [`integration-tests/spring-boot`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/spring-boot)
  (setter and constructor binding, KDoc descriptions, nested groups, collections, enums, a deprecated property)
