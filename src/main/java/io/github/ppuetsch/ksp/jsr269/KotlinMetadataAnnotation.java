package io.github.ppuetsch.ksp.jsr269;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.AnnotationValue;
import javax.lang.model.element.ExecutableElement;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import kotlin.KotlinVersion;
import org.jspecify.annotations.Nullable;

/**
 * The {@code kotlin.Metadata} annotation the Kotlin compiler puts on every class it compiles, and which kapt's
 * stubs carry, too. Processors such as jooby's tell Kotlin classes from Java classes by it and then generate
 * Kotlin instead of Java. The annotation states the kind of class and the metadata version; the serialized
 * declarations ({@code d1}, {@code d2}) stay empty, because KSP has no compiler to serialize them.
 */
final class KotlinMetadataAnnotation {

    static final String QUALIFIED_NAME = "kotlin.Metadata";
    private static final String KIND = "k";
    private static final String METADATA_VERSION = "mv";
    private static final int KIND_CLASS = 1;

    private KotlinMetadataAnnotation() {}

    /** The annotation of a class, or none if {@code kotlin.Metadata} is not on the class path. */
    static @Nullable AnnotationMirror ofClass(KspModel model) {
        final var annotationElement = model.typeElement(QUALIFIED_NAME);
        if (annotationElement == null) {
            return null;
        }
        return new KspAnnotationMirror(
                (DeclaredType) annotationElement.asType(), () -> values(model, annotationElement));
    }

    private static KspAnnotationMirror.Values values(KspModel model, TypeElement annotationElement) {
        final var explicit = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        final var withDefaults = new LinkedHashMap<ExecutableElement, AnnotationValue>();
        for (var member : annotationElement.getEnclosedElements()) {
            if (member instanceof ExecutableElement memberMethod) {
                final var memberName = memberMethod.getSimpleName().toString();
                final var explicitValue = explicitValues().get(memberName);
                final var value = explicitValue != null
                        ? explicitValue
                        : model.annotationDefault(annotationElement, memberName, memberName);
                if (explicitValue != null) {
                    explicit.put(memberMethod, explicitValue);
                }
                if (value != null) {
                    withDefaults.put(memberMethod, value);
                }
            }
        }
        return new KspAnnotationMirror.Values(
                Collections.unmodifiableMap(explicit), Collections.unmodifiableMap(withDefaults));
    }

    /**
     * The metadata version is the language version of the compiler, as a compiler of that version writes it: its
     * patch level is always 0.
     */
    private static Map<String, AnnotationValue> explicitValues() {
        final var compilerVersion = KotlinVersion.CURRENT;
        final List<AnnotationValue> metadataVersion = List.of(
                new KspAnnotationValue(compilerVersion.getMajor()),
                new KspAnnotationValue(compilerVersion.getMinor()),
                new KspAnnotationValue(0));
        return Map.of(
                KIND, new KspAnnotationValue(KIND_CLASS), METADATA_VERSION, new KspAnnotationValue(metadataVersion));
    }
}
