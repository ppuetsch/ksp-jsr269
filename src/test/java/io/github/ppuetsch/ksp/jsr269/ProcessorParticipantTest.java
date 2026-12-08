package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.annotation.processing.Processor;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import org.junit.jupiter.api.Test;

class ProcessorParticipantTest {

    private static final Set<TypeElement> ANNOTATIONS = annotationTypes("demo.Marker", "demo.sub.Tag", "other.Marker");
    private static final RoundEnvironment ROUND = new StubRound(false);
    private static final RoundEnvironment LAST_ROUND = new StubRound(true);

    @Test
    void supportedAnnotationsMatchExactlyByPrefixOrAll() {
        assertEquals(List.of("demo.Marker"), supportedNames("demo.Marker"));
        assertEquals(List.of("demo.Marker", "demo.sub.Tag"), supportedNames("demo.*"));
        assertEquals(List.of("demo.Marker", "demo.sub.Tag", "other.Marker"), supportedNames("*"));
        assertEquals(List.of("other.Marker"), supportedNames("some.module/other.Marker"));
        assertEquals(List.of(), supportedNames("demo.Mark", "dem.*"));
    }

    @Test
    void processorWithoutSupportedAnnotationsSitsOutTheRound() {
        final var participant = participant(ProbeProcessor.supporting("demo.Marker"));

        assertFalse(participant.takesPartIn(ROUND, Set.of()));
        assertTrue(participant.takesPartIn(ROUND, ANNOTATIONS));
    }

    @Test
    void processorSupportingAllAnnotationsTakesPartInEveryRound() {
        final var participant = participant(ProbeProcessor.supporting("*"));

        assertTrue(participant.takesPartIn(ROUND, Set.of()));
    }

    @Test
    void onlyProcessorsCalledBeforeTakePartInTheLastRoundAndAllLaterOnes() {
        final var processor = ProbeProcessor.supporting("demo.Marker");
        final var participant = participant(processor);
        assertFalse(participant.takesPartIn(LAST_ROUND, Set.of()));

        participant.process(Set.of(), ROUND);

        assertTrue(participant.takesPartIn(ROUND, Set.of()));
        assertTrue(participant.takesPartIn(LAST_ROUND, Set.of()));
        assertEquals(1, processor.rounds().size());
    }

    @Test
    void participantWrapsItsProcessor() {
        final var processor = ProbeProcessor.supporting("*");

        assertSame(processor, participant(processor).processor());
    }

    @Test
    void processReportsWhetherTheProcessorClaimedItsAnnotations() {
        final var claiming = participant(ProbeProcessor.supporting("*").claiming());
        final var sharing = participant(ProbeProcessor.supporting("*"));

        assertTrue(claiming.process(Set.of(), ROUND));
        assertFalse(sharing.process(Set.of(), ROUND));
    }

    @Test
    void processorWithoutDeclarationIsNotIncremental() {
        assertEquals(
                IncrementalCategory.NON_INCREMENTAL,
                participant(ProbeProcessor.supporting("*")).incrementalCategory());
    }

    @Test
    void dynamicProcessorIsAskedForItsCategoryOnlyOnce() {
        final var processor = ProbeProcessor.supporting("*").withOptions(IncrementalDeclarations.DYNAMICALLY_ISOLATING);
        final var declarations = IncrementalDeclarations.parse(List.of(ProbeProcessor.class.getName() + ",dynamic"));
        final var participant = new ProcessorParticipant(processor, declarations);

        assertEquals(IncrementalCategory.ISOLATING, participant.incrementalCategory());
        assertEquals(IncrementalCategory.ISOLATING, participant.incrementalCategory());
        assertEquals(1, processor.supportedOptionsRequests());
    }

    private static ProcessorParticipant participant(Processor processor) {
        return new ProcessorParticipant(processor, IncrementalDeclarations.none());
    }

    private static List<String> supportedNames(String... supportedTypes) {
        final var participant = participant(ProbeProcessor.supporting(supportedTypes));
        return participant.supportedAmong(ANNOTATIONS).stream()
                .map(type -> type.getQualifiedName().toString())
                .toList();
    }

    private static Set<TypeElement> annotationTypes(String... names) {
        final var types = new LinkedHashSet<TypeElement>();
        for (var name : names) {
            types.add(new UnresolvedTypeElement(name));
        }
        return types;
    }

    private record StubRound(boolean processingOver) implements RoundEnvironment {

        @Override
        public boolean errorRaised() {
            return false;
        }

        @Override
        public Set<? extends Element> getRootElements() {
            return Set.of();
        }

        @Override
        public Set<? extends Element> getElementsAnnotatedWith(TypeElement annotation) {
            return Set.of();
        }

        @Override
        public Set<? extends Element> getElementsAnnotatedWith(Class<? extends Annotation> annotation) {
            return Set.of();
        }
    }
}
