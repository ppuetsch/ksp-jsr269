package org.example.greeting.deployment

import io.quarkus.deployment.annotations.BuildStep
import io.quarkus.deployment.builditem.FeatureBuildItem
import io.quarkus.runtime.annotations.ConfigPhase
import io.quarkus.runtime.annotations.ConfigRoot
import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault

/** The deployment module of a Quarkus extension, written in Kotlin. */
class GreetingProcessor {
    @BuildStep
    fun feature(): FeatureBuildItem = FeatureBuildItem("greeting")
}

/**
 * Greeting extension.
 */
@ConfigMapping(prefix = "quarkus.greeting")
@ConfigRoot(phase = ConfigPhase.BUILD_TIME)
interface GreetingBuildTimeConfig {
    /**
     * The greeting the extension logs at build time.
     */
    @WithDefault("Hello")
    fun message(): String

    /**
     * Whether to log the greeting.
     */
    @WithDefault("true")
    fun enabled(): Boolean
}
