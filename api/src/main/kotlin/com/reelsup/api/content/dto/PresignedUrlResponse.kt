package com.reelsup.api.content.dto

data class PresignedUrlResponse(
    val mediaId: Long,
    val presignedUrl: String,
    val expiresIn: Long = DEFAULT_EXPIRES_IN_SECONDS,
) {
    companion object {
        private const val DEFAULT_EXPIRES_IN_SECONDS = 3600L
    }
}
