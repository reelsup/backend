package com.reelsup.batch.content.service

import com.reelsup.batch.content.repository.PublishLogRepository
import com.reelsup.common.entity.PublishLog
import com.reelsup.common.enums.PublishAction
import com.reelsup.common.enums.PublishResultStatus
import io.github.oshai.kotlinlogging.KotlinLogging
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

private val logger = KotlinLogging.logger {}

@Service
@Transactional(readOnly = true)
class PublishLogService(
    private val publishLogRepository: PublishLogRepository,
) {
    @Transactional
    fun logSuccess(
        contentId: Long,
        action: PublishAction,
        instagramMediaId: String,
    ) {
        val log =
            PublishLog(
                contentId = contentId,
                action = action,
                result = PublishResultStatus.SUCCESS,
                instagramMediaId = instagramMediaId,
            )
        publishLogRepository.save(log)
        logger.info { "Publish success logged: contentId=$contentId, action=$action" }
    }

    @Transactional
    fun logFailure(
        contentId: Long,
        action: PublishAction,
        reason: String,
    ) {
        val log =
            PublishLog(
                contentId = contentId,
                action = action,
                result = PublishResultStatus.FAILURE,
                failReason = reason,
            )
        publishLogRepository.save(log)
        logger.info { "Publish failure logged: contentId=$contentId, action=$action, reason=$reason" }
    }
}
