package org.bazar.persona.domain.user

import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.*

data class User(
    val id: UUID,
    val username: String,
    var displayName: String,
    val createdAt: Instant = now(),
    var updatedAt: Instant = now()
) {

    fun update(displayName: String): User {
        return copy(displayName = displayName, updatedAt = now())
    }

    private companion object {
        /** Truncated to the DB (timestamptz) precision, so in-memory values and published events match what is stored. */
        fun now(): Instant = Instant.now().truncatedTo(ChronoUnit.MICROS)
    }

}
