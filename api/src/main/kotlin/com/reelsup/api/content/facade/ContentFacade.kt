package com.reelsup.api.content.facade

import com.reelsup.api.content.dto.ContentListResponse
import com.reelsup.api.content.dto.ContentResponse
import com.reelsup.api.content.dto.ContentSummaryResponse
import com.reelsup.api.content.dto.CreateContentRequest
import com.reelsup.api.content.dto.CreateMediaRequest
import com.reelsup.api.content.dto.MediaResponse
import com.reelsup.api.content.dto.PresignedUrlResponse
import com.reelsup.api.content.dto.QuickStats
import com.reelsup.api.content.dto.ScheduleContentRequest
import com.reelsup.api.content.dto.UpdateContentRequest
import com.reelsup.api.content.event.ContentPublishEvent
import com.reelsup.api.content.exception.ContentInvalidStatusTransitionException
import com.reelsup.api.content.service.ContentService
import com.reelsup.api.content.service.MediaService
import com.reelsup.api.content.service.PublishLogService
import com.reelsup.api.content.service.publish.InstagramPublishService
import com.reelsup.api.content.validator.ContentValidator
import com.reelsup.api.user.service.UserService
import com.reelsup.common.dto.PaginatedResult
import com.reelsup.common.entity.Media
import com.reelsup.common.enums.ContentStatus
import com.reelsup.common.enums.MediaType
import com.reelsup.common.enums.PublishAction
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Component
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

