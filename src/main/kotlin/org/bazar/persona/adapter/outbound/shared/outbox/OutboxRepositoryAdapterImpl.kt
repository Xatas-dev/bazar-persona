package org.bazar.persona.adapter.outbound.shared.outbox

import org.bazar.persona.infra.config.app.AppConfigurationProperties
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional
import java.time.Duration
import java.time.Instant

@Repository
class OutboxRepositoryAdapterImpl(
    private val appConfigurationProperties: AppConfigurationProperties,
    private val outboxRepository: OutboxRepository
) : OutboxRepositoryAdapter {

    private val batchSize by lazy {
        appConfigurationProperties.database.batchSize
    }

    @Transactional
    override fun insertAll(entities: List<OutboxEntity>) {
        entities.forEach {
            outboxRepository.insert(it.entity, it.entityId, it.payload, it.status, it.updatedAt, it.createdAt)
        }
    }

    @Transactional
    override fun findAndLockNextBatchByEntity(entity: OutboxEntityType) =
        outboxRepository.findAndLockNextBatchWhereEntity(entity, batchSize)

    @Transactional
    override fun updateAllSetStatus(entities: List<OutboxEntity>) {
        val updatedAt = Instant.now()
        entities.groupBy { it.status }.forEach { (status, outboxes) ->
            outboxes.mapNotNull { it.id }.chunked(batchSize).forEach { ids ->
                outboxRepository.updateStatus(ids, status, updatedAt)
            }
        }
    }

    @Transactional
    override fun resetLock(threshold: Duration): Int {
        val now = Instant.now()
        return outboxRepository.resetLock(now.minus(threshold), now, batchSize)
    }

}
