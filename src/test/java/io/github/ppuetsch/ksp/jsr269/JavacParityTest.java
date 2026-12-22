package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import io.github.ppuetsch.ksp.jsr269.probe.PassedOn;
import java.lang.annotation.Annotation;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.annotation.processing.ProcessingEnvironment;
import javax.annotation.processing.RoundEnvironment;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.IntersectionType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Asks {@code javac} and the bridge the same questions, about Java declarations and their Kotlin counterparts:
 * {@code javac} itself is the expectation, not what this project believes it answers.
 */
class JavacParityTest {

    private static final String JAVA = """
            package demo;

            import io.github.ppuetsch.ksp.jsr269.probe.PassedOn;
            import java.util.List;

            @PassedOn interface Marked {}
            class ImplementsMarked implements Marked {}
            @PassedOn class Base { Base() {} class Nested {} }
            class Derived extends Base { Derived() {} class Nested {} }
            class Unrelated { class Nested {} }

            interface Repository<T> {
                void save(T item);
                List<T> all();
                List<? extends T> some();
                void export() throws java.io.IOException;
            }
            abstract class TextRepository implements Repository<String> {
                public void save(String item) {}
                public void save(Integer number) {}
            }

            class Range<T extends Number & Comparable<? super T>> {}
            class First { <E> void add(E item) {} }
            class Second { <E> void add(E item) {} }
            """;

    private static final String KOTLIN = """
            package demo

            import io.github.ppuetsch.ksp.jsr269.probe.PassedOn

            @PassedOn interface Marked
            class ImplementsMarked : Marked
            @PassedOn open class Base { class Nested }
            class Derived : Base() { class Nested }
            class Unrelated { class Nested }

            interface Repository<T> {
                fun save(item: T)
                fun all(): MutableList<T>
                fun some(): MutableList<out T>
                @Throws(java.io.IOException::class) fun export()
            }
            abstract class TextRepository : Repository<String> {
                override fun save(item: String) {}
                fun save(number: Int?) {}
            }

            class Range<T> where T : Number, T : Comparable<T>
            class First { fun <E> add(item: E) {} }
            class Second { fun <E> add(item: E) {} }
            """;

    @TempDir
    Path workingDirectory;

