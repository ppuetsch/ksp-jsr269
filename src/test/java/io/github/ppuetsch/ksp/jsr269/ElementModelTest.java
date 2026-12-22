package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.ppuetsch.ksp.jsr269.probe.Measures;
import io.github.ppuetsch.ksp.jsr269.probe.Tag;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Function;
import javax.annotation.processing.ProcessingEnvironment;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.ModuleElement;
import javax.lang.model.element.PackageElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.TypeParameterElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.util.SimpleAnnotationValueVisitor14;
import javax.lang.model.util.SimpleElementVisitor14;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Packages, the module, type parameters and annotation values, as {@code javac} presents them: processors walk
 * them with visitors and compare them with {@code equals}.
 */
class ElementModelTest {

    private static final String SOURCES = """
			package demo

			import io.github.ppuetsch.ksp.jsr269.probe.Measures
			import io.github.ppuetsch.ksp.jsr269.probe.Tag
			import kotlin.reflect.KClass

			class Box<T : Comparable<T>>(val content: T) {
				fun <R> map(transform: (T) -> R): Box<*> = TODO()
			}

			class Holder<E>

			class Outer {
				class Inner
			}

			@Deprecated("use Box")
			class Old

			annotation class Everything(
				val text: String,
				val flag: Boolean,
				val number: Int,
				val big: Long,
				val small: Short,
				val tiny: Byte,
				val letter: Char,
				val ratio: Float,
				val precise: Double,
				val type: KClass<*>,
				val unit: java.util.concurrent.TimeUnit,
				val tag: Tag,
				val names: Array<String>,
			)

			@Everything(
				text = "a",
				flag = true,
				number = 1,
				big = 2L,
				small = 3,
				tiny = 4,
				letter = 'c',
				ratio = 1.5f,
				precise = 2.5,
				type = String::class,
				unit = java.util.concurrent.TimeUnit.SECONDS,
				tag = Tag("t"),
				names = ["x", "y"],
			)
			@Measures(small = 3, tiny = 4, ratio = 1.5f, precise = 2.5, letter = 'c', flag = true)
			@Tag("only")
			class Annotated
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void packagesAreNamedAndEqualByName() {
        final var answers = inspect(environment -> {
            final var elements = environment.getElementUtils();
            final var demo = elements.getPackageOf(elements.getTypeElement("demo.Box"));
            final var unnamed = elements.getPackageElement("");
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("simple name", demo.getSimpleName().toString());
            answer.put("unnamed", demo.isUnnamed() + " " + unnamed.isUnnamed());
            answer.put("equal", demo.equals(elements.getPackageElement("demo")));
            answer.put(
                    "same hash",
                    demo.hashCode() == elements.getPackageElement("demo").hashCode());
            answer.put("type", demo.asType().getKind());
            answer.put("modifiers", demo.getModifiers());
            answer.put("visited", demo.accept(new Visited(), null));
            return answer;
        });

        assertEquals(
                Map.of(
                        "simple name",
                        "demo",
                        "unnamed",
                        "false true",
                        "equal",
                        true,
                        "same hash",
                        true,
                        "type",
                        javax.lang.model.type.TypeKind.PACKAGE,
                        "modifiers",
                        java.util.Set.of(),
                        "visited",
                        "package demo"),
                answers);
    }

    @Test
    void everythingIsInTheUnnamedModule() {
        final var answers = inspect(environment -> {
            final var elements = environment.getElementUtils();
            final ModuleElement module = elements.getModuleOf(elements.getTypeElement("demo.Box"));
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("unnamed", module.isUnnamed() + " " + module.isOpen());
            answer.put("names", "[" + module.getSimpleName() + "][" + module.getQualifiedName() + "]");
            answer.put("directives", module.getDirectives().size());
            answer.put("kind", module.getKind() + " " + module.asType().getKind());
            answer.put("equal", module.equals(elements.getModuleElement("")) && module.hashCode() == 0);
            answer.put("all", elements.getAllModuleElements().size());
            answer.put("visited", module.accept(new Visited(), null));
            return answer;
        });

        assertEquals(
                Map.of(
                        "unnamed", "true true",
                        "names", "[][]",
                        "directives", 0,
                        "kind", "MODULE MODULE",
                        "equal", true,
                        "all", 1,
                        "visited", "module unnamed module"),
                answers);
    }

    @Test
    void typeParametersBelongToTheirGenericElement() {
        final var answers = inspect(environment -> {
            final var elements = environment.getElementUtils();
            final var box = elements.getTypeElement("demo.Box");
            final TypeParameterElement parameter = box.getTypeParameters().get(0);
            final var variable = (TypeVariable) parameter.asType();
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("generic element", parameter.getGenericElement().equals(box));
            answer.put("enclosing element", parameter.getEnclosingElement().equals(box));
            answer.put("bounds", parameter.getBounds().toString());
            answer.put(
                    "unbounded",
                    elements.getTypeElement("demo.Holder")
                            .getTypeParameters()
                            .get(0)
                            .getBounds()
                            .toString());
            answer.put("kind", parameter.getKind() + " " + parameter.getModifiers() + parameter.getEnclosedElements());
            answer.put("equal", parameter.equals(box.getTypeParameters().get(0)));
            answer.put("visited", parameter.accept(new Visited(), null));
            answer.put(
                    "variable",
                    variable.getUpperBound() + " " + variable.getLowerBound().getKind());
            answer.put(
                    "variable element",
                    variable.asElement().equals(parameter)
                            && environment.getTypeUtils().isSameType(variable, parameter.asType())
                            && variable.hashCode() == parameter.asType().hashCode());
            return answer;
        });

        assertEquals(
                Map.of(
                        "generic element", true,
                        "enclosing element", true,
                        "bounds", "[java.lang.Comparable<? super T>]",
                        "unbounded", "[java.lang.Object]",
                        "kind", "TYPE_PARAMETER [][]",
                        "equal", true,
                        "visited", "type parameter T",
                        "variable", "java.lang.Comparable<? super T> NULL",
                        "variable element", true),
                answers);
    }

    @Test
    void methodsShowTheirSignature() {
        final var answers = inspect(environment -> {
            final var elements = environment.getElementUtils();
            final var box = elements.getTypeElement("demo.Box");
            final var map = members(box, ExecutableElement.class).stream()
                    .filter(method -> method.getSimpleName().contentEquals("map"))
                    .findFirst()
                    .orElseThrow();
            final var constructor = members(box, ExecutableElement.class).stream()
                    .filter(method -> method.getSimpleName().contentEquals("<init>"))
                    .findFirst()
                    .orElseThrow();
            final var type = (ExecutableType) map.asType();
            final var parameter = map.getParameters().get(0);
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("method", map.toString());
            answer.put("constructor", constructor.toString());
            answer.put("type", type.toString());
            answer.put("type variables", type.getTypeVariables().toString());
            answer.put(
                    "receiver",
                    map.getReceiverType().getKind() + " "
                            + type.getReceiverType().getKind());
            answer.put("visited", map.accept(new Visited(), null) + ", " + parameter.accept(new Visited(), null));
            answer.put("parameter equal", parameter.equals(map.getParameters().get(0)));
            return answer;
        });

        assertEquals(
                Map.of(
                        "method", "<R>map(kotlin.jvm.functions.Function1<? super T,? extends R>)",
                        "constructor", "Box(T)",
                        "type", "<R>(kotlin.jvm.functions.Function1<? super T,? extends R>)demo.Box<?>",
                        "type variables", "[R]",
                        "receiver", "NONE NONE",
                        "visited", "executable map, variable transform",
                        "parameter equal", true),
                answers);
    }

    @Test
    void namesAndDeprecationAsInJavac() {
        final var answers = inspect(environment -> {
            final var elements = environment.getElementUtils();
            final var answer = new LinkedHashMap<String, Object>();
            answer.put(
                    "binary name",
                    elements.getBinaryName(elements.getTypeElement("demo.Outer.Inner"))
                            .toString());
            answer.put(
                    "top level binary name",
                    elements.getBinaryName(elements.getTypeElement("demo.Outer"))
                            .toString());
            answer.put("deprecated", elements.isDeprecated(elements.getTypeElement("demo.Old")));
            answer.put("not deprecated", elements.isDeprecated(elements.getTypeElement("demo.Outer")));
            return answer;
        });

        assertEquals(
                Map.of(
                        "binary name",
                        "demo.Outer$Inner",
                        "top level binary name",
                        "demo.Outer",
                        "deprecated",
                        true,
                        "not deprecated",
                        false),
                answers);
    }

    @Test
    void annotationValueVisitorsSeeEveryKind() {
        final var answers = inspect(environment -> {
            final var annotated = environment.getElementUtils().getTypeElement("demo.Annotated");
            final var everything = annotated.getAnnotationMirrors().stream()
                    .filter(mirror -> mirror.getAnnotationType().toString().equals("demo.Everything"))
                    .findFirst()
                    .orElseThrow();
            final var answer = new LinkedHashMap<String, Object>();
            everything
                    .getElementValues()
                    .forEach((member, value) -> answer.put(
                            member.getSimpleName().toString(), value.accept(new ValueKind(), null) + " " + value));
            return answer;
        });

        final var expected = new LinkedHashMap<String, Object>();
        expected.put("text", "String \"a\"");
        expected.put("flag", "boolean true");
        expected.put("number", "int 1");
        expected.put("big", "long 2L");
        expected.put("small", "short 3");
        expected.put("tiny", "byte (byte)0x04");
        expected.put("letter", "char 'c'");
        expected.put("ratio", "float 1.5f");
        expected.put("precise", "double 2.5");
        expected.put("type", "type java.lang.String.class");
        expected.put("unit", "enum constant java.util.concurrent.TimeUnit.SECONDS");
        expected.put("tag", "annotation @io.github.ppuetsch.ksp.jsr269.probe.Tag(\"t\")");
        expected.put("names", "array {\"x\", \"y\"}");
        assertEquals(expected, answers);
    }

    @Test
    void annotationProxiesConvertKotlinNumbersToTheMemberType() {
        final var answers = inspect(environment -> {
            final var annotated = environment.getElementUtils().getTypeElement("demo.Annotated");
            final var measures = annotated.getAnnotation(Measures.class);
            final var tags = annotated.getAnnotationsByType(Tag.class);
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("numbers", List.of(measures.small(), measures.tiny(), measures.ratio(), measures.precise()));
            answer.put("letter and flag", measures.letter() + " " + measures.flag());
            answer.put("tags", Arrays.stream(tags).map(Tag::value).toList());
            answer.put("equal to another type", measures.equals(tags[0]));
            answer.put("text", tags[0].toString());
            return answer;
        });

        assertEquals(
                Map.of(
                        "numbers",
                        List.of((short) 3, (byte) 4, 1.5f, 2.5),
                        "letter and flag",
                        "c true",
                        "tags",
                        List.of("only"),
                        "equal to another type",
                        false,
                        "text",
                        "@io.github.ppuetsch.ksp.jsr269.probe.Tag(\"only\")"),
                answers);
    }

    private static final class Visited extends SimpleElementVisitor14<String, Void> {

        @Override
        protected String defaultAction(Element element, Void unused) {
            return "other " + element;
        }

        @Override
        public String visitPackage(PackageElement element, Void unused) {
            return "package " + element.getQualifiedName();
        }

        @Override
        public String visitModule(ModuleElement element, Void unused) {
            return "module " + element;
        }

        @Override
        public String visitTypeParameter(TypeParameterElement element, Void unused) {
            return "type parameter " + element.getSimpleName();
        }

        @Override
        public String visitExecutable(ExecutableElement element, Void unused) {
            return "executable " + element.getSimpleName();
        }

        @Override
        public String visitVariable(VariableElement element, Void unused) {
            return "variable " + element.getSimpleName();
        }
    }

    private static final class ValueKind extends SimpleAnnotationValueVisitor14<String, Void> {

        @Override
        protected String defaultAction(Object value, Void unused) {
            return "unknown";
        }

        @Override
        public String visitString(String value, Void unused) {
            return "String";
        }

        @Override
        public String visitBoolean(boolean value, Void unused) {
            return "boolean";
        }

        @Override
        public String visitInt(int value, Void unused) {
            return "int";
        }

        @Override
        public String visitLong(long value, Void unused) {
            return "long";
        }

        @Override
        public String visitShort(short value, Void unused) {
            return "short";
        }

        @Override
        public String visitByte(byte value, Void unused) {
            return "byte";
        }

        @Override
        public String visitChar(char value, Void unused) {
            return "char";
        }

        @Override
        public String visitFloat(float value, Void unused) {
            return "float";
        }

        @Override
        public String visitDouble(double value, Void unused) {
            return "double";
        }

        @Override
        public String visitType(TypeMirror value, Void unused) {
            return "type";
        }

        @Override
        public String visitEnumConstant(VariableElement value, Void unused) {
            return "enum constant";
        }

        @Override
        public String visitAnnotation(AnnotationMirror value, Void unused) {
            return "annotation";
        }

        @Override
        public String visitArray(List<? extends AnnotationValue> values, Void unused) {
            return "array";
        }
    }

    private static <T extends Element> List<T> members(TypeElement type, Class<T> kind) {
        return type.getEnclosedElements().stream()
                .filter(kind::isInstance)
                .map(kind::cast)
                .toList();
    }

    /**
     * Elements are only valid during a round, so the question is asked inside the first one.
     */
    private Map<String, Object> inspect(Function<ProcessingEnvironment, Map<String, Object>> question) {
        final var answer = new AtomicReference<Map<String, Object>>();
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
}
