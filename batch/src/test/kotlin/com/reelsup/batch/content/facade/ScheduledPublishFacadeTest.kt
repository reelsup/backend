package com.reelsup.batch.content.facade

import com.reelsup.batch.content.service.ContentService
import com.reelsup.batch.content.service.MediaService
import com.reelsup.batch.content.service.PublishLogService
import com.reelsup.batch.content.service.publish.InstagramPublishService
import com.reelsup.batch.content.service.publish.PublishResult
import com.reelsup.common.entity.Content
import io.kotest.core.spec.style.BehaviorSpec
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class ScheduledPublishFacadeTest :
    BehaviorSpec({
        given("예약 게시 상태 선점에 성공했을 때") {
            val contentService = mockk<ContentService>(relaxed = true)
            val mediaService = mockk<MediaService>(relaxed = true)
            val instagramPublishService = mockk<InstagramPublishService>(relaxed = true)
            val publishLogService = mockk<PublishLogService>(relaxed = true)
            val facade =
                ScheduledPublishFacade(
                    contentService,
                    mediaService,
                    instagramPublishService,
                    publishLogService,
                )

            val content = mockk<Content>(relaxed = true)
            every { content.id } returns 100L
            every { content.caption } returns "예약 게시 테스트"
            every { contentService.claimForPublish(100L) } returns true
            every { contentService.getContent(100L) } returns content
            every { mediaService.getMediaUrls(100L) } returns listOf("https://storage.reelsup.local/video.mp4")
            every { instagramPublishService.publish(100L, any(), any()) } returns PublishResult("ig-media-100")

            `when`("게시를 실행하면") {
                facade.publishSingle(100L)

                then("콘텐츠가 게시되고 성공 로그가 기록된다") {
                    verify { contentService.completePublish(content, "ig-media-100") }
                    verify { publishLogService.logSuccess(100L, any(), "ig-media-100") }
                }
            }
        }

        given("상태 선점에 실패했을 때") {
            val contentService = mockk<ContentService>(relaxed = true)
            val mediaService = mockk<MediaService>(relaxed = true)
            val instagramPublishService = mockk<InstagramPublishService>(relaxed = true)
            val publishLogService = mockk<PublishLogService>(relaxed = true)
            val facade =
                ScheduledPublishFacade(
                    contentService,
                    mediaService,
                    instagramPublishService,
                    publishLogService,
                )

            every { contentService.claimForPublish(200L) } returns false

            `when`("게시를 실행하면") {
                facade.publishSingle(200L)

                then("게시를 건너뛴다") {
                    verify(exactly = 0) { instagramPublishService.publish(any(), any(), any()) }
                }
            }
        }

        given("예약 게시 대상이 있을 때") {
            val contentService = mockk<ContentService>(relaxed = true)
            val mediaService = mockk<MediaService>(relaxed = true)
            val instagramPublishService = mockk<InstagramPublishService>(relaxed = true)
            val publishLogService = mockk<PublishLogService>(relaxed = true)
            val facade =
                ScheduledPublishFacade(
                    contentService,
                    mediaService,
                    instagramPublishService,
                    publishLogService,
                )

            val content1 = mockk<Content>(relaxed = true)
            val content2 = mockk<Content>(relaxed = true)
            every { content1.id } returns 1L
            every { content2.id } returns 2L
            every { content1.caption } returns "캡션1"
            every { content2.caption } returns "캡션2"
            every { contentService.findScheduledContentsDue(any()) } returns listOf(content1, content2)
            every { contentService.claimForPublish(1L) } returns true
            every { contentService.claimForPublish(2L) } returns true
            every { contentService.getContent(1L) } returns content1
            every { contentService.getContent(2L) } returns content2
            every { mediaService.getMediaUrls(1L) } returns emptyList()
            every { mediaService.getMediaUrls(2L) } returns emptyList()
            every { instagramPublishService.publish(1L, any(), any()) } returns PublishResult("ig-1")
            every { instagramPublishService.publish(2L, any(), any()) } returns PublishResult("ig-2")

            `when`("publishScheduledContents를 호출하면") {
                facade.publishScheduledContents()

                then("각 콘텐츠에 대해 게시가 실행된다") {
                    verify { contentService.completePublish(content1, "ig-1") }
                    verify { contentService.completePublish(content2, "ig-2") }
                }
            }
        }

        given("예약 게시 대상이 없을 때") {
            val contentService = mockk<ContentService>(relaxed = true)
            val mediaService = mockk<MediaService>(relaxed = true)
            val instagramPublishService = mockk<InstagramPublishService>(relaxed = true)
            val publishLogService = mockk<PublishLogService>(relaxed = true)
            val facade =
                ScheduledPublishFacade(
                    contentService,
                    mediaService,
                    instagramPublishService,
                    publishLogService,
                )

            every { contentService.findScheduledContentsDue(any()) } returns emptyList()

            `when`("publishScheduledContents를 호출하면") {
                facade.publishScheduledContents()

                then("아무 작업도 하지 않는다") {
                    verify(exactly = 0) { contentService.claimForPublish(any()) }
                }
            }
        }

        given("Instagram 게시에 실패할 때") {
            val contentService = mockk<ContentService>(relaxed = true)
            val mediaService = mockk<MediaService>(relaxed = true)
            val instagramPublishService = mockk<InstagramPublishService>(relaxed = true)
            val publishLogService = mockk<PublishLogService>(relaxed = true)
            val facade =
                ScheduledPublishFacade(
                    contentService,
                    mediaService,
                    instagramPublishService,
                    publishLogService,
                )

            val content = mockk<Content>(relaxed = true)
            every { content.id } returns 300L
            every { content.caption } returns "FORCE_FAIL 테스트"
            every { contentService.claimForPublish(300L) } returns true
            every { contentService.getContent(300L) } returns content
            every { mediaService.getMediaUrls(300L) } returns emptyList()
            every {
                instagramPublishService.publish(eq(300L), any(), any())
            } throws RuntimeException("Mock Instagram publish forced failure")

            `when`("게시를 실행하면") {
                facade.publishSingle(300L)

                then("콘텐츠가 FAILED 상태가 되고 실패 로그가 기록된다") {
                    verify { contentService.failPublish(content, "Mock Instagram publish forced failure") }
                    verify {
                        publishLogService.logFailure(300L, any(), "Mock Instagram publish forced failure")
                    }
                }
            }
        }
    })
