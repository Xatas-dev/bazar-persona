package org.bazar.persona.adapter.outbound.shared.outbox

import org.springframework.data.jdbc.repository.query.Modifying
import org.springframework.data.jdbc.repository.query.Query
import org.springframework.data.repository.CrudRepository
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository
import java.time.Instant

/**
 * `payload` is `jsonb` in the DB but a String in [OutboxEntity], and Spring Data does not convert between them.
 * So every query casts it explicitly: `::jsonb` on write ([insert]), `::text` on read.
 * Do not use the inherited `save*`/`find*` methods for this table: they would bind/read the payload without the cast.
 */
@Repository
interface OutboxRepository : CrudRepository<OutboxEntity, Long> {

    @Modifying
    @Query(
        """
        insert into outbox (entity, entity_id, payload, status, updated_at, created_at)
        values (:entity, :entityId, :payload::jsonb, :status, :updatedAt, :createdAt)
        """
    )
    fun insert(
        @Param("entity") entity: OutboxEntityType,
        @Param("entityId") entityId: String,
        @Param("payload") payload: String,
        @Param("status") status: OutboxStatus,
        @Param("updatedAt") updatedAt: Instant,
        @Param("createdAt") createdAt: Instant
    ): Int

    @Query(
        """
        with to_lock as materialized (
            select id from outbox
            where status = 'NEW'
            and entity = :entity
            order by id
            limit :limit for update skip locked
        ) update outbox o
        set
           updated_at = now(),
           status = 'IN_PROGRESS'
        from to_lock tl
        where o.id = tl.id
        returning o.id, o.entity, o.entity_id, o.payload::text as payload, o.status, o.created_at, o.updated_at
        """
    )
    fun findAndLockNextBatchWhereEntity(
        @Param("entity") entity: OutboxEntityType,
        @Param("limit") limit: Int
    ): List<OutboxEntity>

    @Modifying
    @Query("update outbox set status = :status, updated_at = :updatedAt where id in (:ids)")
    fun updateStatus(
        @Param("ids") ids: Collection<Long>,
        @Param("status") status: OutboxStatus,
        @Param("updatedAt") updatedAt: Instant
    ): Int

    @Modifying
    @Query(
        """
        with to_reset as (
            select id from outbox
            where status = 'IN_PROGRESS' and updated_at < :threshold
            limit :limit
        )
        update outbox o set
            status = 'NEW',
            updated_at = :updatedAt
        from to_reset tr
        where o.id = tr.id
        """
    )
    fun resetLock(
        @Param("threshold") threshold: Instant,
        @Param("updatedAt") updatedAt: Instant,
        @Param("limit") limit: Int
    ): Int
}
