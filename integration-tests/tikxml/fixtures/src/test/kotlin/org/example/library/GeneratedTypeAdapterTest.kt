package org.example.library

import com.tickaroo.tikxml.TikXml
import okio.Buffer
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** Reads and writes XML through the type adapters Tikxml generated, whichever tool ran it. */
class GeneratedTypeAdapterTest {
    private val tikXml = TikXml.Builder().exceptionOnUnreadXml(false).build()

    @Test
    fun readsNestedElementsThroughSetters() {
        val library = read<Library>(LIBRARY_XML)

        assertEquals("City", library.name)
        val book = library.books!!.single()
        assertEquals(7, book.id)
        assertEquals("Heat", book.title)
        assertEquals(1995, book.year)
        assertEquals(true, book.available)
    }

    @Test
    fun writesWhatItRead() {
        val output = Buffer()
        tikXml.write(output, read<Library>(LIBRARY_XML))

        assertEquals("Heat", read<Library>(output.readUtf8()).books!!.single().title)
    }

    @Test
    fun createsAnImmutableClassThroughItsConstructor() {
        assertEquals(Author(3, "Mann"), read<Author>("""<author id="3"><name>Mann</name></author>"""))
    }

    private inline fun <reified T> read(xml: String): T = tikXml.read(Buffer().writeUtf8(xml), T::class.java)

    private companion object {
        const val LIBRARY_XML =
            """<library name="City"><book id="7"><title>Heat</title><published>1995</published><available>true</available></book></library>"""
    }
}
