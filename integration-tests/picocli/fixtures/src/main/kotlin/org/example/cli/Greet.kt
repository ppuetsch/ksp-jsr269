package org.example.cli

import picocli.CommandLine.Command
import picocli.CommandLine.Option
import picocli.CommandLine.Parameters
import java.io.PrintWriter
import java.util.concurrent.Callable

/**
 * A command-line tool as picocli users write it in Kotlin: options and parameters on properties, a subcommand and a
 * mixin of the standard help options.
 */
@Command(
    name = "greet",
    mixinStandardHelpOptions = true,
    version = ["greet 1.0"],
    description = ["Greets people by name."],
    subcommands = [Farewell::class],
)
class Greet(
    private val output: PrintWriter,
) : Callable<Int> {
    @Option(names = ["-c", "--count"], description = ["How often to greet each person."])
    var count: Int = 1

    @Option(names = ["--greeting"], description = ["The word to greet with."])
    var greeting: String = "Hello"

    @Option(names = ["--style"], description = ["Valid values: \${COMPLETION-CANDIDATES}."])
    var style: Style = Style.PLAIN

    @Parameters(paramLabel = "NAME", arity = "1..*", description = ["The people to greet."])
    var names: List<String> = emptyList()

    override fun call(): Int {
        repeat(count) { names.forEach { name -> output.println(style.apply("$greeting, $name")) } }
        output.flush()
        return 0
    }
}

enum class Style {
    PLAIN,
    SHOUTING,
    ;

    fun apply(text: String): String = if (this == SHOUTING) "${text.uppercase()}!" else text
}

@Command(name = "farewell", description = ["Says goodbye."])
class Farewell : Runnable {
    @Parameters(index = "0", paramLabel = "NAME")
    var name: String = ""

    @Option(names = ["--wave"], negatable = true)
    var wave: Boolean = true

    override fun run() = Unit
}
