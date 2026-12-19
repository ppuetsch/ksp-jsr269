package org.example.greeting.deployment

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/**
 * Quarkus finds the build steps and configuration roots of an extension through the lists its processor writes,
 * whichever tool ran it.
 */
class ExtensionListsTest {
    @Test
    fun listsTheBuildStepClass() {
        assertEquals(listOf(GreetingProcessor::class.java.name), linesOf("META-INF/quarkus-build-steps.list"))
    }

    @Test
    fun listsTheConfigurationRoot() {
        assertEquals(listOf(GreetingBuildTimeConfig::class.java.name), linesOf("META-INF/quarkus-config-roots.list"))
    }

    private fun linesOf(resource: String): List<String> =
        requireNotNull(javaClass.classLoader.getResource(resource)) { "$resource is missing" }
            .readText()
            .lines()
            .filter(String::isNotBlank)
}
