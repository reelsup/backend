package com.reelsup.api.auth

import com.reelsup.api.support.DatabaseCleaner
import com.reelsup.api.support.E2eTestSupport
import io.kotest.matchers.longs.shouldBeGreaterThan
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeBlank
import org.springframework.test.web.reactive.server.WebTestClient

class AuthE2eTest(
    webTestClient: WebTestClient,
    databaseCleaner: DatabaseCleaner,
) : E2eTestSupport(webTestClient, databaseCleaner, {

        Given("MASTER provider로 로그인할 때") {
            When("유효한 credential로 로그인하면") {
                val response =
                    client()
                        .post()
                        .uri("/api/v1/auth/login")
                        .bodyValue(mapOf("provider" to "MASTER", "credential" to "test-user-1"))
                        .exchange()
                        .expectStatus()
                        .isOk
                        .expectBody(TokenResponseBody::class.java)
                        .returnResult()
                        .responseBody
                        ?: error("로그인 응답이 null입니다")

                Then("accessToken, refreshToken, expiresIn이 반환된다") {
                    response.accessToken.shouldNotBeBlank()
                    response.refreshToken.shouldNotBeBlank()
                    response.expiresIn shouldBe 1800
                }
            }
        }

        Given("이미 로그인한 사용자가 재로그인할 때") {
            obtainTokens("same-user")

            When("같은 credential로 다시 로그인하면") {
                val secondTokens = obtainTokens("same-user")

                Then("기존 사용자가 재사용되고 토큰이 발급된다") {
                    secondTokens.accessToken.shouldNotBeBlank()
                    secondTokens.refreshToken.shouldNotBeBlank()
                }
            }
        }

        Given("유효한 리프레시 토큰이 있을 때") {
            val tokens = obtainTokens("refresh-test-user")

            When("리프레시 요청을 보내면") {
                val response =
                    client()
                        .post()
                        .uri("/api/v1/auth/refresh")
                        .bodyValue(mapOf("refreshToken" to tokens.refreshToken))
                        .exchange()
                        .expectStatus()
                        .isOk
                        .expectBody(TokenResponseBody::class.java)
                        .returnResult()
                        .responseBody
                        ?: error("리프레시 응답이 null입니다")

                Then("새 accessToken과 refreshToken이 발급된다") {
                    response.accessToken.shouldNotBeBlank()
                    response.refreshToken.shouldNotBeBlank()
                    response.expiresIn.shouldBeGreaterThan(0)
                }
            }
        }

        Given("잘못된 리프레시 토큰으로 리프레시할 때") {
            When("존재하지 않는 리프레시 토큰으로 요청하면") {
                val response =
                    client()
                        .post()
                        .uri("/api/v1/auth/refresh")
                        .bodyValue(mapOf("refreshToken" to "invalid-refresh-token"))
                        .exchange()

                Then("에러 응답이 반환된다") {
                    response.expectStatus().is4xxClientError
                }
            }
        }

        Given("인증된 사용자가 로그아웃할 때") {
            val auth = authenticatedClient("logout-test-user")

            When("로그아웃 요청을 보내면") {
                val response = auth.post("/api/v1/auth/logout")

                Then("204 No Content가 반환된다") {
                    response.expectStatus().isNoContent
                }
            }
        }

        Given("인증 없이 로그아웃을 시도할 때") {
            When("Bearer 토큰 없이 로그아웃 요청을 보내면") {
                val response =
                    client()
                        .post()
                        .uri("/api/v1/auth/logout")
                        .exchange()

                Then("401 Unauthorized가 반환된다") {
                    response.expectStatus().isUnauthorized
                }
            }
        }
    }) {
    private data class TokenResponseBody(
        val accessToken: String = "",
        val refreshToken: String = "",
        val expiresIn: Long = 0,
    )
}
