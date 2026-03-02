package com.reelsup.api.content.service

import com.reelsup.api.content.repository.AiAnalysisLogRepository
import com.reelsup.common.entity.AiAnalysisLog
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
class AiAnalysisLogService(
    private val aiAnalysisLogRepository: AiAnalysisLogRepository,
) {
    @Transactional
    fun save(
        contentId: Long,
        userId: Long,
        captions: String,
        hashtags: String,
    ) {
        val log =
            AiAnalysisLog(
                contentId = contentId,
                userId = userId,
                captions = captions,
                hashtags = hashtags,
            )
        aiAnalysisLogRepository.save(log)
        logger.info { "AI analysis log saved: contentId=$contentId" }
    }
}
