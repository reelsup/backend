package com.reelsup.api.auth.verify

import com.reelsup.api.auth.exception.AuthInvalidIdTokenException
import com.reelsup.common.enums.AuthProvider
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk

class InstagramIdTokenVerifierImplTest :
    BehaviorSpec({
        val instagramApiClient = mockk<InstagramApiClient>()
        val verifier = InstagramIdTokenVerifierImpl(instagramApiClient)

        given("supports 메서드가 호출될 때") {
            `when`("INSTAGRAM provider가 주어지면") {
                then("true를 반환한다") {
                    verifier.supports(AuthProvider.INSTAGRAM) shouldBe true
                }
            }

            `when`("GOOGLE provider가 주어지면") {
                then("false를 반환한다") {
                    verifier.supports(AuthProvider.GOOGLE) shouldBe false
                }
            }

            `when`("APPLE provider가 주어지면") {
                then("false를 반환한다") {
                    verifier.supports(AuthProvider.APPLE) shouldBe false
                }
            }
        }

        given("유효한 authorization code가 주어졌을 때") {
            val code = "valid-auth-code"
            val tokenResponse = InstagramApiClient.TokenResponse(accessToken = "access-token-123", userId = 12345L)
            val userProfile =
                InstagramApiClient.UserProfile(
                    id = "12345",
                    username = "testuser",
                    name = "Test User",
                    profilePictureUrl = "https://example.com/pic.jpg",
                )

            every { instagramApiClient.exchangeCodeForToken(code) } returns tokenResponse
            every { instagramApiClient.getUserProfile("access-token-123") } returns userProfile

            `when`("verify를 호출하면") {
                val result = verifier.verify(code)

                then("IdTokenPayload가 반환된다") {
                    result.subject shouldBe "12345"
                    result.email shouldBe null
                    result.name shouldBe "Test User"
                    result.picture shouldBe "https://example.com/pic.jpg"
                }
            }
        }

        given("name이 null인 프로필이 주어졌을 때") {
            val code = "valid-auth-code-2"
            val tokenResponse = InstagramApiClient.TokenResponse(accessToken = "access-token-456", userId = 67890L)
            val userProfile =
                InstagramApiClient.UserProfile(
                    id = "67890",
                    username = "userwithoutname",
                    name = null,
                    profilePictureUrl = null,
                )

            every { instagramApiClient.exchangeCodeForToken(code) } returns tokenResponse
            every { instagramApiClient.getUserProfile("access-token-456") } returns userProfile

            `when`("verify를 호출하면") {
                val result = verifier.verify(code)

                then("username이 name으로 사용된다") {
                    result.name shouldBe "userwithoutname"
                    result.picture shouldBe null
                }
            }
        }

        given("무효한 authorization code가 주어졌을 때") {
            val code = "invalid-code"

            every { instagramApiClient.exchangeCodeForToken(code) } throws AuthInvalidIdTokenException("INSTAGRAM")

            `when`("verify를 호출하면") {
                then("AuthInvalidIdTokenException이 발생한다") {
                    shouldThrow<AuthInvalidIdTokenException> {
                        verifier.verify(code)
                    }
                }
            }
        }

        given("토큰 교환은 성공하지만 프로필 조회가 실패할 때") {
            val code = "partial-success-code"
            val tokenResponse =
                InstagramApiClient.TokenResponse(
                    accessToken = "bad-access-token",
                    userId = 99999L,
                )

            every { instagramApiClient.exchangeCodeForToken(code) } returns tokenResponse
            every {
                instagramApiClient.getUserProfile("bad-access-token")
            } throws AuthInvalidIdTokenException("INSTAGRAM")

            `when`("verify를 호출하면") {
                then("AuthInvalidIdTokenException이 발생한다") {
                    shouldThrow<AuthInvalidIdTokenException> {
                        verifier.verify(code)
                    }
                }
            }
        }
    })
