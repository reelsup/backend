package com.reelsup.api.auth.dto

import io.swagger.v3.oas.annotations.media.Schema

@Schema(description = "토큰 응답")
data class TokenResponse(
    @Schema(description = "API 호출에 사용할 JWT accessToken", example = "eyJhbGciOiJIUzI1NiIs...")
    val accessToken: String,
    @Schema(description = "토큰 갱신에 사용할 JWT refreshToken", example = "eyJhbGciOiJIUzI1NiIs...")
    val refreshToken: String,
    @Schema(description = "accessToken 만료까지 남은 초 (1800 = 30분)", example = "1800")
    val expiresIn: Long,
)
