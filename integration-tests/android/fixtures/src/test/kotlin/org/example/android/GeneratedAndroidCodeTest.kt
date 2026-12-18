package org.example.android

import org.example.android.elements.RatingBar
import org.example.android.events.AndroidEventIndex
import org.example.android.events.CartBadge
import org.example.android.events.CartSync
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Checks the code Lynx and EventBus generated for an Android library, whichever tool ran them. It runs on the JVM,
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
}
