package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.processing.SymbolProcessor;
import com.google.devtools.ksp.processing.SymbolProcessorEnvironment;
import com.google.devtools.ksp.processing.SymbolProcessorProvider;

/**
 * Runs JSR 269 annotation processors ({@link javax.annotation.processing.Processor}) as a KSP symbol
 * processor, so that they work on Kotlin sources without kapt.
 *
 * <p>KSP finds this provider through {@link java.util.ServiceLoader}; it is not meant to be called
 * directly. It in turn runs every annotation processor registered in
 * {@code META-INF/services/javax.annotation.processing.Processor} on the KSP processor classpath, that is
 * every processor added with {@code ksp(...)}. The KSP option {@code jsr269.processors} restricts this to
 * the comma-separated processor class names it lists.
 *
 * <p>The processors see Kotlin declarations the way {@code javac} sees the class files the Kotlin compiler
 * produces, as with kapt: properties are fields with getters and setters, Kotlin types are their Java
 * counterparts, and declaration-site variance appears as wildcards. If the Kotlin allopen plugin is used,
 * its annotations must be repeated in the KSP option {@code jsr269.allOpenAnnotations}, as the Gradle
 * plugin {@code io.github.ppuetsch.ksp-jsr269} does.
 *
 * <p>Processing is as incremental as the processors declare for Gradle in
 * {@code META-INF/gradle/incremental.annotation.processors}: the files an isolating processor generates
 * depend only on the sources of their originating elements, those of an aggregating processor are
 * regenerated on every change, and a processor that declares nothing processes all sources again.
 */
public final class Jsr269SymbolProcessorProvider implements SymbolProcessorProvider {

    /**
     * Called by KSP through {@link java.util.ServiceLoader}.
     */
    public Jsr269SymbolProcessorProvider() {}

    @Override
    public SymbolProcessor create(SymbolProcessorEnvironment environment) {
        final var processorNames = BridgeOptions.processorNames(environment.getOptions());
        final var processorClassLoader = getClass().getClassLoader();
        final var processors = AnnotationProcessors.discover(processorClassLoader, processorNames);
        if (processors.isEmpty()) {
            environment
                    .getLogger()
                    .warn("ksp-jsr269 found no annotation processor on the KSP classpath; add one with ksp(...)", null);
        }
        return new Jsr269SymbolProcessor(
                environment, processors, IncrementalDeclarations.fromClassLoader(processorClassLoader));
    }
}
