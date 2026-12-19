package org.example.android

import com.alibaba.android.arouter.facade.model.RouteMeta
import com.alibaba.android.arouter.facade.template.IInterceptor
import com.alibaba.android.arouter.facade.template.IInterceptorGroup
import com.alibaba.android.arouter.facade.template.IProviderGroup
import com.alibaba.android.arouter.facade.template.IRouteGroup
import com.alibaba.android.arouter.facade.template.IRouteRoot
import org.example.android.elements.RatingBar
import org.example.android.events.AndroidEventIndex
import org.example.android.events.CartBadge
import org.example.android.events.CartSync
import org.example.android.routing.CartActivity
import org.example.android.routing.DefaultCheckoutService
import org.example.android.routing.LoginInterceptor
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Checks the code Lynx, EventBus and ARouter generated for an Android library, whichever tool ran them. It runs on the JVM,
 * so it inspects the generated classes instead of running them on Android.
 */
class GeneratedAndroidCodeTest {
    private val index = AndroidEventIndex()

    @Test
    fun indexesEverySubscriberClassWithItsOwnMethods() {
        assertEquals(2, requireNotNull(index.getSubscriberInfo(CartBadge::class.java)).subscriberMethods.size)
        assertEquals(1, requireNotNull(index.getSubscriberInfo(CartSync::class.java)).subscriberMethods.size)
    }

    @Test
    fun generatesThePropertySetterAndMethodInvokerOfTheElement() {
        listOf("\$\$PropsSetter", "\$\$MethodInvoker").forEach { suffix ->
            Class.forName(RatingBar::class.java.name + suffix, false, javaClass.classLoader)
        }
    }

    @Test
    fun routesEachPathToItsScreenWithTheParametersItTakes() {
        val groups = HashMap<String, Class<out IRouteGroup>>()
        generated<IRouteRoot>("Root").loadInto(groups)
        assertEquals(setOf("shop", "account"), groups.keys)

        val shopRoutes = HashMap<String, RouteMeta>()
        groups
            .getValue("shop")
            .getDeclaredConstructor()
            .newInstance()
            .loadInto(shopRoutes)
        val cart = shopRoutes.getValue("/shop/cart")
        assertEquals(CartActivity::class.java, cart.destination)
        assertEquals(mapOf("couponCode" to 8, "items" to 3, "express" to 0), cart.paramsType)
    }

    @Test
    fun registersTheServiceUnderItsInterface() {
        val providers = HashMap<String, RouteMeta>()
        generated<IProviderGroup>("Providers").loadInto(providers)
        assertEquals(
            DefaultCheckoutService::class.java,
            providers.getValue("org.example.android.routing.CheckoutService").destination,
        )
    }

    @Test
    fun registersTheInterceptorWithItsPriority() {
        val interceptors = HashMap<Int, Class<out IInterceptor>>()
        generated<IInterceptorGroup>("Interceptors").loadInto(interceptors)
        assertEquals(mapOf(5 to LoginInterceptor::class.java), interceptors)
    }

    private inline fun <reified T> generated(kind: String): T =
        Class
            .forName("com.alibaba.android.arouter.routes.ARouter\$\$$kind\$\$$AROUTER_MODULE")
            .getDeclaredConstructor()
            .newInstance() as T

    private companion object {
        const val AROUTER_MODULE = "shop"
    }
}
