package com.reelsup.api.content.dto

import com.reelsup.api.content.entity.Media
import com.reelsup.api.content.entity.MediaStatus
import com.reelsup.api.content.entity.MediaType

data class MediaResponse(
    val id: Long,
    val type: MediaType,
    val url: String,
    val originalFileName: String,
    val fileSize: Long,
    val sortOrder: Int,
    val status: MediaStatus,
) {
    companion object {
        fun from(media: Media): MediaResponse =
            MediaResponse(
                id = media.id,
                type = media.type,
                url = media.url,
                originalFileName = media.originalFileName,
                fileSize = media.fileSize,
                sortOrder = media.sortOrder,
                status = media.status,
            )
    }
}
