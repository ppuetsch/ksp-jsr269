package io.github.ppuetsch.ksp.jsr269;

import java.lang.annotation.Annotation;
import java.lang.annotation.IncompleteAnnotationException;
import java.lang.annotation.Repeatable;
import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.Element;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.VariableElement;
import javax.lang.model.type.MirroredTypeException;
import javax.lang.model.type.MirroredTypesException;
import javax.lang.model.type.TypeMirror;
import org.jspecify.annotations.Nullable;

/**
 * Annotation instances for {@link Element#getAnnotation(Class)}, built from annotation mirrors the way
 * {@code javac} builds them: members of type {@code Class} throw {@link MirroredTypeException} because the
 * class may not exist yet, and members without a value in the source fall back to the annotation's own
 * default. All values are read when the instance is created, since processors may keep it beyond the
 * round in which KSP's symbols are valid.
 */
final class AnnotationProxies {

    private static final String ANNOTATION_TYPE = "annotationType";
    private static final String TO_STRING = "toString";
    private static final String HASH_CODE = "hashCode";
    private static final String EQUALS = "equals";

    /** The factor {@link Annotation#hashCode()} specifies for member names. */
    private static final int MEMBER_NAME_HASH_FACTOR = 127;

    private AnnotationProxies() {}

    static <A extends Annotation> @Nullable A annotation(Element element, Class<A> annotationType) {
        final var mirrors = mirrorsOf(element, annotationType);
        return mirrors.isEmpty() ? null : proxy(annotationType, mirrors.get(0));
    }

    /**
     * Kotlin sources show repeated annotations one by one, Java class files inside their container
     * annotation: both count, as with {@code javac}.
     */
    static <A extends Annotation> A[] annotationsByType(Element element, Class<A> annotationType) {
        final var found = new ArrayList<A>();
        for (var mirror : mirrorsOf(element, annotationType)) {
            found.add(proxy(annotationType, mirror));
        }
        final var repeatable = annotationType.getAnnotation(Repeatable.class);
        if (repeatable != null) {
            for (var containerMirror : mirrorsOf(element, repeatable.value())) {
                found.addAll(List.of(repeatedIn(proxy(repeatable.value(), containerMirror), annotationType)));
            }
        }
        return found.toArray(emptyArray(annotationType));
    }

    static <A extends Annotation> A[] emptyArray(Class<A> annotationType) {
        return arrayOf(annotationType, 0);
    }

    private static List<AnnotationMirror> mirrorsOf(Element element, Class<? extends Annotation> annotationType) {
        final var name = annotationType.getCanonicalName();
        final var mirrors = new ArrayList<AnnotationMirror>();
        for (var mirror : InheritedAnnotations.presentOn(element)) {
            if (mirror.getAnnotationType().toString().equals(name)) {
                mirrors.add(mirror);
            }
        }
        return mirrors;
    }

    private static <A extends Annotation> A[] repeatedIn(Annotation container, Class<A> annotationType) {
        try {
            final var values = container.annotationType().getMethod("value").invoke(container);
            @SuppressWarnings("unchecked")
            final A[] repeated = (A[]) values;
            return repeated;
        } catch (ReflectiveOperationException exception) {
            throw new IllegalStateException(
                    "Container of repeatable " + annotationType.getName() + " has no value()", exception);
        }
    }

    private static <A extends Annotation> A proxy(Class<A> annotationType, AnnotationMirror mirror) {
        final var text = mirror.toString();
        final var values = memberValues(annotationType, mirror);
        final InvocationHandler handler =
                (proxy, method, arguments) -> invoke(annotationType, text, values, proxy, method, arguments);
        final Object instance =
                Proxy.newProxyInstance(annotationType.getClassLoader(), new Class<?>[] {annotationType}, handler);
        return annotationType.cast(instance);
    }

    private static Map<String, Object> memberValues(
            Class<? extends Annotation> annotationType, AnnotationMirror mirror) {
        final var values = new HashMap<String, Object>();
        for (var member : annotationType.getDeclaredMethods()) {
            values.put(member.getName(), storedValue(mirror, member));
        }
        return values;
    }

    private static Object invoke(
            Class<? extends Annotation> annotationType,
            String text,
            Map<String, Object> values,
            Object proxy,
            Method method,
            Object @Nullable [] arguments) {
        final var self = (Annotation) proxy;
        return switch (method.getName()) {
            case ANNOTATION_TYPE -> annotationType;
            case TO_STRING -> text;
            case HASH_CODE -> hashOf(self);
            case EQUALS -> arguments != null && isEqual(self, arguments[0]);
            default -> accessed(annotationType, method.getName(), values.get(method.getName()));
        };
    }

    /**
     * Arrays are copied on every access, as in {@code javac}, so that callers cannot change the annotation.
     */
    private static Object accessed(
            Class<? extends Annotation> annotationType, String memberName, @Nullable Object stored) {
        if (stored == null) {
            throw new IncompleteAnnotationException(annotationType, memberName);
        }
        if (stored instanceof MirroredClasses mirrored) {
            throw mirrored.exception();
        }
        return stored.getClass().isArray() ? copyOfArray(stored) : stored;
    }

