package com.reelsup.api.content.dto

import com.reelsup.common.entity.Media
import com.reelsup.common.enums.MediaStatus
import com.reelsup.common.enums.MediaType
import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "미디어 응답")
data class MediaResponse(
    @Schema(description = "미디어 ID", example = "10")
    val id: Long,
    @Schema(description = "미디어 타입 (VIDEO / THUMBNAIL / EDITED_THUMBNAIL)", example = "VIDEO")
    val type: MediaType,
    @Schema(description = "미디어 URL", example = "https://cdn.reelsup.com/videos/abc123.mp4")
    val url: String,
    @Schema(description = "원본 파일명", example = "my-reels.mp4")
    val originalFileName: String,
    @Schema(description = "파일 크기 (bytes)", example = "52428800")
    val fileSize: Long,
    @Schema(description = "정렬 순서", example = "0")
    val sortOrder: Int,
    @Schema(description = "미디어 상태 (PENDING / UPLOADED)", example = "UPLOADED")
    val status: MediaStatus,
) {
    companion object {
        fun from(media: Media): MediaResponse =
            MediaResponse(
                id = media.id,
                type = media.type,
                url = media.url,
                originalFileName = media.originalFileName,
                fileSize = media.fileSize,
                sortOrder = media.sortOrder,
                status = media.status,
            )
    }
}
