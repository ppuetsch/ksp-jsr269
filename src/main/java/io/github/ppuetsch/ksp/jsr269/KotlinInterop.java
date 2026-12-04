package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.symbol.KSAnnotated;
import com.google.devtools.ksp.symbol.KSAnnotation;
import com.google.devtools.ksp.symbol.KSDeclaration;
import com.google.devtools.ksp.symbol.KSName;
import java.util.List;
import java.util.function.Supplier;
import kotlin.sequences.Sequence;
import kotlin.sequences.SequencesKt;
import org.jspecify.annotations.Nullable;

/**
 * Small helpers for calling the Kotlin-flavored KSP API from Java.
 */
final class KotlinInterop {

    private KotlinInterop() {}

    static <T> List<T> toList(Sequence<? extends T> sequence) {
        return List.copyOf(SequencesKt.toList(sequence));
    }

    static List<KSAnnotation> annotationsOf(KSAnnotated annotated) {
        return toList(annotated.getAnnotations());
    }

    static String qualifiedNameOf(KSDeclaration declaration) {
        final KSName qualifiedName = declaration.getQualifiedName();
        return qualifiedName == null ? declaration.getSimpleName().asString() : qualifiedName.asString();
    }

    static <T> Supplier<T> memoize(Supplier<T> computation) {
        return new Supplier<>() {
            private @Nullable T value;

            @Override
            public T get() {
                if (value == null) {
                    value = computation.get();
                }
                return value;
            }
        };
    }
}
