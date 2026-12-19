package io.github.ppuetsch.ksp.jsr269;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import org.jspecify.annotations.Nullable;

/**
 * KSP shows the meta-annotations of a Java annotation type the way Kotlin sees them: {@code @Retention(RUNTIME)}
 * becomes {@code @kotlin.annotation.Retention(AnnotationRetention.RUNTIME)}. javac shows them as written, and
 * processors such as Toothpick check a scope annotation with {@code getAnnotation(java.lang.annotation.Retention.class)}.
 * This turns them back. Kotlin's view loses {@code ElementType.MODULE} and the order of the targets, so the targets
 * come in Kotlin's order, without {@code MODULE}.
 */
final class JavaMetaAnnotations {

    private static final String VALUE = "value";
    private static final String KOTLIN_RETENTION = "kotlin.annotation.Retention";
    private static final String KOTLIN_TARGET = "kotlin.annotation.Target";
    private static final String KOTLIN_MUST_BE_DOCUMENTED = "kotlin.annotation.MustBeDocumented";
    private static final String KOTLIN_TARGETS = "allowedTargets";
    private static final String JAVA_RETENTION = "java.lang.annotation.Retention";
    private static final String JAVA_RETENTION_POLICY = "java.lang.annotation.RetentionPolicy";
    private static final String JAVA_TARGET = "java.lang.annotation.Target";
    private static final String JAVA_ELEMENT_TYPE = "java.lang.annotation.ElementType";
    private static final String JAVA_DOCUMENTED = "java.lang.annotation.Documented";
    private static final Map<String, String> RETENTION_POLICY_BY_KOTLIN_RETENTION =
            Map.of("SOURCE", "SOURCE", "BINARY", "CLASS", "RUNTIME", "RUNTIME");
    private static final Map<String, String> ELEMENT_TYPE_BY_KOTLIN_TARGET = Map.ofEntries(
            Map.entry("CLASS", "TYPE"),
            Map.entry("ANNOTATION_CLASS", "ANNOTATION_TYPE"),
            Map.entry("TYPE_PARAMETER", "TYPE_PARAMETER"),
            Map.entry("FIELD", "FIELD"),
            Map.entry("LOCAL_VARIABLE", "LOCAL_VARIABLE"),
            Map.entry("VALUE_PARAMETER", "PARAMETER"),
            Map.entry("CONSTRUCTOR", "CONSTRUCTOR"),
            Map.entry("FUNCTION", "METHOD"),
            Map.entry("PROPERTY_GETTER", "METHOD"),
            Map.entry("PROPERTY_SETTER", "METHOD"),
            Map.entry("TYPE", "TYPE_USE"),
            Map.entry("FILE", "PACKAGE"));

    private JavaMetaAnnotations() {}

    static List<AnnotationMirror> asInJava(KspModel model, List<AnnotationMirror> annotations) {
        final var inJava = new ArrayList<AnnotationMirror>(annotations.size());
        for (var annotation : annotations) {
            final var javaAnnotation = javaCounterpart(model, annotation);
            inJava.add(javaAnnotation != null ? javaAnnotation : annotation);
        }
        return List.copyOf(inJava);
    }

    private static @Nullable AnnotationMirror javaCounterpart(KspModel model, AnnotationMirror annotation) {
        return switch (annotation.getAnnotationType().toString()) {
            case KOTLIN_RETENTION -> retention(model, annotation);
            case KOTLIN_TARGET -> target(model, annotation);
            case KOTLIN_MUST_BE_DOCUMENTED -> withValue(model, JAVA_DOCUMENTED, null);
            default -> null;
        };
    }

    private static @Nullable AnnotationMirror retention(KspModel model, AnnotationMirror kotlinRetention) {
        final var kotlinPolicies = enumConstantNames(valueOf(kotlinRetention, VALUE));
        final var policy =
                kotlinPolicies.isEmpty() ? null : RETENTION_POLICY_BY_KOTLIN_RETENTION.get(kotlinPolicies.get(0));
        final var constant = policy == null ? null : enumConstant(model, JAVA_RETENTION_POLICY, policy);
        return constant == null ? null : withValue(model, JAVA_RETENTION, new KspAnnotationValue(constant));
    }

    private static @Nullable AnnotationMirror target(KspModel model, AnnotationMirror kotlinTarget) {
        final Set<String> elementTypes = new LinkedHashSet<>();
        for (var kotlinTargetName : enumConstantNames(valueOf(kotlinTarget, KOTLIN_TARGETS))) {
            final var elementType = ELEMENT_TYPE_BY_KOTLIN_TARGET.get(kotlinTargetName);
            if (elementType != null) {
                elementTypes.add(elementType);
            }
        }
        final var constants = new ArrayList<AnnotationValue>(elementTypes.size());
        for (var elementType : elementTypes) {
            final var constant = enumConstant(model, JAVA_ELEMENT_TYPE, elementType);
            if (constant == null) {
                return null;
            }
            constants.add(new KspAnnotationValue(constant));
        }
        return withValue(model, JAVA_TARGET, new KspAnnotationValue(List.copyOf(constants)));
    }

    private static @Nullable AnnotationValue valueOf(AnnotationMirror annotation, String memberName) {
        for (var entry : annotation.getElementValues().entrySet()) {
            if (entry.getKey().getSimpleName().contentEquals(memberName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    /** An enum value or an array of them, as the simple names of the constants. */
    private static List<String> enumConstantNames(@Nullable AnnotationValue value) {
        if (value == null) {
            return List.of();
        }
        if (value.getValue() instanceof VariableElement constant) {
            return List.of(constant.getSimpleName().toString());
        }
        if (value.getValue() instanceof List<?> values) {
            final var names = new ArrayList<String>(values.size());
            for (var element : values) {
                names.addAll(
                        enumConstantNames(element instanceof AnnotationValue annotationValue ? annotationValue : null));
            }
            return List.copyOf(names);
        }
        return List.of();
    }

    private static @Nullable VariableElement enumConstant(KspModel model, String enumName, String constantName) {
        final TypeElement enumType = model.typeElement(enumName);
        if (enumType == null) {
            return null;
        }
        for (var member : enumType.getEnclosedElements()) {
            if (member.getKind() == ElementKind.ENUM_CONSTANT
                    && member.getSimpleName().contentEquals(constantName)) {
                return (VariableElement) member;
            }
        }
        return null;
    }

    private static @Nullable AnnotationMirror withValue(
            KspModel model, String annotationName, @Nullable AnnotationValue value) {
        final TypeElement annotationType = model.typeElement(annotationName);
        if (annotationType == null) {
            return null;
        }
        final var values = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        if (value != null) {
            for (var member : annotationType.getEnclosedElements()) {
                if (member instanceof ExecutableElement method
                        && method.getSimpleName().contentEquals(VALUE)) {
                    values.put(method, value);
                }
            }
        }
        final var unmodifiable = Collections.unmodifiableMap(values);
        return new KspAnnotationMirror(
                (DeclaredType) annotationType.asType(),
                () -> new KspAnnotationMirror.Values(unmodifiable, unmodifiable));
    }
}
