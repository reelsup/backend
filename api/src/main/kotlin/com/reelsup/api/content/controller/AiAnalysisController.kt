package com.reelsup.api.content.controller

import com.reelsup.api.config.auth.CurrentUserId
import com.reelsup.api.content.dto.AiAnalysisResponse
import com.reelsup.api.content.facade.AiAnalysisFacade
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.responses.ApiResponses
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@Tag(name = "AI 분석", description = "콘텐츠 AI 캡션/해시태그 추천")
@RestController
@RequestMapping("/api/v1/contents")
class AiAnalysisController(
    private val aiAnalysisFacade: AiAnalysisFacade,
) {
    @Operation(summary = "AI 캡션/해시태그 추천", description = "콘텐츠를 기반으로 AI가 캡션과 해시태그를 추천합니다.")
    @ApiResponses(
        value = [
            ApiResponse(responseCode = "200", description = "AI 분석 성공"),
            ApiResponse(responseCode = "401", description = "A001: 인증 실패"),
            ApiResponse(responseCode = "403", description = "CT005: 본인의 콘텐츠가 아님"),
            ApiResponse(responseCode = "404", description = "CT001: 존재하지 않는 콘텐츠 ID"),
            ApiResponse(responseCode = "502", description = "AI001: AI 분석 실패 (외부 AI 서비스 장애)"),
        ],
    )
    @PostMapping("/{contentId}/ai-analysis")
    fun analyzeContent(
        @CurrentUserId userId: Long,
        @Parameter(description = "콘텐츠 ID", example = "1") @PathVariable contentId: Long,
    ): AiAnalysisResponse = aiAnalysisFacade.analyzeContent(userId, contentId)
}
