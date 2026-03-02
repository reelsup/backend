package com.reelsup.api.content.dto

import com.reelsup.common.entity.Content
import com.reelsup.common.enums.ContentStatus
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDateTime

@Schema(description = "콘텐츠 상세 응답")
data class ContentResponse(
    @Schema(description = "콘텐츠 ID", example = "1")
    val id: Long,
    @Schema(description = "캡션 (최대 2,200자)", example = "오늘의 릴스 #reelsup", nullable = true)
    val caption: String?,
    @Schema(description = "콘텐츠 상태 (DRAFT / SCHEDULED / PUBLISHING / UPLOADED / FAILED)", example = "DRAFT")
    val status: ContentStatus,
    @Schema(description = "게시 실패 사유 (FAILED 상태에서만 값 존재)", nullable = true)
    val failReason: String?,
    @Schema(description = "미디어 목록")
    val media: List<MediaResponse>,
    @Schema(description = "예약 게시 시간 (ISO 8601)", example = "2026-03-08T15:00:00", nullable = true)
    val scheduledAt: LocalDateTime?,
    @Schema(description = "실제 게시 시간 (ISO 8601)", example = "2026-03-01T12:30:00", nullable = true)
    val publishedAt: LocalDateTime?,
    @Schema(description = "Instagram 게시물 ID", example = "mock-ig-media-1", nullable = true)
    val instagramMediaId: String?,
    @Schema(description = "생성일시 (ISO 8601)", example = "2026-03-01T12:00:00")
    val createdAt: LocalDateTime,
    @Schema(description = "수정일시 (ISO 8601)", example = "2026-03-01T12:00:00")
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(
            content: Content,
            media: List<MediaResponse>,
        ): ContentResponse =
            ContentResponse(
                id = content.id,
                caption = content.caption,
                status = content.status,
                failReason = content.failReason,
                media = media,
                scheduledAt = content.scheduledAt,
                publishedAt = content.publishedAt,
                instagramMediaId = content.instagramMediaId,
                createdAt = content.createdAt,
                updatedAt = content.updatedAt,
            )
    }
}
