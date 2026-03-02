package com.reelsup.api.user

import com.fasterxml.jackson.databind.ObjectMapper
import com.reelsup.api.support.DatabaseCleaner
import com.reelsup.api.support.E2eTestSupport
import com.reelsup.api.support.TestDataHelper
import com.reelsup.api.user.dto.CreateUserRequest
import com.reelsup.api.user.dto.UpdateUserRequest
import com.reelsup.common.enums.AuthProvider
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.springframework.test.web.reactive.server.WebTestClient

class UserE2eTest(
    webTestClient: WebTestClient,
    databaseCleaner: DatabaseCleaner,
    objectMapper: ObjectMapper,
    testDataHelper: TestDataHelper,
) : E2eTestSupport(webTestClient, databaseCleaner, objectMapper, testDataHelper, {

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

                    val bytes =
                        ctx
                            .post("/api/v1/users", request)
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("provider").asText() shouldBe "MASTER"
                    data.get("providerId").asText() shouldBe "new-user-001"
                    data.get("email").asText() shouldBe "newuser@reelsup.local"
                    data.get("nickname").asText() shouldBe "NewUser"
                    data.get("profileImageUrl").isNull shouldBe true
                    data.get("id").asLong() shouldNotBe 0L
                    data.get("createdAt").isNull shouldBe false
                    data.get("updatedAt").isNull shouldBe false
                }
            }

            When("사용자를 단건 조회하면") {
                Then("해당 사용자 정보가 반환된다") {
                    val ctx = authenticatedClient("lookup-user")

                    val createdBytes =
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
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val bytes =
                        ctx
                            .get("/api/v1/users/$createdId")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("id").asLong() shouldBe createdId
                    data.get("nickname").asText() shouldBe "LookupUser"
                    data.get("email").asText() shouldBe "lookup@reelsup.local"
                }
            }

            When("사용자 목록을 페이지네이션으로 조회하면") {
                Then("페이징된 사용자 목록이 반환된다") {
                    val ctx = authenticatedClient("page-user")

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

                    val bytes =
                        ctx
                            .get("/api/v1/users?page=0&size=20")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val json = parseJson(bytes)
                    // login으로 생성된 사용자 1명 + 직접 생성한 3명
                    json.get("data").size() shouldBe 4
                    val pagination = json.get("metadata").get("pagination")
                    pagination.get("totalElements").asLong() shouldBe 4
                    pagination.get("number").asInt() shouldBe 0
                    pagination.get("size").asInt() shouldBe 20
                }
            }

            When("사용자 닉네임을 수정하면") {
                Then("변경된 사용자 정보가 반환된다") {
                    val ctx = authenticatedClient("update-user")

                    val createdBytes =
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
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val updateRequest =
                        UpdateUserRequest(
                            nickname = "AfterUpdate",
                        )

                    val bytes =
                        ctx
                            .patch("/api/v1/users/$createdId", updateRequest)
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("id").asLong() shouldBe createdId
                    data.get("nickname").asText() shouldBe "AfterUpdate"
                    data.get("email").asText() shouldBe "update@reelsup.local"
                }
            }

            When("사용자를 삭제하면") {
                Then("204 No Content가 반환되고 이후 조회 시 404가 반환된다") {
                    val ctx = authenticatedClient("delete-user")

                    val createdBytes =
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
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    ctx
                        .delete("/api/v1/users/$createdId")
                        .expectStatus()
                        .isNoContent

                    // soft delete 후 조회 시 404
                    ctx
                        .get("/api/v1/users/$createdId")
                        .expectStatus()
                        .isNotFound
                }
            }

            When("존재하지 않는 사용자를 조회하면") {
                Then("404와 U001 코드가 반환된다") {
                    val ctx = authenticatedClient("notfound-lookup-user")

                    val bytes =
                        ctx
                            .get("/api/v1/users/999999")
                            .expectStatus()
                            .isNotFound
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "U001"
                }
            }

            When("동일한 provider와 providerId로 사용자를 중복 생성하면") {
                Then("409와 U002 코드가 반환된다") {
                    val ctx = authenticatedClient("duplicate-user")

                    val request =
                        CreateUserRequest(
                            provider = AuthProvider.MASTER,
                            providerId = "duplicate-provider-id",
                            email = "first@reelsup.local",
                            nickname = "FirstUser",
                        )

                    ctx
                        .post("/api/v1/users", request)
                        .expectStatus()
                        .isCreated

                    val duplicateRequest =
                        CreateUserRequest(
                            provider = AuthProvider.MASTER,
                            providerId = "duplicate-provider-id",
                            email = "second@reelsup.local",
                            nickname = "SecondUser",
                        )

                    val bytes =
                        ctx
                            .post("/api/v1/users", duplicateRequest)
                            .expectStatus()
                            .isEqualTo(409)
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "U002"
                }
            }

            When("사용자 프로필 이미지 URL을 수정하면") {
                Then("변경된 프로필 이미지 URL이 반환된다") {
                    val ctx = authenticatedClient("profile-image-user")

                    val createdBytes =
                        ctx
                            .post(
                                "/api/v1/users",
                                CreateUserRequest(
                                    provider = AuthProvider.MASTER,
                                    providerId = "profile-image-target",
                                    email = "profile@reelsup.local",
                                    nickname = "ProfileUser",
                                    profileImageUrl = null,
                                ),
                            ).expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()
                    parseJson(createdBytes).get("data").get("profileImageUrl").isNull shouldBe true

                    val updateRequest =
                        UpdateUserRequest(
                            profileImageUrl = "https://cdn.reelsup.com/images/new-profile.jpg",
                        )

                    val bytes =
                        ctx
                            .patch("/api/v1/users/$createdId", updateRequest)
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("id").asLong() shouldBe createdId
                    data.get("profileImageUrl").asText() shouldBe "https://cdn.reelsup.com/images/new-profile.jpg"
                    data.get("nickname").asText() shouldBe "ProfileUser"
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
    })