    private static Object copyOfArray(Object array) {
        final int length = Array.getLength(array);
        final Object copy = Array.newInstance(array.getClass().getComponentType(), length);
        System.arraycopy(array, 0, copy, 0, length);
        return copy;
    }

    /**
     * As {@link Annotation#equals(Object)} requires: same annotation type and equal member values. Class
     * members are compared by the mirrored type's name, since the classes may not exist yet.
     */
    private static boolean isEqual(Annotation self, @Nullable Object other) {
        if (!(other instanceof Annotation otherAnnotation)
                || !otherAnnotation.annotationType().equals(self.annotationType())) {
            return false;
        }
        for (var member : self.annotationType().getDeclaredMethods()) {
            if (!Objects.deepEquals(comparableValue(member, self), comparableValue(member, otherAnnotation))) {
                return false;
            }
        }
        return true;
    }

    private static int hashOf(Annotation self) {
        int hash = 0;
        for (var member : self.annotationType().getDeclaredMethods()) {
            hash += (MEMBER_NAME_HASH_FACTOR * member.getName().hashCode())
                    ^ Arrays.deepHashCode(new Object[] {comparableValue(member, self)});
        }
        return hash;
    }

    private static Object comparableValue(Method member, Annotation annotation) {
        try {
            return member.invoke(annotation);
        } catch (InvocationTargetException exception) {
            if (exception.getCause() instanceof MirroredTypesException mirrored) {
                return mirrored.getTypeMirrors().toString();
            }
            throw new IllegalStateException("Reading " + member + " failed", exception.getCause());
        } catch (IllegalAccessException exception) {
            throw new IllegalStateException("Cannot read " + member, exception);
        }
    }

    /**
     * @return the converted value, or {@code null} for a member without value or default
     */
    private static @Nullable Object storedValue(AnnotationMirror mirror, Method member) {
        final var value = valueInSource(mirror, member.getName());
        return value == null ? member.getDefaultValue() : converted(value.getValue(), member.getReturnType());
    }

    private static @Nullable AnnotationValue valueInSource(AnnotationMirror mirror, String memberName) {
        final Map<? extends ExecutableElement, ? extends AnnotationValue> values =
                mirror instanceof KspAnnotationMirror kspMirror
                        ? kspMirror.getElementValuesWithDefaults()
                        : mirror.getElementValues();
        for (var entry : values.entrySet()) {
            if (entry.getKey().getSimpleName().contentEquals(memberName)) {
                return entry.getValue();
            }
        }
        return null;
    }

    private static Object converted(Object value, Class<?> targetType) {
        if (targetType == Class.class) {
            return new MirroredClasses(List.of((TypeMirror) value), true);
        }
        if (targetType == Class[].class) {
            return new MirroredClasses(typeMirrorsIn(value), false);
        }
        if (targetType.isArray()) {
            return convertedArray((List<?>) value, targetType.getComponentType());
        }
        if (targetType.isEnum()) {
            return enumConstant(targetType, (VariableElement) value);
        }
        if (targetType.isAnnotation()) {
            return proxy(targetType.asSubclass(Annotation.class), (AnnotationMirror) value);
        }
        return convertedPrimitive(value, targetType);
    }

    private static Object convertedArray(List<?> annotationValues, Class<?> componentType) {
        final Object array = Array.newInstance(componentType, annotationValues.size());
        for (int index = 0; index < annotationValues.size(); index++) {
            final var element = ((AnnotationValue) annotationValues.get(index)).getValue();
            Array.set(array, index, converted(element, componentType));
        }
        return array;
    }

    private static List<TypeMirror> typeMirrorsIn(Object value) {
        final var types = new ArrayList<TypeMirror>();
        for (var element : (List<?>) value) {
            types.add((TypeMirror) ((AnnotationValue) element).getValue());
        }
        return types;
    }

    private static Object enumConstant(Class<?> enumType, VariableElement constant) {
        final var name = constant.getSimpleName().toString();
        for (var candidate : enumType.getEnumConstants()) {
            if (((Enum<?>) candidate).name().equals(name)) {
                return candidate;
            }
        }
        throw new IllegalStateException(enumType.getName() + " has no constant " + name);
    }

    /**
     * Kotlin sources may yield an {@code Integer} for a {@code long} or {@code byte} member, so numbers are
     * converted to the member's type.
     */
    private static Object convertedPrimitive(Object value, Class<?> targetType) {
        if (value instanceof Number number) {
            if (targetType == long.class) {
                return number.longValue();
            }
            if (targetType == int.class) {
                return number.intValue();
            }
            if (targetType == short.class) {
                return number.shortValue();
            }
            if (targetType == byte.class) {
                return number.byteValue();
            }
            if (targetType == double.class) {
                return number.doubleValue();
            }
            if (targetType == float.class) {
                return number.floatValue();
            }
        }
        return value;
    }

    @SuppressWarnings("unchecked")
    private static <T> T[] arrayOf(Class<T> componentType, int length) {
        return (T[]) Array.newInstance(componentType, length);
    }

    /**
     * A {@code Class} member's value, which can only be handed out as the exception carrying its mirror.
     */
    private record MirroredClasses(List<TypeMirror> types, boolean singleClass) {

        RuntimeException exception() {
            return singleClass ? new MirroredTypeException(types.get(0)) : new MirroredTypesException(types);
        }
    }
}
