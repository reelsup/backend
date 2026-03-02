package com.reelsup.batch.content.facade

import com.reelsup.batch.content.service.ContentService
import com.reelsup.batch.content.service.MediaService
import com.reelsup.batch.content.service.PublishLogService
import com.reelsup.batch.content.service.publish.InstagramPublishService
import com.reelsup.common.enums.PublishAction
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Component
import java.time.LocalDateTime

private val logger = KotlinLogging.logger {}

@Component
class ScheduledPublishFacade(
    private val contentService: ContentService,
    private val mediaService: MediaService,
    private val instagramPublishService: InstagramPublishService,
    private val publishLogService: PublishLogService,
) {
    fun publishScheduledContents() {
        val now = LocalDateTime.now()
        val contents = contentService.findScheduledContentsDue(now)
        if (contents.isEmpty()) {
            return
        }
        logger.info { "Found ${contents.size} scheduled contents due for publishing" }
        contents.forEach { content ->
            publishSingle(content.id)
        }
    }

    fun publishSingle(contentId: Long) {
        val claimed = contentService.claimForPublish(contentId)
        if (!claimed) {
            logger.warn { "Skipping contentId=$contentId: status already changed" }
            return
        }

        try {
            val content = contentService.getContent(contentId) ?: return
            val mediaUrls = mediaService.getMediaUrls(contentId)
            val result = instagramPublishService.publish(contentId, mediaUrls, content.caption)
            contentService.completePublish(content, result.instagramMediaId)
            tryLogSuccess(contentId, result.instagramMediaId)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "Scheduled publish failed: contentId=$contentId" }
            tryFailContent(contentId, e.message ?: "Unknown error")
            tryLogFailure(contentId, e.message ?: "Unknown error")
        }
    }

    private fun tryFailContent(
        contentId: Long,
        reason: String,
    ) {
        try {
            val content = contentService.getContent(contentId) ?: return
            contentService.failPublish(content, reason)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "CRITICAL: failPublish also failed for contentId=$contentId" }
        }
    }

    private fun tryLogSuccess(
        contentId: Long,
        instagramMediaId: String,
    ) {
        try {
            publishLogService.logSuccess(contentId, PublishAction.SCHEDULED_PUBLISH, instagramMediaId)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "Failed to log publish success: contentId=$contentId" }
        }
    }

    private fun tryLogFailure(
        contentId: Long,
        reason: String,
    ) {
        try {
            publishLogService.logFailure(contentId, PublishAction.SCHEDULED_PUBLISH, reason)
        } catch (
            @Suppress("TooGenericExceptionCaught") e: Exception,
        ) {
            logger.error(e) { "Failed to log publish failure: contentId=$contentId" }
        }
    }
}
