package com.reelsup.api.auth.validator

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.exception.AuthUnsupportedProviderException
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.api.auth.verify.IdTokenPayload
import com.reelsup.api.auth.verify.IdTokenVerifier
import org.springframework.security.core.Authentication
import org.springframework.stereotype.Component

@Component
class AuthValidator(
    private val refreshTokenRepository: RefreshTokenRepository,
    private val jwtTokenProvider: JwtTokenProvider,
    private val idTokenVerifiers: List<IdTokenVerifier>,
) {
    fun validateLogin(request: LoginRequest): IdTokenPayload {
        val verifier =
            idTokenVerifiers.find { it.supports(request.provider) }
                ?: throw AuthUnsupportedProviderException(request.provider.name)
        return verifier.verify(request.credential)
    }

    fun validateRefresh(request: RefreshRequest): Long {
        val userId = jwtTokenProvider.validateAndGetUserId(request.refreshToken)

        val stored = refreshTokenRepository.find(userId)
        if (stored != request.refreshToken) {
            throw AuthInvalidTokenException()
        }

        return userId
    }

    fun validateLogout(authentication: Authentication): Long =
        authentication.principal.toString().toLongOrNull()
            ?: throw AuthInvalidTokenException()
}
