package org.example.catalog

import com.dslplatform.json.CompiledJson
import com.dslplatform.json.JsonAttribute

/** An immutable class, which dsl-json creates through its constructor. */
@CompiledJson
data class Movie(
    val title: String,
    val year: Int,
    val rating: Double?,
    val genres: List<String>,
    val director: Person?,
    val format: Format,
)

@CompiledJson
data class Person(
    val name: String,
    @JsonAttribute(name = "born") val birthYear: Int,
)

enum class Format { DIGITAL, BLU_RAY }

/** A mutable class, which dsl-json fills through its setters. */
@CompiledJson
class Ticket {
    var seat: String = ""
    var price: Long = 0
    var vip: Boolean = false
}
