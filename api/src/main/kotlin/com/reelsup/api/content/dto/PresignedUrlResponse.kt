package com.reelsup.api.content.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "Presigned URL 발급 응답")
data class PresignedUrlResponse(
    @Schema(description = "생성된 미디어 ID", example = "10")
    val mediaId: Long,
    @Schema(
        description = "S3 업로드용 Presigned URL",
        example = "https://storage.reelsup.local/upload/550e8400-e29b-41d4-a716-446655440000/my-reels.mp4",
    )
    val presignedUrl: String,
    @Schema(description = "URL 만료까지 남은 초 (기본 3600 = 1시간)", example = "3600")
    val expiresIn: Long = DEFAULT_EXPIRES_IN_SECONDS,
) {
    companion object {
        private const val DEFAULT_EXPIRES_IN_SECONDS = 3600L
    }
}