    @Test
    void annotationsAreInheritedFromClassesOnly() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            for (var name : List.of("Marked", "ImplementsMarked", "Base", "Derived")) {
                final var type = type(environment, name);
                answers.put(name + " all mirrors", isPassedOn(environment, type));
                answers.put(name + " getAnnotation", type.getAnnotation(PassedOn.class) != null);
                answers.put(name + " by type", type.getAnnotationsByType(PassedOn.class).length);
            }
            answers.put("annotated", new TreeSet<>(names(round.getElementsAnnotatedWith(PassedOn.class))));
        });
    }

    @Test
    void aMethodOverridesOnlyWithTheSameParameters() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            final var elements = environment.getElementUtils();
            final var repository = type(environment, "TextRepository");
            final var inherited = method(environment, "Repository", "save");
            for (var method : methods(repository, "save")) {
                answers.put(method + " overrides", elements.overrides(method, inherited, repository));
            }
            answers.put(
                    "constructor overrides",
                    elements.overrides(
                            method(environment, "Derived", "<init>"),
                            method(environment, "Base", "<init>"),
                            type(environment, "Derived")));
            answers.put("members", demoMembers(environment, "TextRepository"));
        });
    }

    @Test
    void interfacesHaveThePublicMembersOfObject() {
        assertAnsweredAsByJavac((round, environment, answers) -> answers.put(
                "members",
                new TreeSet<>(environment.getElementUtils().getAllMembers(type(environment, "Marked")).stream()
                        .map(member -> member.getSimpleName().toString())
                        .toList())));
    }

    @Test
    void onlyMembersOfASubclassHide() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            final var elements = environment.getElementUtils();
            final var hidden = type(environment, "Base.Nested");
            answers.put("subclass", elements.hides(type(environment, "Derived.Nested"), hidden));
            answers.put("superclass", elements.hides(hidden, type(environment, "Derived.Nested")));
            answers.put("unrelated", elements.hides(type(environment, "Unrelated.Nested"), hidden));
        });
    }

    @Test
    void membersOfWildcardAndRawTypes() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            final var types = environment.getTypeUtils();
            final var repository = type(environment, "Repository");
            final var number = environment.getElementUtils().getTypeElement("java.lang.Number");
            final var parameterizations = Map.<String, DeclaredType>of(
                    "extends", types.getDeclaredType(repository, types.getWildcardType(number.asType(), null)),
                    "unbounded", types.getDeclaredType(repository, types.getWildcardType(null, null)),
                    "number", types.getDeclaredType(repository, number.asType()),
                    "raw", types.getDeclaredType(repository));
            parameterizations.forEach((label, parameterization) -> {
                for (var name : List.of("all", "some")) {
                    final var member = method(environment, "Repository", name);
                    answers.put(
                            label + " " + name,
                            types.asMemberOf(parameterization, member).toString());
                }
            });
            final var arrayList = environment.getElementUtils().getTypeElement("java.util.ArrayList");
            answers.put(
                    "raw supertypes", new TreeSet<>(texts(types.directSupertypes(types.getDeclaredType(arrayList)))));
        });
    }

    @Test
    void executableTypesHaveTheThrownTypes() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            final var export = method(environment, "Repository", "export");
            final var repository =
                    (DeclaredType) type(environment, "TextRepository").asType();
            answers.put("declared", texts(((ExecutableType) export.asType()).getThrownTypes()));
            answers.put(
                    "as member",
                    texts(((ExecutableType) environment.getTypeUtils().asMemberOf(repository, export))
                            .getThrownTypes()));
        });
    }

    @Test
    void severalBoundsAreAnIntersection() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            final var types = environment.getTypeUtils();
            final var elements = environment.getElementUtils();
            final var variable = (TypeVariable)
                    type(environment, "Range").getTypeParameters().get(0).asType();
            final var bound = variable.getUpperBound();
            answers.put("bound", bound.getKind() + " " + bound);
            answers.put("bounds", texts(((IntersectionType) bound).getBounds()));
            answers.put("supertypes", texts(types.directSupertypes(variable)));
            answers.put("erasure", types.erasure(variable).toString());
            for (var name : List.of("java.lang.Number", "java.lang.Comparable", "java.lang.String")) {
                final var supertype =
                        types.erasure(elements.getTypeElement(name).asType());
                answers.put("subtype of " + name, types.isSubtype(variable, supertype));
            }
        });
    }

    @Test
    void typeVariablesOfDifferentMethodsDiffer() {
        assertAnsweredAsByJavac((round, environment, answers) -> {
            final var types = environment.getTypeUtils();
            final var list = environment.getElementUtils().getTypeElement("java.util.List");
            final var first = method(environment, "First", "add");
            final var firstVariable = first.getTypeParameters().get(0).asType();
            final var secondVariable = method(environment, "Second", "add")
                    .getTypeParameters()
                    .get(0)
                    .asType();
            answers.put("different methods", types.isSameType(firstVariable, secondVariable));
            answers.put(
                    "own parameter",
                    types.isSameType(firstVariable, first.getParameters().get(0).asType()));
            answers.put(
                    "as arguments",
                    types.isSameType(
                            types.getDeclaredType(list, firstVariable), types.getDeclaredType(list, secondVariable)));
        });
    }

    @Test
    void constantsAreJavaSource() {
        final var constants = List.<Object>of(
                "line\nbreak, tab\t, \"quoted\", back\\slash, umlaut \u00e4",
                'c',
                '\'',
                '\n',
                1,
                2L,
                1.5f,
                2.5,
                true,
                (byte) 7,
                (byte) -1,
                Float.NaN,
                Float.NEGATIVE_INFINITY,
                Double.NaN,
                Double.POSITIVE_INFINITY);
        assertAnsweredAsByJavac((round, environment, answers) -> {
            for (int index = 0; index < constants.size(); index++) {
                answers.put(
                        "constant " + index, environment.getElementUtils().getConstantExpression(constants.get(index)));
            }
        });
    }

    @FunctionalInterface
    private interface Questions {
        void ask(RoundEnvironment round, ProcessingEnvironment environment, Map<String, Object> answers);
    }

    private void assertAnsweredAsByJavac(Questions questions) {
        final var expected = new TreeMap<String, Object>();
        JavacCompilation.runProcessor(JAVA, asking(questions, expected));
        final var actual = new TreeMap<String, Object>();
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Sources.kt", KOTLIN)
                .runProcessors(asking(questions, actual));

        assertEquals(List.of(), result.errors());
        assertFalse(expected.isEmpty());
        assertEquals(expected, actual);
    }

    private static ProbeProcessor asking(Questions questions, Map<String, Object> answers) {
        return ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            if (!round.processingOver()) {
                questions.ask(round, environment, answers);
            }
        });
    }

    private static TypeElement type(ProcessingEnvironment environment, String name) {
        return environment.getElementUtils().getTypeElement("demo." + name);
    }

    private static ExecutableElement method(ProcessingEnvironment environment, String type, String name) {
        return methods(type(environment, type), name).get(0);
    }

    private static List<ExecutableElement> methods(TypeElement type, String name) {
        return type.getEnclosedElements().stream()
                .filter(ExecutableElement.class::isInstance)
                .map(ExecutableElement.class::cast)
                .filter(method -> method.getSimpleName().contentEquals(name))
                .toList();
    }

    private static Set<String> demoMembers(ProcessingEnvironment environment, String type) {
        final var members = new TreeSet<String>();
        for (var member : environment.getElementUtils().getAllMembers(type(environment, type))) {
            if (member.getEnclosingElement().toString().startsWith("demo.")) {
                members.add(member.toString());
            }
        }
        return members;
    }

    private static boolean isPassedOn(ProcessingEnvironment environment, TypeElement type) {
        final Class<? extends Annotation> annotation = PassedOn.class;
        return environment.getElementUtils().getAllAnnotationMirrors(type).stream()
                .anyMatch(mirror -> mirror.getAnnotationType().toString().equals(annotation.getCanonicalName()));
    }

    private static List<String> names(Iterable<? extends Element> elements) {
        final var names = new java.util.ArrayList<String>();
        elements.forEach(element -> names.add(element.toString()));
        return names;
    }

    private static List<String> texts(List<? extends TypeMirror> types) {
        return types.stream().map(TypeMirror::toString).toList();
    }
}
