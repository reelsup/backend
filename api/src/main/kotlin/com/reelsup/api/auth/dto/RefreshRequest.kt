package com.reelsup.api.auth.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank

@Schema(description = "토큰 갱신 요청")
data class RefreshRequest(
    @Schema(description = "갱신에 사용할 refreshToken (필수)", example = "eyJhbGciOiJIUzI1NiIs...")
    @field:NotBlank
    val refreshToken: String,
)
