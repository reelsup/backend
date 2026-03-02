package com.reelsup.api.user.dto

import com.reelsup.common.enums.AuthProvider
import com.reelsup.common.enums.UserRole
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CreateUserRequest(
    @field:NotNull
    val provider: AuthProvider,
    @field:NotBlank
    val providerId: String,
    @field:NotBlank
    @field:Email
    val email: String,
    @field:NotBlank
    @field:Size(max = MAX_NICKNAME_LENGTH)
    val nickname: String,
    @field:Size(max = MAX_PROFILE_IMAGE_URL_LENGTH)
    val profileImageUrl: String? = null,
    val role: UserRole = UserRole.USER,
) {
    companion object {
        private const val MAX_NICKNAME_LENGTH = 100
        private const val MAX_PROFILE_IMAGE_URL_LENGTH = 512
    }
}
