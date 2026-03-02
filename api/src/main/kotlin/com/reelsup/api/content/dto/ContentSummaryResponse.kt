package com.reelsup.api.content.dto

import com.reelsup.common.entity.Content
import com.reelsup.common.enums.ContentStatus
import com.reelsup.common.enums.MediaType
import java.time.LocalDateTime

data class ContentSummaryResponse(
    val id: Long,
    val caption: String?,
    val status: ContentStatus,
    val thumbnailUrl: String?,
    val mediaType: MediaType?,
    val scheduledAt: LocalDateTime?,
    val createdAt: LocalDateTime,
) {
    companion object {
        fun from(
            content: Content,
            thumbnailUrl: String?,
            mediaType: MediaType?,
        ): ContentSummaryResponse =
            ContentSummaryResponse(
                id = content.id,
                caption = content.caption,
                status = content.status,
                thumbnailUrl = thumbnailUrl,
                mediaType = mediaType,
                scheduledAt = content.scheduledAt,
                createdAt = content.createdAt,
            )
    }
}
