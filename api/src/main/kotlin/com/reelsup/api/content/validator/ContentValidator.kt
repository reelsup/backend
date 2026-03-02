package com.reelsup.api.content.validator

import com.reelsup.api.content.entity.Content
import com.reelsup.api.content.entity.ContentStatus
import com.reelsup.api.content.entity.MediaType
import com.reelsup.api.content.exception.ContentAccessDeniedException
import com.reelsup.api.content.exception.ContentCaptionTooLongException
import com.reelsup.api.content.exception.ContentFileSizeExceededException
import com.reelsup.api.content.exception.ContentInstagramNotConnectedException
import com.reelsup.api.content.exception.ContentInvalidStatusTransitionException
import com.reelsup.api.content.exception.ContentScheduleTimeInvalidException
import com.reelsup.api.content.exception.MediaNotUploadedException
import com.reelsup.api.user.entity.User
import org.springframework.stereotype.Component
import java.time.LocalDateTime

@Component
class ContentValidator {
    fun validateOwnership(
        content: Content,
        userId: Long,
    ) {
        if (content.user.id != userId) {
            throw ContentAccessDeniedException(content.id)
        }
    }

    fun validateStatusTransition(
        content: Content,
        action: String,
        vararg allowedStatuses: ContentStatus,
    ) {
        if (content.status !in allowedStatuses) {
            throw ContentInvalidStatusTransitionException(content.status, action)
        }
    }

    fun validateFileSize(
        mediaType: MediaType,
        fileSize: Long,
    ) {
        val maxSize =
            when (mediaType) {
                MediaType.VIDEO -> MAX_VIDEO_SIZE
                MediaType.THUMBNAIL, MediaType.EDITED_THUMBNAIL -> MAX_IMAGE_SIZE
            }
        if (fileSize > maxSize) {
            throw ContentFileSizeExceededException(fileSize, maxSize)
        }
    }

    fun validateCaption(caption: String?) {
        if (caption != null && caption.length > MAX_CAPTION_LENGTH) {
            throw ContentCaptionTooLongException(caption.length)
        }
    }

    fun validateScheduleTime(scheduledAt: LocalDateTime) {
        if (scheduledAt.isBefore(LocalDateTime.now())) {
            throw ContentScheduleTimeInvalidException()
        }
    }

    fun validateNotPublishing(content: Content) {
        if (content.status == ContentStatus.PUBLISHING) {
            throw ContentInvalidStatusTransitionException(content.status, "수정/삭제")
        }
    }

    fun validateMediaUploaded(
        allUploaded: Boolean,
        contentId: Long,
    ) {
        if (!allUploaded) {
            throw MediaNotUploadedException(contentId)
        }
    }

    fun validateInstagramConnected(user: User) {
        if (!user.instagramConnected) {
            throw ContentInstagramNotConnectedException()
        }
    }

    companion object {
        private const val MAX_VIDEO_SIZE = 104_857_600L // 100MB
        private const val MAX_IMAGE_SIZE = 10_485_760L // 10MB
        private const val MAX_CAPTION_LENGTH = 2200
    }
}
