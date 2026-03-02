package com.reelsup.api.content.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "AI 캡션/해시태그 추천 응답")
data class AiAnalysisResponse(
    @Schema(description = "AI가 추천한 캡션 목록", example = "[\"오늘도 열심히 촬영한 릴스!\", \"새로운 콘텐츠가 왔어요\"]")
    val suggestedCaptions: List<String>,
    @Schema(description = "AI가 추천한 해시태그 목록", example = "[\"#릴스\", \"#reelsup\", \"#인스타그램\"]")
    val suggestedHashtags: List<String>,
)
