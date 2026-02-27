package com.reelsup.api.auth.jwt

import com.reelsup.api.auth.exception.AuthExpiredTokenException
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.common.enums.UserRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import java.time.Duration

class JwtTokenProviderTest :
    BehaviorSpec({
        val jwtProperties =
            JwtProperties(
                secret = "dGVzdC1zZWNyZXQta2V5LWZvci11bml0LXRlc3RzLW11c3QtYmUtMjU2LWJpdHM=",
                accessTokenExpiration = Duration.ofMinutes(30),
                refreshTokenExpiration = Duration.ofDays(14),
                issuer = "reelsup",
            )
        val jwtTokenProvider = JwtTokenProvider(jwtProperties)

        given("Access Token 생성 요청이 주어졌을 때") {
            val userId = 1L
            val role = UserRole.USER

            `when`("토큰을 생성하면") {
                val token = jwtTokenProvider.generateAccessToken(userId, role)

                then("Access Token 검증으로 userId를 추출할 수 있다") {
                    val extractedUserId = jwtTokenProvider.validateAccessTokenAndGetUserId(token)
                    extractedUserId shouldBe userId
                }
            }
        }

        given("Refresh Token 생성 요청이 주어졌을 때") {
            val userId = 2L

            `when`("토큰을 생성하면") {
                val token = jwtTokenProvider.generateRefreshToken(userId)

                then("범용 검증으로 userId를 추출할 수 있다") {
                    val extractedUserId = jwtTokenProvider.validateAndGetUserId(token)
                    extractedUserId shouldBe userId
                }
            }
        }

        given("Refresh Token을 Access Token 검증기에 전달했을 때") {
            val token = jwtTokenProvider.generateRefreshToken(1L)

            `when`("Access Token 전용 검증을 하면") {
                then("AuthInvalidTokenException이 발생한다") {
                    shouldThrow<AuthInvalidTokenException> {
                        jwtTokenProvider.validateAccessTokenAndGetUserId(token)
                    }
                }
            }
        }

        given("잘못된 토큰이 주어졌을 때") {
            val invalidToken = "invalid.token.here"

            `when`("토큰을 검증하면") {
                then("AuthInvalidTokenException이 발생한다") {
                    shouldThrow<AuthInvalidTokenException> {
                        jwtTokenProvider.validateAndGetUserId(invalidToken)
                    }
                }
            }
        }

        given("만료된 토큰이 주어졌을 때") {
            val expiredProperties =
                JwtProperties(
                    secret = "dGVzdC1zZWNyZXQta2V5LWZvci11bml0LXRlc3RzLW11c3QtYmUtMjU2LWJpdHM=",
                    accessTokenExpiration = Duration.ZERO,
                    refreshTokenExpiration = Duration.ZERO,
                    issuer = "reelsup",
                )
            val expiredProvider = JwtTokenProvider(expiredProperties)
            val token = expiredProvider.generateAccessToken(1L, UserRole.USER)

            `when`("토큰을 검증하면") {
                then("AuthExpiredTokenException이 발생한다") {
                    shouldThrow<AuthExpiredTokenException> {
                        jwtTokenProvider.validateAndGetUserId(token)
                    }
                }
            }
        }

        given("Access Token 만료 시간 조회 요청이 주어졌을 때") {
            `when`("만료 시간을 조회하면") {
                val seconds = jwtTokenProvider.getAccessTokenExpirationSeconds()

                then("초 단위로 반환된다") {
                    seconds shouldBeGreaterThan 0L
                    seconds shouldBe 1800L
                }
            }
        }
    })
