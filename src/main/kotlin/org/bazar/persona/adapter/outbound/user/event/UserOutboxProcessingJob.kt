package org.bazar.persona.adapter.outbound.user.event

import org.bazar.persona.adapter.outbound.shared.job.AbstractOutboxJob
import org.bazar.persona.adapter.outbound.shared.kafka.KafkaSenderAdapter
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxRepositoryAdapter
import org.bazar.persona.infra.config.kafka.KafkaProperties
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

/** Sends `USER` outbox rows to the `user-events` producer topic, keyed by userId, in `id` order. */
@Component
@ConditionalOnProperty(value = ["app.jobs.user-outbox.enabled"], havingValue = "true")
class UserOutboxProcessingJob(
    outboxRepositoryAdapter: OutboxRepositoryAdapter,
    kafkaSenderAdapter: KafkaSenderAdapter,
    kafkaProperties: KafkaProperties,
) : AbstractOutboxJob(outboxRepositoryAdapter, kafkaSenderAdapter) {

    override val entityType = OutboxEntityType.USER
    override val producerConfig by lazy {
        kafkaProperties.producers["user-events"]
            ?: throw IllegalStateException("No producer config found for user-events")
    }

    @Scheduled(fixedDelay = 2000)
    fun run() = process()

}
