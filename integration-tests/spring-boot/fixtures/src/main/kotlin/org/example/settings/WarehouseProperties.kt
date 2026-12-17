package org.example.settings

import org.springframework.boot.context.properties.ConfigurationProperties
import java.net.URI

/**
 * Connection to the warehouse service, bound through the constructor.
 *
 * @param url base address of the warehouse API
 * @param maxConnections requests in flight at most
 * @param retries how often a failed request is repeated
 */
@ConfigurationProperties("warehouse")
data class WarehouseProperties(
    val url: URI,
    val maxConnections: Int = 8,
    val retries: Int = 3,
)
