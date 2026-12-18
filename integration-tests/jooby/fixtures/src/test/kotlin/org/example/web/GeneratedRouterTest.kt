package org.example.web

import io.jooby.Jooby
import io.jooby.test.MockContext
import io.jooby.test.MockRouter
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class GeneratedRouterTest {
    private val router =
        MockRouter(
            Jooby().apply { mvc(MovieController_()) },
        )

    @Test
    fun pathParametersAreConverted() {
        assertEquals("Heat", router.get("/movies/1").value())
    }

    @Test
    fun optionalQueryParametersMayBeLeftOut() {
        assertEquals("Alien, Heat", router.get("/movies").value())
        assertEquals("Alien", router.get("/movies", withQuery("limit=1")).value())
    }

    @Test
    fun postedQueryParametersReachTheController() {
        assertEquals("added Ronin", router.post("/movies", withQuery("title=Ronin")).value())
    }

    private fun withQuery(queryString: String) = MockContext().setQueryString(queryString)
}
