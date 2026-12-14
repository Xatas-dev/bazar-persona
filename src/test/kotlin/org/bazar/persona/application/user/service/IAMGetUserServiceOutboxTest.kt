package org.bazar.persona.application.user.service

import org.assertj.core.api.Assertions.assertThat
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxEntityType
import org.bazar.persona.adapter.outbound.shared.outbox.OutboxStatus
import org.bazar.persona.adapter.outbound.user.event.UserEventDto
import org.bazar.persona.application.shared.port.out.CurrentUserProvider
import org.bazar.persona.application.user.port.out.UserRepositoryPort
import org.bazar.persona.config.BaseIntegrationTest
import org.bazar.persona.utils.OutboxTestHelper
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.test.context.bean.override.mockito.MockitoBean
import tools.jackson.databind.ObjectMapper
import java.util.UUID

class IAMGetUserServiceOutboxTest : BaseIntegrationTest() {

    @Autowired
    private lateinit var iamGetUserService: IAMGetUserService

    @Autowired
    private lateinit var userRepositoryPort: UserRepositoryPort

    @Autowired
    private lateinit var outboxTestHelper: OutboxTestHelper

    @Autowired
    private lateinit var objectMapper: ObjectMapper

    @MockitoBean
    private lateinit var currentUserProvider: CurrentUserProvider

    private val userId = UUID.randomUUID()

    @BeforeEach
    fun setUp() {
        whenever(currentUserProvider.id).thenReturn(userId)
        whenever(currentUserProvider.username).thenReturn("pens")
    }

    @Test
    fun newUser_writesUserCreatedOutbox() {
        //when
        iamGetUserService.executeV2()

        //then
        val outbox = outboxTestHelper.findAll().single()
        assertThat(outbox.entity).isEqualTo(OutboxEntityType.USER)
        assertThat(outbox.entityId).isEqualTo(userId.toString())
        assertThat(outbox.status).isEqualTo(OutboxStatus.NEW)

        val user = userRepositoryPort.findById(userId)!!
        val event = objectMapper.readValue(outbox.payload, UserEventDto::class.java)
        assertThat(event).isEqualTo(UserEventDto.Created(userId, event.updatedAt, "pens", "pens"))
        assertThat(event.updatedAt).isEqualTo(user.updatedAt)
    }

    @Test
    fun deprecatedV1_newUser_writesUserCreatedOutbox() {
        @Suppress("DEPRECATION")
        iamGetUserService.execute()

        assertThat(outboxTestHelper.findAll().single().entityId).isEqualTo(userId.toString())
    }

    @Test
    fun existingUser_doesNotWriteOutboxAgain() {
        iamGetUserService.executeV2()
        iamGetUserService.executeV2()

        assertThat(outboxTestHelper.findAll()).hasSize(1)
    }
}
