package org.example.garage

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Test
import toothpick.Toothpick

/** Injects through the factories and member injector Toothpick generated, whichever tool ran it. */
class GeneratedInjectionTest {
    private val scope = Toothpick.openScope(SCOPE_NAME)

    @AfterEach
    fun closeScope() {
        Toothpick.closeScope(SCOPE_NAME)
    }

    @Test
    fun injectsFieldsAndMethodsWithTheSingleton() {
        val car = Car()

        Toothpick.inject(car, scope)

        assertSame(car.engine.fuel, car.servicedWith)
        assertSame(scope.getInstance(Fuel::class.java), car.servicedWith)
    }

    private companion object {
        const val SCOPE_NAME = "garage"
    }
}
