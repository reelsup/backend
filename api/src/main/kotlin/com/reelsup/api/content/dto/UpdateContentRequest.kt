package com.reelsup.api.content.dto

import jakarta.validation.constraints.Size

data class UpdateContentRequest(
    @field:Size(max = MAX_CAPTION_LENGTH)
    val caption: String? = null,
) {
    companion object {
        private const val MAX_CAPTION_LENGTH = 2200
    }
}
