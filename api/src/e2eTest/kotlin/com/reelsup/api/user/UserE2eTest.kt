package com.reelsup.api.user

import com.reelsup.api.support.DatabaseCleaner
import com.reelsup.api.support.E2eTestSupport
import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.api.user.dto.UserResponse
import com.reelsup.common.enums.AuthProvider
import io.kotest.matchers.nulls.shouldNotBeNull
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.springframework.test.web.reactive.server.WebTestClient

class UserE2eTest(
    webTestClient: WebTestClient,
    databaseCleaner: DatabaseCleaner,
) : E2eTestSupport(webTestClient, databaseCleaner, {

        Given("인증된 사용자가 있을 때") {

            When("새로운 사용자를 생성하면") {
                Then("201 Created와 함께 사용자 정보가 반환된다") {
                    val ctx = authenticatedClient()
                    val request =
                        CreateUserRequest(
                            provider = AuthProvider.MASTER,
                            providerId = "new-user-001",
                            email = "newuser@reelsup.local",
                            nickname = "NewUser",
                            profileImageUrl = null,
                        )

                    val response =
                        ctx
                            .post("/api/v1/users", request)
                            .expectStatus()
                            .isCreated
                            .expectBody(UserResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    response.provider shouldBe AuthProvider.MASTER
                    response.providerId shouldBe "new-user-001"
                    response.email shouldBe "newuser@reelsup.local"
                    response.nickname shouldBe "NewUser"
                    response.profileImageUrl shouldBe null
                    response.id shouldNotBe null
                    response.createdAt shouldNotBe null
                    response.updatedAt shouldNotBe null
                }
            }

            When("사용자를 단건 조회하면") {
                Then("해당 사용자 정보가 반환된다") {
                    // login 시 MasterIdTokenVerifier가 자동으로 사용자를 생성
                    val ctx = authenticatedClient("lookup-user")

                    // 생성된 사용자의 ID를 조회하기 위해 목록에서 찾기
                    val createdUser =
                        ctx
                            .post(
                                "/api/v1/users",
                                CreateUserRequest(
                                    provider = AuthProvider.MASTER,
                                    providerId = "single-lookup-user",
                                    email = "lookup@reelsup.local",
                                    nickname = "LookupUser",
                                ),
                            ).expectStatus()
                            .isCreated
                            .expectBody(UserResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    val response =
                        ctx
                            .get("/api/v1/users/${createdUser.id}")
                            .expectStatus()
                            .isOk
                            .expectBody(UserResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    response.id shouldBe createdUser.id
                    response.nickname shouldBe "LookupUser"
                    response.email shouldBe "lookup@reelsup.local"
                }
            }

            When("사용자 목록을 페이지네이션으로 조회하면") {
                Then("페이징된 사용자 목록이 반환된다") {
                    val ctx = authenticatedClient("page-user")

                    // 추가 사용자 생성
                    for (i in 1..3) {
                        ctx
                            .post(
                                "/api/v1/users",
                                CreateUserRequest(
                                    provider = AuthProvider.MASTER,
                                    providerId = "page-test-$i",
                                    email = "page$i@reelsup.local",
                                    nickname = "PageUser$i",
                                ),
                            ).expectStatus()
                            .isCreated
                    }

                    val response =
                        ctx
                            .get("/api/v1/users?page=0&size=20")
                            .expectStatus()
                            .isOk
                            .expectBody(PageResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    // login으로 생성된 사용자 1명 + 직접 생성한 3명
                    response.totalElements shouldBe 4
                    response.content.size shouldBe 4
                    response.number shouldBe 0
                    response.size shouldBe 20
                }
            }

            When("사용자 닉네임을 수정하면") {
                Then("변경된 사용자 정보가 반환된다") {
                    val ctx = authenticatedClient("update-user")

                    val createdUser =
                        ctx
                            .post(
                                "/api/v1/users",
                                CreateUserRequest(
                                    provider = AuthProvider.MASTER,
                                    providerId = "update-target",
                                    email = "update@reelsup.local",
                                    nickname = "BeforeUpdate",
                                ),
                            ).expectStatus()
                            .isCreated
                            .expectBody(UserResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    val updateRequest =
                        UpdateUserRequest(
                            nickname = "AfterUpdate",
                        )

                    val response =
                        ctx
                            .patch("/api/v1/users/${createdUser.id}", updateRequest)
                            .expectStatus()
                            .isOk
                            .expectBody(UserResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    response.id shouldBe createdUser.id
                    response.nickname shouldBe "AfterUpdate"
                    response.email shouldBe "update@reelsup.local"
                }
            }

            When("사용자를 삭제하면") {
                Then("204 No Content가 반환되고 이후 조회 시 404가 반환된다") {
                    val ctx = authenticatedClient("delete-user")

                    val createdUser =
                        ctx
                            .post(
                                "/api/v1/users",
                                CreateUserRequest(
                                    provider = AuthProvider.MASTER,
                                    providerId = "delete-target",
                                    email = "delete@reelsup.local",
                                    nickname = "DeleteUser",
                                ),
                            ).expectStatus()
                            .isCreated
                            .expectBody(UserResponse::class.java)
                            .returnResult()
                            .responseBody
                            .shouldNotBeNull()

                    ctx
                        .delete("/api/v1/users/${createdUser.id}")
                        .expectStatus()
                        .isNoContent

                    // soft delete 후 조회 시 404
                    ctx
                        .get("/api/v1/users/${createdUser.id}")
                        .expectStatus()
                        .isNotFound
                }
            }
        }

        Given("인증되지 않은 사용자가 접근할 때") {

            When("인증 없이 사용자 목록을 조회하면") {
                Then("401 Unauthorized가 반환된다") {
                    client()
                        .get()
                        .uri("/api/v1/users")
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }

            When("인증 없이 사용자를 생성하면") {
                Then("401 Unauthorized가 반환된다") {
                    val request =
                        CreateUserRequest(
                            provider = AuthProvider.MASTER,
                            providerId = "unauth-user",
                            email = "unauth@reelsup.local",
                            nickname = "UnauthUser",
                        )

                    client()
                        .post()
                        .uri("/api/v1/users")
                        .bodyValue(request)
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }

            When("인증 없이 사용자를 조회하면") {
                Then("401 Unauthorized가 반환된다") {
                    client()
                        .get()
                        .uri("/api/v1/users/1")
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }

            When("인증 없이 사용자를 수정하면") {
                Then("401 Unauthorized가 반환된다") {
                    client()
                        .patch()
                        .uri("/api/v1/users/1")
                        .bodyValue(UpdateUserRequest(nickname = "Hacked"))
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }

            When("인증 없이 사용자를 삭제하면") {
                Then("401 Unauthorized가 반환된다") {
                    client()
                        .delete()
                        .uri("/api/v1/users/1")
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }
        }
    }) {
    /**
     * Spring Page JSON 역직렬화를 위한 DTO.
     * Jackson이 Page 인터페이스를 직접 역직렬화할 수 없으므로
     * 필요한 필드만 추출한다.
     */
    data class PageResponse(
        val content: List<UserResponse> = emptyList(),
        val totalElements: Long = 0,
        val totalPages: Int = 0,
        val number: Int = 0,
        val size: Int = 0,
    )
}
