package io.github.ppuetsch.ksp.jsr269.probe;

import java.lang.annotation.Repeatable;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * A repeatable annotation with a value.
 */
@Repeatable(Tags.class)
@Retention(RetentionPolicy.RUNTIME)
public @interface Tag {

    /**
     * @return the tag
     */
    String value();
}
