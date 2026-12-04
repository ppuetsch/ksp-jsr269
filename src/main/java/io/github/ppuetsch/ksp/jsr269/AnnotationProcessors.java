package io.github.ppuetsch.ksp.jsr269;

import java.util.ArrayList;
import java.util.List;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.TreeSet;
import javax.annotation.processing.Processor;

/**
 * Finds the annotation processors to run, the way {@code javac} does on its processor path.
 */
final class AnnotationProcessors {

    private AnnotationProcessors() {}

    /**
     * @param requestedNames the processor class names to run, or none for every registered processor
     */
    static List<Processor> discover(ClassLoader processorClassLoader, Set<String> requestedNames) {
        final var processors = new ArrayList<Processor>();
        final var missingNames = new TreeSet<>(requestedNames);
        for (var processor : ServiceLoader.load(Processor.class, processorClassLoader)) {
            final var name = processor.getClass().getName();
            final boolean selected = requestedNames.isEmpty() || requestedNames.contains(name);
            if (selected) {
                processors.add(processor);
                missingNames.remove(name);
            }
        }
        if (!missingNames.isEmpty()) {
            throw new IllegalStateException("Annotation processors listed in " + BridgeOptions.PROCESSORS
                    + " are not registered on the KSP classpath: " + missingNames);
        }
        return processors;
    }
}
