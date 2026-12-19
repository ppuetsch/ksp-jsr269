package org.example.catalog

import com.dslplatform.json.DslJson
import com.dslplatform.json.runtime.Settings
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Test
import java.io.ByteArrayOutputStream

/** Uses the converters dsl-json generated, whichever tool ran it; the basic setup has no reflection fallback. */
class CompiledConverterTest {
    private val dslJson = DslJson<Any>(Settings.basicSetup<Any>())

    @Test
    fun writesAndReadsAnImmutableClassThroughItsConstructor() {
        val movie = Movie("Heat", 1995, 8.3, listOf("crime"), Person("Michael Mann", 1943), Format.BLU_RAY)

        val json = write(movie)

        assertEquals(
            """{"title":"Heat","year":1995,"rating":8.3,"genres":["crime"],"director":{"name":"Michael Mann","born":1943},"format":"BLU_RAY"}""",
            json,
        )
        assertEquals(movie, read<Movie>(json))
    }

    @Test
    fun readsAMutableClassThroughItsSetters() {
        val ticket = read<Ticket>("""{"seat":"12C","price":1450,"vip":true}""")

        assertEquals("12C", ticket.seat)
        assertEquals(1450, ticket.price)
        assertEquals(true, ticket.vip)
    }

    private fun write(value: Any): String {
        assertNotNull(dslJson.tryFindWriter(value.javaClass), "no generated converter for ${value.javaClass}")
        val output = ByteArrayOutputStream()
        dslJson.serialize(value, output)
        return output.toString(Charsets.UTF_8)
    }

    private inline fun <reified T> read(json: String): T {
        val bytes = json.toByteArray()
        return requireNotNull(dslJson.deserialize(T::class.java, bytes, bytes.size))
    }
}
