package com.reelsup.api.user.dto

import com.reelsup.common.entity.User
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDateTime

@Schema(description = "사용자 응답")
data class UserResponse(
    @Schema(description = "사용자 ID", example = "1")
    val id: Long,
    @Schema(description = "소셜 인증 제공자 (GOOGLE, APPLE, INSTAGRAM, MASTER)", example = "GOOGLE")
    val provider: AuthProvider,
    @Schema(description = "소셜 제공자에서의 고유 ID", example = "google-uid-123")
    val providerId: String,
    @Schema(description = "이메일", example = "user@example.com")
    val email: String,
    @Schema(description = "닉네임 (최대 100자)", example = "홍길동")
    val nickname: String,
    @Schema(description = "프로필 이미지 URL (최대 512자)", example = "https://cdn.example.com/pic.jpg", nullable = true)
    val profileImageUrl: String?,
    @Schema(description = "사용자 역할 (USER, MASTER)", example = "USER")
    val role: UserRole,
    @Schema(description = "생성일시 (ISO 8601)", example = "2026-03-01T12:00:00")
    val createdAt: LocalDateTime,
    @Schema(description = "수정일시 (ISO 8601)", example = "2026-03-01T12:00:00")
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(user: User): UserResponse =
            UserResponse(
                id = user.id,
                provider = user.provider,
                providerId = user.providerId,
                email = user.email,
                nickname = user.nickname,
                profileImageUrl = user.profileImageUrl,
                role = user.role,
                createdAt = user.createdAt,
                updatedAt = user.updatedAt,
            )
    }
}
