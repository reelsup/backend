package com.reelsup.api.auth.dto

import com.reelsup.common.enums.AuthProvider
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

@Schema(description = "소셜 로그인 요청")
data class LoginRequest(
    @Schema(description = "소셜 인증 제공자 (GOOGLE, APPLE, INSTAGRAM, MASTER)", example = "GOOGLE")
    @field:NotNull
    val provider: AuthProvider,
    @Schema(description = "소셜 IdToken 또는 Instagram authorization code", example = "eyJhbGciOiJSUzI1NiIs...")
    @field:NotBlank
    val credential: String,
)