@Component
@Suppress("TooManyFunctions", "LongParameterList")
class ContentFacade(
    private val contentValidator: ContentValidator,
    private val contentService: ContentService,
    private val mediaService: MediaService,
    private val userService: UserService,
    private val eventPublisher: ApplicationEventPublisher,
    private val instagramPublishService: InstagramPublishService,
    private val publishLogService: PublishLogService,
) {
    @Transactional
    fun createContent(
        userId: Long,
        request: CreateContentRequest,
    ): ContentResponse {
        contentValidator.validateCaption(request.caption)
        val user = userService.getUser(userId)
        val content = contentService.createContent(user, request.caption)
        return ContentResponse.from(content, emptyList())
    }

    fun getContent(
        userId: Long,
        contentId: Long,
    ): ContentResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        val media = mediaService.getMediaByContentId(contentId).map { MediaResponse.from(it) }
        return ContentResponse.from(content, media)
    }

    fun getContents(
        userId: Long,
        status: ContentStatus?,
        pageable: Pageable,
    ): PaginatedResult<ContentListResponse> {
        val page = contentService.getContents(userId, status, pageable)
        val statusCounts = contentService.getContentStatusCounts(userId)

        val stats =
            QuickStats(
                draftCount = statusCounts.find { it.status == ContentStatus.DRAFT }?.cnt ?: 0,
                scheduledCount = statusCounts.find { it.status == ContentStatus.SCHEDULED }?.cnt ?: 0,
                uploadedCount = statusCounts.find { it.status == ContentStatus.UPLOADED }?.cnt ?: 0,
            )

        val contentIds = page.content.map { it.id }
        val mediaByContentId = mediaService.getMediaByContentIds(contentIds)

        val summaries =
            page.content.map { content ->
                val contentMedia = mediaByContentId[content.id].orEmpty()
                ContentSummaryResponse.from(
                    content = content,
                    thumbnailUrl = extractThumbnailUrl(contentMedia),
                    mediaType = extractMainMediaType(contentMedia),
                )
            }

        return PaginatedResult(
            data = ContentListResponse(stats = stats, content = summaries),
            totalElements = page.totalElements,
            totalPages = page.totalPages,
            number = page.number,
            size = page.size,
        )
    }

    @Transactional
    fun updateContent(
        userId: Long,
        contentId: Long,
        request: UpdateContentRequest,
    ): ContentResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        contentValidator.validateNotPublishing(content)
        contentValidator.validateCaption(request.caption)
        val updated = contentService.updateContent(content, request.caption)
        val media = mediaService.getMediaByContentId(contentId).map { MediaResponse.from(it) }
        return ContentResponse.from(updated, media)
    }

    @Transactional
    fun deleteContent(
        userId: Long,
        contentId: Long,
    ) {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        contentValidator.validateNotPublishing(content)
        contentService.deleteContent(content)
    }

    @Transactional
    fun createMedia(
        userId: Long,
        contentId: Long,
        request: CreateMediaRequest,
    ): PresignedUrlResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        contentValidator.validateFileSize(request.type, request.fileSize)
        val (media, presignedUrl) =
            mediaService.createMedia(content, request.type, request.originalFileName, request.fileSize)
        return PresignedUrlResponse(mediaId = media.id, presignedUrl = presignedUrl)
    }

    @Transactional
    fun confirmMedia(
        userId: Long,
        contentId: Long,
        mediaId: Long,
    ): MediaResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        val media = mediaService.getMedia(mediaId, contentId)
        mediaService.confirmMedia(media)
        return MediaResponse.from(media)
    }

    @Transactional
    fun publishContent(
        userId: Long,
        contentId: Long,
    ): ContentResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        contentValidator.validateStatusTransition(content, "게시", ContentStatus.DRAFT, ContentStatus.FAILED)
        val user = userService.getUser(userId)
        contentValidator.validateInstagramConnected(user)
        val mediaList = mediaService.getMediaByContentId(contentId)
        if (mediaList.isNotEmpty()) {
            val allUploaded = mediaService.hasAllMediaUploaded(contentId)
            contentValidator.validateMediaUploaded(allUploaded, contentId)
        }
        val originalStatus = content.status
        val published = contentService.publishContent(content)
        if (!published) {
            throw ContentInvalidStatusTransitionException(content.status, "게시")
        }
        val action = if (originalStatus == ContentStatus.FAILED) PublishAction.RETRY else PublishAction.PUBLISH
        eventPublisher.publishEvent(ContentPublishEvent(contentId, action))
        val media = mediaList.map { MediaResponse.from(it) }
        return ContentResponse.from(content, media)
    }

    @Transactional
    fun scheduleContent(
        userId: Long,
        contentId: Long,
        request: ScheduleContentRequest,
    ): ContentResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        contentValidator.validateStatusTransition(content, "예약", ContentStatus.DRAFT)
        contentValidator.validateScheduleTime(request.scheduledAt)
        contentService.scheduleContent(content, request.scheduledAt)
        val media = mediaService.getMediaByContentId(contentId).map { MediaResponse.from(it) }
        return ContentResponse.from(content, media)
    }

    @Transactional
    fun cancelSchedule(
        userId: Long,
        contentId: Long,
    ): ContentResponse {
        val content = contentService.getContent(contentId)
        contentValidator.validateOwnership(content, userId)
        contentValidator.validateStatusTransition(content, "예약 취소", ContentStatus.SCHEDULED)
        contentService.cancelSchedule(content)
        val media = mediaService.getMediaByContentId(contentId).map { MediaResponse.from(it) }
        return ContentResponse.from(content, media)
    }

    private fun extractThumbnailUrl(media: List<Media>): String? =
        media
            .filter { it.type == MediaType.EDITED_THUMBNAIL || it.type == MediaType.THUMBNAIL }
            .sortedByDescending { it.type.priority }
            .firstOrNull()
            ?.url

    private fun extractMainMediaType(media: List<Media>): MediaType? =
        media.firstOrNull { it.type == MediaType.VIDEO }?.type
            ?: media.firstOrNull()?.type

    fun executePublish(
        contentId: Long,
        action: PublishAction = PublishAction.PUBLISH,
    ) {
        try {
            val content = contentService.getContent(contentId)
            val mediaUrls = mediaService.getMediaByContentId(contentId).map { it.url }
            val result = instagramPublishService.publish(contentId, mediaUrls, content.caption)
            contentService.completePublish(contentId, result.instagramMediaId)
            tryLogPublishSuccess(contentId, action, result.instagramMediaId)
            logger.info { "Content published successfully: $contentId" }
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "Content publish failed: $contentId" }
            tryLogPublishFailure(contentId, action, e.message ?: "Unknown error")
            tryFailPublish(contentId, e.message ?: "Unknown error")
        }
    }

    private fun tryLogPublishSuccess(
        contentId: Long,
        action: PublishAction,
        instagramMediaId: String,
    ) {
        try {
            publishLogService.logSuccess(contentId, action, instagramMediaId)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "Failed to log publish success: contentId=$contentId" }
        }
    }

    private fun tryLogPublishFailure(
        contentId: Long,
        action: PublishAction,
        reason: String,
    ) {
        try {
            publishLogService.logFailure(contentId, action, reason)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "Failed to log publish failure: contentId=$contentId" }
        }
    }

    private fun tryFailPublish(
        contentId: Long,
        reason: String,
    ) {
        try {
            contentService.failPublish(contentId, reason)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) {
                "CRITICAL: failPublish also failed for contentId=$contentId. Content may be stuck in PUBLISHING state."
            }
        }
    }
}
