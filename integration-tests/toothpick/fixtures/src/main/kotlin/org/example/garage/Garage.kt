package org.example.garage

import javax.inject.Inject
import javax.inject.Singleton

/** A singleton: Toothpick checks that its scope annotation is retained at runtime. */
@Singleton
class Fuel
    @Inject
    constructor()

class Engine
    @Inject
    constructor(
        val fuel: Fuel,
    )

/** Injected through a field and a method. */
class Car {
    @Inject
    lateinit var engine: Engine

    var servicedWith: Fuel? = null
        private set

    @Inject
    fun service(fuel: Fuel) {
        servicedWith = fuel
    }
}
