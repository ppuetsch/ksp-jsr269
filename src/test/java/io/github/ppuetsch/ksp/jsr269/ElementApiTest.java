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
import io.github.ppuetsch.ksp.jsr269.probe.Tags;
import io.github.ppuetsch.ksp.jsr269.probe.Unseen;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.Modifier;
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

			annotation class Option(val label: String = "none", val level: Int = 2)

			@Option(label = "set")
			class WithOption

			annotation class Renamed(@get:JvmName("lv") val level: Int = 2, val label: String = "none")

			@Renamed(level = 5)
			class WithRenamed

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

			interface Notes : jakarta.data.repository.CrudRepository<String, Long>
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

    /**
     * As {@code javac} shows them, in sources and in the class files Kotlin writes; MapStruct relies on it
     * for {@code @Mapping}.
     */
    @Test
    void repeatedAnnotationsAppearInTheirContainer() {
        final var mirrors =
                inspect(environment -> typeElement(environment, "demo.Tagged").getAnnotationMirrors().stream()
                        .filter(mirror -> !KotlinMetadataTest.isKotlinMetadata(mirror))
                        .map(Object::toString)
                        .toList());

        final var tag = Tag.class.getCanonicalName();
        assertEquals(
                List.of("@" + Tags.class.getCanonicalName() + "({@" + tag + "(\"one\"), @" + tag + "(\"two\")})"),
                mirrors);
    }

    /** As in the class file: {@code kotlin.Metadata} names all of its members this way. */
    @Test
    void annotationMembersAreNamedLikeTheirMethodsAndAnnotationsHaveNoConstructor() {
        final var answers = inspect(environment -> {
            final var renamed = typeElement(environment, "demo.Renamed");
            final var usage = typeElement(environment, "demo.WithRenamed").getAnnotationMirrors().stream()
                    .filter(mirror -> mirror.getAnnotationType().asElement().equals(renamed))
                    .findFirst()
                    .orElseThrow();
            return List.of(
                    renamed.getEnclosedElements().toString(),
                    usage.getElementValues().toString(),
                    method(renamed, "lv").getDefaultValue().toString());
        });

        assertEquals(List.of("[lv(), label()]", "{lv()=5}", "2"), answers);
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
     * KSP finds some JDK classes only under the Kotlin class they are mapped to; MapStruct, for example,
     * looks up {@code java.lang.Iterable} by name.
     */
    @Test
    void jdkClassesMappedToKotlinAreFoundByTheirJavaName() {
        final var javaNames = List.of(
                "java.lang.Iterable",
                "java.util.Collection",
                "java.util.Map",
                "java.util.List",
                "java.lang.Object",
                "java.lang.String",
                "java.util.stream.Stream");

        final var foundNames = inspect(environment -> javaNames.stream()
                .map(name -> environment.getElementUtils().getTypeElement(name))
                .map(type ->
                        type == null ? "not found" : type.getQualifiedName().toString())
                .toList());

        assertEquals(javaNames, foundNames);
    }

    @Test
    void typesAndPackagesAreFoundInTheModuleOfAnyElement() {
        final var found = inspect(environment -> {
            final var elements = environment.getElementUtils();
            final var module = elements.getModuleOf(typeElement(environment, "demo.Documented"));
            return List.of(
                    String.valueOf(elements.getTypeElement(module, "java.lang.Iterable")),
                    String.valueOf(elements.getTypeElement(module, "demo.Documented")),
                    String.valueOf(elements.getPackageElement(module, "demo")));
        });

        assertEquals(List.of("java.lang.Iterable", "demo.Documented", "demo"), found);
    }

    /**
     * Hibernate Processor, for example, leaves out the null check of an inherited {@code deleteById(@Nonnull K)}
     * when it does not see the annotation.
     */
    @Test
    void parametersOfLibraryMethodsCarryTheirAnnotations() {
        final var annotations = inspect(environment -> {
            final var repository = typeElement(environment, "jakarta.data.repository.BasicRepository");
            return method(repository, "deleteById").getParameters().get(0).getAnnotationMirrors().stream()
                    .map(mirror -> mirror.getAnnotationType().toString())
                    .toList();
        });

        assertEquals(List.of("jakarta.data.repository.By", "jakarta.annotation.Nonnull"), annotations);
    }

    /**
     * Hibernate Processor implements a repository only if every inherited method is either default or one it can
     * implement: Quarkus' {@code RecordRepository} inherits {@code insert} as a default method from a class file.
     */
    @Test
    void defaultMethodsOfLibraryInterfacesAreDefault() {
        final var reversed = inspect(environment -> {
            final var comparator = typeElement(environment, "java.util.Comparator");
            final var method = method(comparator, "reversed");
            return List.of(method.isDefault(), method.getModifiers().contains(Modifier.DEFAULT));
        });

        assertEquals(List.of(true, true), reversed);
    }

    @Test
    void inheritedParametersOfLibraryMethodsCarryTheirAnnotations() {
        final var annotations = inspect(environment -> {
            final var notes = typeElement(environment, "demo.Notes");
            final var deleteById = environment.getElementUtils().getAllMembers(notes).stream()
                    .filter(member -> member.getSimpleName().contentEquals("deleteById"))
                    .map(ExecutableElement.class::cast)
                    .findFirst()
                    .orElseThrow();
            return deleteById.getParameters().get(0).getAnnotationMirrors().stream()
                    .map(mirror -> mirror.getAnnotationType().toString())
                    .toList();
        });

        assertEquals(List.of("jakarta.data.repository.By", "jakarta.annotation.Nonnull"), annotations);
    }

    /**
     * Immutables, for example, reads the defaults of {@code @Value.Style} from the annotation type itself.
     */
    @Test
    void annotationMembersHaveTheirDefaultValues() {
        final var members = List.of("name", "count", "size", "level", "aliases", "numbers", "type", "types", "tag");

        final var defaults = inspect(environment -> {
            final var settings = typeElement(environment, Settings.class.getCanonicalName());
            return members.stream()
                    .map(member -> String.valueOf(method(settings, member).getDefaultValue()))
                    .toList();
        });

        assertEquals(
                List.of(
                        "\"unnamed\"",
                        "0",
                        "0L",
                        Settings.Level.class.getCanonicalName() + ".LOW",
                        "{}",
                        "{}",
                        "java.lang.Object.class",
                        "{}",
                        "@" + Tag.class.getCanonicalName() + "(\"default\")"),
                defaults);
    }

    @Test
    void annotationMembersNoSourceUsesHaveTheDefaultsOfTheAnnotationClass() {
        final var members =
                List.of("letter", "ratio", "primitive", "nothing", "array", "levels", "settings", "tags", "required");

        final var defaults = inspect(environment -> {
            final var unseen = typeElement(environment, Unseen.Defaults.class.getCanonicalName());
            return members.stream()
                    .map(member -> String.valueOf(method(unseen, member).getDefaultValue()))
                    .toList();
        });

        final var level = Settings.Level.class.getCanonicalName();
        final var tag = Tag.class.getCanonicalName();
        assertEquals(
                List.of(
                        "'x'",
                        "0.5",
                        "int.class",
                        "void.class",
                        "java.lang.String[].class",
                        "{" + level + ".HIGH, " + level + ".LOW}",
                        "@" + Settings.class.getCanonicalName() + "(count=1)",
                        "{@" + tag + "(\"first\"), @" + tag + "(\"second\")}",
                        "null"),
                defaults);
    }

    /**
     * {@code javac} distinguishes the members of a nested default annotation that differ from their own
     * defaults; reflection only tells which values equal them.
     */
    @Test
    void annotationsInDefaultsListTheMembersThatDifferFromTheirDefaults() {
        final var memberCounts = inspect(environment -> {
            final var unseen = typeElement(environment, Unseen.Defaults.class.getCanonicalName());
            final var settings = (AnnotationMirror)
                    method(unseen, "settings").getDefaultValue().getValue();
            final var withDefaults = environment.getElementUtils().getElementValuesWithDefaults(settings);
            return List.of(settings.getElementValues().size(), withDefaults.size());
        });

        assertEquals(List.of(1, 9), memberCounts);
    }

    @Test
    void methodsOutsideAnnotationsHaveNoDefaultValue() {
        final var defaultValue = inspect(environment -> String.valueOf(
                method(typeElement(environment, "demo.Documented"), "read").getDefaultValue()));

        assertEquals("null", defaultValue);
    }

    /**
     * MapStruct, for example, reads the defaults of {@code @Mapper} from the annotation type after finding
     * the annotation on a mapper; the annotation class is not on the processor class path then.
     */
    @Test
    void annotationMembersHaveTheDefaultsOfAUsageSeenBefore() {
        final var defaults = inspect(environment -> {
            final var optionType = typeElement(environment, "demo.WithOption").getAnnotationMirrors().stream()
                    .map(mirror -> (TypeElement) mirror.getAnnotationType().asElement())
                    .filter(type -> type.getQualifiedName().contentEquals("demo.Option"))
                    .findFirst()
                    .orElseThrow();
            return List.of(
                    String.valueOf(method(optionType, "label").getDefaultValue()),
                    String.valueOf(method(optionType, "level").getDefaultValue()));
        });

        assertEquals(List.of("\"none\"", "2"), defaults);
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
