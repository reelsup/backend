package com.reelsup.api.user.service

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.entity.User
import com.reelsup.api.user.exception.UserDuplicateProviderException
import com.reelsup.api.user.exception.UserNotFoundException
import com.reelsup.api.user.repository.UserRepository
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
class UserService(
    private val userRepository: UserRepository,
) {
    fun getUser(id: Long): User =
        userRepository
            .findById(id)
            .orElseThrow { UserNotFoundException(id) }

    fun getUsers(pageable: Pageable): Page<User> = userRepository.findAll(pageable)

    @Transactional
    fun createUser(request: CreateUserRequest): User {
        if (userRepository.existsByProviderAndProviderId(request.provider, request.providerId)) {
            throw UserDuplicateProviderException(request.provider.name, request.providerId)
        }

        val user =
            User(
                provider = request.provider,
                providerId = request.providerId,
                email = request.email,
                nickname = request.nickname,
                profileImageUrl = request.profileImageUrl,
            )

        return userRepository.save(user).also {
            logger.info { "User created: ${it.id}" }
        }
    }

    @Transactional
    fun updateUser(
        id: Long,
        request: UpdateUserRequest,
    ): User {
        val user = getUser(id)

        request.nickname?.let { user.nickname = it }
        request.profileImageUrl?.let { user.profileImageUrl = it }

        return user.also {
            logger.info { "User updated: ${it.id}" }
        }
    }

    @Transactional
    fun deleteUser(id: Long) {
        val user = getUser(id)
        user.softDelete()
        logger.info { "User soft-deleted: ${user.id}" }
    }
}
