package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.ProbeProcessor.qualifiedNames;
import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.ppuetsch.ksp.jsr269.probe.InheritedMarker;
import io.github.ppuetsch.ksp.jsr269.probe.Marker;
import io.github.ppuetsch.ksp.jsr269.probe.Tag;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import javax.tools.Diagnostic;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Processors are called as {@code javac} calls them: which annotations they get, in which rounds, and
 * which elements they find.
 */
class RoundSemanticsTest {

    private static final String MARKER = Marker.class.getCanonicalName();
    private static final String TAG = Tag.class.getCanonicalName();
    private static final String INHERITED_MARKER = InheritedMarker.class.getCanonicalName();

    /**
     * Kotlin adds it to the {@code String} parameter in the class file, so {@code javac} reports it, too.
     */
    private static final String NOT_NULL = "org.jetbrains.annotations.NotNull";

    /** On every Kotlin class, as on the stubs kapt hands {@code javac}. */
    private static final String KOTLIN_METADATA = "kotlin.Metadata";

    private static final String SERVICE = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Marker
			import io.github.ppuetsch.ksp.jsr269.probe.Tag

			class Service {
				@Marker
				fun run(@Tag("input") value: String) {}
			}
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void annotationsOnMembersArePresentedAndFound() {
        final var markedElements = new AtomicReference<Set<String>>();
        final var taggedElements = new AtomicReference<Set<String>>();
        final var processor = ProbeProcessor.supporting(MARKER).inspecting((round, environment) -> {
            if (!round.processingOver()) {
                markedElements.set(qualifiedNames(round.getElementsAnnotatedWith(Marker.class)));
                taggedElements.set(qualifiedNames(round.getElementsAnnotatedWith(
                        environment.getElementUtils().getTypeElement(TAG))));
            }
        });

        final var result = compile(processor);

        assertEquals(List.of(), result.errors());
        assertEquals(
                new ProbeProcessor.Round(Set.of(MARKER), Set.of("demo.Service"), false),
                processor.rounds().get(0));
        assertEquals(Set.of("run"), markedElements.get());
        assertEquals(Set.of("value"), taggedElements.get());
    }

    @Test
    void processorIsNotCalledWithoutItsAnnotations() {
        final var processor = ProbeProcessor.supporting("demo.Absent");

        compile(processor);

        assertEquals(List.of(), processor.rounds());
    }

    @Test
    void processorSupportingAllAnnotationsIsCalledInEveryRoundIncludingTheLast() {
        final var processor = ProbeProcessor.supporting("*");

        compile(processor);

        assertEquals(
                List.of(
                        new ProbeProcessor.Round(
                                Set.of(KOTLIN_METADATA, MARKER, TAG, NOT_NULL), Set.of("demo.Service"), false),
                        new ProbeProcessor.Round(Set.of(), Set.of(), true)),
                processor.rounds());
    }

    @Test
    void claimedAnnotationsAreNotPassedToLaterProcessors() {
        final var claiming = ProbeProcessor.supporting(MARKER).claiming();
        final var later = ProbeProcessor.supporting("*");

        compile(claiming, later);

        assertEquals(
                Set.of(KOTLIN_METADATA, TAG, NOT_NULL), later.rounds().get(0).annotations());
    }

    @Test
    void generatedSourcesAreProcessedInTheNextRound() {
        final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            final boolean firstRound = round.getRootElements().stream()
                    .anyMatch(root -> root.getSimpleName().contentEquals("Service"));
            if (firstRound) {
                try (var writer = environment
                        .getFiler()
                        .createSourceFile("demo.Generated")
                        .openWriter()) {
                    writer.write("package demo;\n@" + MARKER + "\npublic class Generated {}\n");
                } catch (IOException exception) {
                    throw new UncheckedIOException(exception);
                }
            }
        });

        final var result = compile(processor);

        assertEquals(List.of(), result.errors());
        assertEquals(
                new ProbeProcessor.Round(Set.of(MARKER), Set.of("demo.Generated"), false),
                processor.rounds().get(1));
    }

    @Test
    void laterRoundsKnowThatAnErrorWasRaised() {
        final var errorRaisedPerRound = new java.util.ArrayList<Boolean>();
        final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            errorRaisedPerRound.add(round.errorRaised());
            if (!round.processingOver()) {
                environment.getMessager().printMessage(Diagnostic.Kind.ERROR, "broken");
            }
        });

        compile(processor);

        assertEquals(List.of(false, true), errorRaisedPerRound);
    }

    @Test
    void inheritedClassAnnotationsCountForSubclasses() {
        final var annotated = new AtomicReference<Set<String>>();
        final var processor = ProbeProcessor.supporting(INHERITED_MARKER).inspecting((round, environment) -> {
            if (!round.processingOver()) {
                annotated.set(qualifiedNames(round.getElementsAnnotatedWith(InheritedMarker.class)));
            }
        });

        new KspCompilation(workingDirectory).source("demo/Hierarchy.kt", """
						package demo

						import io.github.ppuetsch.ksp.jsr269.probe.InheritedMarker

						@InheritedMarker
						open class Base

						class Derived : Base()
						""").runProcessors(processor);

        assertEquals(Set.of("demo.Base", "demo.Derived"), annotated.get());
    }

    private KspCompilation.Result compile(ProbeProcessor... processors) {
        return new KspCompilation(workingDirectory)
                .source("demo/Service.kt", SERVICE)
                .runProcessors(processors);
    }
}
