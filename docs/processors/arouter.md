# ARouter

[ARouter](https://github.com/alibaba/ARouter) is a routing framework for modular Android apps. Its compiler generates
route groups, the registries of providers and interceptors, and injectors for `@Autowired` fields
([ARouter#959](https://github.com/alibaba/ARouter/issues/959)).

## Setup

Requires ksp-jsr269 0.5.0 or newer.

```kotlin title="build.gradle.kts"
dependencies {
    implementation("com.alibaba:arouter-api:1.5.2")
    ksp("com.alibaba:arouter-compiler:1.5.2")
}

ksp {
    arg("AROUTER_MODULE_NAME", project.name)
}
```

## Example

```kotlin
@Route(path = "/shop/cart")
class CartActivity : Activity() {
    @JvmField
    @Autowired
    var couponCode: String? = null
}

@Route(path = "/shop/checkout")
class DefaultCheckoutService : CheckoutService {
    override fun init(context: Context?) = Unit
}

@Interceptor(priority = 5)
class LoginInterceptor : IInterceptor { /* … */ }
```

generates `ARouter$$Root$$<module>`, `ARouter$$Group$$shop`, `ARouter$$Providers$$<module>`,
`ARouter$$Interceptors$$<module>` and `CartActivity$$ARouter$$Autowired`.

## Notes

- ARouter refuses private `@Autowired` fields. On Android, KSP reports `@JvmField` on the backing field; from 0.5.0,
  ksp-jsr269 looks there too, so the fields are public as under kapt.
- The compiler looks up the support library's `Fragment` (`android.support.v4.app.Fragment`). It must be on the compile
  classpath, under kapt as under KSP; `arouter-api` brings it as a dependency.

## Links

- Integration test: [`integration-tests/android`](https://github.com/ppuetsch/ksp-jsr269/tree/main/integration-tests/android)
- [Android](../guides/android.md)
