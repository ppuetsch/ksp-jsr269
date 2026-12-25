package io.github.ppuetsch.ksp.jsr269;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.ppuetsch.ksp.jsr269.probe.Tag;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import javax.lang.model.element.Element;
import javax.lang.model.element.ElementKind;
import javax.lang.model.element.TypeElement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/**
 * Members that exist in the class file but not in the Kotlin source, or look different there. The expected members are
 * what a processor sees of the same source under kapt with Kotlin 2.5.0.
 */
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ClassFileMembersTest {

    private static final String SOURCES = """
            package demo

            import io.github.ppuetsch.ksp.jsr269.probe.Tag

            class Setters {
                var restricted: String = ""
                    protected set
                lateinit var hidden: String
                    private set
                lateinit var inherited: String
                    protected set
            }

            class Internals internal constructor() {
                internal fun work() {}
            }

            class Defaults(val count: Int = 0, val label: String = "")

            class DefaultsAndOwn(val count: Int = 0) {
                constructor() : this(1)
            }

            class PrivateDefaults private constructor(val count: Int = 0)

            sealed class SealedDefaults(val count: Int = 0)

            open class Overloads @JvmOverloads constructor(val first: Int, val second: String = "") {
                @JvmOverloads open fun call(first: Int = 1, middle: String, vararg last: String) {}
            }

            class WithCompanion {
                companion object {
                    const val TABLE = "books"
                    val plain = "p"
                    @JvmStatic fun create(): WithCompanion = WithCompanion()
                }
            }

            open class WithProtectedCompanion {
                protected companion object Factory
            }

            interface WithConstants {
                companion object {
                    const val LIMIT = 3
                    val other = 4
                }
            }

            object Single {
                @JvmStatic fun util() {}
            }

            interface Named {
                val name: String
                val display: String get() = name
            }

            class Annotated {
                @Tag("on the property") val tagged: String = ""
                @field:Tag("on the field") val fieldTagged: String = ""
            }

            private class TopLevelPrivate
            """;

    private final Map<String, String> membersByType = new TreeMap<>();
    private String tagCounts = "";

    @BeforeAll
    void readMembers(@TempDir Path workingDirectory) {
        final var result = new KspCompilation(workingDirectory)
                .source("demo/Sources.kt", SOURCES)
                .runProcessors(ProbeProcessor.supporting("*")
                        .inspecting((round, environment) -> round.getRootElements().stream()
                                .map(TypeElement.class::cast)
                                .forEach(this::readMembers)));
        assertEquals(List.of(), result.errors());
    }

    private static String tagCountsOf(TypeElement annotated) {
        return annotated.getEnclosedElements().stream()
                .filter(member -> member.getKind() == ElementKind.FIELD)
                .map(field -> field.getAnnotationsByType(Tag.class).length + " on " + field)
                .collect(Collectors.joining(", "));
    }

    private void readMembers(TypeElement type) {
        if (type.getSimpleName().contentEquals("Annotated")) {
            tagCounts = tagCountsOf(type);
        }
        final var members = type.getEnclosedElements().stream()
                .filter(member -> !(member instanceof TypeElement))
                .map(ClassFileMembersTest::description)
                .sorted()
                .collect(Collectors.joining("\n"));
        membersByType.put(type.getQualifiedName().toString().substring("demo.".length()), members);
        type.getEnclosedElements().stream()
                .filter(TypeElement.class::isInstance)
                .map(TypeElement.class::cast)
                .forEach(this::readMembers);
        membersByType.put("modifiers of " + type.getSimpleName(), modifiers(type));
    }

    private static String description(Element member) {
        return (modifiers(member) + " " + member).strip();
    }

    /** Without {@code @Target}, an annotation belongs to the property, which Java cannot see. */
    @Test
    void anAnnotationForAnyTargetIsNotOnTheField() {
        assertEquals("0 on tagged, 1 on fieldTagged", tagCounts);
    }

    private static String modifiers(Element element) {
        return element.getModifiers().stream().sorted().map(Object::toString).collect(Collectors.joining(" "));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                """
                Setters
                private hidden
                private restricted
                protected final setInherited(java.lang.String)
                protected final setRestricted(java.lang.String)
                protected inherited
                public Setters()
                public final getHidden()
                public final getInherited()
                public final getRestricted()""",
                """
                Internals
                public Internals()
                public final work$main()""",
                """
                Defaults
                private final count
                private final label
                public Defaults()
                public Defaults(int,java.lang.String)
                public final getCount()
                public final getLabel()""",
                """
                DefaultsAndOwn
                private final count
                public DefaultsAndOwn()
                public DefaultsAndOwn(int)
                public final getCount()""",
                """
                PrivateDefaults
                private PrivateDefaults(int)
                private final count
                public final getCount()""",
                """
                SealedDefaults
                private SealedDefaults(int)
                private final count
                public final getCount()""",
                """
                Overloads
                private final first
                private final second
                public Overloads(int)
                public Overloads(int,java.lang.String)
                public call(int,java.lang.String,java.lang.String[])
                public final call(java.lang.String,java.lang.String[])
                public final getFirst()
                public final getSecond()""",
                """
                WithCompanion
                private static final plain
                public WithCompanion()
                public static final Companion
                public static final TABLE
                public static final create()""",
                """
                WithCompanion.Companion
                private Companion()
                public final create()
                public final getPlain()""",
                """
                WithProtectedCompanion
                protected static final Factory
                public WithProtectedCompanion()""",
                """
                WithConstants
                public static final Companion
                public static final LIMIT""",
                """
                WithConstants.Companion
                private Companion()
                private static final other
                public final getOther()
                public static final LIMIT""",
                """
                Single
                private Single()
                public static final INSTANCE
                public static final util()""",
                """
                Named
                public abstract getName()
                public default getDisplay()""",
                """
                modifiers of SealedDefaults
                public abstract""",
                """
                modifiers of TopLevelPrivate
                final""",
            })
    void membersAreThoseOfTheClassFile(String typeAndMembers) {
        final int endOfType = typeAndMembers.indexOf('\n');

        assertEquals(
                typeAndMembers.substring(endOfType + 1), membersByType.get(typeAndMembers.substring(0, endOfType)));
    }
}
