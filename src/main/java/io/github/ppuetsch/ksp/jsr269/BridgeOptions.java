package io.github.ppuetsch.ksp.jsr269;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * The KSP options this bridge reads itself. They carry a prefix because KSP hands the same options to
 * every processor, the bridged ones included.
 */
final class BridgeOptions {

    /**
     * Comma-separated class names of the annotation processors to run; without it, all processors
     * registered on the KSP classpath run.
     */
    static final String PROCESSORS = "jsr269.processors";

    /**
     * Comma-separated annotations the Kotlin allopen plugin is configured with. KSP sees declarations as
     * written, before compiler plugins make classes open, but the wildcards Kotlin writes into class files
     * depend on whether a class is final.
     */
    static final String ALL_OPEN_ANNOTATIONS = "jsr269.allOpenAnnotations";

    private BridgeOptions() {}

    static Set<String> processorNames(Map<String, String> options) {
        return commaSeparated(options.getOrDefault(PROCESSORS, ""));
    }

    static Set<String> allOpenAnnotations(Map<String, String> options) {
        return commaSeparated(options.getOrDefault(ALL_OPEN_ANNOTATIONS, ""));
    }

    private static Set<String> commaSeparated(String value) {
        final var names = new LinkedHashSet<String>();
        for (var name : value.split(",", -1)) {
            if (!name.isBlank()) {
                names.add(name.trim());
            }
        }
        return names;
    }
}
