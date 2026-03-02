package com.reelsup.api.content.facade

import com.reelsup.api.content.exception.AiAnalysisFailedException
import com.reelsup.api.content.exception.ContentAccessDeniedException
import com.reelsup.api.content.service.AiAnalysisLogService
import com.reelsup.api.content.service.ContentService
import com.reelsup.api.content.service.MediaService
import com.reelsup.api.content.service.ai.AiAnalysisResult
import com.reelsup.api.content.service.ai.AiAnalysisService
import com.reelsup.api.content.validator.ContentValidator
import com.reelsup.common.entity.Content
import com.reelsup.common.entity.Media
import com.reelsup.common.entity.User
import io.kotest.assertions.throwables.shouldThrow
import io.kotest.core.spec.style.BehaviorSpec
import io.kotest.matchers.shouldBe
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify

class AiAnalysisFacadeTest :
    BehaviorSpec({
        val contentService = mockk<ContentService>(relaxed = true)
        val mediaService = mockk<MediaService>(relaxed = true)
        val contentValidator = mockk<ContentValidator>(relaxed = true)
        val aiAnalysisService = mockk<AiAnalysisService>(relaxed = true)
        val aiAnalysisLogService = mockk<AiAnalysisLogService>(relaxed = true)
        val facade =
            AiAnalysisFacade(
                contentService,
                mediaService,
                contentValidator,
                aiAnalysisService,
                aiAnalysisLogService,
            )

        val user = mockk<User>(relaxed = true)
        val content = mockk<Content>(relaxed = true)

        given("AI 분석 요청 시") {
            every { user.id } returns 1L
            every { content.id } returns 100L
            every { content.caption } returns "테스트 캡션"
            every { content.user } returns user
            every { contentService.getContent(100L) } returns content

            val media = mockk<Media>(relaxed = true)
            every { media.url } returns "https://storage.reelsup.local/video.mp4"
            every { mediaService.getMediaByContentId(100L) } returns listOf(media)

            `when`("유효한 요청이면") {
                val mediaUrls = listOf("https://storage.reelsup.local/video.mp4")
                every {
                    aiAnalysisService.analyze(100L, mediaUrls, "테스트 캡션")
                } returns
                    AiAnalysisResult(
                        captions = listOf("캡션1", "캡션2", "캡션3"),
                        hashtags = listOf("#tag1", "#tag2"),
                    )

                val result = facade.analyzeContent(1L, 100L)

                then("AI 분석 결과가 반환되고 로그가 저장된다") {
                    result.suggestedCaptions shouldBe listOf("캡션1", "캡션2", "캡션3")
                    result.suggestedHashtags shouldBe listOf("#tag1", "#tag2")
                    verify { contentValidator.validateOwnership(content, 1L) }
                    verify { aiAnalysisLogService.save(100L, 1L, any(), any()) }
                }
            }
        }

        given("소유권이 없는 콘텐츠에 AI 분석 요청 시") {
            every { contentService.getContent(100L) } returns content
            every { contentValidator.validateOwnership(content, 999L) } throws ContentAccessDeniedException(100L)

            `when`("다른 사용자가 요청하면") {
                then("ContentAccessDeniedException이 발생한다") {
                    shouldThrow<ContentAccessDeniedException> {
                        facade.analyzeContent(999L, 100L)
                    }
                }
            }
        }

        given("AI 서비스 장애 시") {
            every { content.id } returns 100L
            every { content.caption } returns "테스트"
            every { content.user } returns user
            every { user.id } returns 1L
            every { contentService.getContent(100L) } returns content
            every { mediaService.getMediaByContentId(100L) } returns emptyList()
            every { aiAnalysisService.analyze(100L, emptyList(), "테스트") } throws RuntimeException("AI service down")

            `when`("AI 분석을 요청하면") {
                then("AiAnalysisFailedException이 발생한다") {
                    shouldThrow<AiAnalysisFailedException> {
                        facade.analyzeContent(1L, 100L)
                    }
                }
            }
        }
    })
