package com.reelsup.api.content.service

import com.reelsup.api.content.exception.ContentNotFoundException
import com.reelsup.api.content.repository.ContentRepository
import com.reelsup.api.content.repository.ContentStatusCountProjection
import com.reelsup.common.entity.Content
import com.reelsup.common.entity.User
import com.reelsup.common.enums.ContentStatus
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
@Suppress("TooManyFunctions")
class ContentService(
    private val contentRepository: ContentRepository,
) {
    fun getContent(id: Long): Content = contentRepository.findById(id).orElseThrow { ContentNotFoundException(id) }

    fun getContents(
        userId: Long,
        status: ContentStatus?,
        pageable: Pageable,
    ): Page<Content> =
        if (status != null) {
            contentRepository.findByUserIdAndStatus(userId, status, pageable)
        } else {
            contentRepository.findByUserId(userId, pageable)
        }

    @Suppress("detekt:MaxLineLength")
    fun getContentStatusCounts(userId: Long): List<ContentStatusCountProjection> = contentRepository.countByUserIdGroupByStatus(userId)

    @Transactional
    fun createContent(
        user: User,
        caption: String?,
    ): Content {
        val content = Content(user = user, caption = caption)
        return contentRepository.save(content).also {
            logger.info { "Content created: ${it.id}" }
        }
    }

    @Transactional
    fun updateContent(
        content: Content,
        caption: String?,
    ): Content {
        caption?.let { content.caption = it }
        return content.also {
            logger.info { "Content updated: ${it.id}" }
        }
    }

    @Transactional
    fun deleteContent(content: Content) {
        content.softDelete()
        logger.info { "Content soft-deleted: ${content.id}" }
    }

    @Transactional
    fun publishContent(content: Content): Boolean {
        val updated =
            contentRepository.updateStatusIfAllowed(
                id = content.id,
                newStatus = ContentStatus.PUBLISHING,
                allowedStatuses = listOf(ContentStatus.DRAFT, ContentStatus.FAILED, ContentStatus.SCHEDULED),
            )
        if (updated > 0) {
            content.status = ContentStatus.PUBLISHING
            logger.info { "Content publishing started: ${content.id}" }
        }
        return updated > 0
    }

    @Transactional
    fun completePublish(
        contentId: Long,
        instagramMediaId: String,
    ) {
        val content = getContent(contentId)
        content.completePublish(instagramMediaId)
        logger.info { "Content publish completed: $contentId, igMediaId=$instagramMediaId" }
    }

    @Transactional
    fun failPublish(
        contentId: Long,
        reason: String,
    ) {
        val content = getContent(contentId)
        content.failPublish(reason)
        logger.error { "Content publish failed: $contentId, reason=$reason" }
    }

    @Transactional
    fun scheduleContent(
        content: Content,
        scheduledAt: LocalDateTime,
    ) {
        content.schedule(scheduledAt)
        logger.info { "Content scheduled: ${content.id} at $scheduledAt" }
    }

    @Transactional
    fun cancelSchedule(content: Content) {
        content.cancelSchedule()
        logger.info { "Content schedule cancelled: ${content.id}" }
    }
}
