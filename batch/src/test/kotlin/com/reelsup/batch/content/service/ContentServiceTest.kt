package com.reelsup.batch.content.service

import com.reelsup.batch.content.repository.ContentRepository
import com.reelsup.common.entity.Content
import com.reelsup.common.enums.ContentStatus
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import java.time.LocalDateTime
import java.util.Optional

class ContentServiceTest :
    BehaviorSpec({
        isolationMode = IsolationMode.InstancePerLeaf

        val contentRepository = mockk<ContentRepository>(relaxed = true)
        val contentService = ContentService(contentRepository)

        given("예약 게시 대상 조회 시") {
            val now = LocalDateTime.now()
            val scheduledContents = listOf(mockk<Content>(relaxed = true))
            every {
                contentRepository.findScheduledContentsDue(ContentStatus.SCHEDULED, now)
            } returns scheduledContents

            `when`("findScheduledContentsDue를 호출하면") {
                val result = contentService.findScheduledContentsDue(now)

                then("SCHEDULED 상태 콘텐츠가 반환된다") {
                    result shouldBe scheduledContents
                    verify {
                        contentRepository.findScheduledContentsDue(ContentStatus.SCHEDULED, now)
                    }
                }
            }
        }

        given("상태 선점 시") {
            `when`("updateStatusIfAllowed가 1을 반환하면") {
                every {
                    contentRepository.updateStatusIfAllowed(
                        id = 100L,
                        newStatus = ContentStatus.PUBLISHING,
                        allowedStatuses = listOf(ContentStatus.SCHEDULED),
                    )
                } returns 1

                val result = contentService.claimForPublish(100L)

                then("true가 반환된다") {
                    result shouldBe true
                }
            }

            `when`("updateStatusIfAllowed가 0을 반환하면") {
                every {
                    contentRepository.updateStatusIfAllowed(
                        id = 200L,
                        newStatus = ContentStatus.PUBLISHING,
                        allowedStatuses = listOf(ContentStatus.SCHEDULED),
                    )
                } returns 0

                val result = contentService.claimForPublish(200L)

                then("false가 반환된다") {
                    result shouldBe false
                }
            }
        }

        given("콘텐츠 조회 시") {
            `when`("존재하지 않는 ID이면") {
                every { contentRepository.findById(999L) } returns Optional.empty()

                val result = contentService.getContent(999L)

                then("null이 반환된다") {
                    result shouldBe null
                }
            }
        }

        given("게시 완료 처리 시") {
            val content = mockk<Content>(relaxed = true)
            every { contentRepository.save(any<Content>()) } answers { firstArg() }

            `when`("completePublish를 호출하면") {
                contentService.completePublish(content, "ig-media-123")

                then("콘텐츠가 저장된다") {
                    verify { content.completePublish("ig-media-123") }
                    verify { contentRepository.save(content) }
                }
            }
        }

        given("게시 실패 처리 시") {
            val content = mockk<Content>(relaxed = true)
            every { contentRepository.save(any<Content>()) } answers { firstArg() }

            `when`("failPublish를 호출하면") {
                contentService.failPublish(content, "API 오류")

                then("콘텐츠가 저장된다") {
                    verify { content.failPublish("API 오류") }
                    verify { contentRepository.save(content) }
                }
            }
        }
    })
