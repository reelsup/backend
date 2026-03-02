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
    @Operation(
        summary = "AI 캡션/해시태그 추천",
        description =
            "콘텐츠를 기반으로 AI가 캡션과 해시태그를 추천합니다.\n\n" +
                "### 동작\n" +
                "1. 콘텐츠의 미디어와 기존 캡션을 분석\n" +
                "2. AI 모델이 캡션 후보와 해시태그를 생성\n" +
                "3. 분석 로그를 `ai_analysis_logs`에 기록\n\n" +
                "### 응답 예시\n" +
                "```json\n" +
                "{\n" +
                "  \"suggestedCaptions\": [\n" +
                "    \"오늘도 열심히 촬영한 릴스!\",\n" +
                "    \"새로운 콘텐츠가 왔어요\"\n" +
                "  ],\n" +
                "  \"suggestedHashtags\": [\n" +
                "    \"#릴스\", \"#reelsup\", \"#인스타그램\"\n" +
                "  ]\n" +
                "}\n" +
                "```\n" +
                "- 추천 결과를 캡션에 적용하려면 별도로 콘텐츠 수정 API를 호출하세요",
    )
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
