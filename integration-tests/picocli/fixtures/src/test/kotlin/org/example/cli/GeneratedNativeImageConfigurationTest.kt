package org.example.cli

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import picocli.CommandLine
import java.io.PrintWriter
import java.io.StringWriter

/**
 * Reads the GraalVM configuration picocli-codegen generated, whichever tool ran it, and runs the command it describes.
 */
class GeneratedNativeImageConfigurationTest {
    private val reflection: String =
        requireNotNull(javaClass.classLoader.getResource("$CONFIGURATION_DIRECTORY/reflect-config.json")).readText()

    @Test
    fun registersCommandsForReflection() {
        listOf("org.example.cli.Greet", "org.example.cli.Farewell")
            .forEach { command -> assertTrue(reflection.contains("\"name\" : \"$command\""), command) }
    }

    @Test
    fun registersOptionAndParameterFields() {
        listOf("count", "greeting", "style", "names", "wave")
            .forEach { field -> assertTrue(reflection.contains("\"name\" : \"$field\""), field) }
    }

    @Test
    fun runsTheDescribedCommand() {
        val output = StringWriter()
        val exitCode = CommandLine(Greet(PrintWriter(output))).execute("--count", "2", "--style", "SHOUTING", "Ada")
        assertEquals(0, exitCode)
        assertEquals(listOf("HELLO, ADA!", "HELLO, ADA!"), output.toString().lines().filter(String::isNotEmpty))
    }

    private companion object {
        const val CONFIGURATION_DIRECTORY = "META-INF/native-image/picocli-generated"
    }
}
