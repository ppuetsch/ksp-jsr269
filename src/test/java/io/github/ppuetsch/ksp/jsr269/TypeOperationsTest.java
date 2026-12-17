package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.ArrayType;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.ErrorType;
import javax.lang.model.type.ExecutableType;
import javax.lang.model.type.NoType;
import javax.lang.model.type.NullType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.type.TypeVariable;
import javax.lang.model.util.Elements;
import javax.lang.model.util.SimpleTypeVisitor14;
import javax.lang.model.util.Types;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The rest of {@link Types}, answered as {@code javac} answers: processors compare arrays, type variables and
 * wildcards when they decide whether a value can be passed on unchanged.
 */
class TypeOperationsTest {

    private static final String SOURCES = """
			package demo

			open class Animal

			class Dog : Animal()

			class Box<T : Comparable<T>>(val content: T) {
				fun get(): T = content
				fun all(): Array<T> = TODO()
				fun take(items: List<T>) {}
			}

			interface Repository<T> {
				fun <S : T> insert(entity: S): S
				fun <S : Comparable<S>> sorted(entities: List<S>): List<S>
			}

			interface Dogs : Repository<Dog>

			class Shelter {
				fun adopt(name: String, age: Int): Animal = Dog()
			}

			class Kennel {
				fun adopt(nickname: String, years: Int): Dog = Dog()
				fun adopt(nickname: String): Dog = Dog()
			}
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void arraysAreCovariantInReferenceComponentsOnly() {
        final var answers = ask((types, elements) -> {
            final var dogs = types.getArrayType(type(elements, "demo.Dog"));
            final var animals = types.getArrayType(type(elements, "demo.Animal"));
            final var ints = types.getArrayType(types.getPrimitiveType(TypeKind.INT));
            final var longs = types.getArrayType(types.getPrimitiveType(TypeKind.LONG));
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("Dog[] <: Animal[]", types.isSubtype(dogs, animals));
            answer.put("Animal[] <: Dog[]", types.isSubtype(animals, dogs));
            answer.put("int[] <: long[]", types.isSubtype(ints, longs));
            answer.put(
                    "int[] <: int[]", types.isSubtype(ints, types.getArrayType(types.getPrimitiveType(TypeKind.INT))));
            answer.put("Dog[] <: Object", types.isSubtype(dogs, type(elements, "java.lang.Object")));
            answer.put("Dog[] <: Cloneable", types.isSubtype(dogs, type(elements, "java.lang.Cloneable")));
            answer.put("Dog[] <: Serializable", types.isSubtype(dogs, type(elements, "java.io.Serializable")));
            answer.put("Dog[] <: String", types.isSubtype(dogs, type(elements, "java.lang.String")));
            answer.put("erasure(Dog[])", types.erasure(dogs).toString());
            return answer;
        });

        assertEquals(
                Map.of(
                        "Dog[] <: Animal[]", true,
                        "Animal[] <: Dog[]", false,
                        "int[] <: long[]", false,
                        "int[] <: int[]", true,
                        "Dog[] <: Object", true,
                        "Dog[] <: Cloneable", true,
                        "Dog[] <: Serializable", true,
                        "Dog[] <: String", false,
                        "erasure(Dog[])", "demo.Dog[]"),
                answers);
    }

    @Test
    void typeVariablesAreSubtypesOfTheirBounds() {
        final var answers = ask((types, elements) -> {
            final var variable = (TypeVariable) elements.getTypeElement("demo.Box")
                    .getTypeParameters()
                    .get(0)
                    .asType();
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("T <: Comparable<T>", types.isSubtype(variable, variable.getUpperBound()));
            answer.put("T <: Object", types.isSubtype(variable, type(elements, "java.lang.Object")));
            answer.put("Dog <: T", types.isSubtype(type(elements, "demo.Dog"), variable));
            answer.put("erasure(T)", types.erasure(variable).toString());
            answer.put(
                    "erasure(int)",
                    types.erasure(types.getPrimitiveType(TypeKind.INT)).toString());
            return answer;
        });

        assertEquals(
                Map.of(
                        "T <: Comparable<T>", true,
                        "T <: Object", true,
                        "Dog <: T", false,
                        "erasure(T)", "java.lang.Comparable",
                        "erasure(int)", "int"),
                answers);
    }

    @Test
    void theNullTypeIsASubtypeOfEveryReferenceType() {
        final var answers = ask((types, elements) -> {
            final var nullType = types.getNullType();
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("null <: Dog", types.isSubtype(nullType, type(elements, "demo.Dog")));
            answer.put("null <: Dog[]", types.isSubtype(nullType, types.getArrayType(type(elements, "demo.Dog"))));
            answer.put("null <: int", types.isSubtype(nullType, types.getPrimitiveType(TypeKind.INT)));
            answer.put("Dog <: int", types.isSubtype(type(elements, "demo.Dog"), types.getPrimitiveType(TypeKind.INT)));
            answer.put("kind", nullType.getKind());
            return answer;
        });

        assertEquals(
                Map.of(
                        "null <: Dog", true,
                        "null <: Dog[]", true,
                        "null <: int", false,
                        "Dog <: int", false,
                        "kind", TypeKind.NULL),
                answers);
    }

    @Test
    void charWidensToIntButNotToShort() {
        final var answers = ask((types, elements) -> {
            final var answer = new LinkedHashMap<String, Object>();
            for (var target : List.of(TypeKind.INT, TypeKind.LONG, TypeKind.SHORT)) {
                answer.put(
                        "char -> " + target,
                        types.isAssignable(types.getPrimitiveType(TypeKind.CHAR), types.getPrimitiveType(target)));
            }
            answer.put(
                    "int -> char",
                    types.isAssignable(types.getPrimitiveType(TypeKind.INT), types.getPrimitiveType(TypeKind.CHAR)));
            return answer;
        });

        assertEquals(
                Map.of("char -> INT", true, "char -> LONG", true, "char -> SHORT", false, "int -> char", false),
                answers);
    }

    @Test
    void wildcardsContainNarrowerWildcards() {
        final var answers = ask((types, elements) -> {
            final var list = elements.getTypeElement("java.util.List");
            final var dog = type(elements, "demo.Dog");
            final var animal = type(elements, "demo.Animal");
            final var extendsDog = types.getDeclaredType(list, types.getWildcardType(dog, null));
            final var extendsAnimal = types.getDeclaredType(list, types.getWildcardType(animal, null));
            final var superDog = types.getDeclaredType(list, types.getWildcardType(null, dog));
            final var superAnimal = types.getDeclaredType(list, types.getWildcardType(null, animal));
            final var unbounded = types.getDeclaredType(list, types.getWildcardType(null, null));
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("List<? extends Animal> = List<? extends Dog>", types.isAssignable(extendsDog, extendsAnimal));
            answer.put("List<? super Dog> = List<? super Animal>", types.isAssignable(superAnimal, superDog));
            answer.put("List<? super Animal> = List<? super Dog>", types.isAssignable(superDog, superAnimal));
            answer.put("List<?> = List<? extends Dog>", types.isAssignable(extendsDog, unbounded));
            answer.put("List<? extends Animal> = List<?>", types.isAssignable(unbounded, extendsAnimal));
            answer.put("List<? super Dog> = List<? extends Dog>", types.isAssignable(extendsDog, superDog));
            answer.put(
                    "? same as ?",
                    types.isSameType(types.getWildcardType(null, null), types.getWildcardType(null, null)));
            return answer;
        });

        assertEquals(
                Map.of(
                        "List<? extends Animal> = List<? extends Dog>", true,
                        "List<? super Dog> = List<? super Animal>", true,
                        "List<? super Animal> = List<? super Dog>", false,
                        "List<?> = List<? extends Dog>", true,
                        "List<? extends Animal> = List<?>", false,
                        "List<? super Dog> = List<? extends Dog>", false,
                        "? same as ?", false),
                answers);
    }

    @Test
    void boxingAndUnboxingFollowTheWrapperClasses() {
        final var answers = ask((types, elements) -> {
            final var answer = new LinkedHashMap<String, Object>();
            answer.put(
                    "unboxed Integer",
                    types.unboxedType(type(elements, "java.lang.Integer")).getKind());
            answer.put(
                    "boxed char",
                    types.boxedClass(types.getPrimitiveType(TypeKind.CHAR)).toString());
            answer.put("unboxed String", failure(() -> types.unboxedType(type(elements, "java.lang.String"))));
            answer.put("NoType INT", failure(() -> types.getNoType(TypeKind.INT)));
            return answer;
        });

        assertEquals(
                Map.of(
                        "unboxed Integer", TypeKind.INT,
                        "boxed char", "java.lang.Character",
                        "unboxed String", IllegalArgumentException.class,
                        "NoType INT", IllegalArgumentException.class),
                answers);
    }

    @Test
    void methodsWithTheSameErasedParametersAreSubsignatures() {
        final var answers = ask((types, elements) -> {
            final var shelterAdopt = methods(elements, "demo.Shelter", "adopt").get(0);
            final var kennelAdoptions = methods(elements, "demo.Kennel", "adopt");
            final var answer = new LinkedHashMap<String, Object>();
            for (var kennelAdopt : kennelAdoptions) {
                answer.put(
                        kennelAdopt.toString(),
                        types.isSubsignature(
                                (ExecutableType) shelterAdopt.asType(), (ExecutableType) kennelAdopt.asType()));
            }
            return answer;
        });

        assertEquals(Map.of("adopt(java.lang.String,int)", true, "adopt(java.lang.String)", false), answers);
    }

    @Test
    void membersOfAParameterizedTypeHaveItsTypeArguments() {
        final var answers = ask((types, elements) -> {
            final var box = elements.getTypeElement("demo.Box");
            final var boxOfStrings = types.getDeclaredType(box, type(elements, "java.lang.String"));
            final var answer = new LinkedHashMap<String, Object>();
            for (var name : List.of("get", "all", "take")) {
                answer.put(
                        name,
                        types.asMemberOf(
                                        boxOfStrings,
                                        methods(elements, "demo.Box", name).get(0))
                                .toString());
            }
            final var content = box.getEnclosedElements().stream()
                    .filter(VariableElement.class::isInstance)
                    .findFirst()
                    .orElseThrow();
            answer.put("content", types.asMemberOf(boxOfStrings, content).toString());
            answer.put("capture", types.capture(boxOfStrings).toString());
            return answer;
        });

        assertEquals(
                Map.of(
                        "get", "()java.lang.String",
                        "all", "()java.lang.String[]",
                        "take", "(java.util.List<? extends java.lang.String>)void",
                        "content", "java.lang.String",
                        "capture", "demo.Box<java.lang.String>"),
                answers);
    }

    /**
     * Hibernate Processor 7.0 to 7.3 implement {@code <S extends T> S insert(S)} of a Jakarta Data repository with
     * the bound of {@code S}, which must be the entity.
     */
    @Test
    void boundsOfAGenericMethodHaveTheTypeArgumentsOfItsOwner() {
        final var answers = ask((types, elements) -> {
            final var dogs = (DeclaredType) type(elements, "demo.Dogs");
            final var answer = new LinkedHashMap<String, Object>();
            for (var name : List.of("insert", "sorted")) {
                final var member = (ExecutableType) types.asMemberOf(
                        dogs, methods(elements, "demo.Repository", name).get(0));
                final var variable = member.getTypeVariables().get(0);
                answer.put(name, member + " " + variable.getUpperBound());
                answer.put(
                        name + " erasure", types.erasure(member.getReturnType()).toString());
            }
            final var insert = methods(elements, "demo.Repository", "insert").get(0);
            final var variable = ((ExecutableType) types.asMemberOf(dogs, insert))
                    .getTypeVariables()
                    .get(0);
            final var again = ((ExecutableType) types.asMemberOf(dogs, insert))
                    .getTypeVariables()
                    .get(0);
            answer.put(
                    "variable",
                    variable.getKind() + " " + variable.getLowerBound().getKind() + " "
                            + variable.asElement().getSimpleName() + ", " + variable.accept(new KindVisitor(), null));
            answer.put("same each time", new HashSet<>(List.of(variable, again)).size());
            return answer;
        });

        assertEquals(
                Map.of(
                        "insert", "<S>(S)S demo.Dog",
                        "insert erasure", "demo.Dog",
                        "sorted", "<S>(java.util.List<? extends S>)java.util.List<S> java.lang.Comparable<? super S>",
                        "sorted erasure", "java.util.List",
                        "variable", "TYPEVAR NULL S, type variable S",
                        "same each time", 1),
                answers);
    }

    @Test
    void aMemberTypeOfARawTypeIsDeclaredLikeATopLevelOne() {
        final var entry = ask((types, elements) -> {
            final var rawMap = (DeclaredType) types.erasure(type(elements, "java.util.Map"));
            final var declared = types.getDeclaredType(
                    rawMap,
                    elements.getTypeElement("java.util.Map.Entry"),
                    type(elements, "java.lang.String"),
                    type(elements, "java.lang.Integer"));
            return Map.<String, Object>of("Entry", declared.getTypeArguments().toString());
        });

        assertEquals(Map.of("Entry", "[java.lang.String, java.lang.Integer]"), entry);
    }

    @Test
    void typeVisitorsSeeEveryKind() {
        final var kinds = ask((types, elements) -> {
            final var visitor = new KindVisitor();
            final var get = methods(elements, "demo.Box", "get").get(0);
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("null", types.getNullType().accept(visitor, null));
            answer.put("void", types.getNoType(TypeKind.VOID).accept(visitor, null));
            answer.put("array", types.getArrayType(type(elements, "demo.Dog")).accept(visitor, null));
            answer.put("method", get.asType().accept(visitor, null));
            answer.put("type variable", get.getReturnType().accept(visitor, null));
            answer.put("package", elements.getPackageElement("demo").asType().accept(visitor, null));
            return answer;
        });

        assertEquals(
                Map.of(
                        "null", "null",
                        "void", "no type VOID",
                        "array", "array of demo.Dog",
                        "method", "executable ()T",
                        "type variable", "type variable T",
                        "package", "no type PACKAGE"),
                kinds);
    }

    @Test
    void anUnresolvedTypeIsAnErrorTypeWithItsName() {
        final var answers = new KspAsk(workingDirectory, """
				package demo

