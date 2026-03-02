package com.reelsup.api.content.dto

import com.reelsup.common.enums.MediaType
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive

@Schema(description = "미디어 생성 및 Presigned URL 발급 요청")
data class CreateMediaRequest(
    @Schema(description = "미디어 타입 (VIDEO / THUMBNAIL / EDITED_THUMBNAIL)", example = "VIDEO")
    @field:NotNull
    val type: MediaType,
    @Schema(description = "원본 파일명", example = "my-reels.mp4")
    @field:NotBlank
    val originalFileName: String,
    @Schema(description = "파일 크기 (bytes, 양수). VIDEO: 최대 100MB, THUMBNAIL: 최대 10MB", example = "52428800")
    @field:NotNull
    @field:Positive
    val fileSize: Long,
)
