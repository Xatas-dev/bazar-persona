package org.bazar.persona.application.user.service

import io.github.oshai.kotlinlogging.KotlinLogging
import org.bazar.persona.adapter.inbound.user.rest.toUserDtoResponse
import org.bazar.persona.adapter.inbound.user.rest.toUserDtoResponseV2
import org.bazar.persona.application.shared.port.out.CurrentUserProvider
import org.bazar.persona.application.shared.port.out.EventPublisher
import org.bazar.persona.application.user.model.UserWithAvatar
import org.bazar.persona.application.user.port.out.UserRepositoryPort
import org.bazar.persona.application.user_avatar.port.out.UserAvatarRepositoryPort
import org.bazar.persona.domain.user.User
import org.bazar.persona.domain.user.UserDomainEvent
import org.bazar.persona.model.UserDtoResponse
import org.bazar.persona.model.UserDtoResponseV2
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

@Service
class IAMGetUserService(
    private val userRepositoryPort: UserRepositoryPort,
    private val currentUserProvider: CurrentUserProvider,
    private val userAvatarRepositoryPort: UserAvatarRepositoryPort,
    private val eventPublisher: EventPublisher
) {

    private val logger = KotlinLogging.logger { }

    @Deprecated("Deprecated since 1.0.1, will be removed in 1.0.3")
    @Transactional
    fun execute(): UserWithAvatar {
        val userId = currentUserProvider.id
        val username = currentUserProvider.username
        return userRepositoryPort.findById(userId)?.toUserWithAvatar(null) ?: run {
            createUser(userId, username).toUserWithAvatar(null)
        }
    }

    @Transactional
    fun executeV2(): UserWithAvatar {
        val userId = currentUserProvider.id
        val username = currentUserProvider.username
        val activeAvatar = userAvatarRepositoryPort.findActiveAvatarByUserId(userId)
        return userRepositoryPort.findById(userId)?.toUserWithAvatar(activeAvatar) ?: run {
            createUser(userId, username).toUserWithAvatar(activeAvatar)
        }
    }

    private fun createUser(userId: UUID, username: String): User {
        logger.info { "Haven't found user, saving new from jwt token, userId = $userId" }
        val user = userRepositoryPort.insert(
            User(
                id = userId,
                username = username,
                displayName = username
            )
        )
        eventPublisher.publish(
            UserDomainEvent.Created(
                userId = user.id,
                updatedAt = user.updatedAt,
                username = user.username,
                displayName = user.displayName
            )
        )
        return user
    }

}
