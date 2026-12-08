package org.example.values

import org.immutables.value.Value

@Value.Immutable
interface Author {
    val name: String
    val email: String?
}

@Value.Immutable
abstract class Book {
    abstract val title: String
    abstract val subtitle: String?
    abstract val authors: List<Author>
    abstract val tags: Set<String>

    @Value.Default
    open fun edition(): Int = 1

    @Value.Derived
    open fun displayTitle(): String = subtitle?.let { "$title: $it" } ?: title

    @Value.Check
    protected fun check() {
        require(title.isNotBlank()) { "a book needs a title" }
    }
}
