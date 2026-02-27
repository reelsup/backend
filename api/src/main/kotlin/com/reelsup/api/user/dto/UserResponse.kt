package com.reelsup.api.user.dto

import com.reelsup.api.user.entity.User
import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import java.time.LocalDateTime

data class UserResponse(
    val id: Long,
    val provider: AuthProvider,
    val providerId: String,
    val email: String,
    val nickname: String,
    val profileImageUrl: String?,
    val role: UserRole,
    val createdAt: LocalDateTime,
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
