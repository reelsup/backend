package com.reelsup.api.content

import com.fasterxml.jackson.databind.ObjectMapper
import com.reelsup.api.content.dto.CreateContentRequest
import com.reelsup.api.content.dto.CreateMediaRequest
import com.reelsup.api.content.dto.ScheduleContentRequest
import com.reelsup.api.content.dto.UpdateContentRequest
import com.reelsup.api.content.entity.MediaType
import com.reelsup.api.support.DatabaseCleaner
import com.reelsup.api.support.E2eTestSupport
import io.kotest.assertions.nondeterministic.eventually
import io.kotest.matchers.shouldBe
import io.kotest.matchers.shouldNotBe
import org.springframework.test.web.reactive.server.WebTestClient
import java.time.LocalDateTime
import kotlin.time.Duration.Companion.seconds

class ContentE2eTest(
    webTestClient: WebTestClient,
    databaseCleaner: DatabaseCleaner,
    objectMapper: ObjectMapper,
) : E2eTestSupport(webTestClient, databaseCleaner, objectMapper, {

        Given("인증된 사용자가 있을 때") {

            When("새로운 콘텐츠를 생성하면") {
                Then("201 Created와 DRAFT 상태의 콘텐츠가 반환된다") {
                    val ctx = authenticatedClient()
                    val request = CreateContentRequest(caption = "테스트 릴스 캡션")

                    val bytes =
                        ctx
                            .post("/api/v1/contents", request)
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("id").asLong() shouldNotBe 0L
                    data.get("caption").asText() shouldBe "테스트 릴스 캡션"
                    data.get("status").asText() shouldBe "DRAFT"
                    data.get("media").size() shouldBe 0
                }
            }

            When("콘텐츠를 상세 조회하면") {
                Then("해당 콘텐츠의 상세 정보가 반환된다") {
                    val ctx = authenticatedClient("detail-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "상세 조회용"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val bytes =
                        ctx
                            .get("/api/v1/contents/$createdId")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("id").asLong() shouldBe createdId
                    data.get("caption").asText() shouldBe "상세 조회용"
                }
            }

            When("콘텐츠 목록을 조회하면") {
                Then("QuickStats와 함께 목록이 반환된다") {
                    val ctx = authenticatedClient("list-user")

                    for (i in 1..3) {
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "목록 테스트 $i"))
                            .expectStatus()
                            .isCreated
                    }

                    val bytes =
                        ctx
                            .get("/api/v1/contents?page=0&size=20")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val json = parseJson(bytes)
                    val data = json.get("data")
                    data.get("stats").get("draftCount").asLong() shouldBe 3
                    data.get("content").size() shouldBe 3
                    val pagination = json.get("metadata").get("pagination")
                    pagination.get("totalElements").asLong() shouldBe 3
                }
            }

            When("콘텐츠 캡션을 수정하면") {
                Then("변경된 캡션이 반환된다") {
                    val ctx = authenticatedClient("update-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "수정 전"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val bytes =
                        ctx
                            .patch("/api/v1/contents/$createdId", UpdateContentRequest(caption = "수정 후"))
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("data").get("caption").asText() shouldBe "수정 후"
                }
            }

            When("콘텐츠를 삭제하면") {
                Then("204 No Content가 반환되고 이후 조회 시 404가 반환된다") {
                    val ctx = authenticatedClient("delete-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "삭제 대상"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    ctx
                        .delete("/api/v1/contents/$createdId")
                        .expectStatus()
                        .isNoContent

                    ctx
                        .get("/api/v1/contents/$createdId")
                        .expectStatus()
                        .isNotFound
                }
            }

            When("미디어를 등록하면") {
                Then("Presigned URL이 발급된다") {
                    val ctx = authenticatedClient("media-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "미디어 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val mediaRequest =
                        CreateMediaRequest(
                            type = MediaType.VIDEO,
                            originalFileName = "test-reels.mp4",
                            fileSize = 52_428_800L,
                        )

                    val bytes =
                        ctx
                            .post("/api/v1/contents/$createdId/media", mediaRequest)
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("mediaId").asLong() shouldNotBe 0L
                    data.get("presignedUrl").isNull shouldBe false
                    data.get("expiresIn").asInt() shouldBe 3600
                }
            }

            When("미디어 업로드를 확인하면") {
                Then("미디어 상태가 UPLOADED로 변경된다") {
                    val ctx = authenticatedClient("confirm-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "확인 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val mediaRequest =
                        CreateMediaRequest(
                            type = MediaType.VIDEO,
                            originalFileName = "confirm-test.mp4",
                            fileSize = 10_000_000L,
                        )

                    val mediaBytes =
                        ctx
                            .post("/api/v1/contents/$createdId/media", mediaRequest)
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val mediaId = parseJson(mediaBytes).get("data").get("mediaId").asLong()

                    val confirmBytes =
                        ctx
                            .post("/api/v1/contents/$createdId/media/$mediaId/confirm")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val confirmData = parseJson(confirmBytes).get("data")
                    confirmData.get("status").asText() shouldBe "UPLOADED"
                }
            }

            When("콘텐츠를 즉시 게시하면") {
                Then("PUBLISHING 후 비동기로 UPLOADED 상태가 된다") {
                    val ctx = authenticatedClient("publish-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "게시 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    val publishBytes =
                        ctx
                            .post("/api/v1/contents/$createdId/publish")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val publishData = parseJson(publishBytes).get("data")
                    publishData.get("status").asText() shouldBe "PUBLISHING"

                    // Mock은 즉시 완료되므로 polling으로 최종 상태 확인
                    eventually(5.seconds) {
                        val bytes =
                            ctx
                                .get("/api/v1/contents/$createdId")
                                .expectStatus()
                                .isOk
                                .expectBody()
                                .returnResult()
                                .responseBody

                        val data = parseJson(bytes).get("data")
                        data.get("status").asText() shouldBe "UPLOADED"
                        data.get("instagramMediaId").isNull shouldBe false
                        data.get("publishedAt").isNull shouldBe false
                    }
                }
            }

            When("콘텐츠를 예약하면") {
                Then("SCHEDULED 상태가 된다") {
                    val ctx = authenticatedClient("schedule-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "예약 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()
                    val futureTime = LocalDateTime.now().plusDays(7)
                    val scheduleRequest = ScheduleContentRequest(scheduledAt = futureTime)

                    val bytes =
                        ctx
                            .post("/api/v1/contents/$createdId/schedule", scheduleRequest)
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("status").asText() shouldBe "SCHEDULED"
                    data.get("scheduledAt").isNull shouldBe false
                }
            }

            When("예약을 취소하면") {
                Then("DRAFT 상태로 돌아간다") {
                    val ctx = authenticatedClient("cancel-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "예약 취소 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()
                    val futureTime = LocalDateTime.now().plusDays(7)
                    ctx
                        .post(
                            "/api/v1/contents/$createdId/schedule",
                            ScheduleContentRequest(scheduledAt = futureTime),
                        ).expectStatus()
                        .isOk

                    val bytes =
                        ctx
                            .post("/api/v1/contents/$createdId/cancel-schedule")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val data = parseJson(bytes).get("data")
                    data.get("status").asText() shouldBe "DRAFT"
                    data.get("scheduledAt").isNull shouldBe true
                }
            }
        }

        Given("미디어가 포함된 콘텐츠를 게시할 때") {

            When("모든 미디어가 업로드 확인된 상태에서 게시하면") {
                Then("PUBLISHING 후 UPLOADED 상태가 된다") {
                    val ctx = authenticatedClient("media-publish-user")

                    // 1. 콘텐츠 생성
                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "미디어 게시 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val contentId = parseJson(createdBytes).get("data").get("id").asLong()

                    // 2. 미디어 등록
                    val mediaBytes =
                        ctx
                            .post(
                                "/api/v1/contents/$contentId/media",
                                CreateMediaRequest(
                                    type = MediaType.VIDEO,
                                    originalFileName = "publish-test.mp4",
                                    fileSize = 10_000_000L,
                                ),
                            ).expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val mediaId = parseJson(mediaBytes).get("data").get("mediaId").asLong()

                    // 3. 업로드 확인
                    ctx
                        .post("/api/v1/contents/$contentId/media/$mediaId/confirm")
                        .expectStatus()
                        .isOk

                    // 4. 게시
                    val publishBytes =
                        ctx
                            .post("/api/v1/contents/$contentId/publish")
                            .expectStatus()
                            .isOk
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(publishBytes).get("data").get("status").asText() shouldBe "PUBLISHING"

                    // 5. polling으로 최종 상태 확인
                    eventually(5.seconds) {
                        val bytes =
                            ctx
                                .get("/api/v1/contents/$contentId")
                                .expectStatus()
                                .isOk
                                .expectBody()
                                .returnResult()
                                .responseBody

                        parseJson(bytes).get("data").get("status").asText() shouldBe "UPLOADED"
                    }
                }
            }

            When("미업로드 미디어가 있는 상태에서 게시하면") {
                Then("400 에러와 CT010 코드가 반환된다") {
                    val ctx = authenticatedClient("unconfirmed-user")

                    // 1. 콘텐츠 생성
                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "미업로드 게시 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val contentId = parseJson(createdBytes).get("data").get("id").asLong()

                    // 2. 미디어 등록 (confirm 안 함)
                    ctx
                        .post(
                            "/api/v1/contents/$contentId/media",
                            CreateMediaRequest(
                                type = MediaType.VIDEO,
                                originalFileName = "unconfirmed.mp4",
                                fileSize = 5_000_000L,
                            ),
                        ).expectStatus()
                        .isOk

                    // 3. 게시 시도 → 실패
                    val bytes =
                        ctx
                            .post("/api/v1/contents/$contentId/publish")
                            .expectStatus()
                            .isBadRequest
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "CT010"
                }
            }
        }

        Given("에러 케이스 검증 시") {

            When("존재하지 않는 콘텐츠를 조회하면") {
                Then("404와 CT001 코드가 반환된다") {
                    val ctx = authenticatedClient("notfound-user")

                    val bytes =
                        ctx
                            .get("/api/v1/contents/999999")
                            .expectStatus()
                            .isNotFound
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "CT001"
                }
            }

            When("캡션이 2200자를 초과하면") {
                Then("400과 C001 (Bean Validation) 코드가 반환된다") {
                    val ctx = authenticatedClient("caption-user")
                    val longCaption = "가".repeat(2201)

                    val bytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = longCaption))
                            .expectStatus()
                            .isBadRequest
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "C001"
                }
            }

            When("존재하지 않는 미디어를 confirm하면") {
                Then("404와 CT009 코드가 반환된다") {
                    val ctx = authenticatedClient("media-notfound-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "미디어 없음 테스트"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val contentId = parseJson(createdBytes).get("data").get("id").asLong()

                    val bytes =
                        ctx
                            .post("/api/v1/contents/$contentId/media/999999/confirm")
                            .expectStatus()
                            .isNotFound
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "CT009"
                }
            }

            When("SCHEDULED 상태에서 게시하면") {
                Then("400과 CT002 코드가 반환된다") {
                    val ctx = authenticatedClient("scheduled-publish-user")

                    val createdBytes =
                        ctx
                            .post("/api/v1/contents", CreateContentRequest(caption = "예약 후 게시 시도"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val contentId = parseJson(createdBytes).get("data").get("id").asLong()

                    // 예약
                    ctx
                        .post(
                            "/api/v1/contents/$contentId/schedule",
                            ScheduleContentRequest(scheduledAt = LocalDateTime.now().plusDays(7)),
                        ).expectStatus()
                        .isOk

                    // 게시 시도 → 실패
                    val bytes =
                        ctx
                            .post("/api/v1/contents/$contentId/publish")
                            .expectStatus()
                            .isBadRequest
                            .expectBody()
                            .returnResult()
                            .responseBody

                    parseJson(bytes).get("error").get("code").asText() shouldBe "CT002"
                }
            }
        }

        Given("다른 사용자의 콘텐츠에 접근할 때") {

            When("타인의 콘텐츠를 조회하면") {
                Then("403 Forbidden이 반환된다") {
                    val ownerCtx = authenticatedClient("owner-user")
                    val otherCtx = authenticatedClient("other-user")

                    val createdBytes =
                        ownerCtx
                            .post("/api/v1/contents", CreateContentRequest(caption = "소유자 콘텐츠"))
                            .expectStatus()
                            .isCreated
                            .expectBody()
                            .returnResult()
                            .responseBody

                    val createdId = parseJson(createdBytes).get("data").get("id").asLong()

                    otherCtx
                        .get("/api/v1/contents/$createdId")
                        .expectStatus()
                        .isForbidden
                }
            }
        }

        Given("인증되지 않은 사용자가 접근할 때") {

            When("인증 없이 콘텐츠를 생성하면") {
                Then("401 Unauthorized가 반환된다") {
                    client()
                        .post()
                        .uri("/api/v1/contents")
                        .bodyValue(CreateContentRequest(caption = "인증 없음"))
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }

            When("인증 없이 콘텐츠 목록을 조회하면") {
                Then("401 Unauthorized가 반환된다") {
                    client()
                        .get()
                        .uri("/api/v1/contents")
                        .exchange()
                        .expectStatus()
                        .isUnauthorized
                }
            }
        }
    })
