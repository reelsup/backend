package com.reelsup.api.auth.verify

import com.reelsup.api.auth.exception.AuthInvalidIdTokenException
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.extensions.spring.SpringExtension
import io.kotest.matchers.shouldBe
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.restclient.test.autoconfigure.RestClientTest
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.test.context.TestPropertySource
import org.springframework.test.web.client.MockRestServiceServer
import org.springframework.test.web.client.match.MockRestRequestMatchers.content
import org.springframework.test.web.client.match.MockRestRequestMatchers.method
import org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo
import org.springframework.test.web.client.response.MockRestResponseCreators.withBadRequest
import org.springframework.test.web.client.response.MockRestResponseCreators.withStatus
import org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess
import org.springframework.test.web.client.response.MockRestResponseCreators.withUnauthorizedRequest
import org.springframework.util.LinkedMultiValueMap

@RestClientTest(
    InstagramApiClient::class,
)
@EnableConfigurationProperties(InstagramProperties::class)
@TestPropertySource(
    properties = [
        "auth.instagram.client-id=test-client-id",
        "auth.instagram.client-secret=test-client-secret",
        "auth.instagram.redirect-uri=https://example.com/callback",
    ],
)
class InstagramApiClientTest : BehaviorSpec() {
    @Autowired
    private lateinit var client: InstagramApiClient

    @Autowired
    private lateinit var mockServer: MockRestServiceServer

    init {
        extensions(SpringExtension())

        afterEach {
            mockServer.verify()
            mockServer.reset()
        }

        given("유효한 code로 token 교환 요청 시") {
            `when`("Instagram API가 정상 응답하면") {
                then("snake_case JSON이 TokenResponse로 역직렬화된다") {
                    val expectedFormData =
                        LinkedMultiValueMap<String, String>().apply {
                            add("client_id", "test-client-id")
                            add("client_secret", "test-client-secret")
                            add("grant_type", "authorization_code")
                            add("redirect_uri", "https://example.com/callback")
                            add("code", "valid-code")
                        }

                    mockServer
                        .expect(requestTo("https://api.instagram.com/oauth/access_token"))
                        .andExpect(method(HttpMethod.POST))
                        .andExpect(content().formData(expectedFormData))
                        .andRespond(
                            withSuccess(
                                """{"access_token":"token-123","user_id":12345}""",
                                MediaType.APPLICATION_JSON,
                            ),
                        )

                    val result = client.exchangeCodeForToken("valid-code")

                    result.accessToken shouldBe "token-123"
                    result.userId shouldBe 12345L
                }
            }
        }

        given("유효한 accessToken으로 프로필 조회 시") {
            `when`("Instagram Graph API가 정상 응답하면") {
                then("snake_case JSON이 UserProfile로 역직렬화된다") {
                    val expectedUri =
                        "https://graph.instagram.com/me" +
                            "?fields=id,username,name,profile_picture_url" +
                            "&access_token=my-token"

                    mockServer
                        .expect(requestTo(expectedUri))
                        .andExpect(method(HttpMethod.GET))
                        .andRespond(
                            withSuccess(
                                """
                                {
                                    "id": "123",
                                    "username": "testuser",
                                    "name": "Test User",
                                    "profile_picture_url": "https://cdn.example.com/pic.jpg"
                                }
                                """.trimIndent(),
                                MediaType.APPLICATION_JSON,
                            ),
                        )

                    val result = client.getUserProfile("my-token")

                    result.id shouldBe "123"
                    result.username shouldBe "testuser"
                    result.name shouldBe "Test User"
                    result.profilePictureUrl shouldBe "https://cdn.example.com/pic.jpg"
                }
            }
        }

        given("프로필 응답에 nullable 필드가 없을 때") {
            `when`("name, profile_picture_url이 없는 JSON이 오면") {
                then("null로 역직렬화된다") {
                    val expectedUri =
                        "https://graph.instagram.com/me" +
                            "?fields=id,username,name,profile_picture_url" +
                            "&access_token=my-token"

                    mockServer
                        .expect(requestTo(expectedUri))
                        .andExpect(method(HttpMethod.GET))
                        .andRespond(
                            withSuccess(
                                """{"id":"456","username":"noname"}""",
                                MediaType.APPLICATION_JSON,
                            ),
                        )

                    val result = client.getUserProfile("my-token")

                    result.id shouldBe "456"
                    result.username shouldBe "noname"
                    result.name shouldBe null
                    result.profilePictureUrl shouldBe null
                }
            }
        }

        given("token 교환 시 Instagram API가 오류를 반환하면") {
            `when`("400 Bad Request 응답이 오면") {
                then("AuthInvalidIdTokenException이 발생한다") {
                    mockServer
                        .expect(requestTo("https://api.instagram.com/oauth/access_token"))
                        .andExpect(method(HttpMethod.POST))
                        .andRespond(withBadRequest())

                    shouldThrow<AuthInvalidIdTokenException> {
                        client.exchangeCodeForToken("bad-code")
                    }
                }
            }
        }

        given("token 교환 시 Instagram API가 서버 에러를 반환하면") {
            `when`("500 Internal Server Error 응답이 오면") {
                then("AuthInvalidIdTokenException이 발생한다") {
                    mockServer
                        .expect(requestTo("https://api.instagram.com/oauth/access_token"))
                        .andExpect(method(HttpMethod.POST))
                        .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR))

                    shouldThrow<AuthInvalidIdTokenException> {
                        client.exchangeCodeForToken("some-code")
                    }
                }
            }
        }

        given("프로필 조회 시 Instagram API가 오류를 반환하면") {
            `when`("401 Unauthorized 응답이 오면") {
                then("AuthInvalidIdTokenException이 발생한다") {
                    val expectedUri =
                        "https://graph.instagram.com/me" +
                            "?fields=id,username,name,profile_picture_url" +
                            "&access_token=expired-token"

                    mockServer
                        .expect(requestTo(expectedUri))
                        .andExpect(method(HttpMethod.GET))
                        .andRespond(withUnauthorizedRequest())

                    shouldThrow<AuthInvalidIdTokenException> {
                        client.getUserProfile("expired-token")
                    }
                }
            }
        }
    }
}
