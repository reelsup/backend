package com.reelsup.api.content.controller

import com.reelsup.api.content.dto.AiAnalysisResponse
import com.reelsup.api.content.facade.AiAnalysisFacade
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/contents")
class AiAnalysisController(
    private val aiAnalysisFacade: AiAnalysisFacade,
) {
    @PostMapping("/{contentId}/ai-analysis")
    fun analyzeContent(
        authentication: Authentication,
        @PathVariable contentId: Long,
    ): AiAnalysisResponse {
        val userId =
            requireNotNull(authentication.principal as? Long) {
                "Authentication principal must be Long userId"
            }
        return aiAnalysisFacade.analyzeContent(userId, contentId)
    }
}
