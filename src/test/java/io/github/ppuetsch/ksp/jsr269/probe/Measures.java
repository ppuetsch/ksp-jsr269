package io.github.ppuetsch.ksp.jsr269.probe;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * The numeric member types {@link Settings} leaves out: Kotlin writes their values as other number types.
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface Measures {

    /** @return a short */
    short small();

    /** @return a byte */
    byte tiny();

    /** @return a float */
    float ratio();

    /** @return a double */
    double precise();

    /** @return a char */
    char letter();

    /** @return a boolean */
    boolean flag();
}
