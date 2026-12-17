package org.example.settings

import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Reads the configuration metadata the processor generated, whichever tool ran it.
 */
class GeneratedMetadataTest {
    private val metadata: String =
        requireNotNull(javaClass.classLoader.getResource("META-INF/spring-configuration-metadata.json")).readText()

    @Test
    fun describesTheGroups() {
        assertTrue(metadata.contains("\"org.example.settings.ShopProperties\""))
        assertTrue(metadata.contains("\"shop.payment\""))
        assertTrue(metadata.contains("\"org.example.settings.WarehouseProperties\""))
    }

    @Test
    fun describesSetterAndConstructorBoundProperties() {
        listOf("shop.name", "shop.checkout-timeout", "shop.payment.providers", "warehouse.url", "warehouse.max-connections")
            .forEach { property -> assertTrue(metadata.contains("\"$property\""), property) }
    }

    @Test
    fun takesDescriptionsFromTheDocumentation() {
        assertTrue(metadata.contains("Name shown in the title of every page."))
    }

    @Test
    fun marksDeprecatedProperties() {
        assertTrue(metadata.contains("\"replacement\": \"shop.name\""))
    }
}
