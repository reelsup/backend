package com.reelsup.api.user.dto

import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.Size

@Schema(description = "사용자 정보 수정 요청 (전달한 필드만 변경)")
data class UpdateUserRequest(
    @Schema(description = "변경할 닉네임 (선택, 최대 100자)", example = "새 닉네임")
    @field:Size(max = MAX_NICKNAME_LENGTH)
    val nickname: String? = null,
    @Schema(description = "변경할 프로필 이미지 URL (선택, 최대 512자)", example = "https://cdn.example.com/new-pic.jpg")
    @field:Size(max = MAX_PROFILE_IMAGE_URL_LENGTH)
    val profileImageUrl: String? = null,
) {
    companion object {
        private const val MAX_NICKNAME_LENGTH = 100
        private const val MAX_PROFILE_IMAGE_URL_LENGTH = 512
    }
}
