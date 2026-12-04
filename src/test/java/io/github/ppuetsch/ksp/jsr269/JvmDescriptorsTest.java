package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import javax.lang.model.type.TypeKind;
import org.junit.jupiter.api.Test;

class JvmDescriptorsTest {

    @Test
    void methodDescriptorSplitsIntoParametersAndReturnType() {
        final var descriptor =
                JvmDescriptors.parseMethod("(I[[JLjava/lang/String;[Ljava/util/List;Z)Ljava/lang/Object;");

        assertEquals(List.of("I", "[[J", "Ljava/lang/String;", "[Ljava/util/List;", "Z"), descriptor.parameterTypes());
        assertEquals("Ljava/lang/Object;", descriptor.returnType());
        assertEquals(5, descriptor.parameterCount());
        assertEquals("[[J", descriptor.parameterType(1));
        assertNull(descriptor.parameterType(5));
    }

    @Test
    void methodWithoutParameters() {
        final var descriptor = JvmDescriptors.parseMethod("()V");

        assertEquals(List.of(), descriptor.parameterTypes());
        assertEquals("V", descriptor.returnType());
    }

    @Test
    void signaturesThatAreNoMethodDescriptorsAreUnknown() {
        assertEquals(JvmDescriptors.MethodDescriptor.UNKNOWN, JvmDescriptors.parseMethod(null));
        assertEquals(JvmDescriptors.MethodDescriptor.UNKNOWN, JvmDescriptors.parseMethod("Ljava/lang/String;"));
        assertNull(JvmDescriptors.MethodDescriptor.UNKNOWN.parameterType(0));
    }

    @Test
    void primitivesAreSingleLetters() {
        assertEquals(TypeKind.INT, JvmDescriptors.primitiveKind("I"));
        assertEquals(TypeKind.VOID, JvmDescriptors.primitiveKind("V"));
        assertNull(JvmDescriptors.primitiveKind("Ljava/lang/Integer;"));
        assertNull(JvmDescriptors.primitiveKind("X"));
        assertNull(JvmDescriptors.primitiveKind("[I"));
    }

    @Test
    void arraysAndTheirComponents() {
        assertTrue(JvmDescriptors.isArray("[I"));
        assertFalse(JvmDescriptors.isArray("I"));
        assertEquals("[Ljava/lang/String;", JvmDescriptors.componentOf("[[Ljava/lang/String;"));
    }
}
