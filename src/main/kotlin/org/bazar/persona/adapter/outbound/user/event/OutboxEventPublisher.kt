package org.bazar.persona.adapter.outbound.user.event

import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntity
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxRepositoryAdapter
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxStatus
import org.bazar.persona.application.shared.port.out.EventPublisher
import org.bazar.persona.domain.user.UserDomainEvent
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionSynchronizationManager
import tools.jackson.databind.ObjectMapper

@Service
class OutboxEventPublisher(
    private val outboxRepository: OutboxRepositoryAdapter,
    private val objectMapper: ObjectMapper
) : EventPublisher {

    override fun publishUserEvents(events: List<UserDomainEvent>) = insert(events.map { it.toOutbox() })

    private fun insert(outboxes: List<OutboxEntity>) {
        require(TransactionSynchronizationManager.isActualTransactionActive()) {
            "OutboxEventPublisher must be called within an active transaction"
        }
        if (outboxes.isNotEmpty()) outboxRepository.insertAll(outboxes)
    }

    private fun UserDomainEvent.toOutbox(): OutboxEntity = outbox(
        OutboxEntityType.USER,
        userId.toString(),
        when (this) {
            is UserDomainEvent.Created -> UserEventDto.Created(userId, updatedAt, username, displayName)
        }
    )

    private fun outbox(entity: OutboxEntityType, entityId: String, payload: Any) = OutboxEntity(
        entity = entity,
        entityId = entityId,
        payload = objectMapper.writeValueAsString(payload),
        status = OutboxStatus.NEW
    )
}
