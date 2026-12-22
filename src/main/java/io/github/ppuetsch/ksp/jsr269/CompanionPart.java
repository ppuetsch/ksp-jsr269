package io.github.ppuetsch.ksp.jsr269;

/**
 * Kotlin compiles a companion object to two classes: its fields and the static variants of its
 * {@code @JvmStatic} methods belong to the class around it, everything else to the companion's own class.
 */
enum CompanionPart {
    WHOLE_CLASS,
    COMPANION_CLASS,
    STATICS_OF_COMPANION
}
