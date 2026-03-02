package com.reelsup.batch.content.scheduler

import com.reelsup.batch.content.facade.ScheduledPublishFacade
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

private val logger = KotlinLogging.logger {}

@Component
class ScheduledPublishScheduler(
    private val scheduledPublishFacade: ScheduledPublishFacade,
) {
    @Scheduled(fixedRate = PUBLISH_CHECK_INTERVAL_MS)
    fun publishScheduledContents() {
        scheduledPublishFacade.publishScheduledContents()
    }

    companion object {
        private const val PUBLISH_CHECK_INTERVAL_MS = 60_000L
    }
}
