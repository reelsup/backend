package com.reelsup.api.user.dto

import jakarta.validation.constraints.Size

data class UpdateUserRequest(
    @field:Size(max = 100)
    val nickname: String? = null,
    @field:Size(max = 512)
    val profileImageUrl: String? = null,
)
