package org.bazar.persona.domain.user

import java.time.Instant
import java.util.UUID

sealed interface UserDomainEvent {
    val userId: UUID

    /** The user's `updatedAt` after the change: last change to its public state. */
    val updatedAt: Instant

    data class Created(
        override val userId: UUID,
        override val updatedAt: Instant,
        val username: String,
        val displayName: String
    ) : UserDomainEvent
}
