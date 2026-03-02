package com.reelsup.api.content.service.publish

import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Service

private val logger = KotlinLogging.logger {}

@Service
@Profile("e2e")
class SlowMockInstagramPublishService : InstagramPublishService {
    @Suppress("TooGenericExceptionThrown")
    override fun publish(
        contentId: Long,
        mediaUrls: List<String>,
        caption: String?,
    ): PublishResult {
        if (caption?.contains("FORCE_FAIL") == true) {
            throw RuntimeException("Mock Instagram publish forced failure")
        }
        Thread.sleep(SIMULATED_PUBLISH_DELAY_MS)
        val igMediaId = "mock-ig-media-$contentId"
        logger.info { "SlowMock Instagram publish: contentId=$contentId, igMediaId=$igMediaId" }
        return PublishResult(instagramMediaId = igMediaId)
    }

    companion object {
        private const val SIMULATED_PUBLISH_DELAY_MS = 2000L
    }
}
