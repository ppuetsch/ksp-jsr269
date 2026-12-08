package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.ppuetsch.ksp.jsr269.probe.Marker;
import java.io.Writer;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * After a change, KSP processes as many sources again as the processor's incremental category for Gradle
 * requires, and keeps the files generated from the others.
 */
class IncrementalProcessingTest {

    private static final String FIRST_PATH = "demo/First.kt";
    private static final String BASE_PATH = "demo/Base.kt";

    private static final String FIRST = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Marker

			@Marker
			class First
			""";

    private static final String FIRST_CHANGED = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Marker

			@Marker
			class First(val added: Int)
			""";

    private static final String SECOND = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Marker

			@Marker
			class Second
			""";

    private static final String UNMARKED = """
			package demo

			class Unmarked
			""";

    private static final String BASE = """
			package demo

			open class Base
			""";

    private static final String BASE_CHANGED = """
			package demo

			open class Base(val added: Int = 0)
			""";

    private static final String DERIVED = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Marker

			@Marker
			class Derived : Base()
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void isolatingProcessorProcessesOnlyTheChangedSourceAgain() {
        final var declarations = declaredAs("isolating");
        final var compilation = firstSecondAndUnmarked();
        compilation.runProcessors(declarations, writingOneFilePerMarkedClass());

        final var processor = writingOneFilePerMarkedClass();
        final var result = compilation.change(FIRST_PATH, FIRST_CHANGED).runProcessors(declarations, processor);

        assertEquals(List.of(), result.errors());
        assertEquals(Set.of("demo.First"), rootElementsOfFirstRound(processor));
        assertGenerated(result, "demo.FirstInfo", "demo.SecondInfo");
    }

    @Test
    void aggregatingProcessorProcessesTheSourcesOfAllItsFilesAgain() {
        final var declarations = declaredAs("aggregating");
        final var compilation = firstSecondAndUnmarked();
        compilation.runProcessors(declarations, writingOneFilePerMarkedClass());

        final var processor = writingOneFilePerMarkedClass();
        final var result = compilation.change(FIRST_PATH, FIRST_CHANGED).runProcessors(declarations, processor);

        assertEquals(Set.of("demo.First", "demo.Second"), rootElementsOfFirstRound(processor));
        assertGenerated(result, "demo.FirstInfo", "demo.SecondInfo");
    }

    @Test
    void undeclaredProcessorProcessesEverySourceAgain() {
        final var declarations = IncrementalDeclarations.none();
        final var compilation = firstSecondAndUnmarked();
        compilation.runProcessors(declarations, writingOneFilePerMarkedClass());

        final var processor = writingOneFilePerMarkedClass();
        compilation.change(FIRST_PATH, FIRST_CHANGED).runProcessors(declarations, processor);

        assertEquals(Set.of("demo.First", "demo.Second", "demo.Unmarked"), rootElementsOfFirstRound(processor));
    }

    @Test
    void dynamicProcessorIsIsolatingWhenItsOptionsSaySo() {
        final var declarations = declaredAs("dynamic");
        final var compilation = firstSecondAndUnmarked();
        compilation.runProcessors(
                declarations,
                writingOneFilePerMarkedClass().withOptions(IncrementalDeclarations.DYNAMICALLY_ISOLATING));

        final var processor = writingOneFilePerMarkedClass().withOptions(IncrementalDeclarations.DYNAMICALLY_ISOLATING);
        compilation.change(FIRST_PATH, FIRST_CHANGED).runProcessors(declarations, processor);

        assertEquals(Set.of("demo.First"), rootElementsOfFirstRound(processor));
    }

    @Test
    void fileWithoutOriginatingElementMakesEverySourceProcessedAgain() {
        final var declarations = declaredAs("isolating");
        final var compilation = firstSecondAndUnmarked();
        compilation.runProcessors(declarations, writingOneFileWithoutOriginatingElement());

        final var processor = writingOneFileWithoutOriginatingElement();
        compilation.change(FIRST_PATH, FIRST_CHANGED).runProcessors(declarations, processor);

        assertEquals(Set.of("demo.First", "demo.Second", "demo.Unmarked"), rootElementsOfFirstRound(processor));
    }

    /**
     * Hibernate Processor, for example, is isolating and still reads the mapped superclass of an entity:
     * KSP traces that the subclass's file depends on the superclass's file.
     */
    @Test
    void changedSuperclassMakesItsSubclassProcessedAgain() {
        final var declarations = declaredAs("isolating");
        final var compilation = new KspCompilation(workingDirectory)
                .incremental()
                .source(BASE_PATH, BASE)
                .source("demo/Derived.kt", DERIVED)
                .source("demo/Second.kt", SECOND);
        compilation.runProcessors(declarations, writingOneFilePerMarkedClass());

        final var processor = writingOneFilePerMarkedClass();
        compilation.change(BASE_PATH, BASE_CHANGED).runProcessors(declarations, processor);

        assertEquals(Set.of("demo.Base", "demo.Derived"), rootElementsOfFirstRound(processor));
    }

    private KspCompilation firstSecondAndUnmarked() {
        return new KspCompilation(workingDirectory)
                .incremental()
                .source(FIRST_PATH, FIRST)
                .source("demo/Second.kt", SECOND)
                .source("demo/Unmarked.kt", UNMARKED);
    }

    private static IncrementalDeclarations declaredAs(String category) {
        return IncrementalDeclarations.parse(List.of(ProbeProcessor.class.getName() + "," + category));
    }

    /**
     * Writes {@code <class>Info} for every marked class, with the class as originating element; the file
     * names the superclass, so that the processor resolves it as Hibernate Processor does.
     */
    private static ProbeProcessor writingOneFilePerMarkedClass() {
        return ProbeProcessor.supporting(Marker.class.getCanonicalName()).inspecting((round, environment) -> {
            for (var type : markedClasses(round.getElementsAnnotatedWith(Marker.class))) {
                final var infoName = type.getSimpleName() + "Info";
                final var file = environment.getFiler().createSourceFile("demo." + infoName, type);
                try (Writer writer = file.openWriter()) {
                    writer.write("package demo; /** extends " + type.getSuperclass() + " */ class " + infoName + " {}");
                }
            }
        });
    }

    private static ProbeProcessor writingOneFileWithoutOriginatingElement() {
        return ProbeProcessor.supporting(Marker.class.getCanonicalName()).inspecting((round, environment) -> {
            if (!round.getElementsAnnotatedWith(Marker.class).isEmpty()) {
                final var file = environment.getFiler().createSourceFile("demo.Index");
                try (Writer writer = file.openWriter()) {
                    writer.write("package demo; class Index {}");
                }
            }
        });
    }

    private static List<TypeElement> markedClasses(Set<? extends Element> elements) {
        return elements.stream()
                .filter(TypeElement.class::isInstance)
                .map(TypeElement.class::cast)
                .toList();
    }

    private static Set<String> rootElementsOfFirstRound(ProbeProcessor processor) {
        return processor.rounds().get(0).rootElements();
    }

    private static void assertGenerated(KspCompilation.Result result, String... qualifiedNames) {
        for (var qualifiedName : qualifiedNames) {
            final var path = qualifiedName.replace('.', '/') + ".java";
            assertTrue(result.generatedFiles().containsKey(path), path + " missing in " + result.generatedFiles());
        }
    }
}
