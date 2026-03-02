package com.reelsup.api.content.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Size

@Schema(description = "콘텐츠 수정 요청 (partial update)")
data class UpdateContentRequest(
    @Schema(description = "변경할 캡션 (최대 2,200자)", example = "수정된 캡션 #updated", nullable = true)
    @field:Size(max = MAX_CAPTION_LENGTH)
    val caption: String? = null,
) {
    companion object {
        private const val MAX_CAPTION_LENGTH = 2200
    }
}
