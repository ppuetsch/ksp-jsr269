package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.ppuetsch.ksp.jsr269.probe.Settings;
import io.github.ppuetsch.ksp.jsr269.probe.Tag;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.MirroredTypeException;
import javax.lang.model.type.MirroredTypesException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The parts of the element API processors use besides annotation mirrors and types.
 */
class ElementApiTest {

    private static final String SOURCES = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Settings
			import io.github.ppuetsch.ksp.jsr269.probe.Tag

			@Settings(
				name = "custom",
				count = 3,
				size = 5,
				level = Settings.Level.HIGH,
				aliases = ["a", "b"],
				numbers = [1, 2],
				type = String::class,
				types = [List::class],
				tag = Tag("nested"),
			)
			class Configured

			@Settings
			class Defaults

			@Tag("one")
			@Tag("two")
			class Tagged

			/**
			 * Explains the class.
			 */
			class Documented {
				@Throws(java.io.IOException::class)
				fun read() {}
			}

			fun interface Action {
				fun act()
			}

			interface TwoActions {
				fun first()
				fun second()
			}
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void annotationInstancesCarryTheValuesFromTheSource() {
        final var settings = inspect(
                environment -> typeElement(environment, "demo.Configured").getAnnotation(Settings.class));

        assertAll(
                () -> assertEquals("custom", settings.name()),
                () -> assertEquals(3, settings.count()),
                () -> assertEquals(5L, settings.size()),
                () -> assertEquals(Settings.Level.HIGH, settings.level()),
                () -> assertArrayEquals(new String[] {"a", "b"}, settings.aliases()),
                () -> assertArrayEquals(new int[] {1, 2}, settings.numbers()),
                () -> assertEquals("nested", settings.tag().value()),
                () -> assertEquals(Settings.class, settings.annotationType()));
    }

    @Test
    void classMembersAreOnlyAvailableAsMirrors() {
        final var settings = inspect(
                environment -> typeElement(environment, "demo.Configured").getAnnotation(Settings.class));

        final var type = assertThrows(MirroredTypeException.class, settings::type);
        final var types = assertThrows(MirroredTypesException.class, settings::types);

        assertEquals("java.lang.String", type.getTypeMirror().toString());
        assertEquals("[java.util.List]", types.getTypeMirrors().toString());
    }

    @Test
    void membersMissingInTheSourceHaveTheirDefaults() {
        final var settings =
                inspect(environment -> typeElement(environment, "demo.Defaults").getAnnotation(Settings.class));

        assertEquals("unnamed", settings.name());
        assertEquals(Settings.Level.LOW, settings.level());
        assertEquals("default", settings.tag().value());
    }

    @Test
    void annotationInstancesAreEqualByValue() {
        final var configured = inspect(environment -> List.of(
                typeElement(environment, "demo.Configured").getAnnotation(Settings.class),
                typeElement(environment, "demo.Configured").getAnnotation(Settings.class),
                typeElement(environment, "demo.Defaults").getAnnotation(Settings.class)));

        assertEquals(configured.get(0), configured.get(1));
        assertEquals(configured.get(0).hashCode(), configured.get(1).hashCode());
        assertNotEquals(configured.get(0), configured.get(2));
    }

    @Test
    void repeatedAnnotationsAreFoundByType() {
        final var tags =
                inspect(environment -> typeElement(environment, "demo.Tagged").getAnnotationsByType(Tag.class));

        assertEquals(List.of("one", "two"), Arrays.stream(tags).map(Tag::value).toList());
    }

    @Test
    void docCommentsComeFromKDoc() {
        final var comment = inspect(environment ->
                environment.getElementUtils().getDocComment(typeElement(environment, "demo.Documented")));

        assertEquals("Explains the class.", comment.strip());
    }

    @Test
    void checkedExceptionsComeFromThrowsAnnotations() {
        final var thrown = inspect(environment -> method(typeElement(environment, "demo.Documented"), "read")
                .getThrownTypes()
                .toString());

        assertEquals("[java.io.IOException]", thrown);
    }

    @Test
    void functionalInterfacesHaveExactlyOneAbstractMethod() {
        final var answers = inspect(environment -> List.of(
                environment.getElementUtils().isFunctionalInterface(typeElement(environment, "demo.Action")),
                environment.getElementUtils().isFunctionalInterface(typeElement(environment, "demo.TwoActions")),
                environment.getElementUtils().isFunctionalInterface(typeElement(environment, "demo.Documented"))));

        assertTrue(answers.get(0));
        assertFalse(answers.get(1));
        assertFalse(answers.get(2));
    }

    /**
     * Elements are only valid during a round, so the question is asked inside the first one.
     */
    private <T> T inspect(Function<ProcessingEnvironment, T> question) {
        final var answer = new java.util.concurrent.atomic.AtomicReference<T>();
        final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            if (answer.get() == null && !round.processingOver()) {
                answer.set(question.apply(environment));
            }
        });
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Sources.kt", SOURCES)
                .runProcessors(processor);
        assertEquals(List.of(), result.errors());
        return answer.get();
    }

    private static TypeElement typeElement(ProcessingEnvironment environment, String name) {
        return environment.getElementUtils().getTypeElement(name);
    }

    private static ExecutableElement method(TypeElement type, String name) {
        return type.getEnclosedElements().stream()
                .filter(ExecutableElement.class::isInstance)
                .map(ExecutableElement.class::cast)
                .filter(method -> method.getSimpleName().contentEquals(name))
                .findFirst()
                .orElseThrow();
    }
}
