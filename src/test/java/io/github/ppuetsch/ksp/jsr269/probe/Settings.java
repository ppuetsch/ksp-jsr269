package io.github.ppuetsch.ksp.jsr269.probe;

import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * One member of every kind an annotation can have, each with a default.
 */
@Retention(RetentionPolicy.RUNTIME)
public @interface Settings {

    /**
     * Levels for {@link #level()}.
     */
    enum Level {
        /** The default. */
        LOW,
        /** The other one. */
        HIGH
    }

    /** @return a string */
    String name() default "unnamed";

    /** @return an int */
    int count() default 0;

    /** @return a long */
    long size() default 0L;

    /** @return an enum constant */
    Level level() default Level.LOW;

    /** @return strings */
    String[] aliases() default {};

    /** @return ints */
    int[] numbers() default {};

    /** @return a class */
    Class<?> type() default Object.class;

    /** @return classes */
    Class<?>[] types() default {};

    /** @return a nested annotation */
    Tag tag() default @Tag("default");
}
