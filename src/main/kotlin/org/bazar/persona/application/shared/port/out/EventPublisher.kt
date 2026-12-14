package org.bazar.persona.application.shared.port.out

import org.bazar.persona.domain.user.UserDomainEvent

/** Must be called inside an active transaction: events are written to the outbox together with the data change. */
interface EventPublisher {
    fun publish(event: UserDomainEvent) = publishUserEvents(listOf(event))

    fun publishUserEvents(events: List<UserDomainEvent>)
}
