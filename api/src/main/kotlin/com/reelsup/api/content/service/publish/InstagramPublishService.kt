package com.reelsup.api.content.service.publish

data class PublishResult(
    val instagramMediaId: String,
)

interface InstagramPublishService {
    fun publish(
        contentId: Long,
        mediaUrls: List<String>,
        caption: String?,
    ): PublishResult
}
