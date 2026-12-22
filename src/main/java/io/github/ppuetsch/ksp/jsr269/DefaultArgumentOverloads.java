package io.github.ppuetsch.ksp.jsr269;

import static io.github.ppuetsch.ksp.jsr269.KotlinInterop.toList;

import com.google.devtools.ksp.symbol.ClassKind;
import com.google.devtools.ksp.symbol.KSClassDeclaration;
import com.google.devtools.ksp.symbol.KSFunctionDeclaration;
import com.google.devtools.ksp.symbol.KSValueParameter;
import com.google.devtools.ksp.symbol.Modifier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * The shorter signatures Kotlin compiles for default arguments, which KSP does not list: those {@code @JvmOverloads}
 * asks for, and the constructor without parameters of a class whose primary constructor has only parameters with
 * defaults. Processors depend on them: MapStruct, for example, creates a target with the constructor without
 * parameters if there is one.
 */
final class DefaultArgumentOverloads {

    private static final String JVM_OVERLOADS = "kotlin.jvm.JvmOverloads";
    private static final Set<Modifier> WITHOUT_IMPLICIT_CONSTRUCTOR =
            Set.of(Modifier.INNER, Modifier.SEALED, Modifier.VALUE, Modifier.INLINE);

    private DefaultArgumentOverloads() {}

    /**
     * The parameters of every overload, shortest first and without the declared signature: each one leaves out
     * one more parameter with a default, from the last to the first.
     */
    static List<List<KSValueParameter>> ofFunction(KspModel model, KSFunctionDeclaration function) {
        if (!model.hasAnnotation(function, JVM_OVERLOADS)) {
            return List.of();
        }
        final var parameters = function.getParameters();
        final long defaultCount =
                parameters.stream().filter(KSValueParameter::getHasDefault).count();
        final var overloads = new ArrayList<List<KSValueParameter>>();
        for (int keptDefaults = 0; keptDefaults < defaultCount; keptDefaults++) {
            overloads.add(withFirstDefaults(parameters, keptDefaults));
        }
        return List.copyOf(overloads);
    }

    private static List<KSValueParameter> withFirstDefaults(List<KSValueParameter> parameters, int keptDefaults) {
        final var kept = new ArrayList<KSValueParameter>();
        int defaultsSeen = 0;
        for (var parameter : parameters) {
            if (!parameter.getHasDefault()) {
                kept.add(parameter);
            } else if (defaultsSeen++ < keptDefaults) {
                kept.add(parameter);
            }
        }
        return List.copyOf(kept);
    }

    /** Whether Kotlin adds a constructor without parameters that calls the primary one with all of its defaults. */
    static boolean hasImplicitConstructor(KspModel model, KSClassDeclaration declaration) {
        final var primaryConstructor = declaration.getPrimaryConstructor();
        return primaryConstructor != null
                && declaration.getClassKind() == ClassKind.CLASS
                && declaration.getModifiers().stream().noneMatch(WITHOUT_IMPLICIT_CONSTRUCTOR::contains)
                && !primaryConstructor.getModifiers().contains(Modifier.PRIVATE)
                && hasOnlyDefaults(primaryConstructor)
                && !declaresConstructorWithoutParameters(model, declaration);
    }

    private static boolean hasOnlyDefaults(KSFunctionDeclaration function) {
        return !function.getParameters().isEmpty()
                && function.getParameters().stream().allMatch(KSValueParameter::getHasDefault);
    }

    private static boolean declaresConstructorWithoutParameters(KspModel model, KSClassDeclaration declaration) {
        return toList(declaration.getDeclarations()).stream()
                .filter(KSFunctionDeclaration.class::isInstance)
                .map(KSFunctionDeclaration.class::cast)
                .filter(MemberCollector::isConstructor)
                .anyMatch(constructor -> constructor.getParameters().isEmpty()
                        || ofFunction(model, constructor).stream().anyMatch(List::isEmpty));
    }
}
