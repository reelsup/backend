package com.reelsup.api.auth.service

import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.jwt.JwtProperties
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.api.auth.verify.IdTokenPayload
import com.reelsup.api.user.entity.User
import com.reelsup.api.user.repository.UserRepository
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
class AuthService(
    private val userRepository: UserRepository,
    private val refreshTokenRepository: RefreshTokenRepository,
    private val jwtTokenProvider: JwtTokenProvider,
    private val jwtProperties: JwtProperties,
) {
    @Transactional
    fun login(
        provider: AuthProvider,
        payload: IdTokenPayload,
    ): TokenResponse {
        val user =
            userRepository.findByProviderAndProviderId(provider, payload.subject)
                ?: userRepository
                    .save(
                        User(
                            provider = provider,
                            providerId = payload.subject,
                            email = payload.email ?: "${payload.subject}@${provider.name.lowercase()}.user",
                            nickname = payload.name ?: "User-${payload.subject.take(DEFAULT_NICKNAME_LENGTH)}",
                            profileImageUrl = payload.picture,
                            role = if (provider == AuthProvider.MASTER) UserRole.MASTER else UserRole.USER,
                        ),
                    ).also {
                        logger.info { "New user created via $provider: ${it.id}" }
                    }

        return issueTokens(user)
    }

    fun refresh(userId: Long): TokenResponse {
        val user =
            userRepository.findById(userId).orElseThrow {
                AuthInvalidTokenException()
            }

        return issueTokens(user)
    }

    fun logout(userId: Long) {
        refreshTokenRepository.delete(userId)
        logger.info { "User logged out: $userId" }
    }

    private fun issueTokens(user: User): TokenResponse {
        val accessToken = jwtTokenProvider.generateAccessToken(user.id, user.role)
        val refreshToken = jwtTokenProvider.generateRefreshToken(user.id)

        refreshTokenRepository.save(
            user.id,
            refreshToken,
            jwtProperties.refreshTokenExpiration,
        )

        return TokenResponse(
            accessToken = accessToken,
            refreshToken = refreshToken,
            expiresIn = jwtTokenProvider.getAccessTokenExpirationSeconds(),
        )
    }

    companion object {
        private const val DEFAULT_NICKNAME_LENGTH = 8
    }
}
