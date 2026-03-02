package com.reelsup.api.content.service.publish

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

@Service
@Profile("e2e")
class SlowMockInstagramPublishService : InstagramPublishService {
    @Suppress("TooGenericExceptionThrown", "MagicNumber")
    override fun publish(
        contentId: Long,
        mediaUrls: List<String>,
        caption: String?,
    ): PublishResult {
        if (caption?.contains("FORCE_FAIL") == true) {
            throw RuntimeException("Mock Instagram publish forced failure")
        }
        Thread.sleep(2000)
        val igMediaId = "mock-ig-media-$contentId"
        logger.info { "SlowMock Instagram publish: contentId=$contentId, igMediaId=$igMediaId" }
        return PublishResult(instagramMediaId = igMediaId)
    }
}
