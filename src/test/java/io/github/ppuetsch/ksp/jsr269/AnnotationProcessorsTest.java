package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import javax.annotation.processing.Processor;
import org.junit.jupiter.api.Test;

class AnnotationProcessorsTest {

    private static final String HIBERNATE_PROCESSOR = "org.hibernate.processor.HibernateProcessor";

    private final ClassLoader classLoader = getClass().getClassLoader();

    @Test
    void withoutSelectionEveryRegisteredProcessorRuns() {
        final var processors = AnnotationProcessors.discover(classLoader, Set.of());

        assertTrue(processors.stream()
                .anyMatch(processor -> processor.getClass().getName().equals(HIBERNATE_PROCESSOR)));
    }

    @Test
    void selectionRestrictsTheProcessors() {
        final var processors = AnnotationProcessors.discover(classLoader, Set.of(HIBERNATE_PROCESSOR));

        assertEquals(
                Set.of(HIBERNATE_PROCESSOR),
                Set.copyOf(processors.stream()
                        .map(Processor::getClass)
                        .map(Class::getName)
                        .toList()));
    }

    @Test
    void selectingAnUnregisteredProcessorFails() {
        final var failure = assertThrows(
                IllegalStateException.class, () -> AnnotationProcessors.discover(classLoader, Set.of("demo.Missing")));

        assertTrue(failure.getMessage().contains("demo.Missing"), failure.getMessage());
    }
}
