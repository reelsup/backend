package com.reelsup.api.user.dto

import jakarta.validation.constraints.Size

data class UpdateUserRequest(
    @field:Size(max = MAX_NICKNAME_LENGTH)
    val nickname: String? = null,
    @field:Size(max = MAX_PROFILE_IMAGE_URL_LENGTH)
    val profileImageUrl: String? = null,
) {
    companion object {
        private const val MAX_NICKNAME_LENGTH = 100
        private const val MAX_PROFILE_IMAGE_URL_LENGTH = 512
    }
}
