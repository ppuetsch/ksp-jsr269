package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.symbol.KSNode;
import java.lang.annotation.Annotation;
import javax.lang.model.element.Element;
import org.jspecify.annotations.Nullable;

/**
 * Base of the {@link Element}s backed by KSP.
 */
abstract class AbstractKspElement implements Element {

    protected final KspModel model;

    AbstractKspElement(KspModel model) {
        this.model = model;
    }

    /**
     * The KSP symbol diagnostics about this element are reported against.
     */
    abstract @Nullable KSNode node();

    @Override
    public <A extends Annotation> @Nullable A getAnnotation(Class<A> annotationType) {
        return AnnotationProxies.annotation(this, annotationType);
    }

    @Override
    public <A extends Annotation> A[] getAnnotationsByType(Class<A> annotationType) {
        return AnnotationProxies.annotationsByType(this, annotationType);
    }
}
