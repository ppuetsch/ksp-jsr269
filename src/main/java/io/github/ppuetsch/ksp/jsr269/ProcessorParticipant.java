package io.github.ppuetsch.ksp.jsr269;

import java.util.LinkedHashSet;
import java.util.Set;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.TypeElement;
import org.jspecify.annotations.Nullable;

/**
 * One annotation processor with the state {@code javac} keeps about it across rounds.
 */
final class ProcessorParticipant {

    private static final String ALL_ANNOTATIONS = "*";
    private static final String WILDCARD_SUFFIX = ".*";
    private static final char MODULE_SEPARATOR = '/';

    private final Processor processor;
    private final IncrementalDeclarations incrementalDeclarations;
    private @Nullable IncrementalCategory incrementalCategory;
    private boolean invokedBefore;

    ProcessorParticipant(Processor processor, IncrementalDeclarations incrementalDeclarations) {
        this.processor = processor;
        this.incrementalDeclarations = incrementalDeclarations;
    }

    Processor processor() {
        return processor;
    }

    /**
     * Decided on first use, which comes after the processor is initialized: a dynamic processor names its
     * category only then.
     */
    IncrementalCategory incrementalCategory() {
        var category = incrementalCategory;
        if (category == null) {
            category = incrementalDeclarations.categoryOf(processor);
            incrementalCategory = category;
        }
        return category;
    }

    Set<TypeElement> supportedAmong(Set<TypeElement> annotationTypes) {
        final var supported = new LinkedHashSet<TypeElement>();
        for (var annotationType : annotationTypes) {
            if (supports(annotationType.getQualifiedName().toString())) {
                supported.add(annotationType);
            }
        }
        return supported;
    }

    /**
     * A processor supporting {@code "*"} is called in every round, even without annotations; others only
     * when one of their annotations is present or once they have been called before. The final round only
     * goes to processors that took part before.
     */
    boolean takesPartIn(RoundEnvironment round, Set<TypeElement> supportedAnnotations) {
        if (round.processingOver()) {
            return invokedBefore;
        }
        return invokedBefore || supportsAllAnnotations() || !supportedAnnotations.isEmpty();
    }

    boolean process(Set<TypeElement> annotations, RoundEnvironment round) {
        invokedBefore = true;
        return processor.process(annotations, round);
    }

    private boolean supportsAllAnnotations() {
        return processor.getSupportedAnnotationTypes().contains(ALL_ANNOTATIONS);
    }

    private boolean supports(String annotationName) {
        for (var pattern : processor.getSupportedAnnotationTypes()) {
            final var withoutModule = pattern.substring(pattern.indexOf(MODULE_SEPARATOR) + 1);
            final boolean matchesAll = withoutModule.equals(ALL_ANNOTATIONS);
            final boolean matchesPrefix = withoutModule.endsWith(WILDCARD_SUFFIX)
                    && annotationName.startsWith(withoutModule.substring(0, withoutModule.length() - 1));
            if (matchesAll || matchesPrefix || withoutModule.equals(annotationName)) {
                return true;
            }
        }
        return false;
    }
}
