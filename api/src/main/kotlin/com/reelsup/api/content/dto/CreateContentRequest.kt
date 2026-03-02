package com.reelsup.api.content.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Size

@Schema(description = "콘텐츠 생성 요청")
data class CreateContentRequest(
    @Schema(description = "캡션 (최대 2,200자)", example = "오늘의 릴스 #reelsup", nullable = true)
    @field:Size(max = MAX_CAPTION_LENGTH)
    val caption: String? = null,
) {
    companion object {
        private const val MAX_CAPTION_LENGTH = 2200
    }
}
