package com.reelsup.api.auth.service

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.exception.AuthUnsupportedProviderException
import com.reelsup.api.auth.jwt.JwtProperties
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.api.auth.verify.IdTokenPayload
import com.reelsup.api.auth.verify.IdTokenVerifier
import com.reelsup.api.user.entity.User
import com.reelsup.api.user.repository.UserRepository
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import java.time.Duration
import java.util.Optional

class AuthServiceTest :
    BehaviorSpec({
        val userRepository = mockk<UserRepository>()
        val refreshTokenRepository = mockk<RefreshTokenRepository>(relaxed = true)
        val jwtTokenProvider = mockk<JwtTokenProvider>()
        val jwtProperties = mockk<JwtProperties>()
        val masterVerifier = mockk<IdTokenVerifier>()

        every { masterVerifier.supports(AuthProvider.MASTER) } returns true
        every { masterVerifier.supports(AuthProvider.GOOGLE) } returns false
        every { masterVerifier.supports(AuthProvider.APPLE) } returns false
        every { jwtProperties.refreshTokenExpiration } returns Duration.ofDays(14)

        val authService =
            AuthService(
                userRepository = userRepository,
                refreshTokenRepository = refreshTokenRepository,
                jwtTokenProvider = jwtTokenProvider,
                jwtProperties = jwtProperties,
                idTokenVerifiers = listOf(masterVerifier),
            )

        given("MASTER 로그인 요청으로 신규 유저가 주어졌을 때") {
            val request = LoginRequest(provider = AuthProvider.MASTER, idToken = "master-test-id")
            val payload =
                IdTokenPayload(
                    subject = "master-test-id",
                    email = "master@reelsup.local",
                    name = "Master",
                    picture = null,
                )

            every { masterVerifier.verify("master-test-id") } returns payload
            every {
                userRepository.findByProviderAndProviderId(AuthProvider.MASTER, "master-test-id")
            } returns null

            val savedUser =
                User(
                    provider = AuthProvider.MASTER,
                    providerId = "master-test-id",
                    email = "master@reelsup.local",
                    nickname = "Master",
                    role = UserRole.MASTER,
                )
            every { userRepository.save(any<User>()) } returns savedUser
            every { jwtTokenProvider.generateAccessToken(any(), any()) } returns "access-token"
            every { jwtTokenProvider.generateRefreshToken(any()) } returns "refresh-token"
            every { jwtTokenProvider.getAccessTokenExpirationSeconds() } returns 1800L

            `when`("로그인하면") {
                val result = authService.login(request)

                then("유저가 생성되고 토큰이 발급된다") {
                    result.accessToken shouldBe "access-token"
                    result.refreshToken shouldBe "refresh-token"
                    result.expiresIn shouldBe 1800L

                    verify { userRepository.save(any<User>()) }
                }
            }
        }

        given("MASTER 로그인 요청으로 기존 유저가 주어졌을 때") {
            val request = LoginRequest(provider = AuthProvider.MASTER, idToken = "existing-id")
            val payload =
                IdTokenPayload(
                    subject = "existing-id",
                    email = "master@reelsup.local",
                    name = "Master",
                    picture = null,
                )
            val existingUser =
                User(
                    provider = AuthProvider.MASTER,
                    providerId = "existing-id",
                    email = "master@reelsup.local",
                    nickname = "Master",
                    role = UserRole.MASTER,
                )

            every { masterVerifier.verify("existing-id") } returns payload
            every {
                userRepository.findByProviderAndProviderId(AuthProvider.MASTER, "existing-id")
            } returns existingUser
            every { jwtTokenProvider.generateAccessToken(any(), any()) } returns "access-token-2"
            every { jwtTokenProvider.generateRefreshToken(any()) } returns "refresh-token-2"
            every { jwtTokenProvider.getAccessTokenExpirationSeconds() } returns 1800L

            `when`("로그인하면") {
                val result = authService.login(request)

                then("기존 유저 정보로 토큰이 발급된다") {
                    result.accessToken shouldBe "access-token-2"
                    result.refreshToken shouldBe "refresh-token-2"
                    result shouldNotBe null
                }
            }
        }

        given("유효한 Refresh Token이 주어졌을 때") {
            val request = RefreshRequest(refreshToken = "valid-refresh-token")
            val user =
                User(
                    provider = AuthProvider.GOOGLE,
                    providerId = "google-123",
                    email = "test@gmail.com",
                    nickname = "테스트유저",
                )

            every { jwtTokenProvider.validateAndGetUserId("valid-refresh-token") } returns 1L
            every { refreshTokenRepository.find(1L) } returns "valid-refresh-token"
            every { userRepository.findById(1L) } returns Optional.of(user)
            every { jwtTokenProvider.generateAccessToken(any(), any()) } returns "new-access-token"
            every { jwtTokenProvider.generateRefreshToken(any()) } returns "new-refresh-token"
            every { jwtTokenProvider.getAccessTokenExpirationSeconds() } returns 1800L

            `when`("토큰을 갱신하면") {
                val result = authService.refresh(request)

                then("새로운 토큰이 발급된다") {
                    result.accessToken shouldBe "new-access-token"
                    result.refreshToken shouldBe "new-refresh-token"
                    result.expiresIn shouldBe 1800L
                }
            }
        }

        given("Redis에 없는 Refresh Token이 주어졌을 때") {
            val request = RefreshRequest(refreshToken = "stolen-refresh-token")

            every { jwtTokenProvider.validateAndGetUserId("stolen-refresh-token") } returns 1L
            every { refreshTokenRepository.find(1L) } returns "different-token"

            `when`("토큰을 갱신하면") {
                then("AuthInvalidTokenException이 발생한다") {
                    shouldThrow<AuthInvalidTokenException> {
                        authService.refresh(request)
                    }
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

        given("지원하지 않는 Provider로 로그인 요청이 주어졌을 때") {
            val request = LoginRequest(provider = AuthProvider.GOOGLE, idToken = "google-token")

            `when`("로그인하면") {
                then("AuthUnsupportedProviderException이 발생한다") {
                    shouldThrow<AuthUnsupportedProviderException> {
                        authService.login(request)
                    }
                }
            }
        }
    })
