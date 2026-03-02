package com.reelsup.api.content.event

import com.reelsup.common.enums.PublishAction

data class ContentPublishEvent(
    val contentId: Long,
    val action: PublishAction = PublishAction.PUBLISH,
)
