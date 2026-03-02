package com.reelsup.api.content.facade

import com.reelsup.api.content.dto.CreateContentRequest
import com.reelsup.api.content.dto.ScheduleContentRequest
import com.reelsup.api.content.service.ContentService
import com.reelsup.api.content.service.MediaService
import com.reelsup.api.content.service.PublishLogService
import com.reelsup.api.content.service.publish.PublishResult
import com.reelsup.api.content.validator.ContentValidator
import com.reelsup.api.user.service.UserService
import com.reelsup.common.entity.Content
import com.reelsup.common.entity.User
import com.reelsup.common.enums.ContentStatus
import com.reelsup.common.enums.PublishAction
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.justRun
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDateTime

class ContentFacadeTest :
    BehaviorSpec({
        val contentValidator = mockk<ContentValidator>(relaxed = true)
        val contentService = mockk<ContentService>(relaxed = true)
        val mediaService = mockk<MediaService>(relaxed = true)
        val userService = mockk<UserService>(relaxed = true)
        val eventPublisher = mockk<org.springframework.context.ApplicationEventPublisher>(relaxed = true)
        val instagramPublishService =
            mockk<com.reelsup.api.content.service.publish.InstagramPublishService>(relaxed = true)
        val publishLogService = mockk<PublishLogService>(relaxed = true)
        val contentFacade =
            ContentFacade(
                contentValidator,
                contentService,
                mediaService,
                userService,
                eventPublisher,
                instagramPublishService,
                publishLogService,
            )

        val user = mockk<User>(relaxed = true)
        val content = mockk<Content>(relaxed = true)

        given("콘텐츠 생성 시") {
            every { user.id } returns 1L
            every { userService.getUser(1L) } returns user
            every { content.id } returns 100L
            every { content.caption } returns "테스트 캡션"
            every { content.status } returns ContentStatus.DRAFT
            every { content.createdAt } returns LocalDateTime.now()
            every { content.updatedAt } returns LocalDateTime.now()
            every { contentService.createContent(user, "테스트 캡션") } returns content

            `when`("유효한 요청이면") {
                val request = CreateContentRequest(caption = "테스트 캡션")
                val result = contentFacade.createContent(1L, request)

                then("콘텐츠가 생성된다") {
                    result.caption shouldBe "테스트 캡션"
                    result.status shouldBe ContentStatus.DRAFT
                    verify { contentValidator.validateCaption("테스트 캡션") }
                    verify { userService.getUser(1L) }
                    verify { contentService.createContent(user, "테스트 캡션") }
                }
            }
        }

        given("콘텐츠 조회 시") {
            every { content.id } returns 100L
            every { content.user } returns user
            every { user.id } returns 1L
            every { contentService.getContent(100L) } returns content
            every { mediaService.getMediaByContentId(100L) } returns emptyList()

            `when`("본인 콘텐츠이면") {
                contentFacade.getContent(1L, 100L)

                then("콘텐츠 정보가 반환된다") {
                    verify { contentValidator.validateOwnership(content, 1L) }
                    verify { contentService.getContent(100L) }
                    verify { mediaService.getMediaByContentId(100L) }
                }
            }
        }

        given("콘텐츠 게시 시") {
            every { content.id } returns 100L
            every { content.user } returns user
            every { user.id } returns 1L
            every { user.instagramConnected } returns true
            every { content.status } returns ContentStatus.DRAFT
            every { contentService.getContent(100L) } returns content
            every { userService.getUser(1L) } returns user
            every { mediaService.getMediaByContentId(100L) } returns emptyList()
            every { contentService.publishContent(content) } returns true

            `when`("DRAFT 상태에서 게시하면") {
                contentFacade.publishContent(1L, 100L)

                then("검증 후 게시와 이벤트 발행이 실행된다") {
                    verify { contentValidator.validateOwnership(content, 1L) }
                    verify {
                        contentValidator.validateStatusTransition(
                            content,
                            "게시",
                            ContentStatus.DRAFT,
                            ContentStatus.FAILED,
                        )
                    }
                    verify { contentValidator.validateInstagramConnected(user) }
                    verify { contentService.publishContent(content) }
                    verify { eventPublisher.publishEvent(any<com.reelsup.api.content.event.ContentPublishEvent>()) }
                }
            }
        }

        given("콘텐츠 예약 시") {
            every { content.id } returns 100L
            every { content.user } returns user
            every { user.id } returns 1L
            every { content.status } returns ContentStatus.DRAFT
            every { contentService.getContent(100L) } returns content
            every { mediaService.getMediaByContentId(100L) } returns emptyList()
            val scheduledAt = LocalDateTime.now().plusDays(1)

            `when`("유효한 예약 시간이면") {
                val request = ScheduleContentRequest(scheduledAt = scheduledAt)
                contentFacade.scheduleContent(1L, 100L, request)

                then("검증 후 예약이 실행된다") {
                    verify { contentValidator.validateOwnership(content, 1L) }
                    verify { contentValidator.validateStatusTransition(content, "예약", ContentStatus.DRAFT) }
                    verify { contentValidator.validateScheduleTime(scheduledAt) }
                    verify { contentService.scheduleContent(content, scheduledAt) }
                }
            }
        }

        given("콘텐츠 삭제 시") {
            every { content.id } returns 100L
            every { content.user } returns user
            every { user.id } returns 1L
            every { contentService.getContent(100L) } returns content
            justRun { contentService.deleteContent(content) }

            `when`("본인 콘텐츠를 삭제하면") {
                contentFacade.deleteContent(1L, 100L)

                then("검증 후 삭제가 실행된다") {
                    verify { contentValidator.validateOwnership(content, 1L) }
                    verify { contentValidator.validateNotPublishing(content) }
                    verify { contentService.deleteContent(content) }
                }
            }
        }

        given("비동기 게시 실행 시") {
            every { content.id } returns 100L
            every { content.caption } returns "게시 테스트"
            every { contentService.getContent(100L) } returns content
            every { mediaService.getMediaByContentId(100L) } returns emptyList()

            `when`("Instagram 게시가 성공하면") {
                every {
                    instagramPublishService.publish(100L, emptyList(), "게시 테스트")
                } returns PublishResult("ig-media-100")

                contentFacade.executePublish(100L)

                then("게시 완료 처리되고 성공 로그가 기록된다") {
                    verify { contentService.completePublish(100L, "ig-media-100") }
                    verify { publishLogService.logSuccess(100L, PublishAction.PUBLISH, "ig-media-100") }
                }
            }

            `when`("Instagram 게시에 실패하면") {
                every {
                    instagramPublishService.publish(100L, emptyList(), "게시 테스트")
                } throws RuntimeException("API error")

                contentFacade.executePublish(100L)

                then("실패 처리되고 실패 로그가 기록된다") {
                    verify { publishLogService.logFailure(100L, PublishAction.PUBLISH, "API error") }
                    verify { contentService.failPublish(100L, "API error") }
                }
            }
        }
    })
