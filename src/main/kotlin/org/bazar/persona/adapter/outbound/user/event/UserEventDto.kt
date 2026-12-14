package org.bazar.persona.adapter.outbound.user.event

import com.fasterxml.jackson.annotation.JsonSubTypes
import com.fasterxml.jackson.annotation.JsonTypeInfo
import java.time.Instant
import java.util.UUID

/** Payload of outbox entity `USER` (producer `user-events`, key userId). */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.EXISTING_PROPERTY, property = "type")
@JsonSubTypes(
    JsonSubTypes.Type(UserEventDto.Created::class, name = "CREATE"),
)
sealed class UserEventDto {
    abstract val type: UserEventType
    abstract val userId: UUID
    abstract val updatedAt: Instant

    data class Created(
        override val userId: UUID,
        override val updatedAt: Instant,
        val username: String,
        val displayName: String
    ) : UserEventDto() {
        override val type = UserEventType.CREATE
    }
}

enum class UserEventType {
    CREATE
}
