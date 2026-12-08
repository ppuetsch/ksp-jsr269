package io.github.ppuetsch.ksp.jsr269.probe;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * Holds an annotation no test source uses, so that the bridge reads its defaults from the annotation class.
 */
public final class Unseen {

    private Unseen() {}

    /**
     * The kinds of defaults that only the annotation class knows; nested in a class for its binary name.
     */
    @Retention(RetentionPolicy.RUNTIME)
    public @interface Defaults {

        /** @return a character */
        char letter() default 'x';

        /** @return a double */
        double ratio() default 0.5;

        /** @return a primitive class */
        Class<?> primitive() default int.class;

        /** @return the void class */
        Class<?> nothing() default void.class;

        /** @return an array class */
        Class<?> array() default String[].class;

        /** @return enum constants */
        Settings.Level[] levels() default {Settings.Level.HIGH, Settings.Level.LOW};

        /** @return an annotation that differs from its own defaults in one member */
        Settings settings() default @Settings(count = 1);

        /** @return annotations */
        Tag[] tags() default {@Tag("first"), @Tag("second")};

        /** @return a member without a default */
        String required();
    }
}
