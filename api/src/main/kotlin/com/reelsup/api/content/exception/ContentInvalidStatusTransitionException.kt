package com.reelsup.api.content.exception

import com.reelsup.api.content.entity.ContentStatus
import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class ContentInvalidStatusTransitionException(
    currentStatus: ContentStatus,
    action: String,
) : BusinessException(ErrorCode.CONTENT_INVALID_STATUS_TRANSITION, "현재 상태($currentStatus)에서 ${action}할 수 없습니다")
