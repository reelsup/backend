package com.reelsup.api.content.event

import com.reelsup.api.content.facade.ContentFacade
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.scheduling.annotation.Async
import org.springframework.stereotype.Component
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener

private val logger = KotlinLogging.logger {}

@Component
class ContentPublishEventListener(
    private val contentFacade: ContentFacade,
) {
    @Async("publishExecutor")
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun handlePublish(event: ContentPublishEvent) {
        logger.info { "Publishing content: ${event.contentId}, action: ${event.action}" }
        contentFacade.executePublish(event.contentId, event.action)
    }
}
