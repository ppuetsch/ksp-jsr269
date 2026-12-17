package io.github.ppuetsch.ksp.jsr269.gradle;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Properties;
import org.gradle.api.artifacts.Dependency;

/** The ksp-jsr269 artifact the plugin adds: the release the plugin was built with. */
final class BridgeArtifact {

    static final String GROUP = "io.github.ppuetsch";
    static final String NAME = "ksp-jsr269";
    private static final String VERSION_RESOURCE = "bridge.properties";
    private static final String VERSION_PROPERTY = "version";

    private BridgeArtifact() {}

    static String notation() {
        return GROUP + ":" + NAME + ":" + version();
    }

    static boolean isBridge(Dependency dependency) {
        return GROUP.equals(dependency.getGroup()) && NAME.equals(dependency.getName());
    }

    static String version() {
        final var properties = new Properties();
        try (var resource = BridgeArtifact.class.getResourceAsStream(VERSION_RESOURCE)) {
            if (resource == null) {
                throw new IllegalStateException("The plugin jar lacks " + VERSION_RESOURCE);
            }
            properties.load(resource);
        } catch (IOException unreadable) {
            throw new UncheckedIOException(unreadable);
        }
        return properties.getProperty(VERSION_PROPERTY);
    }
}
