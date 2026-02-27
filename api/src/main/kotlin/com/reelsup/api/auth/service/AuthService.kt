package com.reelsup.api.auth.service

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.exception.AuthUnsupportedProviderException
import com.reelsup.api.auth.jwt.JwtProperties
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.api.auth.verify.IdTokenVerifier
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
    private val idTokenVerifiers: List<IdTokenVerifier>,
) {
    @Transactional
    fun login(request: LoginRequest): TokenResponse {
        val verifier =
            idTokenVerifiers.find { it.supports(request.provider) }
                ?: throw AuthUnsupportedProviderException(request.provider.name)

        val payload = verifier.verify(request.idToken)

        val user =
            userRepository.findByProviderAndProviderId(request.provider, payload.subject)
                ?: userRepository
                    .save(
                        User(
                            provider = request.provider,
                            providerId = payload.subject,
                            email = payload.email ?: "${payload.subject}@${request.provider.name.lowercase()}.user",
                            nickname = payload.name ?: "User-${payload.subject.take(DEFAULT_NICKNAME_LENGTH)}",
                            profileImageUrl = payload.picture,
                            role = if (request.provider == AuthProvider.MASTER) UserRole.MASTER else UserRole.USER,
                        ),
                    ).also {
                        logger.info { "New user created via ${request.provider}: ${it.id}" }
                    }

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

    fun refresh(request: RefreshRequest): TokenResponse {
        val userId = jwtTokenProvider.validateAndGetUserId(request.refreshToken)

        val stored = refreshTokenRepository.find(userId)
        if (stored != request.refreshToken) {
            throw AuthInvalidTokenException()
        }

        val user =
            userRepository.findById(userId).orElseThrow {
                AuthInvalidTokenException()
            }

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

    fun logout(userId: Long) {
        refreshTokenRepository.delete(userId)
        logger.info { "User logged out: $userId" }
    }

    companion object {
        private const val DEFAULT_NICKNAME_LENGTH = 8
    }
}
