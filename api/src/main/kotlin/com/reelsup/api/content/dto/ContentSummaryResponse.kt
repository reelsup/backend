package com.reelsup.api.content.dto

import com.reelsup.common.entity.Content
import com.reelsup.common.enums.ContentStatus
import com.reelsup.common.enums.MediaType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDateTime

@Schema(description = "콘텐츠 목록 요약 응답")
data class ContentSummaryResponse(
    @Schema(description = "콘텐츠 ID", example = "1")
    val id: Long,
    @Schema(description = "캡션", example = "오늘의 릴스", nullable = true)
    val caption: String?,
    @Schema(description = "콘텐츠 상태 (DRAFT / SCHEDULED / PUBLISHING / UPLOADED / FAILED)", example = "DRAFT")
    val status: ContentStatus,
    @Schema(description = "썸네일 URL", example = "https://cdn.reelsup.com/thumbs/abc123.jpg", nullable = true)
    val thumbnailUrl: String?,
    @Schema(
        description = "대표 미디어 타입 (VIDEO가 있으면 VIDEO, 없으면 첫 번째 미디어 타입)",
        example = "VIDEO",
        nullable = true,
    )
    val mediaType: MediaType?,
    @Schema(description = "예약 시간 (ISO 8601)", example = "2026-03-08T15:00:00", nullable = true)
    val scheduledAt: LocalDateTime?,
    @Schema(description = "생성일시 (ISO 8601)", example = "2026-03-01T12:00:00")
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(
            content: Content,
            thumbnailUrl: String?,
            mediaType: MediaType?,
        ): ContentSummaryResponse =
            ContentSummaryResponse(
                id = content.id,
                caption = content.caption,
                status = content.status,
                thumbnailUrl = thumbnailUrl,
                mediaType = mediaType,
                scheduledAt = content.scheduledAt,
                createdAt = content.createdAt,
            )
    }
}
