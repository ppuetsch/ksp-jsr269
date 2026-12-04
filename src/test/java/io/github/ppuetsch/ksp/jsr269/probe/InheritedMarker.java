package io.github.ppuetsch.ksp.jsr269.probe;

import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;

/**
 * A class annotation that subclasses inherit.
 */
@Inherited
@Retention(RetentionPolicy.RUNTIME)
public @interface InheritedMarker {}
