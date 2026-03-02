package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class ContentNotFoundException(
    contentId: Long,
) : BusinessException(ErrorCode.CONTENT_NOT_FOUND, "콘텐츠를 찾을 수 없습니다: $contentId")
