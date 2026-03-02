package com.reelsup.api.content.service.ai

data class AiAnalysisResult(
    val captions: List<String>,
    val hashtags: List<String>,
)

interface AiAnalysisService {
    fun analyze(
        contentId: Long,
        mediaUrls: List<String>,
        currentCaption: String?,
    ): AiAnalysisResult
}
