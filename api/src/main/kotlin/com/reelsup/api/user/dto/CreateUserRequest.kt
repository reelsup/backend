package com.reelsup.api.user.dto

import com.reelsup.common.enums.AuthProvider
import jakarta.validation.constraints.Email
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Size

data class CreateUserRequest(
    @field:NotNull
    var provider: AuthProvider,
    @field:NotBlank
    val providerId: String,
    @field:NotBlank
    @field:Email
    val email: String,
    @field:NotBlank
    @field:Size(max = 100)
    val nickname: String,
    @field:Size(max = 512)
    val profileImageUrl: String? = null,
)
