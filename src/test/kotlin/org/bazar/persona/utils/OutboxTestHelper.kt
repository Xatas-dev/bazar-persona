package org.bazar.persona.utils

import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntity
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxStatus
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Component

@Component
class OutboxTestHelper(
    private val jdbcTemplate: JdbcTemplate
) {
    fun findAll(): List<OutboxEntity> =
        jdbcTemplate.query(
            "select id, entity, entity_id, payload::text as payload, status, created_at, updated_at from outbox order by id"
        ) { rs, _ ->
            OutboxEntity(
                id = rs.getLong("id"),
                entity = OutboxEntityType.valueOf(rs.getString("entity")),
                entityId = rs.getString("entity_id"),
                payload = rs.getString("payload"),
                status = OutboxStatus.valueOf(rs.getString("status")),
                createdAt = rs.getTimestamp("created_at").toInstant(),
                updatedAt = rs.getTimestamp("updated_at").toInstant()
            )
        }
}
