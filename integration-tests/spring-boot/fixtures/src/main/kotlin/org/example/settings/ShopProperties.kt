package org.example.settings

import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.boot.context.properties.DeprecatedConfigurationProperty
import java.time.Duration

/**
 * Settings of the shop, bound through setters.
 */
@ConfigurationProperties("shop")
class ShopProperties {
    /**
     * Name shown in the title of every page.
     */
    var name: String = "Example Shop"

    /**
     * Whether new customers may register.
     */
    var registrationOpen: Boolean = true

    /**
     * How long a checkout may take before it is cancelled.
     */
    var checkoutTimeout: Duration = Duration.ofMinutes(15)

    var theme: Theme = Theme.LIGHT

    /**
     * Labels of the product categories, by category key.
     */
    var categoryLabels: Map<String, String> = emptyMap()

    val payment: Payment = Payment()

    @get:DeprecatedConfigurationProperty(replacement = "shop.name", reason = "The title is now the shop name.")
    @Deprecated("use name")
    var title: String? = null

    enum class Theme { LIGHT, DARK }

    class Payment {
        /**
         * Currency of all prices.
         */
        var currency: String = "EUR"

        /**
         * Payment providers offered at checkout, in this order.
         */
        var providers: List<String> = emptyList()
    }
}
