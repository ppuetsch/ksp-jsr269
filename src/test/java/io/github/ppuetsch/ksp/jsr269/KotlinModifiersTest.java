package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.devtools.ksp.processing.Resolver;
import com.google.devtools.ksp.processing.SymbolProcessor;
import com.google.devtools.ksp.symbol.KSAnnotated;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.lang.model.element.Element;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Checks the modifiers of members whose Java form differs from their Kotlin declaration, against
 * {@code javap -p} on the class file Kotlin compiles from the same source.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class KotlinModifiersTest {

    private static final String DELIVERY_KT = """
            package org.example.modifiers

            class Delivery {
                @JvmField var trackingCode: String? = null
                @Volatile var status: String? = null
                @Transient var cachedRoute: String? = null
            }

            open class Shipment {
                @Volatile open var estimatedArrival: String? = null
            }
            """;

    private final Map<String, String> modifiersByMember = new TreeMap<>();

    @BeforeAll
    void readModifiersOfMembers(@TempDir Path workingDirectory) {
        new KspCompilation(workingDirectory)
                .source("org/example/modifiers/Delivery.kt", DELIVERY_KT)
                .run(environment -> new SymbolProcessor() {
                    @Override
                    public List<KSAnnotated> process(Resolver resolver) {
                        final var model = new KspModel(Set.of());
                        model.beginRound(resolver);
                        for (String className : List.of("Delivery", "Shipment")) {
                            for (Element member : model.typeElement("org.example.modifiers." + className)
                                    .getEnclosedElements()) {
                                modifiersByMember.put(
                                        className + " " + member.getKind() + " " + member.getSimpleName(),
                                        sortedModifiers(member));
                            }
                        }
                        return List.of();
                    }
                });
    }

    private static String sortedModifiers(Element member) {
        return member.getModifiers().stream().map(Object::toString).sorted().collect(Collectors.joining(" "));
    }

    @ParameterizedTest
    @CsvSource(
            delimiter = '|',
            value = {
                "Delivery CONSTRUCTOR <init>         | public",
                "Delivery FIELD trackingCode         | public",
                "Delivery FIELD status               | private volatile",
                "Delivery METHOD getStatus           | final public",
                "Delivery METHOD setStatus           | final public",
                "Delivery FIELD cachedRoute          | private transient",
                "Delivery METHOD getCachedRoute      | final public",
                "Delivery METHOD setCachedRoute      | final public",
                "Shipment FIELD estimatedArrival     | private volatile",
                "Shipment METHOD getEstimatedArrival | public",
                "Shipment METHOD setEstimatedArrival | public",
            })
    void membersHaveTheModifiersOfTheClassFile(String member, String expectedModifiers) {
        assertEquals(expectedModifiers, modifiersByMember.get(member), () -> "all members: " + modifiersByMember);
    }

    @ParameterizedTest
    @CsvSource({"Delivery METHOD getTrackingCode", "Delivery METHOD setTrackingCode"})
    void aJvmFieldHasNoAccessors(String accessor) {
        assertEquals(null, modifiersByMember.get(accessor), () -> "all members: " + modifiersByMember);
    }
}
