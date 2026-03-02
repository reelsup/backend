package com.reelsup.api.content.service

import com.reelsup.api.content.repository.PublishLogRepository
import com.reelsup.common.entity.PublishLog
import com.reelsup.common.enums.PublishAction
import com.reelsup.common.enums.PublishResultStatus
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.clearMocks
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

class PublishLogServiceTest :
    BehaviorSpec({
        val publishLogRepository = mockk<PublishLogRepository>()
        val publishLogService = PublishLogService(publishLogRepository)

        beforeEach { clearMocks(publishLogRepository) }

        given("게시 성공 로그 기록 시") {
            `when`("logSuccess를 호출하면") {
                then("SUCCESS 상태의 PublishLog가 저장된다") {
                    val logSlot = slot<PublishLog>()
                    every { publishLogRepository.save(capture(logSlot)) } answers { logSlot.captured }

                    publishLogService.logSuccess(100L, PublishAction.PUBLISH, "ig-media-123")

                    verify(exactly = 1) { publishLogRepository.save(any()) }
                    logSlot.captured.contentId shouldBe 100L
                    logSlot.captured.action shouldBe PublishAction.PUBLISH
                    logSlot.captured.result shouldBe PublishResultStatus.SUCCESS
                    logSlot.captured.instagramMediaId shouldBe "ig-media-123"
                    logSlot.captured.failReason shouldBe null
                }
            }
        }

        given("게시 실패 로그 기록 시") {
            `when`("logFailure를 호출하면") {
                then("FAILURE 상태의 PublishLog가 저장된다") {
                    val logSlot = slot<PublishLog>()
                    every { publishLogRepository.save(capture(logSlot)) } answers { logSlot.captured }

                    publishLogService.logFailure(100L, PublishAction.RETRY, "API timeout")

                    verify(exactly = 1) { publishLogRepository.save(any()) }
                    logSlot.captured.contentId shouldBe 100L
                    logSlot.captured.action shouldBe PublishAction.RETRY
                    logSlot.captured.result shouldBe PublishResultStatus.FAILURE
                    logSlot.captured.failReason shouldBe "API timeout"
                    logSlot.captured.instagramMediaId shouldBe null
                }
            }
        }
    })
