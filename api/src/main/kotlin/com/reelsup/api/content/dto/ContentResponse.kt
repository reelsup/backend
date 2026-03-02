package com.reelsup.api.content.dto

import com.reelsup.api.content.entity.Content
import com.reelsup.api.content.entity.ContentStatus
import java.time.LocalDateTime

data class ContentResponse(
    val id: Long,
    val caption: String?,
    val status: ContentStatus,
    val failReason: String?,
    val media: List<MediaResponse>,
    val scheduledAt: LocalDateTime?,
    val publishedAt: LocalDateTime?,
    val instagramMediaId: String?,
    val createdAt: LocalDateTime,
    val updatedAt: LocalDateTime,
) {
    companion object {
        fun from(
            content: Content,
            media: List<MediaResponse>,
        ): ContentResponse =
            ContentResponse(
                id = content.id,
                caption = content.caption,
                status = content.status,
                failReason = content.failReason,
                media = media,
                scheduledAt = content.scheduledAt,
                publishedAt = content.publishedAt,
                instagramMediaId = content.instagramMediaId,
                createdAt = content.createdAt,
                updatedAt = content.updatedAt,
            )
    }
}
