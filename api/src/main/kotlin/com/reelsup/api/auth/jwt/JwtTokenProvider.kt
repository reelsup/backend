package com.reelsup.api.auth.jwt

import com.reelsup.api.auth.exception.AuthExpiredTokenException
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.common.enums.UserRole
import io.github.oshai.kotlinlogging.KotlinLogging
import io.jsonwebtoken.ExpiredJwtException
import io.jsonwebtoken.JwtException
import io.jsonwebtoken.Jwts
import io.jsonwebtoken.security.Keys
import org.springframework.stereotype.Component
import java.util.Base64
import java.util.Date

private val logger = KotlinLogging.logger {}

@Component
class JwtTokenProvider(
    private val jwtProperties: JwtProperties,
) {
    private val secretKey by lazy {
        Keys.hmacShaKeyFor(Base64.getDecoder().decode(jwtProperties.secret))
    }

    fun generateAccessToken(
        userId: Long,
        role: UserRole,
    ): String {
        val now = Date()
        val expiry = Date(now.time + jwtProperties.accessTokenExpiration.toMillis())

        return Jwts
            .builder()
            .subject(userId.toString())
            .claim(CLAIM_TOKEN_TYPE, TOKEN_TYPE_ACCESS)
            .claim(CLAIM_ROLE, role.name)
            .issuer(jwtProperties.issuer)
            .issuedAt(now)
            .expiration(expiry)
            .signWith(secretKey)
            .compact()
    }

    fun generateRefreshToken(userId: Long): String {
        val now = Date()
        val expiry = Date(now.time + jwtProperties.refreshTokenExpiration.toMillis())

        return Jwts
            .builder()
            .subject(userId.toString())
            .claim(CLAIM_TOKEN_TYPE, TOKEN_TYPE_REFRESH)
            .issuer(jwtProperties.issuer)
            .issuedAt(now)
            .expiration(expiry)
            .signWith(secretKey)
            .compact()
    }

    fun validateAccessTokenAndGetUserId(token: String): Long {
        val claims = parseClaims(token)
        val tokenType = claims[CLAIM_TOKEN_TYPE] as? String
        if (tokenType != TOKEN_TYPE_ACCESS) {
            throw AuthInvalidTokenException()
        }
        return claims.subject?.toLongOrNull() ?: throw AuthInvalidTokenException()
    }

    fun validateAndGetUserId(token: String): Long {
        val claims = parseClaims(token)
        return claims.subject?.toLongOrNull() ?: throw AuthInvalidTokenException()
    }

    fun getAccessTokenExpirationSeconds(): Long = jwtProperties.accessTokenExpiration.toSeconds()

    private fun parseClaims(token: String) =
        try {
            Jwts
                .parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .payload
        } catch (e: ExpiredJwtException) {
            logger.debug { "JWT expired: ${e.message}" }
            throw AuthExpiredTokenException()
        } catch (e: JwtException) {
            logger.debug { "JWT validation failed: ${e.message}" }
            throw AuthInvalidTokenException()
        }

    companion object {
        private const val CLAIM_TOKEN_TYPE = "typ"
        private const val CLAIM_ROLE = "role"
        private const val TOKEN_TYPE_ACCESS = "access"
        private const val TOKEN_TYPE_REFRESH = "refresh"
    }
}
