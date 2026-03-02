package com.reelsup.api.user.dto

import com.reelsup.common.enums.AuthProvider
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

@Schema(description = "사용자 생성 요청")
data class CreateUserRequest(
    @Schema(description = "소셜 인증 제공자 (GOOGLE, APPLE, INSTAGRAM, MASTER)", example = "GOOGLE")
    @field:NotNull
    val provider: AuthProvider,
    @Schema(description = "소셜 제공자에서의 고유 ID (필수)", example = "google-uid-123")
    @field:NotBlank
    val providerId: String,
    @Schema(description = "이메일 (필수, 형식 검증)", example = "user@example.com")
    @field:NotBlank
    @field:Email
    val email: String,
    @Schema(description = "닉네임 (필수, 최대 100자)", example = "홍길동")
    @field:NotBlank
    @field:Size(max = MAX_NICKNAME_LENGTH)
    val nickname: String,
    @Schema(description = "프로필 이미지 URL (선택, 최대 512자)", example = "https://cdn.example.com/pic.jpg")
    @field:Size(max = MAX_PROFILE_IMAGE_URL_LENGTH)
    val profileImageUrl: String? = null,
) {
    companion object {
        private const val MAX_NICKNAME_LENGTH = 100
        private const val MAX_PROFILE_IMAGE_URL_LENGTH = 512
    }
}
