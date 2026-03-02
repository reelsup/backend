package com.reelsup.api.content.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "콘텐츠 목록 응답 (QuickStats + 페이지네이션)")
data class ContentListResponse(
    @Schema(description = "상태별 콘텐츠 수 통계")
    val stats: QuickStats,
    @Schema(description = "콘텐츠 요약 목록")
    val content: List<ContentSummaryResponse>,
)

@Schema(description = "콘텐츠 상태별 수 통계")
data class QuickStats(
    @Schema(description = "DRAFT 상태 콘텐츠 수", example = "5")
    val draftCount: Long = 0,
    @Schema(description = "SCHEDULED 상태 콘텐츠 수", example = "2")
    val scheduledCount: Long = 0,
    @Schema(description = "UPLOADED 상태 콘텐츠 수", example = "10")
    val uploadedCount: Long = 0,
)
