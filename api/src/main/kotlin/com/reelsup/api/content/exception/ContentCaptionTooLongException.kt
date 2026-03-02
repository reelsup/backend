package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class ContentCaptionTooLongException(
    length: Int,
) : BusinessException(ErrorCode.CONTENT_CAPTION_TOO_LONG, "캡션 길이(${length}자)가 최대 2,200자를 초과했습니다")
