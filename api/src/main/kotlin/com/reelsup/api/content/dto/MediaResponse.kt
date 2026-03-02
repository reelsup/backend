package com.reelsup.api.content.dto

import com.reelsup.common.entity.Media
import com.reelsup.common.enums.MediaStatus
import com.reelsup.common.enums.MediaType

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
