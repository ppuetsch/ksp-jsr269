package io.github.ppuetsch.ksp.jsr269;

import java.util.ArrayList;
import java.util.List;
import javax.lang.model.element.AnnotationMirror;
import javax.lang.model.element.Element;
import javax.lang.model.element.TypeElement;
import javax.lang.model.type.DeclaredType;
import org.jspecify.annotations.Nullable;

/**
 * Which annotations are present on an element: its own, and for a class also those its superclasses pass on with
 * {@code @Inherited}. As in {@code javac}, interfaces pass on none.
 */
final class InheritedAnnotations {

    private static final String INHERITED = "java.lang.annotation.Inherited";

    private InheritedAnnotations() {}

    static List<AnnotationMirror> presentOn(Element element) {
        final var present = new ArrayList<AnnotationMirror>(element.getAnnotationMirrors());
        if (element instanceof TypeElement type) {
            var superclass = superclassOf(type);
            while (superclass != null) {
                addInherited(superclass, present);
                superclass = superclassOf(superclass);
            }
        }
        return present;
    }

    private static @Nullable TypeElement superclassOf(TypeElement type) {
        return type.getSuperclass() instanceof DeclaredType declared
                        && declared.asElement() instanceof TypeElement superclass
                ? superclass
                : null;
    }

    private static void addInherited(TypeElement superclass, List<AnnotationMirror> present) {
        for (var annotation : superclass.getAnnotationMirrors()) {
            if (isInherited(annotation) && !containsAnnotationOfType(present, annotation)) {
                present.add(annotation);
            }
        }
    }

    private static boolean isInherited(AnnotationMirror annotation) {
        return annotation.getAnnotationType().asElement().getAnnotationMirrors().stream()
                .anyMatch(meta -> meta.getAnnotationType().toString().equals(INHERITED));
    }

    private static boolean containsAnnotationOfType(List<AnnotationMirror> annotations, AnnotationMirror candidate) {
        final var typeName = candidate.getAnnotationType().toString();
        return annotations.stream()
                .anyMatch(present -> present.getAnnotationType().toString().equals(typeName));
    }
}
