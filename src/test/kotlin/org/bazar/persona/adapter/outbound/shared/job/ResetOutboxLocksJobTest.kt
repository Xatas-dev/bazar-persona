package org.bazar.persona.adapter.outbound.shared.job

import org.assertj.core.api.Assertions.assertThat
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntity
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxRepositoryAdapter
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxStatus
import org.bazar.persona.config.BaseIntegrationTest
import org.bazar.persona.utils.OutboxTestHelper
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import java.time.Instant

class ResetOutboxLocksJobTest : BaseIntegrationTest() {

    @Autowired
    private lateinit var resetOutboxLocksJob: ResetOutboxLocksJob

    @Autowired
    private lateinit var outboxRepositoryAdapter: OutboxRepositoryAdapter

    @Autowired
    private lateinit var outboxTestHelper: OutboxTestHelper

    @Test
    fun resetOutboxLocksJob_resetsStuckOutboxToNew() {
        //given
        val stuckSince = Instant.now().minusSeconds(120)
        insertInProgress(updatedAt = stuckSince)

        //when
        resetOutboxLocksJob.run()

        //then
        val outbox = outboxTestHelper.findAll().single()
        assertThat(outbox.status).isEqualTo(OutboxStatus.NEW)
        assertThat(outbox.updatedAt).isAfter(stuckSince)
    }

    @Test
    fun resetOutboxLocksJob_doesNotAffectFreshOutboxes() {
        //given
        insertInProgress(updatedAt = Instant.now())

        //when
        resetOutboxLocksJob.run()

        //then
        assertThat(outboxTestHelper.findAll().single().status).isEqualTo(OutboxStatus.IN_PROGRESS)
    }

    private fun insertInProgress(updatedAt: Instant) = outboxRepositoryAdapter.insertAll(
        listOf(
            OutboxEntity(
                entity = OutboxEntityType.USER,
                entityId = "1",
                payload = "{}",
                status = OutboxStatus.IN_PROGRESS,
                updatedAt = updatedAt
            )
        )
    )
}
