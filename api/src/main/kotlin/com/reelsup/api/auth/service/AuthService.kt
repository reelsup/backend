package com.reelsup.api.auth.service

import com.reelsup.api.auth.dto.TokenResponse
import com.reelsup.api.auth.jwt.JwtProperties
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.common.entity.User
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

@Service
class AuthService(
    private val refreshTokenRepository: RefreshTokenRepository,
    private val jwtTokenProvider: JwtTokenProvider,
    private val jwtProperties: JwtProperties,
) {
    fun logout(userId: Long) {
        refreshTokenRepository.delete(userId)
        logger.info { "User logged out: $userId" }
    }

    fun issueTokens(user: User): TokenResponse {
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
}
