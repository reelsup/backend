package com.reelsup.api.content.facade

import com.reelsup.api.content.dto.AiAnalysisResponse
import com.reelsup.api.content.exception.AiAnalysisFailedException
import com.reelsup.api.content.service.AiAnalysisLogService
import com.reelsup.api.content.service.ContentService
import com.reelsup.api.content.service.MediaService
import com.reelsup.api.content.service.ai.AiAnalysisService
import com.reelsup.api.content.validator.ContentValidator
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

@Component
class AiAnalysisFacade(
    private val contentService: ContentService,
    private val mediaService: MediaService,
    private val contentValidator: ContentValidator,
    private val aiAnalysisService: AiAnalysisService,
    private val aiAnalysisLogService: AiAnalysisLogService,
) {
    fun analyzeContent(
        userId: Long,
        contentId: Long,
    ): AiAnalysisResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        val mediaUrls = mediaService.getMediaByContentId(contentId).map { it.url }

        val result =
            try {
                aiAnalysisService.analyze(contentId, mediaUrls, content.caption)
            } catch (
                @Suppress("TooGenericExceptionCaught") e: Exception,
            ) {
                logger.error(e) { "AI analysis failed: contentId=$contentId" }
                throw AiAnalysisFailedException(contentId)
            }

        aiAnalysisLogService.save(
            contentId = contentId,
            userId = userId,
            captions = result.captions.joinToString("\n"),
            hashtags = result.hashtags.joinToString(","),
        )
        logger.info { "AI analysis completed: contentId=$contentId" }

        return AiAnalysisResponse(
            suggestedCaptions = result.captions,
            suggestedHashtags = result.hashtags,
        )
    }
}
