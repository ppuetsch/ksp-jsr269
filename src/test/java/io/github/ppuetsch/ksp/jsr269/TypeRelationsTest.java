package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import javax.lang.model.util.Elements;
import javax.lang.model.util.Types;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Subtyping and assignability answer as in {@code javac}; MapStruct, for example, decides by them whether a
 * collection can be copied or needs a mapping method for its elements.
 */
class TypeRelationsTest {

    private static final String SOURCES = """
			package demo

			class Order

			class OrderDto
			""";

    @TempDir
    Path workingDirectory;

    @Test
    void typeArgumentsDecideAboutAssignability() {
        final var answers = ask((types, elements) -> {
            final var list = elements.getTypeElement("java.util.List");
            final var arrayList = elements.getTypeElement("java.util.ArrayList");
            final var collection = elements.getTypeElement("java.util.Collection");
            final var string = elements.getTypeElement("java.lang.String").asType();
            final var charSequence =
                    elements.getTypeElement("java.lang.CharSequence").asType();
            final var orders = types.getDeclaredType(
                    list, elements.getTypeElement("demo.Order").asType());
            final var orderDtos = types.getDeclaredType(
                    list, elements.getTypeElement("demo.OrderDto").asType());
            final var strings = types.getDeclaredType(list, string);
            final var rawList = types.erasure(list.asType());
            final var answer = new LinkedHashMap<String, Boolean>();
            answer.put("List<Order> = List<OrderDto>", types.isAssignable(orders, orderDtos));
            answer.put("List<Order> <: List<OrderDto>", types.isSubtype(orders, orderDtos));
            answer.put(
                    "ArrayList<String> = List<String>",
                    types.isAssignable(types.getDeclaredType(arrayList, string), strings));
            answer.put(
                    "List<String> = Collection<String>",
                    types.isAssignable(strings, types.getDeclaredType(collection, string)));
            answer.put(
                    "List<String> = List<? extends CharSequence>",
                    types.isAssignable(
                            strings, types.getDeclaredType(list, types.getWildcardType(charSequence, null))));
            answer.put("List = List<String>, unchecked", types.isAssignable(rawList, strings));
            answer.put("List <: List<String>", types.isSubtype(rawList, strings));
            answer.put("List<String> = List", types.isAssignable(strings, rawList));
            return answer;
        });

        assertEquals(
                Map.of(
                        "List<Order> = List<OrderDto>", false,
                        "List<Order> <: List<OrderDto>", false,
                        "ArrayList<String> = List<String>", true,
                        "List<String> = Collection<String>", true,
                        "List<String> = List<? extends CharSequence>", true,
                        "List = List<String>, unchecked", true,
                        "List <: List<String>", false,
                        "List<String> = List", true),
                answers);
    }

    @Test
    void primitivesWidenAndBox() {
        final var answers = ask((types, elements) -> {
            final var intType = types.getPrimitiveType(TypeKind.INT);
            final var longType = types.getPrimitiveType(TypeKind.LONG);
            final TypeMirror integer =
                    elements.getTypeElement("java.lang.Integer").asType();
            final var answer = new LinkedHashMap<String, Boolean>();
            answer.put("int = long", types.isAssignable(intType, longType));
            answer.put("long = int", types.isAssignable(longType, intType));
            answer.put("int = Integer", types.isAssignable(intType, integer));
            answer.put("Integer = int", types.isAssignable(integer, intType));
            return answer;
        });

        assertEquals(
                Map.of("int = long", true, "long = int", false, "int = Integer", true, "Integer = int", true), answers);
    }

    @FunctionalInterface
    private interface Question {
        Map<String, Boolean> ask(Types types, Elements elements);
    }

    /**
     * Types are only valid during a round, so the question is asked inside the first one.
     */
    private Map<String, Boolean> ask(Question question) {
        final var answers = new AtomicReference<Map<String, Boolean>>();
        final var processor = ProbeProcessor.supporting("*").inspecting((round, environment) -> {
            if (answers.get() == null && !round.processingOver()) {
                answers.set(question.ask(environment.getTypeUtils(), environment.getElementUtils()));
            }
        });
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Orders.kt", SOURCES)
                .runProcessors(processor);
        assertEquals(List.of(), result.errors());
        return answers.get();
    }
}
