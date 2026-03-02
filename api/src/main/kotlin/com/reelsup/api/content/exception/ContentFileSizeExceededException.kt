package com.reelsup.api.content.exception

import com.reelsup.common.exception.BusinessException
import com.reelsup.common.exception.ErrorCode

class ContentFileSizeExceededException(
    fileSize: Long,
    maxSize: Long,
) : BusinessException(ErrorCode.CONTENT_FILE_SIZE_EXCEEDED, "파일 크기(${fileSize}bytes)가 제한(${maxSize}bytes)을 초과했습니다")
