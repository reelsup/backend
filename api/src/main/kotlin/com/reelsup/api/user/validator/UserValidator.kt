package com.reelsup.api.user.validator

import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.exception.UserDuplicateProviderException
import com.reelsup.api.user.repository.UserRepository
import org.springframework.stereotype.Component

@Component
class UserValidator(
    private val userRepository: UserRepository,
) {
    fun validateCreateUser(request: CreateUserRequest) {
        if (userRepository.existsByProviderAndProviderId(request.provider, request.providerId)) {
            throw UserDuplicateProviderException(request.provider.name, request.providerId)
        }
    }
}
