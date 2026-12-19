package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.devtools.ksp.processing.Resolver;
import com.google.devtools.ksp.processing.SymbolProcessor;
import com.google.devtools.ksp.symbol.KSAnnotated;
import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Java annotation types from libraries show their meta-annotations as javac does, not in the Kotlin form KSP
 * gives them.
 */
class JavaMetaAnnotationsTest {

    private static final String DEPRECATED = "java.lang.Deprecated";
    private static final String NOT_NULL = "org.jetbrains.annotations.NotNull";

    private record MetaAnnotations(
            RetentionPolicy retention, List<ElementType> targets, boolean documented, List<String> annotationTypes) {}

    @Test
    void aRuntimeAnnotationHasJavasRetentionTargetAndDocumented(@TempDir Path workingDirectory) {
        final var deprecated = metaAnnotationsOf(workingDirectory, DEPRECATED);

        assertEquals(RetentionPolicy.RUNTIME, deprecated.retention());
        assertEquals(
                List.of(
                        ElementType.TYPE,
                        ElementType.FIELD,
                        ElementType.LOCAL_VARIABLE,
                        ElementType.PARAMETER,
                        ElementType.CONSTRUCTOR,
                        ElementType.METHOD,
                        ElementType.PACKAGE),
                deprecated.targets());
        assertEquals(true, deprecated.documented());
        assertEquals(
                List.of(
                        "java.lang.annotation.Documented",
                        "java.lang.annotation.Retention",
                        "java.lang.annotation.Target"),
                deprecated.annotationTypes().stream().sorted().toList());
    }

    @Test
    void aBinaryKotlinRetentionIsJavasClassRetention(@TempDir Path workingDirectory) {
        assertEquals(
                RetentionPolicy.CLASS,
                metaAnnotationsOf(workingDirectory, NOT_NULL).retention());
    }

    private static MetaAnnotations metaAnnotationsOf(Path workingDirectory, String annotationName) {
        final var found = new ArrayList<MetaAnnotations>();
        new KspCompilation(workingDirectory)
                .source("org/example/Empty.kt", "package org.example\n\nclass Empty\n")
                .run(environment -> new SymbolProcessor() {
                    @Override
                    public List<KSAnnotated> process(Resolver resolver) {
                        final var model = new KspModel(Set.of());
                        model.beginRound(resolver);
                        final var annotationType = model.typeElement(annotationName);
                        final var retention = annotationType.getAnnotation(Retention.class);
                        final var target = annotationType.getAnnotation(Target.class);
                        assertNotNull(retention, () -> "mirrors: " + annotationType.getAnnotationMirrors());
                        found.add(new MetaAnnotations(
                                retention.value(),
                                target == null ? List.of() : List.of(target.value()),
                                annotationType.getAnnotation(Documented.class) != null,
                                annotationType.getAnnotationMirrors().stream()
                                        .map(mirror ->
                                                mirror.getAnnotationType().toString())
                                        .toList()));
                        return List.of();
                    }
                });
        return found.get(0);
    }
}
