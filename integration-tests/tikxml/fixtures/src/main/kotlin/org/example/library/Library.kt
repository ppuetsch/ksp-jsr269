package org.example.library

import com.tickaroo.tikxml.annotation.Attribute
import com.tickaroo.tikxml.annotation.Element
import com.tickaroo.tikxml.annotation.PropertyElement
import com.tickaroo.tikxml.annotation.Xml

/** Mutable classes, which Tikxml fills through the setters of their properties. */
@Xml(name = "library")
class Library {
    @Attribute
    var name: String? = null

    @Element
    var books: List<Book>? = null
}

@Xml
class Book {
    @Attribute
    var id: Int = 0

    @PropertyElement
    var title: String? = null

    @PropertyElement(name = "published")
    var year: Int = 0

    @PropertyElement
    var available: Boolean = false
}

/**
 * An immutable class, which Tikxml creates through its annotated constructor. Since Kotlin 2.2 an annotation on a
 * constructor property also lands on its field unless it names the parameter as its target, and Tikxml refuses
 * annotated fields next to an annotated constructor.
 */
@Xml(name = "author")
data class Author(
    @param:Attribute val id: Int,
    @param:PropertyElement val name: String?,
)
