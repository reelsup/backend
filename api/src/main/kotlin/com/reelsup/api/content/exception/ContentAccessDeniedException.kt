package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class ContentAccessDeniedException(
    contentId: Long,
) : BusinessException(ErrorCode.CONTENT_ACCESS_DENIED, "본인의 콘텐츠만 접근할 수 있습니다: $contentId")
