package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import kotlin.KotlinVersion;
import kotlin.Metadata;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Classes compiled from Kotlin carry {@code kotlin.Metadata}, as kapt's stubs and the class files do; processors tell
 * Kotlin from Java by it.
 */
class KotlinMetadataTest {

    private static final String SOURCES = """
			package demo

			class Greeter
			""";

    private static final int KIND_CLASS = 1;

    @TempDir
    Path workingDirectory;

    static boolean isKotlinMetadata(AnnotationMirror mirror) {
        return mirror.getAnnotationType().toString().equals(KotlinMetadataAnnotation.QUALIFIED_NAME);
    }

    @Test
    void kotlinClassesCarryItBeforeTheirOwnAnnotations() {
        final var firstAnnotation = inspect(environment ->
                typeElement(environment, "demo.Greeter").getAnnotationMirrors().get(0));

        assertTrue(isKotlinMetadata(firstAnnotation));
    }

    @Test
    void itGivesTheKindAndTheMetadataVersion() {
        final var metadata =
                inspect(environment -> typeElement(environment, "demo.Greeter").getAnnotation(Metadata.class));

        final var compilerVersion = KotlinVersion.CURRENT;
        assertAll(
                () -> assertEquals(KIND_CLASS, metadata.k()),
                () -> assertArrayEquals(
                        new int[] {compilerVersion.getMajor(), compilerVersion.getMinor(), 0}, metadata.mv()),
                () -> assertArrayEquals(new String[0], metadata.d1()),
                () -> assertArrayEquals(new String[0], metadata.d2()));
    }

    @Test
    void onlyTheKindAndTheMetadataVersionAreGivenExplicitly() {
        final var explicitMembers = inspect(
                environment -> metadataOf(typeElement(environment, "demo.Greeter")).getElementValues().keySet().stream()
                        .map(member -> member.getSimpleName().toString())
                        .sorted()
                        .toList());

        assertEquals(List.of("k", "mv"), explicitMembers);
    }

    @Test
    void kotlinLibraryClassesCarryItAndJavaClassesDoNot() {
        final var carriesMetadata = inspect(environment -> List.of(
                hasMetadata(typeElement(environment, "kotlin.Pair")),
                hasMetadata(typeElement(environment, "java.lang.String"))));

        assertEquals(List.of(true, false), carriesMetadata);
    }

    @Test
    void theOptionTurnsItOff() {
        final var metadata = inspect(
                environment -> typeElement(environment, "demo.Greeter").getAnnotation(Metadata.class),
                BridgeOptions.KOTLIN_METADATA,
                "false");

        assertNull(metadata);
    }

    private static boolean hasMetadata(Element element) {
        return element.getAnnotationMirrors().stream().anyMatch(KotlinMetadataTest::isKotlinMetadata);
    }

    private static AnnotationMirror metadataOf(Element element) {
        return element.getAnnotationMirrors().stream()
                .filter(KotlinMetadataTest::isKotlinMetadata)
                .findFirst()
                .orElseThrow();
    }

    private <T> T inspect(Function<ProcessingEnvironment, T> question, String... optionKeyAndValue) {
        final var answer = new AtomicReference<T>();
        final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            if (!round.processingOver() && answer.get() == null) {
                answer.set(question.apply(environment));
            }
        });
        final var compilation = new KspCompilation(workingDirectory).source("demo/Greeter.kt", SOURCES);
        if (optionKeyAndValue.length == 2) {
            compilation.option(optionKeyAndValue[0], optionKeyAndValue[1]);
        }
        final var result = compilation.runProcessors(processor);
        assertEquals(List.of(), result.errors());
        assertFalse(result.messages().stream().anyMatch(message -> message.startsWith("EXCEPTION")));
        return answer.get();
    }

    private static javax.lang.model.element.TypeElement typeElement(ProcessingEnvironment environment, String name) {
        return environment.getElementUtils().getTypeElement(name);
    }
}
