package org.example.library

import io.quarkus.data.hibernate.RecordEntity
import io.quarkus.data.hibernate.RecordRepository
import jakarta.data.repository.Find
import jakarta.data.repository.Query
import jakarta.persistence.Entity

@Entity
class Book : RecordEntity() {
    var title: String = ""
    var pages: Int = 0

    interface Repo : RecordRepository<Book> {
        @Find
        fun findByTitle(title: String): List<Book>

        @Query("where pages > :minimum order by pages")
        fun longerThan(minimum: Int): List<Book>
    }
}
