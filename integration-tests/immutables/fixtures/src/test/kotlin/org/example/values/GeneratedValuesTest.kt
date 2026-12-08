package org.example.values

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Test

/**
 * Runs against the generated value classes, whichever tool generated them.
 */
class GeneratedValuesTest {
    private val ada: Author = ImmutableAuthor.builder().name("Ada").build()

    private val book: Book =
        ImmutableBook
            .builder()
            .title("Notes")
            .addAuthors(ada)
            .addTags("history", "computing")
            .build()

    @Test
    fun builderFillsDefaultAndDerivedAttributes() {
        assertEquals(1, book.edition())
        assertEquals("Notes", book.displayTitle())
        assertNull(book.subtitle)
        assertNull(ada.email)
    }

    @Test
    fun valuesAreEqualByContent() {
        val same = ImmutableBook.copyOf(book).withTags("history", "computing")

        assertEquals(book, same)
        assertEquals(book.hashCode(), same.hashCode())
    }

    @Test
    fun withersCopyAndRecomputeDerivedAttributes() {
        val second = ImmutableBook.copyOf(book).withSubtitle("Second Edition").withEdition(2)

        assertEquals("Notes: Second Edition", second.displayTitle())
        assertEquals(2, second.edition())
        assertEquals(listOf(ada), second.authors)
    }

    @Test
    fun checkRejectsInvalidValues() {
        assertThrows(IllegalArgumentException::class.java) { ImmutableBook.copyOf(book).withTitle(" ") }
    }
}
