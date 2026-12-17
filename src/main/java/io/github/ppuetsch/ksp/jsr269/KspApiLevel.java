package io.github.ppuetsch.ksp.jsr269;

import com.google.devtools.ksp.symbol.KSPropertyDeclaration;
import java.util.Arrays;

/**
 * What the KSP release the build runs on offers beyond the oldest one the bridge supports. The bridge is compiled
 * against the newest KSP API, but runs on any KSP 2 release; a method that KSP lacks would fail with
 * {@link NoSuchMethodError}.
 */
final class KspApiLevel {

    /** KSP 2.3.12 made backing fields declarations of their own; before, their annotations stay on the property. */
    static final boolean BACKING_FIELDS = declares(KSPropertyDeclaration.class, "getBackingField");

    private KspApiLevel() {}

    private static boolean declares(Class<?> type, String methodName) {
        return Arrays.stream(type.getMethods())
                .anyMatch(method -> method.getName().equals(methodName));
    }
}
