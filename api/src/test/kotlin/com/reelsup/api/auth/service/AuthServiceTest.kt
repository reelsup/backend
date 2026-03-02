package com.reelsup.api.auth.service

import com.reelsup.api.auth.jwt.JwtProperties
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.common.entity.User
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration

class AuthServiceTest :
    BehaviorSpec({
        val refreshTokenRepository = mockk<RefreshTokenRepository>(relaxed = true)
        val jwtTokenProvider = mockk<JwtTokenProvider>()
        val jwtProperties = mockk<JwtProperties>()

        every { jwtProperties.refreshTokenExpiration } returns Duration.ofDays(14)

        val authService =
            AuthService(
                refreshTokenRepository = refreshTokenRepository,
                jwtTokenProvider = jwtTokenProvider,
                jwtProperties = jwtProperties,
            )

        given("유효한 User가 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                    role = UserRole.USER,
                )

            every { jwtTokenProvider.generateAccessToken(any(), any()) } returns "access-token"
            every { jwtTokenProvider.generateRefreshToken(any()) } returns "refresh-token"
            every { jwtTokenProvider.getAccessTokenExpirationSeconds() } returns 1800L

            `when`("토큰을 발급하면") {
                val result = authService.issueTokens(user)

                then("AccessToken과 RefreshToken이 반환된다") {
                    result.accessToken shouldBe "access-token"
                    result.refreshToken shouldBe "refresh-token"
                    result.expiresIn shouldBe 1800L
                }

                then("RefreshToken이 저장된다") {
                    verify {
                        refreshTokenRepository.save(
                            any(),
                            eq("refresh-token"),
                            eq(Duration.ofDays(14)),
                        )
                    }
                }
            }
        }

        given("MASTER 역할의 User가 주어졌을 때") {
            val user =
                User(
                    provider = AuthProvider.MASTER,
                    providerId = "master-id",
                    email = "master@reelsup.local",
                    nickname = "Master",
                    role = UserRole.MASTER,
                )

            every { jwtTokenProvider.generateAccessToken(any(), eq(UserRole.MASTER)) } returns "master-access-token"
            every { jwtTokenProvider.generateRefreshToken(any()) } returns "master-refresh-token"
            every { jwtTokenProvider.getAccessTokenExpirationSeconds() } returns 1800L

            `when`("토큰을 발급하면") {
                val result = authService.issueTokens(user)

                then("MASTER 역할로 AccessToken이 생성된다") {
                    result.accessToken shouldBe "master-access-token"
                    result.refreshToken shouldBe "master-refresh-token"
                }
            }
        }

        given("로그아웃 요청이 주어졌을 때") {
            val userId = 1L
            justRun { refreshTokenRepository.delete(userId) }

            `when`("로그아웃하면") {
                authService.logout(userId)

                then("Redis에서 Refresh Token이 삭제된다") {
                    verify { refreshTokenRepository.delete(userId) }
                }
            }
        }
    })
