package org.example.library

import io.quarkus.test.junit.QuarkusTest
import jakarta.inject.Inject
import jakarta.transaction.Transactional
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@QuarkusTest
class BookRepositoryTest {
    @Inject
    lateinit var books: Book.Repo

    @Test
    @Transactional
    fun findsBooksThroughTheGeneratedRepository() {
        books.insert(Book().apply { title = "Short"; pages = 90 })
        books.insert(Book().apply { title = "Long"; pages = 900 })

        assertEquals(listOf("Long"), books.findByTitle("Long").map { it.title })
        assertEquals(listOf("Long"), books.longerThan(100).map { it.title })
    }
}
