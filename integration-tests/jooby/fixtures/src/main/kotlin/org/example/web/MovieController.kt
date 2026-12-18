package org.example.web

import io.jooby.annotation.GET
import io.jooby.annotation.POST
import io.jooby.annotation.Path
import io.jooby.annotation.PathParam
import io.jooby.annotation.QueryParam

@Path("/movies")
class MovieController {
    private val titles = mutableListOf("Alien", "Heat")

    @GET
    fun list(
        @QueryParam limit: Int?,
    ): String = titles.take(limit ?: titles.size).joinToString()

    @GET("/{index}")
    fun byIndex(
        @PathParam index: Int,
    ): String = titles[index]

    @POST
    fun add(
        @QueryParam title: String,
    ): String {
        titles += title
        return "added $title"
    }
}
