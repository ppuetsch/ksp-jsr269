package io.github.ppuetsch.ksp.jsr269;

import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.NestingKind;
import javax.lang.model.element.TypeElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.DeclaredType;
import javax.lang.model.type.TypeKind;
import javax.lang.model.type.TypeMirror;
import org.jspecify.annotations.Nullable;

/**
 * The default values of annotation members, for annotation types no usage of which the bridge has seen. KSP
 * knows defaults only for a usage, but processors also ask the annotation type itself: Immutables, for
 * example, reads the defaults of {@code @Value.Style} without any usage. {@code javac} reads them from the
 * class file; the bridge reads them from the annotation class on the KSP processor class path, where
 * processors find their own annotations, too.
 */
final class AnnotationDefaults {

    private static final char NESTED_CLASS_SEPARATOR = '$';

    private final KspModel model;
    private final ClassLoader processorClassLoader;

    private AnnotationDefaults(KspModel model, ClassLoader processorClassLoader) {
        this.model = model;
        this.processorClassLoader = processorClassLoader;
    }

    /**
     * Returns the default, or {@code null} if the member has none or the annotation class is not on the
     * processor class path.
     */
    static @Nullable AnnotationValue defaultValue(KspModel model, TypeElement annotationType, String memberName) {
        final var defaults = new AnnotationDefaults(model, AnnotationDefaults.class.getClassLoader());
        final var reflectedDefault = defaults.reflectedDefault(binaryName(annotationType), memberName);
        return reflectedDefault == null ? null : defaults.annotationValue(reflectedDefault);
    }

    private @Nullable Object reflectedDefault(String annotationBinaryName, String memberName) {
        try {
            final var annotationClass = Class.forName(annotationBinaryName, false, processorClassLoader);
            return annotationClass.getMethod(memberName).getDefaultValue();
        } catch (ReflectiveOperationException | LinkageError | RuntimeException unavailable) {
            return null;
        }
    }

    private @Nullable AnnotationValue annotationValue(Object reflected) {
        final var value = javaModelValue(reflected);
        return value == null ? null : new KspAnnotationValue(value);
    }

    /**
     * The objects {@link KspAnnotationValue} holds, as {@code javac} does.
     */
    private @Nullable Object javaModelValue(Object reflected) {
        if (reflected instanceof Class<?> classLiteral) {
            return classLiteral(classLiteral);
        }
        if (reflected instanceof Enum<?> enumConstant) {
            return enumConstant(enumConstant);
        }
        if (reflected instanceof Annotation annotation) {
            return annotationMirror(annotation);
        }
        if (reflected.getClass().isArray()) {
            return arrayValues(reflected);
        }
        return reflected;
    }

    private @Nullable List<AnnotationValue> arrayValues(Object array) {
        final var values = new ArrayList<AnnotationValue>();
        for (int index = 0; index < Array.getLength(array); index++) {
            final var value = annotationValue(Array.get(array, index));
            if (value == null) {
                return null;
            }
            values.add(value);
        }
        return List.copyOf(values);
    }

    private @Nullable TypeMirror classLiteral(Class<?> type) {
        if (type == void.class) {
            return KspNoType.VOID;
        }
        if (type.isPrimitive()) {
            return KspPrimitiveType.of(TypeKind.valueOf(type.getName().toUpperCase(Locale.ROOT)));
        }
        if (type.isArray()) {
            final var componentType = classLiteral(type.getComponentType());
            return componentType == null ? null : new KspArrayType(componentType);
        }
        final var element = typeElement(type);
        return element == null ? null : model.declaredType(element, List.of());
    }

    private @Nullable VariableElement enumConstant(Enum<?> constant) {
        final var enumType = typeElement(constant.getDeclaringClass());
        if (enumType == null) {
            return null;
        }
        for (var member : enumType.getEnclosedElements()) {
            final boolean isTheConstant = member.getKind() == ElementKind.ENUM_CONSTANT
                    && member.getSimpleName().contentEquals(constant.name());
            if (isTheConstant) {
                return (VariableElement) member;
            }
        }
        return null;
    }

    /**
     * A nested annotation in a default lists, as given explicitly, the members that differ from their own
     * defaults: reflection cannot tell what the source spelled out.
     */
    private @Nullable KspAnnotationMirror annotationMirror(Annotation annotation) {
        final var annotationElement = typeElement(annotation.annotationType());
        if (annotationElement == null) {
            return null;
        }
        final var annotationType = (DeclaredType) annotationElement.asType();
        return new KspAnnotationMirror(annotationType, () -> mirrorValues(annotation, annotationElement));
    }

    private KspAnnotationMirror.Values mirrorValues(Annotation annotation, TypeElement annotationElement) {
        final var explicit = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        final var withDefaults = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        for (var member : annotationElement.getEnclosedElements()) {
            if (member instanceof ExecutableElement memberMethod) {
                addMemberValue(annotation, memberMethod, explicit, withDefaults);
            }
        }
        return new KspAnnotationMirror.Values(
                Collections.unmodifiableMap(explicit), Collections.unmodifiableMap(withDefaults));
    }

    private void addMemberValue(
            Annotation annotation,
            ExecutableElement member,
            Map<ExecutableElement, AnnotationValue> explicit,
            Map<ExecutableElement, AnnotationValue> withDefaults) {
        final var reflectedMember = reflectedMember(annotation, member);
        if (reflectedMember == null) {
            return;
        }
        final var value = annotationValue(reflectedMember.value());
        if (value == null) {
            return;
        }
        withDefaults.put(member, value);
        if (!reflectedMember.isDefault()) {
            explicit.put(member, value);
        }
    }

    private record ReflectedMember(Object value, boolean isDefault) {}

    private static @Nullable ReflectedMember reflectedMember(Annotation annotation, ExecutableElement member) {
        try {
            final Method method =
                    annotation.annotationType().getMethod(member.getSimpleName().toString());
            final var value = method.invoke(annotation);
            final var defaultValue = method.getDefaultValue();
            return new ReflectedMember(value, defaultValue != null && Objects.deepEquals(value, defaultValue));
        } catch (NoSuchMethodException | IllegalAccessException | InvocationTargetException unavailable) {
            return null;
        }
    }

    private @Nullable TypeElement typeElement(Class<?> type) {
        final var canonicalName = type.getCanonicalName();
        return canonicalName == null ? null : model.typeElement(canonicalName);
    }

    private static String binaryName(TypeElement type) {
        final boolean isNested = type.getNestingKind() == NestingKind.MEMBER;
        if (isNested && type.getEnclosingElement() instanceof TypeElement enclosingType) {
            return binaryName(enclosingType) + NESTED_CLASS_SEPARATOR + type.getSimpleName();
        }
        return type.getQualifiedName().toString();
    }
}
