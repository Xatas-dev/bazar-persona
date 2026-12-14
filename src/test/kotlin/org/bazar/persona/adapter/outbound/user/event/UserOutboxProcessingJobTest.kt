package org.bazar.persona.adapter.outbound.user.event

import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.atMost
import org.awaitility.kotlin.await
import org.awaitility.kotlin.untilAsserted
import org.awaitility.kotlin.withPollInterval
import org.bazar.persona.adapter.outbound.shared.kafka.KafkaSenderAdapter
import org.bazar.persona.domain.exceptions.KafkaSendingException
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntity
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxRepositoryAdapter
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxStatus
import org.bazar.persona.config.BaseIntegrationTest
import org.bazar.persona.infra.config.kafka.KafkaProperties
import org.bazar.persona.infra.config.kafka.ProducerProperties
import org.bazar.persona.utils.KafkaTestConsumer
import org.bazar.persona.utils.OutboxTestHelper
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import org.mockito.kotlin.any
import org.mockito.kotlin.doReturn
import org.mockito.kotlin.mock
import org.springframework.beans.factory.annotation.Autowired
import tools.jackson.databind.ObjectMapper
import java.time.Duration
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID
import java.util.concurrent.CompletableFuture

class UserOutboxProcessingJobTest : BaseIntegrationTest() {

    @Autowired
    lateinit var outboxRepositoryAdapter: OutboxRepositoryAdapter

    @Autowired
    lateinit var kafkaSenderAdapter: KafkaSenderAdapter

    @Autowired
    lateinit var kafkaProperties: KafkaProperties

    @Autowired
    lateinit var outboxTestHelper: OutboxTestHelper

    @Autowired
    lateinit var objectMapper: ObjectMapper

    @Test
    @DisplayName("process should send NEW USER outboxes to user events topic keyed by userId and mark them DONE")
    fun process_shouldSendUserEventsAndMarkDone() {
        //given
        val events = List(2) {
            UserEventDto.Created(UUID.randomUUID(), Instant.now().truncatedTo(ChronoUnit.MICROS), "pens", "Pens")
        }
        insert(events.map { outbox(it.userId.toString(), it) })

        KafkaTestConsumer(topic()).use { consumer ->
            //when
            job().process()

            //then
            await atMost Duration.ofSeconds(30) withPollInterval Duration.ofSeconds(1) untilAsserted {
                val received = consumer.poll()
                    .filter { r -> events.any { it.userId.toString() == r.key() } }
                    .map { objectMapper.readValue(it.value(), UserEventDto::class.java) }
                assertThat(received).containsExactlyInAnyOrderElementsOf(events)
            }
        }
        assertThat(outboxTestHelper.findAll())
            .hasSize(2)
            .allSatisfy {
                assertThat(it.status).isEqualTo(OutboxStatus.DONE)
                assertThat(it.updatedAt).isAfter(it.createdAt)
            }
    }

    @Test
    @DisplayName("process should not touch USER outboxes that are not NEW")
    fun process_shouldIgnoreNotNewOutboxes() {
        //given
        val key = UUID.randomUUID().toString()
        insert(listOf(outbox(key, "{}", OutboxStatus.DONE), outbox(key, "{}", OutboxStatus.ERROR)))

        //when
        job().process()

        //then
        assertThat(outboxTestHelper.findAll().map { it.status })
            .containsExactlyInAnyOrder(OutboxStatus.DONE, OutboxStatus.ERROR)
    }

    @Test
    @DisplayName("process should mark outbox ERROR when sending to kafka fails")
    fun process_whenSendFails_shouldMarkError() {
        //given
        insert(listOf(outbox(UUID.randomUUID().toString(), "{}")))
        val failingSender = mock<KafkaSenderAdapter> {
            on { send(any(), any(), any(), any()) } doReturn CompletableFuture.failedFuture(KafkaSendingException(topic(), "{}"))
        }

        //when
        job(sender = failingSender).process()

        //then
        assertThat(outboxTestHelper.findAll().single().status).isEqualTo(OutboxStatus.ERROR)
    }

    @Test
    @DisplayName("process should leave outboxes NEW when user-events producer is disabled")
    fun process_whenProducerDisabled_shouldSkip() {
        //given
        insert(listOf(outbox(UUID.randomUUID().toString(), "{}")))
        val disabled = KafkaProperties(mapOf(PRODUCER to ProducerProperties(topic(), enabled = false)))

        //when
        job(properties = disabled).process()

        //then
        assertThat(outboxTestHelper.findAll().single().status).isEqualTo(OutboxStatus.NEW)
    }

    private fun topic() = kafkaProperties.producers.getValue(PRODUCER).name

    private fun job(sender: KafkaSenderAdapter = kafkaSenderAdapter, properties: KafkaProperties = kafkaProperties) =
        UserOutboxProcessingJob(outboxRepositoryAdapter, sender, properties)

    private fun insert(outboxes: List<OutboxEntity>) = outboxRepositoryAdapter.insertAll(outboxes)

    private fun outbox(entityId: String, payload: Any, status: OutboxStatus = OutboxStatus.NEW) = OutboxEntity(
        entity = OutboxEntityType.USER,
        entityId = entityId,
        payload = payload as? String ?: objectMapper.writeValueAsString(payload),
        status = status
    )

    private companion object {
        const val PRODUCER = "user-events"
    }
}
