package com.reelsup.api.content.service.ai

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

@Service
@Profile("!production")
class MockAiAnalysisService : AiAnalysisService {
    override fun analyze(
        contentId: Long,
        mediaUrls: List<String>,
        currentCaption: String?,
    ): AiAnalysisResult {
        logger.info { "Mock AI analysis: contentId=$contentId" }
        return AiAnalysisResult(
            captions =
                listOf(
                    "눈길을 사로잡는 순간을 담았습니다 ✨",
                    "이 순간을 놓치지 마세요 🎬",
                    "새로운 시작, 새로운 이야기 🌟",
                ),
            hashtags =
                listOf(
                    "#reelsup",
                    "#릴스",
                    "#인스타그램",
                    "#콘텐츠크리에이터",
                    "#일상",
                ),
        )
    }
}
