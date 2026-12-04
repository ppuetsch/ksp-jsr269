package io.github.ppuetsch.ksp.jsr269.probe;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * The container of repeated {@link Tag}s.
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface Tags {

    /**
     * @return the repeated tags
     */
    Tag[] value();
}
