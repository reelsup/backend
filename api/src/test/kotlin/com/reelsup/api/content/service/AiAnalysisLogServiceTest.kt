package com.reelsup.api.content.service

import com.reelsup.api.content.repository.AiAnalysisLogRepository
import com.reelsup.common.entity.AiAnalysisLog
import io.kotest.core.spec.IsolationMode
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify

class AiAnalysisLogServiceTest :
    BehaviorSpec({
        isolationMode = IsolationMode.InstancePerLeaf

        val aiAnalysisLogRepository = mockk<AiAnalysisLogRepository>()
        val aiAnalysisLogService = AiAnalysisLogService(aiAnalysisLogRepository)

        given("AI 분석 로그 저장 시") {
            every { aiAnalysisLogRepository.save(any<AiAnalysisLog>()) } answers { firstArg() }

            `when`("save를 호출하면") {
                aiAnalysisLogService.save(
                    contentId = 1L,
                    userId = 10L,
                    captions = "테스트 캡션",
                    hashtags = "#테스트 #해시태그",
                )

                then("AiAnalysisLog가 저장된다") {
                    val logSlot = slot<AiAnalysisLog>()
                    verify { aiAnalysisLogRepository.save(capture(logSlot)) }

                    val captured = logSlot.captured
                    captured.contentId shouldBe 1L
                    captured.userId shouldBe 10L
                    captured.captions shouldBe "테스트 캡션"
                    captured.hashtags shouldBe "#테스트 #해시태그"
                }
            }
        }
    })
