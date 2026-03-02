package com.reelsup.batch.content.service

import com.reelsup.batch.content.repository.ContentRepository
import com.reelsup.common.entity.Content
import com.reelsup.common.enums.ContentStatus
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDateTime

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
class ContentService(
    private val contentRepository: ContentRepository,
) {
    fun findScheduledContentsDue(now: LocalDateTime): List<Content> =
        contentRepository.findScheduledContentsDue(ContentStatus.SCHEDULED, now)

    @Transactional
    fun claimForPublish(contentId: Long): Boolean =
        contentRepository.updateStatusIfAllowed(
            id = contentId,
            newStatus = ContentStatus.PUBLISHING,
            allowedStatuses = listOf(ContentStatus.SCHEDULED),
        ) > 0

    fun getContent(contentId: Long): Content? = contentRepository.findById(contentId).orElse(null)

    @Transactional
    fun completePublish(
        content: Content,
        instagramMediaId: String,
    ) {
        content.completePublish(instagramMediaId)
        contentRepository.save(content)
        logger.info { "Scheduled publish completed: contentId=${content.id}" }
    }

    @Transactional
    fun failPublish(
        content: Content,
        reason: String,
    ) {
        content.failPublish(reason)
        contentRepository.save(content)
        logger.error { "Scheduled publish failed: contentId=${content.id}, reason=$reason" }
    }
}
