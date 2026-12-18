package org.example.factories

import com.google.auto.factory.AutoFactory
import com.google.auto.factory.Provided
import java.time.Clock
import java.time.Instant

class Engine(
    val horsePower: Int,
)

/** A provided dependency next to a value the caller passes. */
@AutoFactory
class Car(
    @Provided private val engine: Engine,
    val color: String,
) {
    fun describe(): String = "$color car with ${engine.horsePower} hp"
}

interface BicycleMaker {
    fun create(gears: Int): Bicycle
}

/** A factory with its own name that implements an interface. */
@AutoFactory(className = "BicycleWorkshop", implementing = [BicycleMaker::class])
class Bicycle(
    val gears: Int,
)

/** One factory method per constructor, a nullable parameter and a generic one. */
@AutoFactory
class Ticket(
    @Provided private val clock: Clock,
    val seat: String?,
    val extras: List<String>,
) {
    constructor(
        @Provided clock: Clock,
    ) : this(clock, null, emptyList())

    val issuedAt: Instant = clock.instant()
}
