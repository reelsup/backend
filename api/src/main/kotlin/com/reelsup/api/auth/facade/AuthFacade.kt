package com.reelsup.api.auth.facade

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.service.AuthService
import com.reelsup.api.auth.validator.AuthValidator
import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.service.UserService
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

@Component
class AuthFacade(
    private val authValidator: AuthValidator,
    private val authService: AuthService,
    private val userService: UserService,
) {
    fun login(request: LoginRequest): TokenResponse {
        val payload = authValidator.validateLogin(request)

        val user =
            userService.findByProviderAndProviderId(request.provider, payload.subject)
                ?: userService
                    .createUser(
                        request =
                            CreateUserRequest(
                                provider = request.provider,
                                providerId = payload.subject,
                                email = payload.email ?: "${payload.subject}@${request.provider.name.lowercase()}.user",
                                nickname = payload.name ?: "User-${payload.subject.take(DEFAULT_NICKNAME_LENGTH)}",
                                profileImageUrl = payload.picture,
                            ),
                        role = if (request.provider == AuthProvider.MASTER) UserRole.MASTER else UserRole.USER,
                    ).also {
                        logger.info { "New user created via ${request.provider}: ${it.id}" }
                    }

        return authService.issueTokens(user)
    }

    fun refresh(request: RefreshRequest): TokenResponse {
        val userId = authValidator.validateRefresh(request)

        val user =
            userService.findUserOrNull(userId)
                ?: throw AuthInvalidTokenException()

        return authService.issueTokens(user)
    }

    fun logout(authentication: Authentication) {
        val userId = authValidator.validateLogout(authentication)
        authService.logout(userId)
    }

    companion object {
        private const val DEFAULT_NICKNAME_LENGTH = 8
    }
}
