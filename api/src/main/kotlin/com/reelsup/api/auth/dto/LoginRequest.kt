package com.reelsup.api.auth.dto

import com.reelsup.common.enums.AuthProvider
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull

data class LoginRequest(
    @field:NotNull
    val provider: AuthProvider,
    @field:NotBlank
    val credential: String,
)