				class Broken(val missing: DoesNotExist)
				""").ask((types, elements) -> {
            final var broken = elements.getTypeElement("demo.Broken");
            final var missing = broken.getEnclosedElements().stream()
                    .filter(element -> element.getKind() == ElementKind.FIELD)
                    .findFirst()
                    .orElseThrow()
                    .asType();
            final var element = (TypeElement) ((ErrorType) missing).asElement();
            final var answer = new LinkedHashMap<String, Object>();
            answer.put("kind", missing.getKind());
            answer.put("visited", missing.accept(new KindVisitor(), null));
            answer.put("element", element.getSimpleName() + " " + element.getKind());
            answer.put("qualified name", element.getQualifiedName().toString());
            answer.put(
                    "members",
                    element.getEnclosedElements().size()
                            + element.getInterfaces().size());
            answer.put("superclass", element.getSuperclass().getKind());
            answer.put("erasure", types.erasure(missing).getKind());
            answer.put("element type", element.asType().getKind());
            return answer;
        });

        assertEquals(
                Map.of(
                        "kind",
                        TypeKind.ERROR,
                        "visited",
                        "error DoesNotExist",
                        "element",
                        "DoesNotExist CLASS",
                        "qualified name",
                        "DoesNotExist",
                        "members",
                        0,
                        "superclass",
                        TypeKind.NONE,
                        "erasure",
                        TypeKind.ERROR,
                        "element type",
                        TypeKind.ERROR),
                answers);
    }

    private static final class KindVisitor extends SimpleTypeVisitor14<String, Void> {

        @Override
        protected String defaultAction(TypeMirror type, Void unused) {
            return "other " + type;
        }

        @Override
        public String visitNull(NullType type, Void unused) {
            return "null";
        }

        @Override
        public String visitNoType(NoType type, Void unused) {
            return "no type " + type.getKind();
        }

        @Override
        public String visitArray(ArrayType type, Void unused) {
            return "array of " + type.getComponentType();
        }

        @Override
        public String visitExecutable(ExecutableType type, Void unused) {
            return "executable " + type;
        }

        @Override
        public String visitTypeVariable(TypeVariable type, Void unused) {
            return "type variable " + type;
        }

        @Override
        public String visitError(ErrorType type, Void unused) {
            return "error " + type;
        }
    }

    private static TypeMirror type(Elements elements, String name) {
        return elements.getTypeElement(name).asType();
    }

    private static List<ExecutableElement> methods(Elements elements, String type, String name) {
        return elements.getTypeElement(type).getEnclosedElements().stream()
                .filter(ExecutableElement.class::isInstance)
                .map(ExecutableElement.class::cast)
                .filter(method -> method.getSimpleName().contentEquals(name))
                .toList();
    }

    private static Object failure(Runnable operation) {
        try {
            operation.run();
            return "no failure";
        } catch (RuntimeException exception) {
            return exception.getClass();
        }
    }

    private Map<String, Object> ask(Question question) {
        return new KspAsk(workingDirectory, SOURCES).ask(question);
    }

    @FunctionalInterface
    private interface Question {
        Map<String, Object> ask(Types types, Elements elements);
    }

    /**
     * Types are only valid during a round, so the question is asked inside the first one.
     */
    private record KspAsk(Path workingDirectory, String sources) {

        Map<String, Object> ask(Question question) {
            final var answers = new AtomicReference<Map<String, Object>>();
            final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
                if (answers.get() == null && !round.processingOver()) {
                    answers.set(question.ask(environment.getTypeUtils(), environment.getElementUtils()));
                }
            });
            final var result = new KspCompilation(workingDirectory)
                    .source("demo/Sources.kt", sources)
                    .runProcessors(processor);
            assertEquals(List.of(), result.errors());
            return answers.get();
        }
    }
}
