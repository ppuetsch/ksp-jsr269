package io.github.ppuetsch.ksp.jsr269;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.annotation.processing.Processor;

/**
 * The incremental categories annotation processors declare for Gradle. Processors that support Gradle's
 * incremental compilation list themselves in {@value #RESOURCE}, one {@code class name,category} per line;
 * the bridge treats them under KSP exactly as Gradle treats them under {@code javac}.
 */
final class IncrementalDeclarations {

    static final String RESOURCE = "META-INF/gradle/incremental.annotation.processors";

    /**
     * A processor declared {@code dynamic} names its category among its supported options once it is
     * initialized, as it may depend on the processor's own options.
     */
    static final String DYNAMICALLY_ISOLATING = "org.gradle.annotation.processing.isolating";

    static final String DYNAMICALLY_AGGREGATING = "org.gradle.annotation.processing.aggregating";

    private static final String COMMENT_PREFIX = "#";
    private static final char NAME_SEPARATOR = ',';

    private enum DeclaredCategory {
        ISOLATING,
        AGGREGATING,
        DYNAMIC
    }

    private final Map<String, DeclaredCategory> categoriesByProcessorName;

    private IncrementalDeclarations(Map<String, DeclaredCategory> categoriesByProcessorName) {
        this.categoriesByProcessorName = Collections.unmodifiableMap(categoriesByProcessorName);
    }

    static IncrementalDeclarations none() {
        return new IncrementalDeclarations(Map.of());
    }

    static IncrementalDeclarations fromClassLoader(ClassLoader processorClassLoader) {
        try {
            final var lines = new ArrayList<String>();
            for (var resource : Collections.list(processorClassLoader.getResources(RESOURCE))) {
                lines.addAll(readLines(resource));
            }
            return parse(lines);
        } catch (IOException exception) {
            throw new UncheckedIOException("Cannot read " + RESOURCE, exception);
        }
    }

    /**
     * Lines Gradle would not understand, such as an unknown category, leave the processor undeclared, which
     * makes it non-incremental, as with Gradle.
     */
    static IncrementalDeclarations parse(List<String> lines) {
        final var categories = new HashMap<String, DeclaredCategory>();
        for (var line : lines) {
            final var declaration = line.trim();
            final int separator = declaration.lastIndexOf(NAME_SEPARATOR);
            final boolean isDeclaration = !declaration.startsWith(COMMENT_PREFIX) && separator > 0;
            if (isDeclaration) {
                final var processorName = declaration.substring(0, separator).trim();
                final var categoryName =
                        declaration.substring(separator + 1).trim().toUpperCase(Locale.ROOT);
                knownCategory(categoryName).ifPresent(category -> categories.put(processorName, category));
            }
        }
        return new IncrementalDeclarations(categories);
    }

    /**
     * Asked only once the processor is initialized, because a dynamic processor decides then.
     */
    IncrementalCategory categoryOf(Processor initializedProcessor) {
        final var declared =
                categoriesByProcessorName.get(initializedProcessor.getClass().getName());
        if (declared == null) {
            return IncrementalCategory.NON_INCREMENTAL;
        }
        return switch (declared) {
            case ISOLATING -> IncrementalCategory.ISOLATING;
            case AGGREGATING -> IncrementalCategory.AGGREGATING;
            case DYNAMIC -> dynamicCategory(initializedProcessor.getSupportedOptions());
        };
    }

    private static IncrementalCategory dynamicCategory(Set<String> supportedOptions) {
        if (supportedOptions.contains(DYNAMICALLY_ISOLATING)) {
            return IncrementalCategory.ISOLATING;
        }
        if (supportedOptions.contains(DYNAMICALLY_AGGREGATING)) {
            return IncrementalCategory.AGGREGATING;
        }
        return IncrementalCategory.NON_INCREMENTAL;
    }

    private static Optional<DeclaredCategory> knownCategory(String categoryName) {
        for (var category : DeclaredCategory.values()) {
            if (category.name().equals(categoryName)) {
                return Optional.of(category);
            }
        }
        return Optional.empty();
    }

    private static List<String> readLines(URL resource) throws IOException {
        try (var reader = new BufferedReader(new InputStreamReader(resource.openStream(), StandardCharsets.UTF_8))) {
            return reader.lines().toList();
        }
    }
}
