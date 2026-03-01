package com.reelsup.api.auth.validator

import com.reelsup.api.auth.dto.LoginRequest
import com.reelsup.api.auth.dto.RefreshRequest
import com.reelsup.api.auth.exception.AuthInvalidTokenException
import com.reelsup.api.auth.exception.AuthUnsupportedProviderException
import com.reelsup.api.auth.jwt.JwtTokenProvider
import com.reelsup.api.auth.repository.RefreshTokenRepository
import com.reelsup.api.auth.verify.IdTokenPayload
import com.reelsup.api.auth.verify.IdTokenVerifier
import com.reelsup.common.enums.AuthProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import org.springframework.security.core.Authentication

class AuthValidatorTest :
    BehaviorSpec({
        val refreshTokenRepository = mockk<RefreshTokenRepository>()
        val jwtTokenProvider = mockk<JwtTokenProvider>()
        val masterVerifier = mockk<IdTokenVerifier>()

        every { masterVerifier.supports(AuthProvider.MASTER) } returns true
        every { masterVerifier.supports(AuthProvider.GOOGLE) } returns false
        every { masterVerifier.supports(AuthProvider.APPLE) } returns false
        every { masterVerifier.supports(AuthProvider.INSTAGRAM) } returns false

        val authValidator =
            AuthValidator(
                refreshTokenRepository = refreshTokenRepository,
                jwtTokenProvider = jwtTokenProvider,
                idTokenVerifiers = listOf(masterVerifier),
            )

        given("지원하는 Provider로 로그인 요청이 주어졌을 때") {
            val request = LoginRequest(provider = AuthProvider.MASTER, credential = "master-token")
            val payload =
                IdTokenPayload(
                    subject = "master-test-id",
                    email = "master@reelsup.local",
                    name = "Master",
                    picture = null,
                )

            every { masterVerifier.verify("master-token") } returns payload

            `when`("로그인 검증 시") {
                val result = authValidator.validateLogin(request)

                then("IdTokenPayload가 반환된다") {
                    result.subject shouldBe "master-test-id"
                    result.email shouldBe "master@reelsup.local"
                }
            }
        }

        given("지원하지 않는 Provider로 로그인 요청이 주어졌을 때") {
            val request = LoginRequest(provider = AuthProvider.GOOGLE, credential = "google-token")

            `when`("로그인 검증 시") {
                then("AuthUnsupportedProviderException이 발생한다") {
                    shouldThrow<AuthUnsupportedProviderException> {
                        authValidator.validateLogin(request)
                    }
                }
            }
        }

        given("유효한 Refresh Token이 주어졌을 때") {
            val request = RefreshRequest(refreshToken = "valid-refresh-token")

            every { jwtTokenProvider.validateAndGetUserId("valid-refresh-token") } returns 1L
            every { refreshTokenRepository.find(1L) } returns "valid-refresh-token"

            `when`("refresh 검증 시") {
                val result = authValidator.validateRefresh(request)

                then("userId가 반환된다") {
                    result shouldBe 1L
                }
            }
        }

        given("Redis에 저장된 토큰과 불일치하는 Refresh Token이 주어졌을 때") {
            val request = RefreshRequest(refreshToken = "stolen-refresh-token")

            every { jwtTokenProvider.validateAndGetUserId("stolen-refresh-token") } returns 1L
            every { refreshTokenRepository.find(1L) } returns "different-token"

            `when`("refresh 검증 시") {
                then("AuthInvalidTokenException이 발생한다") {
                    shouldThrow<AuthInvalidTokenException> {
                        authValidator.validateRefresh(request)
                    }
                }
            }
        }

        given("유효한 principal을 가진 Authentication이 주어졌을 때") {
            val authentication = mockk<Authentication>()
            every { authentication.principal } returns "1"

            `when`("logout 검증 시") {
                val result = authValidator.validateLogout(authentication)

                then("userId가 반환된다") {
                    result shouldBe 1L
                }
            }
        }

        given("Long으로 변환할 수 없는 principal을 가진 Authentication이 주어졌을 때") {
            val authentication = mockk<Authentication>()
            every { authentication.principal } returns "invalid-principal"

            `when`("logout 검증 시") {
                then("AuthInvalidTokenException이 발생한다") {
                    shouldThrow<AuthInvalidTokenException> {
                        authValidator.validateLogout(authentication)
                    }
                }
            }
        }
    })
