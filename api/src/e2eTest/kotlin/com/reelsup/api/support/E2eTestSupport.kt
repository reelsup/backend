package com.reelsup.api.support

import com.fasterxml.jackson.databind.JsonNode
import com.fasterxml.jackson.databind.ObjectMapper
import com.reelsup.common.enums.AuthProvider
import io.kotest.core.spec.style.BehaviorSpec
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment
import org.springframework.boot.webtestclient.autoconfigure.AutoConfigureWebTestClient
import org.springframework.context.annotation.Import
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.reactive.server.WebTestClient

@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@AutoConfigureWebTestClient
@Import(TestcontainersConfiguration::class)
@ActiveProfiles("e2e", "local")
abstract class E2eTestSupport(
    private val webTestClient: WebTestClient,
    private val databaseCleaner: DatabaseCleaner,
    private val objectMapper: ObjectMapper,
    private val testDataHelper: TestDataHelper,
    body: E2eTestSupport.() -> Unit = {},
) : BehaviorSpec({}) {
    init {
        afterEach {
            databaseCleaner.clean()
        }
        body()
    }

    fun client(): WebTestClient = webTestClient

    fun parseJson(bytes: ByteArray?): JsonNode {
        requireNotNull(bytes) { "Response body is null" }
        return objectMapper.readTree(bytes)
    }

    fun obtainTokens(idToken: String = "e2e-test-user"): TokenInfo {
        val bytes =
            webTestClient
                .post()
                .uri("/api/v1/auth/login")
                .bodyValue(mapOf("provider" to AuthProvider.MASTER.name, "credential" to idToken))
                .exchange()
                .expectStatus()
                .isOk
                .expectBody()
                .returnResult()
                .responseBody

        val json = parseJson(bytes)
        val data = json.get("data")
        return TokenInfo(
            accessToken = data.get("accessToken").asText(),
            refreshToken = data.get("refreshToken").asText(),
        )
    }

    fun authenticatedClient(idToken: String = "e2e-test-user"): AuthenticatedContext {
        val tokenInfo = obtainTokens(idToken)
        testDataHelper.connectAllUsersInstagram()
        return AuthenticatedContext(webTestClient, tokenInfo)
    }

    fun testDataHelper(): TestDataHelper = testDataHelper

    data class TokenInfo(
        val accessToken: String,
        val refreshToken: String,
    )

    class AuthenticatedContext(
        private val webTestClient: WebTestClient,
        val tokens: TokenInfo,
    ) {
        fun get(uri: String): WebTestClient.ResponseSpec =
            webTestClient
                .get()
                .uri(uri)
                .headers { it.setBearerAuth(tokens.accessToken) }
                .exchange()

        fun post(
            uri: String,
            body: Any? = null,
        ): WebTestClient.ResponseSpec {
            val spec =
                webTestClient
                    .post()
                    .uri(uri)
                    .headers { it.setBearerAuth(tokens.accessToken) }
            return if (body != null) spec.bodyValue(body).exchange() else spec.exchange()
        }

        fun patch(
            uri: String,
            body: Any,
        ): WebTestClient.ResponseSpec =
            webTestClient
                .patch()
                .uri(uri)
                .headers { it.setBearerAuth(tokens.accessToken) }
                .bodyValue(body)
                .exchange()

        fun delete(uri: String): WebTestClient.ResponseSpec =
            webTestClient
                .delete()
                .uri(uri)
                .headers { it.setBearerAuth(tokens.accessToken) }
                .exchange()
    }
}
