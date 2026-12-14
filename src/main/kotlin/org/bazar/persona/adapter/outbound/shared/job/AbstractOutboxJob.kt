package org.bazar.persona.adapter.outbound.shared.job

import io.github.oshai.kotlinlogging.KotlinLogging.logger
import org.bazar.persona.adapter.outbound.shared.kafka.KafkaSenderAdapter
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxRepositoryAdapter
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxStatus
import org.bazar.persona.infra.config.kafka.ProducerProperties
import java.time.Instant

abstract class AbstractOutboxJob(
    private val outboxRepositoryAdapter: OutboxRepositoryAdapter,
    private val kafkaSenderAdapter: KafkaSenderAdapter
) {

    abstract val entityType: OutboxEntityType
    abstract val producerConfig: ProducerProperties

    private val log by lazy { logger("${entityType.name.lowercase()}-outbox-job") }

    fun process() {
        if (!producerConfig.enabled) {
            log.warn { "${producerConfig.name} is disabled, skipping outboxes" }
            return
        }

        val resultingOutboxes = outboxRepositoryAdapter.findAndLockNextBatchByEntity(entityType).sortedBy { it.id }.map {
            it to kafkaSenderAdapter.send(producerConfig.name, it.entityId, it.payload)
        }.map { (outbox, future) ->
            runCatching { future.join() }
                .onSuccess { outbox.status = OutboxStatus.DONE }
                .onFailure {
                    log.warn(it) { "Failed to send outbox ${outbox.entityId}" }
                    outbox.status = OutboxStatus.ERROR
                }
            outbox.updatedAt = Instant.now()
            return@map outbox
        }

        outboxRepositoryAdapter.updateAllSetStatus(resultingOutboxes)
    }

}
